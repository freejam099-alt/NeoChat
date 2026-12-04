package com.deepwiki.app.ui.screens.tools

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deepwiki.app.R
import com.deepwiki.app.engine.ToolExecutor
import com.deepwiki.app.model.BuiltinAiTools
import com.deepwiki.app.model.McpCheckResult
import com.deepwiki.app.model.McpServerConfig
import com.deepwiki.app.model.ToolCallInfo
import com.deepwiki.app.model.ToolDefinition
import com.deepwiki.app.theme.LocalNeoStyle
import com.deepwiki.app.theme.NeoButton
import com.deepwiki.app.theme.ExpressiveMotion
import com.deepwiki.app.theme.NeoColors
import kotlinx.coroutines.launch

@Composable
fun ToolsScreen(
    toolExecutor: ToolExecutor,
    mcpServers: List<McpServerConfig> = emptyList(),
    mcpHealthResults: Map<String, McpCheckResult> = emptyMap(),
    onAddMcpServer: (name: String, url: String, authToken: String) -> Unit = { _, _, _ -> },
    onToggleMcpServer: (serverId: String, enabled: Boolean) -> Unit = { _, _ -> },
    onRemoveMcpServer: (serverId: String) -> Unit = {},
    onCheckMcpHealth: (serverId: String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var selectedTool by remember { mutableStateOf<ToolDefinition?>(null) }
    var testInputJson by remember { mutableStateOf("") }
    var testOutput by remember { mutableStateOf<ToolCallInfo?>(null) }
    var isRunning by remember { mutableStateOf(false) }
    var showAddMcpDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(NeoColors.Background)
            .imePadding()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 104.dp)
    ) {
        // Header
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(NeoColors.GeminiBlueSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_gemini_nav_tools),
                        contentDescription = null,
                        tint = NeoColors.GeminiBlueDark,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Tools & MCP Custom",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = NeoColors.TextPrimary,
                        fontFamily = LocalNeoStyle.current.fontFamily
                    )
                    Text(
                        text = "Kelola server MCP kustom & uji 6 tool AI bawaan",
                        fontSize = 12.5.sp,
                        color = NeoColors.TextSecondary
                    )
                }
            }
        }

        // Custom MCP Servers Section Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Server MCP Terdaftar (${mcpServers.size})",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = NeoColors.GeminiBlueDark
                )

                Surface(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showAddMcpDialog = true
                        },
                    shape = CircleShape,
                    color = NeoColors.GeminiBlueSoft
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_gemini_add),
                            contentDescription = "Tambah MCP",
                            tint = NeoColors.GeminiBlueDark,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Tambah MCP",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = NeoColors.GeminiBlueDark
                        )
                    }
                }
            }
        }

        // MCP Server Cards
        items(mcpServers, key = { it.id }) { server ->
            val health = mcpHealthResults[server.id]
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = NeoColors.SurfaceContainerLow,
                border = BorderStroke(1.dp, NeoColors.Hairline)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(NeoColors.Surface),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_gemini_server),
                                    contentDescription = null,
                                    tint = if (server.isEnabled) NeoColors.GeminiBlueDark else NeoColors.TextMuted,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = server.name,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = NeoColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = server.url,
                                    fontSize = 11.5.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = NeoColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Switch(
                            checked = server.isEnabled,
                            onCheckedChange = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleMcpServer(server.id, it)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = NeoColors.GeminiBlue,
                                uncheckedThumbColor = NeoColors.TextSecondary,
                                uncheckedTrackColor = NeoColors.SurfaceContainerHigh,
                                uncheckedBorderColor = NeoColors.Hairline
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onCheckMcpHealth(server.id)
                                    },
                                shape = CircleShape,
                                color = NeoColors.Surface,
                                border = BorderStroke(1.dp, NeoColors.Hairline)
                            ) {
                                Text(
                                    text = "Ping Server",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = NeoColors.GeminiBlueDark,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }

                            if (health != null) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (health.isOnline) NeoColors.Mint else NeoColors.Coral
                                ) {
                                    Text(
                                        text = if (health.isOnline) "Online · ${health.latencyMs}ms" else "Offline",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (health.isOnline) NeoColors.MintText else NeoColors.CoralText,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onRemoveMcpServer(server.id)
                            },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_gemini_delete),
                                contentDescription = "Hapus Server MCP",
                                tint = NeoColors.CoralText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Built-in Tools Catalog Header
        item {
            Text(
                text = "Katalog Tool Bawaan (${BuiltinAiTools.ALL_TOOLS.size})",
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = NeoColors.GeminiBlueDark,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        items(BuiltinAiTools.ALL_TOOLS) { tool ->
            ToolItemCard(
                tool = tool,
                isSelected = selectedTool == tool,
                onClick = {
                    selectedTool = tool
                    testInputJson = when (tool.name) {
                        "web_search" -> "{\"query\":\"Perkembangan Gemini AI terbaru\"}"
                        "memory_tools" -> "{\"action\":\"list\"}"
                        "mcp_check" -> "{\"server_id\":\"filesystem-mcp\"}"
                        "mcp_list" -> "{}"
                        "mcp_use" -> "{\"server_id\":\"filesystem-mcp\",\"enable\":true}"
                        "mcp_tools_use" -> "{\"server_id\":\"filesystem-mcp\",\"tool_name\":\"list_directory\",\"arguments\":{}}"
                        else -> "{}"
                    }
                    testOutput = null
                }
            )
        }

        selectedTool?.let { tool ->
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(
                            animationSpec = ExpressiveMotion.defaultSpatial()
                        ),
                    shape = RoundedCornerShape(20.dp),
                    color = NeoColors.SurfaceContainerLow,
                    border = BorderStroke(1.dp, NeoColors.Hairline)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Uji Coba: ${tool.name}",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = NeoColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = testInputJson,
                            onValueChange = { testInputJson = it },
                            label = { Text("Parameter JSON") },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                            textStyle = androidx.compose.ui.text.TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.5.sp
                            )
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        NeoButton(
                            text = if (isRunning) "Menjalankan..." else "Jalankan Tool",
                            onClick = {
                                isRunning = true
                                coroutineScope.launch {
                                    testOutput = toolExecutor.execute(tool.name, testInputJson)
                                    isRunning = false
                                }
                            },
                            enabled = !isRunning
                        )

                        testOutput?.let { res ->
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Hasil (${res.executionTimeMs} ms)",
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp,
                                color = NeoColors.TextSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = NeoColors.Surface,
                                border = BorderStroke(1.dp, NeoColors.Hairline)
                            ) {
                                Text(
                                    text = res.result ?: "(Kosong)",
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = NeoColors.TextPrimary,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddMcpDialog) {
        AddCustomMcpDialog(
            onDismiss = { showAddMcpDialog = false },
            onAdd = { name, url, token ->
                onAddMcpServer(name, url, token)
                showAddMcpDialog = false
            }
        )
    }
}

@Composable
private fun AddCustomMcpDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String, url: String, authToken: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("http://127.0.0.1:3001/mcp") }
    var authToken by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Tambah Server MCP Custom",
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
                color = NeoColors.TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Server") },
                    placeholder = { Text("mis. GitHub MCP / Local FS") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL Endpoint MCP") },
                    placeholder = { Text("https://mcp.example.com/v1") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = authToken,
                    onValueChange = { authToken = it },
                    label = { Text("Bearer Token (Opsional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(name, url, authToken) },
                enabled = name.isNotBlank() && url.isNotBlank(),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = NeoColors.GeminiBlue)
            ) {
                Text("Tambah", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = NeoColors.TextSecondary)
            }
        },
        shape = RoundedCornerShape(24.dp),
        containerColor = NeoColors.Surface
    )
}

