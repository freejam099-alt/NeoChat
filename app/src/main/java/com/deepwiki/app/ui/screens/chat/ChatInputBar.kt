package com.deepwiki.app.ui.screens.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deepwiki.app.R
import com.deepwiki.app.model.AiProvider
import com.deepwiki.app.model.ThinkingEffort
import com.deepwiki.app.theme.LocalNeoStyle
import com.deepwiki.app.theme.ExpressiveMotion
import com.deepwiki.app.theme.NeoColors

@Composable
fun ChatInputBar(
    inputText: String,
    onInputChanged: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    onStopStreaming: () -> Unit,
    isStreaming: Boolean,
    webSearchActive: Boolean,
    onToggleWebSearch: () -> Unit,
    thinkingEffort: ThinkingEffort,
    onThinkingEffortChanged: (ThinkingEffort) -> Unit,
    activeProvider: AiProvider,
    modifier: Modifier = Modifier
) {
    var showThinkingEffortPopup by remember { mutableStateOf(false) }
    var isFocused by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    val borderStrokeWidth by animateDpAsState(
        targetValue = if (isFocused || isStreaming) 1.5.dp else 1.dp,
        animationSpec = ExpressiveMotion.fastSpatial(),
        label = "inputBorderWidth"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        // Thinking Effort Selector Popup (M3 Expressive MotionScheme)
        AnimatedVisibility(
            visible = showThinkingEffortPopup,
            enter = expandVertically(
                animationSpec = ExpressiveMotion.defaultSpatial()
            ) + fadeIn(
                animationSpec = ExpressiveMotion.fastEffects()
            ),
            exit = shrinkVertically(
                animationSpec = ExpressiveMotion.defaultSpatial()
            ) + fadeOut(
                animationSpec = ExpressiveMotion.fastEffects()
            )
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                shape = RoundedCornerShape(22.dp),
                color = NeoColors.Surface,
                shadowElevation = 6.dp,
                border = BorderStroke(1.dp, NeoColors.Hairline)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_thinking_effort),
                                contentDescription = "Thinking Effort",
                                tint = Color.Unspecified,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Penalaran · ${activeProvider.displayName}",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = NeoColors.TextPrimary
                            )
                        }

                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Tutup",
                            tint = NeoColors.TextSecondary,
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .clickable { showThinkingEffortPopup = false }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThinkingEffort.values().forEach { effort ->
                            val isSelected = effort == thinkingEffort
                            val bgColor by animateColorAsState(
                                targetValue = if (isSelected) NeoColors.GeminiBlueContainer else NeoColors.SurfaceContainer,
                                animationSpec = ExpressiveMotion.fastEffects(),
                                label = "effortBg"
                            )

                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onThinkingEffortChanged(effort)
                                        showThinkingEffortPopup = false
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = bgColor,
                                border = if (isSelected) BorderStroke(1.dp, NeoColors.GeminiBlue.copy(alpha = 0.4f)) else null
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = effort.label,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSelected) Color(0xFF041E49) else NeoColors.TextPrimary
                                    )
                                    Text(
                                        text = if (effort == ThinkingEffort.OFF) "0" else "${effort.maxBudgetTokens / 1024}k tok",
                                        fontSize = 10.sp,
                                        color = NeoColors.TextSecondary,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Main Gemini Neural Expressive Pill Input Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = NeoColors.SurfaceContainer,
            shadowElevation = if (isFocused) 6.dp else 2.dp,
            border = if (isFocused || isStreaming) {
                BorderStroke(borderStrokeWidth, NeoColors.neuralBorderBrush())
            } else {
                BorderStroke(borderStrokeWidth, NeoColors.Hairline)
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                BasicTextField(
                    value = inputText,
                    onValueChange = onInputChanged,
                    textStyle = TextStyle(
                        color = NeoColors.TextPrimary,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        fontFamily = LocalNeoStyle.current.fontFamily
                    ),
                    cursorBrush = SolidColor(NeoColors.GeminiBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 36.dp, max = 132.dp)
                        .onFocusChanged { isFocused = it.isFocused }
                        .padding(vertical = 4.dp),
                    decorationBox = { innerTextField ->
                        if (inputText.isEmpty()) {
                            Text(
                                text = "Tanya DeepWiki...",
                                color = NeoColors.TextMuted,
                                fontSize = 15.sp,
                                fontFamily = LocalNeoStyle.current.fontFamily
                            )
                        }
                        innerTextField()
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        InputActionPill(
                            iconRes = R.drawable.ic_thinking_effort,
                            label = thinkingEffort.label,
                            isActive = thinkingEffort != ThinkingEffort.OFF,
                            tint = Color.Unspecified,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showThinkingEffortPopup = !showThinkingEffortPopup
                            }
                        )

                        InputActionPill(
                            iconRes = R.drawable.ic_web_search,
                            label = "Web",
                            isActive = webSearchActive,
                            tint = Color.Unspecified,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleWebSearch()
                            }
                        )

                        InputActionPill(
                            iconRes = R.drawable.ic_tool_call,
                            label = "Tools",
                            isActive = false,
                            tint = NeoColors.TextSecondary,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onInputChanged(if (inputText.isBlank()) "@mcp " else "$inputText @mcp ")
                            }
                        )
                    }

                    // Expressive Circular Send / Stop Button with custom Gemini icons & gradient
                    val sendInteraction = remember { MutableInteractionSource() }
                    val sendPressed by sendInteraction.collectIsPressedAsState()
                    val sendScale by animateFloatAsState(
                        targetValue = if (sendPressed) 0.86f else 1f,
                        animationSpec = ExpressiveMotion.fastSpatial(),
                        label = "sendBtnScale"
                    )

                    if (isStreaming) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .graphicsLayer {
                                    scaleX = sendScale
                                    scaleY = sendScale
                                }
                                .clip(CircleShape)
                                .background(NeoColors.TextPrimary)
                                .clickable(
                                    interactionSource = sendInteraction,
                                    indication = null
                                ) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onStopStreaming()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_gemini_stop),
                                contentDescription = "Hentikan",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        val hasText = inputText.isNotBlank()
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .graphicsLayer {
                                    scaleX = sendScale
                                    scaleY = sendScale
                                }
                                .clip(CircleShape)
                                .then(
                                    if (hasText) {
                                        Modifier.background(NeoColors.neuralBrush())
                                    } else {
                                        Modifier.background(NeoColors.SurfaceContainerHigh)
                                    }
                                )
                                .clickable(
                                    interactionSource = sendInteraction,
                                    indication = null,
                                    enabled = hasText
                                ) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSendMessage(inputText)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_gemini_send),
                                contentDescription = "Kirim",
                                tint = if (hasText) Color.White else NeoColors.TextMuted,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InputActionPill(
    iconRes: Int,
    label: String,
    isActive: Boolean,
    tint: Color,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.91f else 1f,
        animationSpec = ExpressiveMotion.fastSpatial(),
        label = "pillScale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isActive) NeoColors.GeminiBlueContainer else NeoColors.Surface,
        animationSpec = ExpressiveMotion.fastEffects(),
        label = "pillBg"
    )

    Surface(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(1.dp, if (isActive) NeoColors.GeminiBlue.copy(alpha = 0.35f) else NeoColors.Hairline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                color = if (isActive) Color(0xFF041E49) else NeoColors.TextSecondary,
                fontFamily = LocalNeoStyle.current.fontFamily
            )
        }
    }
}
