package com.deepwiki.app.ui.screens.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import com.deepwiki.app.theme.NeoColors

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
            .background(NeoColors.Background)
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
                        .background(NeoColors.GeminiBlueSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_gemini_nav_settings),
                        contentDescription = null,
                        tint = NeoColors.GeminiBlueDark,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Setelan",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = NeoColors.TextPrimary,
                        fontFamily = LocalNeoStyle.current.fontFamily
                    )
                    Text(
                        text = "Konfigurasi AI, Custom OpenAI SDK, MCP, dan tampilan",
                        fontSize = 12.5.sp,
                        color = NeoColors.TextSecondary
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
                                fontSize = 14.sp,
                                color = NeoColors.TextPrimary
                            )
                        }
                        Text(
                            text = settings.thinkingEffort.label,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = NeoColors.GeminiBlueDark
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
                                targetValue = if (isSelected) NeoColors.GeminiBlueContainer else NeoColors.Surface,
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
                                    if (isSelected) NeoColors.GeminiBlue.copy(alpha = 0.4f) else NeoColors.Hairline
                                )
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = effort.label,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        fontFamily = FontFamily.Monospace,
                                        color = if (isSelected) Color(0xFF041E49) else NeoColors.TextPrimary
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
                            fontSize = 14.sp,
                            color = NeoColors.CoralText
                        )
                        Text(
                            text = "Bersihkan seluruh pesan chat di sesi ini",
                            fontSize = 12.sp,
                            color = NeoColors.TextSecondary
                        )
                    }
                    Icon(
                        painter = painterResource(id = R.drawable.ic_gemini_delete),
                        contentDescription = "Hapus Riwayat",
                        tint = NeoColors.CoralText,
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
                        fontSize = 14.sp,
                        color = NeoColors.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CustomFontOption.values().forEach { font ->
                            val isSelected = settings.customFont == font
                            val bg by animateColorAsState(
                                targetValue = if (isSelected) NeoColors.GeminiBlueContainer else NeoColors.Surface,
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
                                    if (isSelected) NeoColors.GeminiBlue.copy(alpha = 0.4f) else NeoColors.Hairline
                                )
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = font.displayName.substringBefore(" "),
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        fontFamily = font.fontFamily,
                                        color = if (isSelected) Color(0xFF041E49) else NeoColors.TextPrimary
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
                                    .background(NeoColors.Surface),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = provider.getIconRes()),
                                    contentDescription = null,
                                    tint = provider.getAccentColor(),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = provider.displayName,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 14.sp,
                                        color = NeoColors.TextPrimary
                                    )
                                    if (isCustom) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            shape = CircleShape,
                                            color = NeoColors.GeminiBlueSoft
                                        ) {
                                            Text(
                                                text = "Custom SDK",
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = NeoColors.GeminiBlueDark,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = currentModel,
                                    fontSize = 11.5.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = NeoColors.TextSecondary
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = NeoColors.TextSecondary,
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
                    fontSize = 18.sp,
                    color = NeoColors.TextPrimary
                )
            },
            text = {
                Text(
                    text = "Seluruh percakapan pada sesi ini akan dibersihkan.",
                    fontSize = 14.sp,
                    color = NeoColors.TextSecondary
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
                    colors = ButtonDefaults.buttonColors(containerColor = NeoColors.CoralText)
                ) {
                    Text("Hapus", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Batal", color = NeoColors.TextSecondary)
                }
            },
            shape = RoundedCornerShape(24.dp),
            containerColor = NeoColors.Surface
        )
    }
}

@Composable
fun SettingsCategoryHeader(title: String) {
    Text(
        text = title,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        color = NeoColors.GeminiBlueDark,
        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
    )
}

@Composable
fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = NeoColors.SurfaceContainerLow,
        border = BorderStroke(1.dp, NeoColors.Hairline)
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
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                color = NeoColors.TextPrimary
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = NeoColors.TextSecondary,
                lineHeight = 17.sp
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = NeoColors.GeminiBlue,
                uncheckedThumbColor = NeoColors.TextSecondary,
                uncheckedTrackColor = NeoColors.SurfaceContainerHigh,
                uncheckedBorderColor = NeoColors.Hairline
            )
        )
    }
}

@Composable
fun SettingsDivider() {
    HorizontalDivider(
        thickness = 1.dp,
        color = NeoColors.Hairline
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
                    tint = provider.getAccentColor(),
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = provider.displayName,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    color = NeoColors.TextPrimary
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
                    color = NeoColors.SurfaceContainerLow,
                    border = BorderStroke(1.dp, NeoColors.Hairline)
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
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = NeoColors.TextPrimary
                            )
                            Text(
                                text = "Gunakan endpoint /v1/chat/completions kustom (LM Studio, vLLM, LiteLLM)",
                                fontSize = 11.sp,
                                color = NeoColors.TextSecondary,
                                lineHeight = 15.sp
                            )
                        }
                        Switch(
                            checked = isCustomEndpoint,
                            onCheckedChange = { isCustomEndpoint = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = NeoColors.GeminiBlue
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
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = NeoColors.TextSecondary
                    )

                    Surface(
                        modifier = Modifier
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
                        color = NeoColors.GeminiBlueSoft
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_model_fetch),
                                contentDescription = "Fetch Model",
                                tint = NeoColors.GeminiBlueDark,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isFetching) "Memuat..." else "Fetch Model",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = NeoColors.GeminiBlueDark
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
                    textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.5.sp)
                )

                if (availableModels.isNotEmpty()) {
                    Text(
                        text = "Model Tersedia (${availableModels.size})",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = NeoColors.TextSecondary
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
                                color = if (isSelected) NeoColors.GeminiBlueContainer else NeoColors.SurfaceContainer,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) NeoColors.GeminiBlue.copy(alpha = 0.4f) else NeoColors.Hairline
                                )
                            ) {
                                Text(
                                    text = m,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isSelected) Color(0xFF041E49) else NeoColors.TextPrimary,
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
                colors = ButtonDefaults.buttonColors(containerColor = NeoColors.GeminiBlue)
            ) {
                Text("Simpan", color = Color.White, fontWeight = FontWeight.SemiBold)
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
