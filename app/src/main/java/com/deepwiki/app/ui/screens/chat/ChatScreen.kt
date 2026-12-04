package com.deepwiki.app.ui.screens.chat

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deepwiki.app.R
import com.deepwiki.app.model.AiProvider
import com.deepwiki.app.model.ThinkingEffort
import com.deepwiki.app.theme.ExpressiveMotion
import com.deepwiki.app.theme.NeoColors
import com.deepwiki.app.ui.components.NeoTabBar
import com.deepwiki.app.viewmodel.ChatUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatScreen(
    uiState: ChatUiState,
    onSelectProvider: (AiProvider) -> Unit,
    onSendMessage: (String) -> Unit,
    onInputChanged: (String) -> Unit,
    onStopStreaming: () -> Unit,
    onToggleWebSearch: () -> Unit,
    onThinkingEffortChanged: (ThinkingEffort) -> Unit,
    onFetchModels: (AiProvider) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    var showClearDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.messages.size, uiState.messages.lastOrNull()?.content?.length, isImeVisible) {
        if (uiState.messages.isNotEmpty()) {
            try {
                listState.animateScrollToItem((uiState.messages.size - 1).coerceAtLeast(0))
            } catch (_: Exception) {
            }
        }
    }

    val providerCfg = uiState.settings.providerConfigs[uiState.activeProvider.id]
    val activeModel = providerCfg?.selectedModel
        ?.ifBlank { uiState.activeProvider.defaultModel }
        ?: uiState.activeProvider.defaultModel
    val isCustomSdk = providerCfg?.isCustomEndpoint == true

    val bottomClearance by animateDpAsState(
        targetValue = if (isImeVisible) 6.dp else 74.dp,
        animationSpec = ExpressiveMotion.defaultSpatial(),
        label = "inputBottomClearance"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NeoColors.Background)
    ) {
        // TOP FLOATING PILL 1: AI Provider Selector
        NeoTabBar(
            selectedProvider = uiState.activeProvider,
            onProviderSelected = onSelectProvider
        )

        // TOP FLOATING PILL 2: Active Model + Fetch + Clear History Pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Model & Fetch Floating Pill
            Surface(
                modifier = Modifier.weight(1f),
                shape = CircleShape,
                color = NeoColors.Surface,
                shadowElevation = 3.dp,
                border = BorderStroke(1.dp, NeoColors.Hairline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_deepwiki_logo),
                            contentDescription = null,
                            tint = Color.Unspecified,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isCustomSdk) "SDK · $activeModel" else activeModel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = FontFamily.Monospace,
                            color = NeoColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(enabled = !uiState.isFetchingModels) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onFetchModels(uiState.activeProvider)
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
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (uiState.isFetchingModels) "Memuat..." else "Fetch",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = NeoColors.GeminiBlueDark
                            )
                        }
                    }
                }
            }

            // Clear History Floating Pill
            Surface(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showClearDialog = true
                    },
                shape = CircleShape,
                color = NeoColors.Surface,
                shadowElevation = 3.dp,
                border = BorderStroke(1.dp, NeoColors.Hairline)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_gemini_delete),
                        contentDescription = "Hapus Riwayat",
                        tint = NeoColors.TextSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Hapus",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = NeoColors.TextSecondary
                    )
                }
            }
        }

        // Chat Messages List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(top = 6.dp, bottom = 10.dp)
        ) {
            items(
                items = uiState.messages,
                key = { it.id }
            ) { message ->
                ChatMessageItem(
                    message = message,
                    settings = uiState.settings,
                    modifier = Modifier.animateItem(
                        fadeInSpec = ExpressiveMotion.fastEffects(),
                        placementSpec = ExpressiveMotion.defaultSpatial()
                    )
                )
            }
        }

        // Input Bar rising with keyboard (IME)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                .padding(bottom = bottomClearance)
        ) {
            ChatInputBar(
                inputText = uiState.inputText,
                onInputChanged = onInputChanged,
                onSendMessage = onSendMessage,
                onStopStreaming = onStopStreaming,
                isStreaming = uiState.isStreaming,
                webSearchActive = uiState.webSearchActive,
                onToggleWebSearch = onToggleWebSearch,
                thinkingEffort = uiState.settings.thinkingEffort,
                onThinkingEffortChanged = onThinkingEffortChanged,
                activeProvider = uiState.activeProvider
            )
        }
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
                    text = "Seluruh percakapan pada sesi ini akan dibersihkan dan kembali ke awal.",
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
