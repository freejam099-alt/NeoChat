package com.deepwiki.app.engine

import com.deepwiki.app.model.BuiltinAiTools
import com.deepwiki.app.model.ToolCallInfo
import com.deepwiki.app.model.ToolStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class ToolExecutor(
    private val mcpManager: McpManager = McpManager(),
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build(),
    private val onMemoryChanged: ((Map<String, String>) -> Unit)? = null
) {
    private val jsonParser = Json { ignoreUnknownKeys = true }

    // In-memory store backed by optional persistence callback
    private val memoryStore = ConcurrentHashMap<String, String>().apply {
        put("user_app_name", "DeepWiki Neural Expressive Gemini")
        put("user_preferred_theme", "Neural Expressive Gemini Design System")
        put("core_mission", "Provide encyclopedia-grade technical knowledge with CoT and autonomous tools")
    }

    fun loadMemories(saved: Map<String, String>) {
        if (saved.isNotEmpty()) {
            memoryStore.clear()
            memoryStore.putAll(saved)
        }
    }

    suspend fun execute(
        toolName: String,
        rawParamsJson: String,
        webSearchEnabled: Boolean = true,
        mcpEnabled: Boolean = true
    ): ToolCallInfo = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        val parsedJson = try {
            if (rawParamsJson.isBlank()) JsonObject(emptyMap())
            else jsonParser.parseToJsonElement(rawParamsJson).jsonObject
        } catch (e: Exception) {
            JsonObject(emptyMap())
        }

        val resultText = try {
            when (toolName) {
                BuiltinAiTools.WEB_SEARCH.name -> {
                    if (!webSearchEnabled) {
                        "Error: Fitur Web Search sedang dinonaktifkan di pengaturan."
                    } else {
                        val query = parsedJson["query"]?.jsonPrimitive?.contentOrNull
                            ?: parsedJson["q"]?.jsonPrimitive?.contentOrNull
                            ?: "DeepWiki latest updates"
                        val maxResults = (parsedJson["max_results"]?.jsonPrimitive?.intOrNull ?: 5).coerceIn(1, 10)
                        executeWebSearch(query, maxResults)
                    }
                }

                BuiltinAiTools.MEMORY_TOOLS.name -> {
                    val action = parsedJson["action"]?.jsonPrimitive?.contentOrNull ?: "list"
                    val key = parsedJson["key"]?.jsonPrimitive?.contentOrNull ?: ""
                    val content = parsedJson["content"]?.jsonPrimitive?.contentOrNull ?: ""
                    executeMemoryTool(action, key, content)
                }

                BuiltinAiTools.MCP_CHECK.name -> {
                    if (!mcpEnabled) {
                        "Error: Protokol MCP sedang dinonaktifkan di pengaturan."
                    } else {
                        val serverId = parsedJson["server_id"]?.jsonPrimitive?.contentOrNull ?: "filesystem-mcp"
                        val check = mcpManager.checkServerHealth(serverId)
                        buildString {
                            appendLine("### MCP Server Status: `${check.serverId}`")
                            appendLine("- Online: **${if (check.isOnline) "[CONNECTED]" else "[OFFLINE]"}**")
                            appendLine("- Latency: **${check.latencyMs} ms**")
                            appendLine("- Protocol Version: `${check.protocolVersion}`")
                            appendLine("- Available Remote Tools: **${check.availableToolsCount}**")
                        }
                    }
                }

                BuiltinAiTools.MCP_LIST.name -> {
                    if (!mcpEnabled) {
                        "Error: Protokol MCP sedang dinonaktifkan di pengaturan."
                    } else {
                        val servers = mcpManager.getAllServers()
                        buildString {
                            appendLine("### Registered MCP Servers (${servers.size}):")
                            servers.forEach { s ->
                                val status = if (s.isEnabled) "[ACTIVE]" else "[INACTIVE]"
                                appendLine("- **${s.name}** (`${s.id}`) $status")
                                appendLine("  Endpoint: `${s.url}`")
                                appendLine("  Tools exposed:")
                                s.tools.forEach { t ->
                                    appendLine("    * `${t.name}`: ${t.description}")
                                }
                            }
                        }
                    }
                }

                BuiltinAiTools.MCP_USE.name -> {
                    if (!mcpEnabled) {
                        "Error: Protokol MCP sedang dinonaktifkan di pengaturan."
                    } else {
                        val serverId = parsedJson["server_id"]?.jsonPrimitive?.contentOrNull ?: ""
                        val enable = parsedJson["enable"]?.jsonPrimitive?.booleanOrNull ?: true
                        val success = mcpManager.setServerEnabled(serverId, enable)
                        if (success) {
                            "Server MCP '$serverId' sekarang statusnya: ${if (enable) "AKTIF" else "NON-AKTIF"}."
                        } else {
                            "Error: Server MCP '$serverId' tidak ditemukan dalam konfigurasi."
                        }
                    }
                }

                BuiltinAiTools.MCP_TOOLS_USE.name -> {
                    if (!mcpEnabled) {
                        "Error: Protokol MCP sedang dinonaktifkan di pengaturan."
                    } else {
                        val serverId = parsedJson["server_id"]?.jsonPrimitive?.contentOrNull ?: ""
                        val targetTool = parsedJson["tool_name"]?.jsonPrimitive?.contentOrNull ?: ""
                        val argsObj = parsedJson["arguments"]?.toString() ?: "{}"
                        mcpManager.executeTool(serverId, targetTool, argsObj)
                    }
                }

                else -> "Error: Unknown tool '$toolName'."
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            "Error: Tool Execution Error: ${e.localizedMessage ?: "Unknown error"}"
        }

        val duration = System.currentTimeMillis() - startTime
        val isError = resultText.startsWith("Error") || resultText.startsWith("Gagal")
        ToolCallInfo(
            toolName = toolName,
            arguments = rawParamsJson,
            result = resultText,
            status = if (isError) ToolStatus.ERROR else ToolStatus.COMPLETED,
            executionTimeMs = duration
        )
    }

    private fun executeWebSearch(query: String, maxResults: Int): String {
        return try {
            val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.toString())
            val url = "https://api.duckduckgo.com/?q=$encoded&format=json&no_html=1&skip_disambig=1"
            val request = Request.Builder()
                .url(url)
                .addHeader("User-Agent", "DeepWiki-Android/1.1")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return "Error: Pencarian web gagal dengan HTTP ${response.code}."
                }
                val body = response.body?.string().orEmpty()
                val json = try {
                    jsonParser.parseToJsonElement(body).jsonObject
                } catch (_: Exception) {
                    null
                }

                val abstractText = json?.get("AbstractText")?.jsonPrimitive?.contentOrNull.orEmpty()
                val abstractSource = json?.get("AbstractSource")?.jsonPrimitive?.contentOrNull ?: "DuckDuckGo"
                val abstractUrl = json?.get("AbstractURL")?.jsonPrimitive?.contentOrNull
                    ?.ifBlank { "https://duckduckgo.com/?q=$encoded" }
                    ?: "https://duckduckgo.com/?q=$encoded"

                val relatedTopics = mutableListOf<Pair<String, String>>()
                json?.get("RelatedTopics")?.jsonArray?.forEach { elem ->
                    val obj = elem as? JsonObject ?: return@forEach
                    val text = obj["Text"]?.jsonPrimitive?.contentOrNull
                    val firstUrl = obj["FirstURL"]?.jsonPrimitive?.contentOrNull
                    if (!text.isNullOrBlank() && !firstUrl.isNullOrBlank()) {
                        relatedTopics.add(text to firstUrl)
                    } else {
                        obj["Topics"]?.jsonArray?.forEach { sub ->
                            val subObj = sub as? JsonObject ?: return@forEach
                            val subText = subObj["Text"]?.jsonPrimitive?.contentOrNull
                            val subUrl = subObj["FirstURL"]?.jsonPrimitive?.contentOrNull
                            if (!subText.isNullOrBlank() && !subUrl.isNullOrBlank()) {
                                relatedTopics.add(subText to subUrl)
                            }
                        }
                    }
                }

                buildString {
                    appendLine("### Web Search Results for: \"$query\"")
                    if (abstractText.isNotBlank()) {
                        appendLine("- **Source**: [$abstractSource]($abstractUrl)")
                        appendLine("- **Summary**: $abstractText")
                    }
                    if (relatedTopics.isNotEmpty()) {
                        relatedTopics.take(maxResults).forEachIndexed { idx, (text, link) ->
                            appendLine("${idx + 1}. $text ([Link]($link))")
                        }
                    } else if (abstractText.isBlank()) {
                        appendLine("Tidak ada ringkasan instan untuk \"$query\". Coba kata kunci yang lebih spesifik. ([DuckDuckGo](https://duckduckgo.com/?q=$encoded))")
                    }
                }
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            "Error: Gagal melakukan pencarian web untuk \"$query\": ${e.message ?: "Network error"}"
        }
    }

    private fun executeMemoryTool(action: String, key: String, content: String): String {
        return when (action.lowercase()) {
            "store" -> {
                if (key.isBlank()) return "Gagal menyimpan: 'key' tidak boleh kosong."
                memoryStore[key] = content
                onMemoryChanged?.invoke(memoryStore.toMap())
                "Berhasil menyimpan memori dengan key: '$key'."
            }
            "retrieve" -> {
                val value = memoryStore[key]
                if (value != null) {
                    "Memori ditemukan [$key]: $value"
                } else {
                    "Tidak ada memori dengan key: '$key'."
                }
            }
            "delete" -> {
                val removed = memoryStore.remove(key)
                if (removed != null) {
                    onMemoryChanged?.invoke(memoryStore.toMap())
                    "Memori [$key] berhasil dihapus."
                } else {
                    "Error: Key [$key] tidak ditemukan."
                }
            }
            "list" -> {
                if (memoryStore.isEmpty()) {
                    "Database memori DeepWiki kosong."
                } else {
                    buildString {
                        appendLine("### Daftar Memori DeepWiki Terdaftar (${memoryStore.size}):")
                        memoryStore.forEach { (k, v) ->
                            appendLine("- **`$k`**: $v")
                        }
                    }
                }
            }
            else -> "Error: Aksi memori '$action' tidak valid. Gunakan 'store', 'retrieve', 'delete', atau 'list'."
        }
    }
}
