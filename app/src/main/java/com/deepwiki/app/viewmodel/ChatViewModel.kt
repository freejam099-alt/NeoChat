package com.deepwiki.app.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.deepwiki.app.engine.AiClient
import com.deepwiki.app.engine.McpManager
import com.deepwiki.app.engine.StreamChunk
import com.deepwiki.app.engine.ToolExecutor
import com.deepwiki.app.model.*
import com.deepwiki.app.prompt.SystemPromptBuilder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val activeProvider: AiProvider = AiProvider.OPENROUTER,
    val isStreaming: Boolean = false,
    val inputText: String = "",
    val webSearchActive: Boolean = true,
    val isFetchingModels: Boolean = false,
    val settings: AppSettings = AppSettings(),
    val mcpServers: List<McpServerConfig> = emptyList(),
    val mcpHealthResults: Map<String, McpCheckResult> = emptyMap()
)

class ChatViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val PREFS_NAME = "deepwiki_prefs"
        private const val KEY_SETTINGS = "app_settings_json"
        private const val KEY_MEMORIES = "tool_memories_json"
        private const val KEY_MCP_SERVERS = "custom_mcp_servers_json"
        private const val MAX_TOOL_ITERATIONS = 3
    }

    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val jsonCodec = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val mcpManager: McpManager = McpManager()
    val toolExecutor: ToolExecutor = ToolExecutor(
        mcpManager = mcpManager,
        onMemoryChanged = { memories -> saveMemories(memories) }
    )
    val aiClient: AiClient = AiClient()

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private var activeStreamJob: Job? = null
    private val welcomeMessageId = "welcome-message-static"

    init {
        val savedSettings = loadSettings()
        val savedMemories = loadMemories()
        val savedMcpServers = loadMcpServers()
        toolExecutor.loadMemories(savedMemories)
        if (savedMcpServers.isNotEmpty()) {
            mcpManager.loadServers(savedMcpServers)
        }

        _uiState.update {
            it.copy(
                messages = listOf(createWelcomeMessage(savedSettings.activeProvider)),
                settings = savedSettings,
                activeProvider = savedSettings.activeProvider,
                webSearchActive = savedSettings.webSearchEnabled,
                mcpServers = mcpManager.getAllServers()
            )
        }
    }

    private fun createWelcomeMessage(provider: AiProvider): ChatMessage = ChatMessage(
        id = welcomeMessageId,
        role = MessageRole.ASSISTANT,
        provider = provider,
        content = """
# Halo, ada yang bisa saya bantu?
Selamat datang di **DeepWiki** — asisten AI dengan antarmuka **Neural Expressive Gemini**, animasi fisika *spring*, **10 AI Provider**, **Custom OpenAI SDK**, **MCP Custom**, dan **Autonomous Tools**.

### Siap Digunakan:
1. **6 AI Tools & MCP Custom**: `web_search`, `memory_tools`, `mcp_check`, `mcp_list`, `mcp_use`, dan `mcp_tools_use`.
2. **Thinking Effort**: Atur kedalaman penalaran AI (`OFF`, `LOW`, `MED`, `HIGH`) langsung dari kapsul input di bawah.
3. **Custom OpenAI SDK**: Atur endpoint OpenAI-compatible apa pun di menu Setelan.
4. **Matematika & Kode**: Mendukung notasi matematika seperti ${'$'}E = mc^2${'$'} dan blok persamaan:
${'$'}${'$'}\oint_{\partial \Omega} \mathbf{E} \cdot d\mathbf{l} = -\frac{\partial}{\partial t}\iint_{\Omega} \mathbf{B} \cdot d\mathbf{S}${'$'}${'$'}
        """.trimIndent(),
        thinkingContent = "[INIT] DeepWiki Neural Expressive Engine siap. Menunggu instruksi Anda...",
        isThinkingCollapsed = false
    )

    private fun loadSettings(): AppSettings {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return AppSettings()
        return try {
            jsonCodec.decodeFromString<AppSettings>(raw)
        } catch (_: Exception) {
            AppSettings()
        }
    }

    private fun saveSettings(settings: AppSettings) {
        try {
            prefs.edit().putString(KEY_SETTINGS, jsonCodec.encodeToString(settings)).apply()
        } catch (_: Exception) {
        }
    }

    private fun loadMemories(): Map<String, String> {
        val raw = prefs.getString(KEY_MEMORIES, null) ?: return emptyMap()
        return try {
            jsonCodec.decodeFromString<Map<String, String>>(raw)
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun saveMemories(memories: Map<String, String>) {
        try {
            prefs.edit().putString(KEY_MEMORIES, jsonCodec.encodeToString(memories)).apply()
        } catch (_: Exception) {
        }
    }

    private fun loadMcpServers(): List<McpServerConfig> {
        val raw = prefs.getString(KEY_MCP_SERVERS, null) ?: return emptyList()
        return try {
            jsonCodec.decodeFromString<List<McpServerConfig>>(raw)
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveMcpServers(servers: List<McpServerConfig>) {
        try {
            prefs.edit().putString(KEY_MCP_SERVERS, jsonCodec.encodeToString(servers)).apply()
        } catch (_: Exception) {
        }
    }

    fun clearChatHistory() {
        activeStreamJob?.cancel()
        activeStreamJob = null
        val provider = _uiState.value.activeProvider
        _uiState.update {
            it.copy(
                messages = listOf(createWelcomeMessage(provider)),
                isStreaming = false
            )
        }
    }

    fun addCustomMcpServer(name: String, url: String, authToken: String = "") {
        val cleanName = name.trim()
        val cleanUrl = url.trim()
        if (cleanName.isBlank() || cleanUrl.isBlank()) return

        val id = cleanName.lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .ifBlank { "custom-mcp" } + "-" + UUID.randomUUID().toString().take(4)

        val headers = if (authToken.isNotBlank()) {
            mapOf("Authorization" to "Bearer ${authToken.trim()}")
        } else {
            emptyMap()
        }

        val config = McpServerConfig(
            id = id,
            name = cleanName,
            url = cleanUrl,
            isEnabled = true,
            headers = headers,
            tools = listOf(
                McpRemoteTool("custom_query", "Eksekusi tool pada $cleanName", "{\"input\":\"string\"}")
            )
        )
        mcpManager.registerServer(config)
        val all = mcpManager.getAllServers()
        saveMcpServers(all)
        _uiState.update { it.copy(mcpServers = all) }
    }

    fun toggleMcpServer(serverId: String, enabled: Boolean) {
        if (mcpManager.setServerEnabled(serverId, enabled)) {
            val all = mcpManager.getAllServers()
            saveMcpServers(all)
            _uiState.update { it.copy(mcpServers = all) }
        }
    }

    fun removeMcpServer(serverId: String) {
        if (mcpManager.removeServer(serverId)) {
            val all = mcpManager.getAllServers()
            saveMcpServers(all)
            _uiState.update { state ->
                state.copy(
                    mcpServers = all,
                    mcpHealthResults = state.mcpHealthResults - serverId
                )
            }
        }
    }

    fun checkMcpServerHealth(serverId: String) {
        viewModelScope.launch {
            val res = mcpManager.checkServerHealth(serverId)
            _uiState.update { state ->
                state.copy(mcpHealthResults = state.mcpHealthResults + (serverId to res))
            }
        }
    }

    fun setInputText(text: String) {
        _uiState.update { it.copy(inputText = text) }
    }

    fun selectProvider(provider: AiProvider) {
        _uiState.update { state ->
            val updatedSettings = state.settings.copy(activeProvider = provider)
            saveSettings(updatedSettings)
            state.copy(activeProvider = provider, settings = updatedSettings)
        }
    }

    fun toggleWebSearch() {
        _uiState.update { it.copy(webSearchActive = !it.webSearchActive) }
    }

    fun setThinkingEffort(effort: ThinkingEffort) {
        _uiState.update { state ->
            val updatedSettings = state.settings.copy(thinkingEffort = effort)
            saveSettings(updatedSettings)
            state.copy(settings = updatedSettings)
        }
    }

    fun updateSettings(newSettings: AppSettings) {
        saveSettings(newSettings)
        _uiState.update { state ->
            state.copy(
                settings = newSettings,
                activeProvider = newSettings.activeProvider,
                webSearchActive = newSettings.webSearchEnabled
            )
        }
    }

    fun fetchModelsForProvider(
        provider: AiProvider,
        apiKeyOverride: String? = null,
        baseUrlOverride: String? = null,
        isCustomOverride: Boolean? = null,
        onComplete: ((List<String>) -> Unit)? = null
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isFetchingModels = true) }
            try {
                val cfg = _uiState.value.settings.providerConfigs[provider.id]
                val apiKey = apiKeyOverride ?: cfg?.apiKey ?: ""
                val baseUrl = when {
                    !baseUrlOverride.isNullOrBlank() -> baseUrlOverride
                    !cfg?.baseUrl.isNullOrBlank() -> cfg!!.baseUrl
                    else -> provider.defaultBaseUrl
                }
                val isCustom = isCustomOverride ?: cfg?.isCustomEndpoint ?: false

                val models = aiClient.fetchModels(provider, apiKey, baseUrl, isCustom)

                _uiState.update { state ->
                    val newConfigs = state.settings.providerConfigs.toMutableMap()
                    val existing = newConfigs[provider.id] ?: ProviderConfig(providerId = provider.id)
                    val updatedSettings = state.settings.copy(providerConfigs = newConfigs.apply {
                        put(
                            provider.id,
                            existing.copy(
                                availableModels = models,
                                selectedModel = if (existing.selectedModel.isNotBlank()) existing.selectedModel else (models.firstOrNull() ?: provider.defaultModel)
                            )
                        )
                    })
                    saveSettings(updatedSettings)
                    state.copy(
                        isFetchingModels = false,
                        settings = updatedSettings
                    )
                }
                onComplete?.invoke(models)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _uiState.update { it.copy(isFetchingModels = false) }
                onComplete?.invoke(emptyList())
            }
        }
    }

    fun stopStreaming() {
        activeStreamJob?.cancel()
        activeStreamJob = null
        _uiState.update { state ->
            val updated = state.messages.map { msg ->
                if (msg.isStreaming) msg.copy(isStreaming = false) else msg
            }
            state.copy(messages = updated, isStreaming = false)
        }
    }

    fun sendMessage(userText: String) {
        if (userText.isBlank() || _uiState.value.isStreaming) return

        val currentState = _uiState.value
        val userMessage = ChatMessage(
            role = MessageRole.USER,
            content = userText.trim(),
            provider = currentState.activeProvider
        )

        val assistantMessageId = UUID.randomUUID().toString()
        val pendingAssistantMessage = ChatMessage(
            id = assistantMessageId,
            role = MessageRole.ASSISTANT,
            content = "",
            thinkingContent = "",
            isStreaming = true,
            provider = currentState.activeProvider
        )

        _uiState.update {
            it.copy(
                messages = it.messages + userMessage + pendingAssistantMessage,
                inputText = "",
                isStreaming = true
            )
        }

        activeStreamJob = viewModelScope.launch {
            try {
                val provider = currentState.activeProvider
                val providerCfg = currentState.settings.providerConfigs[provider.id]
                val apiKey = providerCfg?.apiKey ?: ""
                val baseUrl = if (!providerCfg?.baseUrl.isNullOrBlank()) providerCfg!!.baseUrl else provider.defaultBaseUrl
                val model = if (!providerCfg?.selectedModel.isNullOrBlank()) providerCfg!!.selectedModel else provider.defaultModel
                val isCustomEndpoint = providerCfg?.isCustomEndpoint ?: false
                val allowWebSearch = currentState.settings.webSearchEnabled && currentState.webSearchActive
                val allowMcp = currentState.settings.mcpEnabled

                val systemPrompt = SystemPromptBuilder.buildSystemPrompt(
                    settings = currentState.settings,
                    activeMcpServers = if (allowMcp) mcpManager.getActiveServers() else emptyList(),
                    webSearchActive = currentState.webSearchActive
                )

                val conversationHistory = _uiState.value.messages
                    .dropLast(1)
                    .filter { it.id != welcomeMessageId && it.content.isNotBlank() }
                    .toMutableList()

                val isSimulatedMode = apiKey.isBlank() && provider.requiresApiKey && !isCustomEndpoint

                var iteration = 0
                while (iteration < MAX_TOOL_ITERATIONS) {
                    iteration++
                    val pendingToolCalls = mutableListOf<Pair<String, String>>()
                    val iterationContent = StringBuilder()

                    aiClient.streamChatCompletion(
                        provider = provider,
                        apiKey = apiKey,
                        baseUrl = baseUrl,
                        model = model,
                        messages = conversationHistory,
                        systemPrompt = systemPrompt,
                        thinkingEffort = currentState.settings.thinkingEffort,
                        isCustomEndpoint = isCustomEndpoint
                    ).collect { chunk ->
                        when (chunk) {
                            is StreamChunk.Thinking -> {
                                updateAssistantMessage(assistantMessageId) { old ->
                                    old.copy(thinkingContent = old.thinkingContent + chunk.text)
                                }
                            }
                            is StreamChunk.Content -> {
                                iterationContent.append(chunk.text)
                                updateAssistantMessage(assistantMessageId) { old ->
                                    old.copy(content = old.content + chunk.text)
                                }
                            }
                            is StreamChunk.ToolCallDetected -> {
                                pendingToolCalls.add(chunk.toolName to chunk.rawJson)
                            }
                            is StreamChunk.Error -> {
                                updateAssistantMessage(assistantMessageId) { old ->
                                    old.copy(content = old.content + "\n\n**Sistem Error**: ${chunk.message}")
                                }
                            }
                            is StreamChunk.Done -> Unit
                        }
                    }

                    if (pendingToolCalls.isEmpty()) {
                        break
                    }

                    val executedResults = mutableListOf<ToolCallInfo>()
                    for ((toolName, rawJson) in pendingToolCalls) {
                        val toolResult = toolExecutor.execute(
                            toolName = toolName,
                            rawParamsJson = rawJson,
                            webSearchEnabled = allowWebSearch,
                            mcpEnabled = allowMcp
                        )
                        executedResults.add(toolResult)
                        updateAssistantMessage(assistantMessageId) { old ->
                            old.copy(toolCalls = old.toolCalls + toolResult)
                        }
                    }

                    if (isSimulatedMode) {
                        break
                    }

                    if (iterationContent.isNotBlank()) {
                        conversationHistory.add(
                            ChatMessage(
                                role = MessageRole.ASSISTANT,
                                content = iterationContent.toString(),
                                provider = provider
                            )
                        )
                    }
                    val toolSummary = executedResults.joinToString("\n\n") { tc ->
                        "[Tool Result: ${tc.toolName}]\n${tc.result.orEmpty()}"
                    }
                    conversationHistory.add(
                        ChatMessage(
                            role = MessageRole.USER,
                            content = "Berikut hasil eksekusi tool. Lanjutkan jawaban akhir yang lengkap untuk pengguna:\n\n$toolSummary",
                            provider = provider
                        )
                    )
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                updateAssistantMessage(assistantMessageId) { old ->
                    old.copy(content = old.content + "\n\n**Sistem Error**: ${e.message ?: "Terjadi kesalahan tak terduga"}")
                }
            } finally {
                updateAssistantMessage(assistantMessageId) { old ->
                    old.copy(isStreaming = false)
                }
                _uiState.update { it.copy(isStreaming = false) }
            }
        }
    }

    private fun updateAssistantMessage(id: String, transform: (ChatMessage) -> ChatMessage) {
        _uiState.update { state ->
            val updated = state.messages.map { msg ->
                if (msg.id == id) transform(msg) else msg
            }
            state.copy(messages = updated)
        }
    }
}
