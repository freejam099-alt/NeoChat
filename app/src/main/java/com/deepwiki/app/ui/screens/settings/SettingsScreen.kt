package com.deepwiki.app.ui.screens.settings

import androidx.compose.material3.MaterialTheme

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deepwiki.app.R
import com.deepwiki.app.model.AiProvider
import com.deepwiki.app.model.AppSettings
import com.deepwiki.app.model.ProviderConfig
import com.deepwiki.app.model.ThinkingEffort
import com.deepwiki.app.theme.CustomFontOption
import com.deepwiki.app.theme.LocalNeoStyle
import com.deepwiki.app.theme.ExpressiveMotion

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onUpdateSettings: (AppSettings) -> Unit,
    onClearHistory: () -> Unit = {},
    onFetchModels: (AiProvider, String, String, Boolean, (List<String>) -> Unit) -> Unit = { _, _, _, _, _ -> },
    modifier: Modifier = Modifier
) {
    var selectedProviderForConfig by remember { mutableStateOf<AiProvider?>(null) }
    var showClearDialog by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 104.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_gemini_nav_settings),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Setelan",
                        fontSize = MaterialTheme.typography.titleLarge.fontSize,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontFamily = LocalNeoStyle.current.fontFamily
                    )
                    Text(
                        text = "Konfigurasi AI, Custom OpenAI SDK, MCP, dan tampilan",
                        fontSize = MaterialTheme.typography.bodySmall.fontSize,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // SECTION 1: AI REASONING & THINKING EFFORT
        item {
            SettingsCategoryHeader("Penalaran & Streaming")
            SettingsCard {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_thinking_effort),
                                contentDescription = null,
                                tint = Color.Unspecified,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Thinking Effort",
                                fontWeight = FontWeight.Medium,
                                fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = settings.thinkingEffort.label,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace,
                            fontSize = MaterialTheme.typography.labelSmall.fontSize,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThinkingEffort.values().forEach { effort ->
                            val isSelected = settings.thinkingEffort == effort
                            val bg by animateColorAsState(
                                targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                animationSpec = ExpressiveMotion.fastEffects(),
                                label = "settingsEffortBg"
                            )
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onUpdateSettings(settings.copy(thinkingEffort = effort))
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = bg,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = effort.label,
                                        fontSize = MaterialTheme.typography.labelSmall.fontSize,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        fontFamily = FontFamily.Monospace,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                SettingsDivider()

                SettingsSwitchRow(
                    title = "Alur Kerja AI (CoT)",
                    subtitle = "Tampilkan tahapan penalaran sebelum jawaban akhir",
                    checked = settings.showWorkflowCoT,
                    onCheckedChange = { onUpdateSettings(settings.copy(showWorkflowCoT = it)) }
                )

                SettingsDivider()

                SettingsSwitchRow(
                    title = "Show Thinking Content",
                    subtitle = "Ekstrak dan tampilkan blok <think> dari model",
                    checked = settings.showThinkingContent,
                    onCheckedChange = { onUpdateSettings(settings.copy(showThinkingContent = it)) }
                )

                SettingsDivider()

                SettingsSwitchRow(
                    title = "Auto Collapse Thinking",
                    subtitle = "Tutup panel berpikir otomatis saat selesai",
                    checked = settings.autoCollapseThinking,
                    onCheckedChange = { onUpdateSettings(settings.copy(autoCollapseThinking = it)) }
                )

                SettingsDivider()

                SettingsSwitchRow(
                    title = "Indikator Streaming",
                    subtitle = "Tampilkan animasi denyut halus saat token mengalir",
                    checked = settings.geminiStyleStreaming,
                    onCheckedChange = { onUpdateSettings(settings.copy(geminiStyleStreaming = it)) }
                )
            }
        }

        // SECTION 2: TOOLS, MCP & HISTORY PANEL
        item {
            SettingsCategoryHeader("Tools, MCP & Riwayat")
            SettingsCard {
                SettingsSwitchRow(
                    title = "Web Search",
                    subtitle = "Izinkan AI mencari data terkini di web",
                    checked = settings.webSearchEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(webSearchEnabled = it)) }
                )

                SettingsDivider()

                SettingsSwitchRow(
                    title = "Model Context Protocol (MCP)",
                    subtitle = "Aktifkan eksekusi tool eksternal melalui server MCP",
                    checked = settings.mcpEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(mcpEnabled = it)) }
                )

                SettingsDivider()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showClearDialog = true
                        }
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hapus Riwayat Percakapan",
                            fontWeight = FontWeight.Medium,
                            fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = "Bersihkan seluruh pesan chat di sesi ini",
                            fontSize = MaterialTheme.typography.labelSmall.fontSize,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        painter = painterResource(id = R.drawable.ic_gemini_delete),
                        contentDescription = "Hapus Riwayat",
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // SECTION 3: RENDERING ENGINE
        item {
            SettingsCategoryHeader("Tampilan & Dokumen")
            SettingsCard {
                SettingsSwitchRow(
                    title = "Markdown Renderer",
                    subtitle = "Format heading, tabel, kutipan, dan blok kode",
                    checked = settings.markdownRendererEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(markdownRendererEnabled = it)) }
                )

                SettingsDivider()

                SettingsSwitchRow(
                    title = "LaTeX Math Rendering",
                    subtitle = "Render notasi matematika inline dan display block",
                    checked = settings.latexRenderingEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(latexRenderingEnabled = it)) }
                )

                SettingsDivider()

                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Tipografi",
                        fontWeight = FontWeight.Medium,
                        fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CustomFontOption.values().forEach { font ->
                            val isSelected = settings.customFont == font
                            val bg by animateColorAsState(
                                targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                animationSpec = ExpressiveMotion.fastEffects(),
                                label = "fontBg"
                            )
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onUpdateSettings(settings.copy(customFont = font)) },
                                shape = RoundedCornerShape(12.dp),
                                color = bg,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = font.displayName.substringBefore(" "),
                                        fontSize = MaterialTheme.typography.labelSmall.fontSize,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        fontFamily = font.fontFamily,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // SECTION 4: PROVIDER CREDENTIALS & CUSTOM OPENAI SDK ENDPOINTS
        item {
            SettingsCategoryHeader("Provider AI & Custom OpenAI SDK")
            SettingsCard {
                AiProvider.values().forEachIndexed { index, provider ->
                    val providerConfig = settings.providerConfigs[provider.id]
                    val currentModel = providerConfig?.selectedModel?.ifBlank { provider.defaultModel } ?: provider.defaultModel
                    val isCustom = providerConfig?.isCustomEndpoint == true

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedProviderForConfig = provider }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = provider.getIconRes()),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = provider.displayName,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (isCustom) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Text(
                                                text = "Custom SDK",
                                                fontSize = MaterialTheme.typography.labelSmall.fontSize,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = currentModel,
                                    fontSize = MaterialTheme.typography.labelSmall.fontSize,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    if (index < AiProvider.values().size - 1) {
                        SettingsDivider()
                    }
                }
            }
        }
    }

    selectedProviderForConfig?.let { provider ->
        val existingConfig = settings.providerConfigs[provider.id]
        ProviderConfigDialog(
            provider = provider,
            currentApiKey = existingConfig?.apiKey ?: "",
            currentBaseUrl = existingConfig?.baseUrl ?: provider.defaultBaseUrl,
            currentModel = existingConfig?.selectedModel ?: provider.defaultModel,
            currentIsCustom = existingConfig?.isCustomEndpoint ?: false,
            cachedModels = existingConfig?.availableModels ?: emptyList(),
            onDismiss = { selectedProviderForConfig = null },
            onFetchModels = { key, url, isCustom, callback ->
                onFetchModels(provider, key, url, isCustom, callback)
            },
            onSave = { apiKey, baseUrl, model, isCustom, modelsList ->
                val newMap = settings.providerConfigs.toMutableMap()
                newMap[provider.id] = ProviderConfig(
                    providerId = provider.id,
                    apiKey = apiKey,
                    baseUrl = baseUrl,
                    selectedModel = model,
                    isCustomEndpoint = isCustom,
                    availableModels = modelsList
                )
                onUpdateSettings(settings.copy(providerConfigs = newMap))
                selectedProviderForConfig = null
            }
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = {
                Text(
                    text = "Hapus Riwayat Chat?",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = MaterialTheme.typography.titleMedium.fontSize,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = "Seluruh percakapan pada sesi ini akan dibersihkan.",
                    fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onClearHistory()
                        showClearDialog = false
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.onErrorContainer)
                ) {
                    Text("Hapus", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Batal", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface
        )
    }
}

@Composable
fun SettingsCategoryHeader(title: String) {
    Text(
        text = title,
        fontWeight = FontWeight.SemiBold,
        fontSize = MaterialTheme.typography.bodySmall.fontSize,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
    )
}

@Composable
fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                fontWeight = FontWeight.Medium,
                fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                fontSize = MaterialTheme.typography.labelSmall.fontSize,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = MaterialTheme.typography.bodySmall.lineHeight
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                uncheckedBorderColor = MaterialTheme.colorScheme.outlineVariant
            )
        )
    }
}

