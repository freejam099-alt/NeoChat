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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deepwiki.app.R
import com.deepwiki.app.theme.GeminiNeuralTheme
import com.deepwiki.app.theme.ExpressiveMotion
import com.deepwiki.app.theme.NeoColors
import com.deepwiki.app.ui.components.NavigationTab
import com.deepwiki.app.ui.components.NeoFloatingNavbar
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
            val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

            GeminiNeuralTheme(
                fontOption = uiState.settings.customFont
            ) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    topBar = {
                        DeepWikiTopBar(activeProviderName = uiState.activeProvider.displayName)
                    },
                    containerColor = NeoColors.Background
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (currentTab) {
                            NavigationTab.CHAT -> {
                                ChatScreen(
                                    uiState = uiState,
                                    onSelectProvider = { chatViewModel.selectProvider(it) },
                                    onSendMessage = { chatViewModel.sendMessage(it) },
                                    onInputChanged = { chatViewModel.setInputText(it) },
                                    onStopStreaming = { chatViewModel.stopStreaming() },
                                    onToggleWebSearch = { chatViewModel.toggleWebSearch() },
                                    onThinkingEffortChanged = { chatViewModel.setThinkingEffort(it) },
                                    onFetchModels = { chatViewModel.fetchModelsForProvider(it) },
                                    onClearHistory = { chatViewModel.clearChatHistory() }
                                )
                            }
                            NavigationTab.TOOLS -> {
                                ToolsScreen(
                                    toolExecutor = chatViewModel.toolExecutor,
                                    mcpServers = uiState.mcpServers,
                                    mcpHealthResults = uiState.mcpHealthResults,
                                    onAddMcpServer = { name, url, token ->
                                        chatViewModel.addCustomMcpServer(name, url, token)
                                    },
                                    onToggleMcpServer = { id, enabled ->
                                        chatViewModel.toggleMcpServer(id, enabled)
                                    },
                                    onRemoveMcpServer = { id ->
                                        chatViewModel.removeMcpServer(id)
                                    },
                                    onCheckMcpHealth = { id ->
                                        chatViewModel.checkMcpServerHealth(id)
                                    }
                                )
                            }
                            NavigationTab.SETTINGS -> {
                                SettingsScreen(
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
                        }

                        // Floating Rounded Navbar hides smoothly with M3 Expressive motion when IME rises
                        AnimatedVisibility(
                            visible = !isImeVisible,
                            modifier = Modifier.align(Alignment.BottomCenter),
                            enter = slideInVertically(
                                initialOffsetY = { it },
                                animationSpec = ExpressiveMotion.defaultSpatial()
                            ) + fadeIn(
                                animationSpec = ExpressiveMotion.fastEffects()
                            ),
                            exit = slideOutVertically(
                                targetOffsetY = { it },
                                animationSpec = ExpressiveMotion.fastSpatial()
                            ) + fadeOut(
                                animationSpec = ExpressiveMotion.fastEffects()
                            )
                        ) {
                            NeoFloatingNavbar(
                                currentTab = currentTab,
                                onTabSelected = { currentTab = it }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DeepWikiTopBar(activeProviderName: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(NeoColors.Surface)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_deepwiki_logo),
                    contentDescription = "DeepWiki Sparkle",
                    tint = Color.Unspecified,
                    modifier = Modifier.size(26.dp)
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column {
                    Text(
                        text = "DeepWiki",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp,
                        color = NeoColors.TextPrimary
                    )
                    Text(
                        text = activeProviderName,
                        fontWeight = FontWeight.Normal,
                        fontSize = 11.5.sp,
                        color = NeoColors.TextSecondary
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = NeoColors.GeminiBlueSoft
            ) {
                Text(
                    text = "Neural",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.5.sp,
                    color = NeoColors.GeminiBlueDark,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }

        HorizontalDivider(thickness = 1.dp, color = NeoColors.Hairline)
    }
}
