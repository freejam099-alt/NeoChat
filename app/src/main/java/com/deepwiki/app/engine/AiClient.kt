package com.deepwiki.app.engine

import com.deepwiki.app.model.AiProvider
import com.deepwiki.app.model.ChatMessage
import com.deepwiki.app.model.MessageRole
import com.deepwiki.app.model.ThinkingEffort
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

sealed class StreamChunk {
    data class Content(val text: String) : StreamChunk()
    data class Thinking(val text: String) : StreamChunk()
    data class ToolCallDetected(val toolName: String, val rawJson: String) : StreamChunk()
    data class Error(val message: String) : StreamChunk()
    object Done : StreamChunk()
}

class AiClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()
) {
    private val jsonParser = Json { ignoreUnknownKeys = true }

    /**
     * Fetch Model List directly from provider server.
     * Supports OpenAI compatible /v1/models, Anthropic /v1/models, and Ollama /api/tags.
     */
    suspend fun fetchModels(
        provider: AiProvider,
        apiKey: String,
        baseUrl: String = provider.defaultBaseUrl,
        isCustomEndpoint: Boolean = false
    ): List<String> = withContext(Dispatchers.IO) {
        val cleanBase = baseUrl.trimEnd('/')
        val endpoint = when {
            provider == AiProvider.OLLAMA && cleanBase.contains(":11434") && !cleanBase.endsWith("/v1") -> "$cleanBase/api/tags"
            cleanBase.endsWith("/models") -> cleanBase
            cleanBase.endsWith("/chat/completions") -> cleanBase.removeSuffix("/chat/completions") + "/models"
            cleanBase.endsWith("/messages") -> cleanBase.removeSuffix("/messages") + "/models"
            else -> "$cleanBase/models"
        }

        try {
            val reqBuilder = Request.Builder().url(endpoint).get()
            if (provider == AiProvider.ANTHROPIC && !isCustomEndpoint) {
                if (apiKey.isNotBlank()) {
                    reqBuilder.addHeader("x-api-key", apiKey)
                }
                reqBuilder.addHeader("anthropic-version", "2023-06-01")
            } else if (apiKey.isNotBlank()) {
                reqBuilder.addHeader("Authorization", "Bearer $apiKey")
            }

            if (provider == AiProvider.OPENROUTER) {
                reqBuilder.addHeader("HTTP-Referer", "https://deepwiki.org")
                reqBuilder.addHeader("X-Title", "DeepWiki Android")
            }

            client.newCall(reqBuilder.build()).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext getFallbackModels(provider)
                }

                val body = response.body?.string() ?: return@withContext getFallbackModels(provider)
                val json = jsonParser.parseToJsonElement(body).jsonObject

                // Standard /v1/models response { "data": [ { "id": "..." } ] }
                val dataArray = json["data"]?.jsonArray
                if (dataArray != null && dataArray.isNotEmpty()) {
                    return@withContext dataArray.mapNotNull {
                        it.jsonObject["id"]?.jsonPrimitive?.contentOrNull
                    }.sorted()
                }

                // Ollama /api/tags response { "models": [ { "name": "..." } ] }
                val modelsArray = json["models"]?.jsonArray
                if (modelsArray != null && modelsArray.isNotEmpty()) {
                    return@withContext modelsArray.mapNotNull {
                        it.jsonObject["name"]?.jsonPrimitive?.contentOrNull
                    }.sorted()
                }

                getFallbackModels(provider)
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            getFallbackModels(provider)
        }
    }

    private fun getFallbackModels(provider: AiProvider): List<String> {
        return when (provider) {
            AiProvider.OLLAMA -> listOf("llama3.3:70b", "deepseek-r1:8b", "qwen2.5:32b", "mistral:latest", "phi4:latest")
            AiProvider.QWEN -> listOf("qwen-max-latest", "qwen-plus-latest", "qwen-turbo-latest", "qwq-32b-preview")
            AiProvider.OPENROUTER -> listOf("deepseek/deepseek-r1", "anthropic/claude-3.7-sonnet", "openai/gpt-4o", "google/gemini-2.0-flash-001", "meta-llama/llama-3.3-70b-instruct")
            AiProvider.GROQ -> listOf("deepseek-r1-distill-llama-70b", "llama-3.3-70b-versatile", "mixtral-8x7b-32768", "gemma2-9b-it")
            AiProvider.GROK -> listOf("grok-2-latest", "grok-2-vision-latest", "grok-beta")
            AiProvider.NVIDIA -> listOf("deepseek-ai/deepseek-r1", "meta/llama-3.3-70b-instruct", "mistralai/mistral-large-2-instruct")
            AiProvider.GEMINI -> listOf("gemini-2.0-flash", "gemini-2.0-flash-thinking-exp-01-21", "gemini-1.5-pro", "gemini-1.5-flash")
            AiProvider.OPENAI -> listOf("gpt-4o", "gpt-4o-mini", "o3-mini", "o1", "gpt-4-turbo")
            AiProvider.DEEPSEEK -> listOf("deepseek-reasoner", "deepseek-chat")
            AiProvider.ANTHROPIC -> listOf("claude-3-7-sonnet-20250219", "claude-3-5-sonnet-20241022", "claude-3-5-haiku-20241022")
        }
    }

    fun streamChatCompletion(
        provider: AiProvider,
        apiKey: String,
        baseUrl: String = provider.defaultBaseUrl,
        model: String = provider.defaultModel,
        messages: List<ChatMessage>,
        systemPrompt: String,
        thinkingEffort: ThinkingEffort = ThinkingEffort.MEDIUM,
        isCustomEndpoint: Boolean = false
    ): Flow<StreamChunk> = flow {
        // If API key is empty and provider requires one (unless custom local endpoint), provide simulated response
        if (apiKey.isBlank() && provider.requiresApiKey && !isCustomEndpoint) {
            emitSimulatedResponse(provider, messages.lastOrNull()?.content ?: "", thinkingEffort)
            emit(StreamChunk.Done)
            return@flow
        }

        try {
            val cleanBase = baseUrl.trimEnd('/')
            if (provider == AiProvider.ANTHROPIC && !isCustomEndpoint) {
                streamAnthropicCompletion(
                    apiKey = apiKey,
                    cleanBase = cleanBase,
                    model = model,
                    messages = messages,
                    systemPrompt = systemPrompt,
                    thinkingEffort = thinkingEffort
                )
            } else {
                streamOpenAiCompatibleCompletion(
                    provider = provider,
                    apiKey = apiKey,
                    cleanBase = cleanBase,
                    model = model,
                    messages = messages,
                    systemPrompt = systemPrompt,
                    thinkingEffort = thinkingEffort
                )
            }
            emit(StreamChunk.Done)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            emit(StreamChunk.Error("Koneksi gagal: ${e.message ?: "Unknown error"}"))
            emit(StreamChunk.Done)
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun FlowCollector<StreamChunk>.streamAnthropicCompletion(
        apiKey: String,
        cleanBase: String,
        model: String,
        messages: List<ChatMessage>,
        systemPrompt: String,
        thinkingEffort: ThinkingEffort
    ) {
        val endpoint = if (cleanBase.endsWith("/messages")) cleanBase else "$cleanBase/messages"
        val jsonMessages = buildJsonArray {
            messages.takeLast(12).forEach { msg ->
                val role = if (msg.role == MessageRole.ASSISTANT) "assistant" else "user"
                add(buildJsonObject {
                    put("role", role)
                    put("content", msg.content)
                })
            }
        }

        val requestBodyJson = buildJsonObject {
            put("model", model)
            put("max_tokens", if (thinkingEffort != ThinkingEffort.OFF) 8192 else 4096)
            put("system", systemPrompt)
            put("messages", jsonMessages)
            put("stream", true)
            if (thinkingEffort != ThinkingEffort.OFF && model.contains("3-7")) {
                put("thinking", buildJsonObject {
                    put("type", "enabled")
                    put("budget_tokens", thinkingEffort.maxBudgetTokens.coerceAtLeast(1024))
                })
            }
        }.toString()

        val request = Request.Builder()
            .url(endpoint)
            .post(requestBodyJson.toRequestBody("application/json".toMediaType()))
            .addHeader("Content-Type", "application/json")
            .addHeader("x-api-key", apiKey)
            .addHeader("anthropic-version", "2023-06-01")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                val errorBody = response.body?.string() ?: ""
                emit(StreamChunk.Error("HTTP ${response.code}: $errorBody"))
                return
            }

            val bodyStream = response.body?.byteStream() ?: run {
                emit(StreamChunk.Error("Respons kosong dari server Anthropic."))
                return
            }

            val parserState = ContentStreamParser(this)
            BufferedReader(InputStreamReader(bodyStream)).use { reader ->
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    val currentLine = line ?: continue
                    if (!currentLine.startsWith("data: ")) continue
                    val data = currentLine.removePrefix("data: ").trim()
                    if (data == "[DONE]") break

                    try {
                        val parsed = jsonParser.parseToJsonElement(data).jsonObject
                        val type = parsed["type"]?.jsonPrimitive?.contentOrNull
                        when (type) {
                            "content_block_delta" -> {
                                val delta = parsed["delta"]?.jsonObject ?: continue
                                when (delta["type"]?.jsonPrimitive?.contentOrNull) {
                                    "thinking_delta" -> {
                                        val thinking = delta["thinking"]?.jsonPrimitive?.contentOrNull
                                        if (!thinking.isNullOrEmpty()) emit(StreamChunk.Thinking(thinking))
                                    }
                                    "text_delta" -> {
                                        val text = delta["text"]?.jsonPrimitive?.contentOrNull
                                        if (!text.isNullOrEmpty()) parserState.pushContent(text)
                                    }
                                }
                            }
                            "error" -> {
                                val errMsg = parsed["error"]?.jsonObject?.get("message")?.jsonPrimitive?.contentOrNull
                                    ?: "Anthropic stream error"
                                emit(StreamChunk.Error(errMsg))
                            }
                        }
                    } catch (_: Exception) {
                        // ignore malformed SSE JSON chunk
                    }
                }
            }
            parserState.flush()
        }
    }

    private suspend fun FlowCollector<StreamChunk>.streamOpenAiCompatibleCompletion(
        provider: AiProvider,
        apiKey: String,
        cleanBase: String,
        model: String,
        messages: List<ChatMessage>,
        systemPrompt: String,
        thinkingEffort: ThinkingEffort
    ) {
        val endpoint = if (cleanBase.endsWith("/chat/completions")) cleanBase else "$cleanBase/chat/completions"
        val jsonMessages = buildJsonArray {
            add(buildJsonObject {
                put("role", "system")
                put("content", systemPrompt)
            })
            messages.takeLast(12).forEach { msg ->
                val role = when (msg.role) {
                    MessageRole.ASSISTANT -> "assistant"
                    MessageRole.SYSTEM -> "system"
                    else -> "user"
                }
                add(buildJsonObject {
                    put("role", role)
                    put("content", msg.content)
                })
            }
        }

        val requestBodyJson = buildJsonObject {
            put("model", model)
            put("messages", jsonMessages)
            put("stream", true)
            put("temperature", 0.7)

            if (thinkingEffort != ThinkingEffort.OFF && provider.supportsThinking) {
                put("reasoning_effort", thinkingEffort.code)
            }
        }.toString()

        val requestBuilder = Request.Builder()
            .url(endpoint)
            .post(requestBodyJson.toRequestBody("application/json".toMediaType()))
            .addHeader("Content-Type", "application/json")

        if (apiKey.isNotBlank()) {
            requestBuilder.addHeader("Authorization", "Bearer $apiKey")
        }

        if (provider == AiProvider.OPENROUTER) {
            requestBuilder.addHeader("HTTP-Referer", "https://deepwiki.org")
            requestBuilder.addHeader("X-Title", "DeepWiki Android")
        }

        client.newCall(requestBuilder.build()).execute().use { response ->
            if (!response.isSuccessful) {
                val errorBody = response.body?.string() ?: ""
                emit(StreamChunk.Error("HTTP ${response.code}: $errorBody"))
                return
            }

            val bodyStream = response.body?.byteStream() ?: run {
                emit(StreamChunk.Error("Respons kosong dari server."))
                return
            }

            val parserState = ContentStreamParser(this)
            val openAiToolCalls = mutableMapOf<Int, Pair<StringBuilder, StringBuilder>>() // index -> (name, args)

            BufferedReader(InputStreamReader(bodyStream)).use { streamReader ->
                var line: String?
                while (streamReader.readLine().also { line = it } != null) {
                    val currentLine = line ?: continue
                    if (currentLine.isBlank() || currentLine.startsWith(":")) continue

                    if (currentLine.startsWith("data: ")) {
                        val data = currentLine.removePrefix("data: ").trim()
                        if (data == "[DONE]") break

                        try {
                            val parsed = jsonParser.parseToJsonElement(data).jsonObject
                            val firstChoice = parsed["choices"]?.jsonArray?.firstOrNull()?.jsonObject ?: continue
                            val delta = firstChoice["delta"]?.jsonObject

                            // 1. Extract reasoning_content (DeepSeek R1 / Groq / Qwen / Nvidia NIM)
                            val reasoningDelta = delta?.get("reasoning_content")?.jsonPrimitive?.contentOrNull
                            if (!reasoningDelta.isNullOrEmpty()) {
                                emit(StreamChunk.Thinking(reasoningDelta))
                            }

                            // 2. Extract OpenAI-standard streaming tool_calls if present
                            val toolCallsDelta = delta?.get("tool_calls")?.jsonArray
                            toolCallsDelta?.forEach { tcElem ->
                                val tcObj = tcElem.jsonObject
                                val idx = tcObj["index"]?.jsonPrimitive?.intOrNull ?: 0
                                val fnObj = tcObj["function"]?.jsonObject
                                val pair = openAiToolCalls.getOrPut(idx) { StringBuilder() to StringBuilder() }
                                fnObj?.get("name")?.jsonPrimitive?.contentOrNull?.let { pair.first.append(it) }
                                fnObj?.get("arguments")?.jsonPrimitive?.contentOrNull?.let { pair.second.append(it) }
                            }

                            // 3. Extract content delta (handles <think>...</think> and ```tool_call ... ```)
                            val contentDelta = delta?.get("content")?.jsonPrimitive?.contentOrNull
                            if (!contentDelta.isNullOrEmpty()) {
                                parserState.pushContent(contentDelta)
                            }
                        } catch (_: Exception) {
                            // ignore malformed chunk
                        }
                    }
                }
            }

            parserState.flush()

            // Emit any accumulated OpenAI-standard tool calls
            openAiToolCalls.toSortedMap().values.forEach { (nameBuf, argsBuf) ->
                val name = nameBuf.toString().trim()
                if (name.isNotEmpty()) {
                    emit(StreamChunk.ToolCallDetected(name, argsBuf.toString().ifBlank { "{}" }))
                }
            }
        }
    }

    /**
     * Stateful streaming parser that cleanly separates:
     * 1. <think>...</think> blocks -> StreamChunk.Thinking
     * 2. ```tool_call ... ``` blocks -> StreamChunk.ToolCallDetected
     * 3. Regular markdown/text -> StreamChunk.Content
     * Safely handles tags split across SSE chunk boundaries.
     */
    private inner class ContentStreamParser(
        private val collector: FlowCollector<StreamChunk>
    ) {
        private var inThinkTag = false
        private var inToolCallBlock = false
        private val buffer = StringBuilder()

        suspend fun pushContent(chunk: String) {
            buffer.append(chunk)
            processBuffer(isFinal = false)
        }

        suspend fun flush() {
            processBuffer(isFinal = true)
        }

        private suspend fun processBuffer(isFinal: Boolean) {
            while (buffer.isNotEmpty()) {
                if (inThinkTag) {
                    val closeIdx = buffer.indexOf("</think>")
                    if (closeIdx != -1) {
                        val thinkText = buffer.substring(0, closeIdx)
                        if (thinkText.isNotEmpty()) collector.emit(StreamChunk.Thinking(thinkText))
                        buffer.delete(0, closeIdx + "</think>".length)
                        inThinkTag = false
                    } else if (isFinal) {
                        collector.emit(StreamChunk.Thinking(buffer.toString()))
                        buffer.clear()
                    } else {
                        // Keep potential partial "</think>" suffix (max 7 chars)
                        val safeLen = (buffer.length - 7).coerceAtLeast(0)
                        if (safeLen > 0) {
                            collector.emit(StreamChunk.Thinking(buffer.substring(0, safeLen)))
                            buffer.delete(0, safeLen)
                        }
                        break
                    }
                } else if (inToolCallBlock) {
                    val closeIdx = buffer.indexOf("```")
                    if (closeIdx != -1) {
                        val rawBlock = buffer.substring(0, closeIdx).trim()
                        buffer.delete(0, closeIdx + 3)
                        inToolCallBlock = false
                        emitParsedToolCall(rawBlock)
                    } else if (isFinal) {
                        // Unclosed tool_call block at end of stream; emit as content so nothing is lost
                        collector.emit(StreamChunk.Content("```tool_call\n${buffer}"))
                        buffer.clear()
                    } else {
                        break
                    }
                } else {
                    val thinkIdx = buffer.indexOf("<think>")
                    val toolIdx = buffer.indexOf("```tool_call")

                    val nextSpecialIdx = listOf(thinkIdx, toolIdx).filter { it != -1 }.minOrNull()
                    if (nextSpecialIdx != null) {
                        if (nextSpecialIdx > 0) {
                            collector.emit(StreamChunk.Content(buffer.substring(0, nextSpecialIdx)))
                            buffer.delete(0, nextSpecialIdx)
                        }
                        if (buffer.startsWith("<think>")) {
                            buffer.delete(0, "<think>".length)
                            inThinkTag = true
                        } else if (buffer.startsWith("```tool_call")) {
                            buffer.delete(0, "```tool_call".length)
                            inToolCallBlock = true
                        }
                    } else if (isFinal) {
                        collector.emit(StreamChunk.Content(buffer.toString()))
                        buffer.clear()
                    } else {
                        // Keep potential partial "<think>" or "```tool_call" prefix (max 11 chars)
                        val safeLen = (buffer.length - 11).coerceAtLeast(0)
                        if (safeLen > 0) {
                            collector.emit(StreamChunk.Content(buffer.substring(0, safeLen)))
                            buffer.delete(0, safeLen)
                        }
                        break
                    }
                }
            }
        }

        private suspend fun emitParsedToolCall(rawJsonBlock: String) {
            try {
                val obj = jsonParser.parseToJsonElement(rawJsonBlock).jsonObject
                val toolName = obj["tool"]?.jsonPrimitive?.contentOrNull
                    ?: obj["name"]?.jsonPrimitive?.contentOrNull
                    ?: return
                val paramsElement = obj["parameters"] ?: obj["arguments"] ?: JsonObject(emptyMap())
                collector.emit(StreamChunk.ToolCallDetected(toolName, paramsElement.toString()))
            } catch (_: Exception) {
                // If malformed JSON, fall back to showing as text
                collector.emit(StreamChunk.Content("```tool_call\n$rawJsonBlock\n```"))
            }
        }
    }

    /**
     * Clean simulated response without emoji characters.
     */
    private suspend fun FlowCollector<StreamChunk>.emitSimulatedResponse(
        provider: AiProvider,
        userPrompt: String,
        thinkingEffort: ThinkingEffort
    ) {
        val lower = userPrompt.lowercase()
        val willSearch = lower.contains("cari") || lower.contains("search") || lower.contains("siapa") || lower.contains("terbaru")
        val willMcp = lower.contains("mcp")

        // 1. Thinking phase (Chain of Thought)
        val thinkingSteps = if (thinkingEffort == ThinkingEffort.OFF) {
            emptyList()
        } else {
            listOf(
                "[INIT] Menginisialisasi modul reasoning DeepWiki Core (Effort: ${thinkingEffort.label})...",
                "[ANALYSIS] Menganalisis parameter query pengguna: \"$userPrompt\".",
                "[TOOLS] Evaluasi pemanggilan alat: search=${willSearch}, mcp=${willMcp}.",
                "[SYNTHESIS] Merumuskan jawaban dalam standar Neural Expressive Gemini: headers, matriks perbandingan, dan formulasi LaTeX.",
                "[VERIFY] Format terverifikasi. Memulai transmisi token..."
            )
        }

        for (step in thinkingSteps) {
            emit(StreamChunk.Thinking("$step\n"))
            delay(100)
        }

        // 2. Tool Invocation if triggered
        if (willSearch) {
            emit(StreamChunk.ToolCallDetected(
                toolName = "web_search",
                rawJson = buildJsonObject {
                    put("query", userPrompt)
                    put("max_results", 3)
                }.toString()
            ))
            delay(300)
        } else if (willMcp) {
            emit(StreamChunk.ToolCallDetected(
                toolName = "mcp_check",
                rawJson = "{\"server_id\":\"filesystem-mcp\"}"
            ))
            delay(300)
        }

        // 3. Gemini-like Streaming Response text without emojis
        val responseText = buildString {
            appendLine("# DeepWiki Intelligence Hub")
            appendLine("Ditenagai oleh arsitektur **${provider.displayName}** dalam antarmuka *Neural Expressive Gemini* berakurasi tinggi.")
            appendLine()
            appendLine("## Analisis & Ringkasan")
            appendLine("DeepWiki memadukan mesin komputasi AI terkini dengan sistem pemanggilan tools mandiri (*Autonomous Function Calling*) dan protokol konteks.")
            appendLine()
            appendLine("### Matriks Konfigurasi & Arsitektur")
            appendLine("| Parameter | Konfigurasi | Status |")
            appendLine("| :--- | :--- | :--- |")
            appendLine("| Provider Aktif | ${provider.displayName} | READY |")
            appendLine("| Alur Kerja (CoT) | Chain-of-Thought | AKTIF |")
            appendLine("| Thinking Effort | ${thinkingEffort.label} (${thinkingEffort.maxBudgetTokens} tokens) | DISETEL |")
            appendLine("| Desain Sudut | Neural Expressive Rounded | PRESISI |")
            appendLine("| Format Chat | User: Bubble, AI: Full-Width Wiki | SESUAI |")
            appendLine("| Format Matematika | LaTeX Engine ${'$'}\\mathbf{\\Sigma}${'$'} | SIAP |")
            appendLine()
            appendLine("### Formulasi Matematika (LaTeX)")
            appendLine("Model inferensi probabilistik dalam pemilihan token dan bobot atensi dirumuskan sebagai:")
            appendLine("${'$'}${'$'}\\mathrm{Attention}(Q, K, V) = \\mathrm{softmax}\\left(\\frac{QK^T}{\\sqrt{d_k}}\\right)V${'$'}${'$'}")
            appendLine("Dengan estimasi fungsi loss terhadap entropi silang:")
            appendLine("${'$'}${'$'}\\mathcal{L}_{\\mathrm{DeepWiki}} = -\\sum_{i=1}^{N} y_i \\log(\\hat{y}_i) + \\lambda \\|W\\|^2_2${'$'}${'$'}")
            appendLine()
            appendLine("---")
            appendLine("> Catatan Sistem: Masukkan API Key Anda di menu Pengaturan untuk terhubung langsung ke server resmi ${provider.displayName}.")
        }

        val words = responseText.split(" ")
        for (word in words) {
            emit(StreamChunk.Content("$word "))
            delay(25)
        }
    }
}