@Composable
fun ToolItemCard(
    tool: ToolDefinition,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = ExpressiveMotion.fastSpatial(),
        label = "toolCardScale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) NeoColors.GeminiBlueSoft else NeoColors.SurfaceContainerLow,
        animationSpec = ExpressiveMotion.fastEffects(),
        label = "toolCardBg"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(20.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        shape = RoundedCornerShape(20.dp),
        color = bgColor,
        border = BorderStroke(1.dp, if (isSelected) NeoColors.GeminiBlue.copy(alpha = 0.4f) else NeoColors.Hairline)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val iconRes = if (tool.name == "web_search") R.drawable.ic_web_search else R.drawable.ic_tool_call
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(NeoColors.Surface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = iconRes),
                            contentDescription = null,
                            tint = if (tool.name == "web_search") Color.Unspecified else NeoColors.GeminiBlueDark,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = tool.name,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace,
                        color = NeoColors.TextPrimary
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = if (isSelected) NeoColors.GeminiBlue else NeoColors.SurfaceContainer
                ) {
                    Text(
                        text = if (isSelected) "Dipilih" else "Uji",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isSelected) Color.White else NeoColors.TextSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = tool.description,
                fontSize = 13.sp,
                color = NeoColors.TextSecondary,
                lineHeight = 19.sp
            )

            if (tool.parameters.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tool.parameters.forEach { param ->
                        Surface(
                            shape = CircleShape,
                            color = NeoColors.Surface
                        ) {
                            Text(
                                text = "${param.name}: ${param.type}",
                                fontSize = 10.5.sp,
                                fontFamily = FontFamily.Monospace,
                                color = NeoColors.TextSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