@Composable
fun SettingsDivider() {
    HorizontalDivider(
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant
    )
}

@Composable
fun ProviderConfigDialog(
    provider: AiProvider,
    currentApiKey: String,
    currentBaseUrl: String,
    currentModel: String,
    currentIsCustom: Boolean,
    cachedModels: List<String>,
    onDismiss: () -> Unit,
    onFetchModels: (apiKey: String, baseUrl: String, isCustom: Boolean, (List<String>) -> Unit) -> Unit,
    onSave: (apiKey: String, baseUrl: String, model: String, isCustom: Boolean, availableModels: List<String>) -> Unit
) {
    var apiKey by remember(provider.id) { mutableStateOf(currentApiKey) }
    var baseUrl by remember(provider.id) { mutableStateOf(currentBaseUrl) }
    var model by remember(provider.id) { mutableStateOf(currentModel) }
    var isCustomEndpoint by remember(provider.id) { mutableStateOf(currentIsCustom) }
    var availableModels by remember(provider.id) { mutableStateOf(cachedModels) }
    var isFetching by remember(provider.id) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(id = provider.getIconRes()),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = provider.displayName,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = MaterialTheme.typography.titleMedium.fontSize,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Custom OpenAI SDK Endpoint Toggle
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isCustomEndpoint = !isCustomEndpoint }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Custom OpenAI SDK",
                                fontSize = MaterialTheme.typography.bodySmall.fontSize,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Gunakan endpoint /v1/chat/completions kustom (LM Studio, vLLM, LiteLLM)",
                                fontSize = MaterialTheme.typography.labelSmall.fontSize,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = MaterialTheme.typography.labelSmall.lineHeight
                            )
                        }
                        Switch(
                            checked = isCustomEndpoint,
                            onCheckedChange = { isCustomEndpoint = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("API Key") },
                    placeholder = { Text("Masukkan API Key") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = { Text("Base URL (OpenAI SDK / Provider)") },
                    placeholder = { Text("https://api.example.com/v1") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Model ID",
                        fontSize = MaterialTheme.typography.bodySmall.fontSize,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(CircleShape)
                            .clickable(enabled = !isFetching) {
                                isFetching = true
                                onFetchModels(apiKey, baseUrl, isCustomEndpoint) { fetched ->
                                    isFetching = false
                                    availableModels = fetched
                                    if (fetched.isNotEmpty() && model.isBlank()) {
                                        model = fetched.first()
                                    }
                                }
                            },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_model_fetch),
                                contentDescription = "Fetch Model",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isFetching) "Memuat..." else "Fetch Model",
                                fontSize = MaterialTheme.typography.labelSmall.fontSize,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace, fontSize = MaterialTheme.typography.bodySmall.fontSize)
                )

                if (availableModels.isNotEmpty()) {
                    Text(
                        text = "Model Tersedia (${availableModels.size})",
                        fontSize = MaterialTheme.typography.labelSmall.fontSize,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(availableModels) { m ->
                            val isSelected = model == m
                            Surface(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { model = m },
                                shape = CircleShape,
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Text(
                                    text = m,
                                    fontSize = MaterialTheme.typography.labelSmall.fontSize,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(apiKey, baseUrl, model, isCustomEndpoint, availableModels) },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Simpan", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface
    )
}
