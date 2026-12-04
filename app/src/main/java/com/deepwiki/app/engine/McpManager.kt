package com.deepwiki.app.engine

import com.deepwiki.app.model.McpCheckResult
import com.deepwiki.app.model.McpRemoteTool
import com.deepwiki.app.model.McpServerConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class McpManager(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
) {
    private val servers = ConcurrentHashMap<String, McpServerConfig>()
    private val jsonParser = Json { ignoreUnknownKeys = true }

    init {
        // Predefined local/cloud MCP server templates (can be enabled/configured by user)
        registerServer(
            McpServerConfig(
                id = "filesystem-mcp",
                name = "Local File Context",
                url = "http://127.0.0.1:3001/mcp",
                isEnabled = true,
                tools = listOf(
                    McpRemoteTool("read_file", "Membaca file dari sistem lokal", "{\"path\":\"string\"}"),
                    McpRemoteTool("list_directory", "Melihat isi folder sistem", "{\"path\":\"string\"}")
                )
            )
        )
        registerServer(
            McpServerConfig(
                id = "knowledge-mcp",
                name = "DeepWiki Knowledge Graph",
                url = "https://mcp.deepwiki.internal/v1",
                isEnabled = true,
                tools = listOf(
                    McpRemoteTool("query_graph", "Query Neo4j knowledge relations", "{\"entity\":\"string\"}")
                )
            )
        )
    }

    fun getAllServers(): List<McpServerConfig> = servers.values.toList()

    fun getActiveServers(): List<McpServerConfig> = servers.values.filter { it.isEnabled }

    fun registerServer(config: McpServerConfig) {
        servers[config.id] = config
    }

    fun removeServer(serverId: String): Boolean {
        return servers.remove(serverId) != null
    }

    fun loadServers(saved: List<McpServerConfig>) {
        if (saved.isNotEmpty()) {
            servers.clear()
            saved.forEach { servers[it.id] = it }
        }
    }

    fun setServerEnabled(serverId: String, enabled: Boolean): Boolean {
        val server = servers[serverId] ?: return false
        servers[serverId] = server.copy(isEnabled = enabled)
        return true
    }

    suspend fun checkServerHealth(serverId: String): McpCheckResult = withContext(Dispatchers.IO) {
        val server = servers[serverId]
            ?: return@withContext McpCheckResult(serverId, false, 0, availableToolsCount = 0)

        val startTime = System.currentTimeMillis()
        try {
            val request = Request.Builder()
                .url(server.url)
                .apply {
                    server.headers.forEach { (k, v) -> addHeader(k, v) }
                }
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                val latency = System.currentTimeMillis() - startTime
                McpCheckResult(
                    serverId = serverId,
                    isOnline = response.isSuccessful,
                    latencyMs = latency,
                    availableToolsCount = server.tools.size
                )
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            val latency = System.currentTimeMillis() - startTime
            McpCheckResult(
                serverId = serverId,
                isOnline = false,
                latencyMs = latency,
                protocolVersion = "2024-11-05",
                availableToolsCount = 0
            )
        }
    }

    suspend fun executeTool(serverId: String, toolName: String, argsJson: String): String = withContext(Dispatchers.IO) {
        val server = servers[serverId]
            ?: return@withContext "Error: MCP Server '$serverId' tidak ditemukan atau belum didaftarkan."

        if (!server.isEnabled) {
            return@withContext "Error: Server MCP '$serverId' dalam keadaan non-aktif."
        }

        if (toolName.isBlank()) {
            return@withContext "Error: Nama tool MCP tidak boleh kosong."
        }

        val parsedArgs: JsonObject = try {
            if (argsJson.isBlank()) JsonObject(emptyMap())
            else jsonParser.parseToJsonElement(argsJson).jsonObject
        } catch (e: Exception) {
            return@withContext "Error: Format JSON arguments tidak valid (${e.message})."
        }

        try {
            val jsonBody = buildJsonObject {
                put("jsonrpc", "2.0")
                put("method", "tools/call")
                put("id", 1)
                put("params", buildJsonObject {
                    put("name", toolName)
                    put("arguments", parsedArgs)
                })
            }.toString()

            val request = Request.Builder()
                .url(server.url)
                .post(jsonBody.toRequestBody("application/json".toMediaType()))
                .apply {
                    server.headers.forEach { (k, v) -> addHeader(k, v) }
                }
                .build()

            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    body.ifBlank { "Execution succeeded (empty response)" }
                } else {
                    "Error: MCP server [${server.name}] mengembalikan HTTP ${response.code}: ${body.take(300)}"
                }
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            "Error: Gagal menghubungi MCP server [${server.name}] di ${server.url}: ${e.message ?: "Connection failed"}"
        }
    }
}
