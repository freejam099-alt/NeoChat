package com.deepwiki.app.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.*
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.deepwiki.app.R
import com.deepwiki.app.model.AiProvider
import com.deepwiki.app.theme.ExpressiveMotion
import com.deepwiki.app.theme.GeminiNeuralTheme
import com.deepwiki.app.theme.NeoIcons
import com.deepwiki.app.ui.components.NavigationTab
import com.deepwiki.app.ui.components.NeoFloatingNavbar
import com.deepwiki.app.ui.components.ProviderPickerSheet
import com.deepwiki.app.ui.screens.chat.ChatScreen
import com.deepwiki.app.ui.screens.settings.SettingsScreen
import com.deepwiki.app.ui.screens.tools.ToolsScreen
import com.deepwiki.app.viewmodel.ChatViewModel

class MainActivity : ComponentActivity() {
    private val chatViewModel: ChatViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val uiState by chatViewModel.uiState.collectAsState()
            var currentTab by remember { mutableStateOf(NavigationTab.CHAT) }
            var showProviderPicker by remember { mutableStateOf(false) }
            val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
            val providerConfig = uiState.settings.providerConfigs[uiState.activeProvider.id]
            val activeModel = providerConfig?.selectedModel
                ?.takeIf(String::isNotBlank)
                ?: uiState.activeProvider.defaultModel

            GeminiNeuralTheme(fontOption = uiState.settings.customFont) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    topBar = {
                        DeepWikiTopBar(
                            activeProvider = uiState.activeProvider,
                            activeModel = activeModel,
                            onProviderClick = { showProviderPicker = true }
                        )
                    },
                    containerColor = MaterialTheme.colorScheme.background
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (currentTab) {
                            NavigationTab.CHAT -> ChatScreen(
                                uiState = uiState,
                                onSendMessage = { chatViewModel.sendMessage(it) },
                                onInputChanged = { chatViewModel.setInputText(it) },
                                onStopStreaming = { chatViewModel.stopStreaming() },
                                onToggleWebSearch = { chatViewModel.toggleWebSearch() },
                                onThinkingEffortChanged = { chatViewModel.setThinkingEffort(it) },
                                onClearHistory = { chatViewModel.clearChatHistory() }
                            )
                            NavigationTab.TOOLS -> ToolsScreen(
                                toolExecutor = chatViewModel.toolExecutor,
                                mcpServers = uiState.mcpServers,
                                mcpHealthResults = uiState.mcpHealthResults,
                                onAddMcpServer = { name, url, token ->
                                    chatViewModel.addCustomMcpServer(name, url, token)
                                },
                                onToggleMcpServer = { id, enabled ->
                                    chatViewModel.toggleMcpServer(id, enabled)
                                },
                                onRemoveMcpServer = { chatViewModel.removeMcpServer(it) },
                                onCheckMcpHealth = { chatViewModel.checkMcpServerHealth(it) }
                            )
                            NavigationTab.SETTINGS -> SettingsScreen(
                                settings = uiState.settings,
                                onUpdateSettings = { chatViewModel.updateSettings(it) },
                                onClearHistory = { chatViewModel.clearChatHistory() },
                                onFetchModels = { provider, apiKey, baseUrl, isCustom, callback ->
                                    chatViewModel.fetchModelsForProvider(
                                        provider = provider,
                                        apiKeyOverride = apiKey,
                                        baseUrlOverride = baseUrl,
                                        isCustomOverride = isCustom,
                                        onComplete = callback
                                    )
                                }
                            )
                        }

                        AnimatedVisibility(
                            visible = !isImeVisible,
                            modifier = Modifier.align(Alignment.BottomCenter),
                            enter = slideInVertically(
                                initialOffsetY = { it },
                                animationSpec = ExpressiveMotion.defaultSpatial()
                            ) + fadeIn(animationSpec = ExpressiveMotion.fastEffects()),
                            exit = slideOutVertically(
                                targetOffsetY = { it },
                                animationSpec = ExpressiveMotion.fastSpatial()
                            ) + fadeOut(animationSpec = ExpressiveMotion.fastEffects())
                        ) {
                            NeoFloatingNavbar(
                                currentTab = currentTab,
                                onTabSelected = { currentTab = it }
                            )
                        }
                    }
                }

                if (showProviderPicker) {
                    ProviderPickerSheet(
                        selectedProvider = uiState.activeProvider,
                        settings = uiState.settings,
                        onSelectProvider = { chatViewModel.selectProvider(it) },
                        onDismiss = { showProviderPicker = false }
                    )
                }
            }
        }
    }
}

@Composable
fun DeepWikiTopBar(
    activeProvider: AiProvider,
    activeModel: String,
    onProviderClick: () -> Unit
) {
    val config = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_deepwiki_logo),
            contentDescription = null,
            tint = config.primary,
            modifier = Modifier.size(28.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = config.onSurface
        )
        Spacer(Modifier.weight(1f))
        AssistChip(
            onClick = onProviderClick,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .widthIn(max = 220.dp),
            label = {
                Text(
                    text = "${activeProvider.displayName} · $activeModel",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelLarge
                )
            },
            leadingIcon = {
                Icon(
                    painter = painterResource(activeProvider.getIconRes()),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = {
                Icon(
                    imageVector = NeoIcons.ModelPicker,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            },
            colors = AssistChipDefaults.assistChipColors(
                containerColor = config.secondaryContainer,
                labelColor = config.onSecondaryContainer,
                leadingIconContentColor = config.onSecondaryContainer,
                trailingIconContentColor = config.onSecondaryContainer
            ),
            border = null
        )
    }
}
