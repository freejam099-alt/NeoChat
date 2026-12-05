package com.deepwiki.app.ui.screens.chat

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deepwiki.app.R
import com.deepwiki.app.model.AiProvider
import com.deepwiki.app.model.ThinkingEffort
import com.deepwiki.app.theme.ExpressiveMotion
import com.deepwiki.app.theme.NeoIcons
import com.deepwiki.app.theme.neuralBorderBrush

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
    var isFocused by remember { mutableStateOf(false) }
    var showMoreActions by remember { mutableStateOf(false) }
    var showThinkingOptions by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val inputDescription = stringResource(R.string.chat_input_description)
    val iconEffectsSpring = ExpressiveMotion.effectsSpring<Float>()
    val outlineWidth by animateDpAsState(
        targetValue = if (isFocused) 1.dp else 0.5.dp,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "inputOutline"
    )
    val actionRadius by animateDpAsState(
        targetValue = if (inputText.isNotBlank() || isStreaming) 18.dp else 24.dp,
        animationSpec = ExpressiveMotion.spatialSpring(),
        label = "sendShape"
    )
    val sendContainer by animateColorAsState(
        targetValue = when {
            isStreaming -> MaterialTheme.colorScheme.primary
            inputText.isNotBlank() -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.surfaceContainerHighest
        },
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "sendContainer"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        if (showThinkingOptions) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.thinking_options_title, activeProvider.displayName),
                        style = MaterialTheme.typography.titleSmall
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ThinkingEffort.values().forEach { effort ->
                            FilterChip(
                                selected = thinkingEffort == effort,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onThinkingEffortChanged(effort)
                                    showThinkingOptions = false
                                },
                                label = { Text(effort.label) },
                                colors = FilterChipDefaults.filterChipColors()
                            )
                        }
                    }
                }
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(animationSpec = ExpressiveMotion.spatialSpring()),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = if (isFocused) 3.dp else 1.dp,
            border = BorderStroke(
                outlineWidth,
                if (isFocused) neuralBorderBrush()
                else SolidColor(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            )
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { showMoreActions = true },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = NeoIcons.Add,
                            contentDescription = stringResource(R.string.open_tools_menu),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DropdownMenu(
                        expanded = showMoreActions,
                        onDismissRequest = { showMoreActions = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.menu_add_tool_context)) },
                            onClick = {
                                val addition = "@mcp "
                                onInputChanged(if (inputText.isBlank()) addition else "$inputText $addition")
                                showMoreActions = false
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.Tune, contentDescription = null)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.menu_toggle_web_search)) },
                            onClick = {
                                onToggleWebSearch()
                                showMoreActions = false
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, contentDescription = null)
                            }
                        )
                    }

                    BasicTextField(
                        value = inputText,
                        onValueChange = onInputChanged,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp, max = 140.dp)
                            .semantics { contentDescription = inputDescription }
                            .onFocusChanged { isFocused = it.isFocused },
                        minLines = 1,
                        maxLines = 5,
                        textStyle = TextStyle(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = MaterialTheme.typography.bodyLarge.fontSize,
                            lineHeight = MaterialTheme.typography.bodyLarge.lineHeight,
                            fontFamily = MaterialTheme.typography.bodyLarge.fontFamily
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions.Default,
                        decorationBox = { innerTextField ->
                            if (inputText.isBlank()) {
                                Text(
                                    text = stringResource(R.string.chat_input_hint),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            innerTextField()
                        }
                    )

                    Spacer(Modifier.width(4.dp))
                    Surface(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(actionRadius))
                            .clickable(
                                enabled = isStreaming || inputText.isNotBlank(),
                                onClick = {
                                    haptic.performHapticFeedback(
                                        if (isStreaming) HapticFeedbackType.LongPress
                                        else HapticFeedbackType.TextHandleMove
                                    )
                                    if (isStreaming) onStopStreaming() else onSendMessage(inputText)
                                }
                            ),
                        shape = RoundedCornerShape(actionRadius),
                        color = sendContainer,
                        contentColor = if (isStreaming || inputText.isNotBlank()) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        tonalElevation = if (inputText.isNotBlank() || isStreaming) 1.dp else 0.dp
                    ) {
                        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                            AnimatedContent(
                                targetState = isStreaming,
                                transitionSpec = {
                                    androidx.compose.animation.fadeIn(
                                        animationSpec = iconEffectsSpring
                                    ) togetherWith androidx.compose.animation.fadeOut(
                                        animationSpec = iconEffectsSpring
                                    )
                                },
                                label = "sendStopIcon"
                            ) { stopping ->
                                Icon(
                                    imageVector = if (stopping) NeoIcons.Stop else NeoIcons.Send,
                                    contentDescription = stringResource(
                                        if (stopping) R.string.stop_generation else R.string.send_message
                                    ),
                                    tint = if (!stopping && inputText.isBlank()) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onPrimary
                                    },
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 4.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = webSearchActive,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleWebSearch()
                        },
                        label = { Text("Web") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    FilterChip(
                        selected = showThinkingOptions || thinkingEffort != ThinkingEffort.OFF,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showThinkingOptions = !showThinkingOptions
                        },
                        label = { Text(thinkingEffort.label) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = activeProvider.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
