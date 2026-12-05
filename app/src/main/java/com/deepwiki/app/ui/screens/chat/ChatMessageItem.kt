package com.deepwiki.app.ui.screens.chat

import androidx.compose.material3.MaterialTheme

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deepwiki.app.R
import com.deepwiki.app.model.AppSettings
import com.deepwiki.app.model.ChatMessage
import com.deepwiki.app.model.MessageRole
import com.deepwiki.app.theme.LocalNeoStyle
import com.deepwiki.app.ui.components.MarkdownLatexRenderer
import com.deepwiki.app.ui.components.ThinkingCoTView
import com.deepwiki.app.ui.components.ToolCallView
import com.deepwiki.app.theme.neuralBrush

@Composable
fun ChatMessageItem(
    message: ChatMessage,
    settings: AppSettings,
    modifier: Modifier = Modifier
) {
    if (message.role == MessageRole.USER) {
        UserBubbleItem(
            message = message,
            useBubble = settings.userBubbleEnabled,
            modifier = modifier
        )
    } else {
        AiDocumentItem(message = message, settings = settings, modifier = modifier)
    }
}

/**
 * Gemini-style User Message: Soft rounded tonal pill aligned right.
 */
@Composable
fun UserBubbleItem(
    message: ChatMessage,
    useBubble: Boolean = true,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 20.dp,
        bottomStart = 20.dp,
        bottomEnd = 6.dp
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = if (useBubble) 56.dp else 16.dp,
                end = 16.dp,
                top = 6.dp,
                bottom = 8.dp
            ),
        horizontalArrangement = if (useBubble) Arrangement.End else Arrangement.Start
    ) {
        if (useBubble) {
            Surface(
                shape = shape,
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(
                    text = message.content,
                    fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                    lineHeight = MaterialTheme.typography.bodyMedium.lineHeight,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = LocalNeoStyle.current.fontFamily,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        } else {
            Text(
                text = message.content,
                fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                lineHeight = MaterialTheme.typography.bodyMedium.lineHeight,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                fontFamily = LocalNeoStyle.current.fontFamily
            )
        }
    }
}

/**
 * Gemini-style AI Response: Clean full-width editorial layout with Gemini Sparkle avatar.
 */
@Composable
fun AiDocumentItem(
    message: ChatMessage,
    settings: AppSettings,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "geminiPulse")
    val cursorAlpha by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(550),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cursorAlpha"
    )

    val sparkleScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(750),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sparkleScale"
    )
    val haloRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "haloRotation"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // 1. Gemini Sparkle + Provider Tag Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(30.dp),
                contentAlignment = Alignment.Center
            ) {
                if (message.isStreaming) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .graphicsLayer {
                                rotationZ = haloRotation
                                scaleX = sparkleScale
                                scaleY = sparkleScale
                            }
                            .border(1.5.dp, neuralBrush(), CircleShape)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerLow),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_deepwiki_logo),
                        contentDescription = "Gemini Sparkle",
                        tint = Color.Unspecified,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Text(
                text = "DeepWiki",
                fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                fontFamily = LocalNeoStyle.current.fontFamily
            )

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(id = message.provider.getIconRes()),
                        contentDescription = message.provider.displayName,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = message.provider.displayName,
                        fontSize = MaterialTheme.typography.labelSmall.fontSize,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 2. Chain of Thought (CoT) View
        if (settings.showWorkflowCoT && settings.showThinkingContent && message.thinkingContent.isNotBlank()) {
            ThinkingCoTView(
                thinkingText = message.thinkingContent,
                isStreaming = message.isStreaming,
                autoCollapsed = settings.autoCollapseThinking
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        // 3. Tool Calls
        if (message.toolCalls.isNotEmpty()) {
            message.toolCalls.forEach { toolCall ->
                ToolCallView(toolCall = toolCall)
                Spacer(modifier = Modifier.height(4.dp))
            }
        }

        // 4. Main Body
        val bodyContent: @Composable () -> Unit = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (settings.markdownRendererEnabled) {
                    MarkdownLatexRenderer(
                        markdownText = message.content,
                        enableLatex = settings.latexRenderingEnabled
                    )
                } else {
                    Text(
                        text = message.content,
                        fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                        lineHeight = MaterialTheme.typography.bodyLarge.lineHeight,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontFamily = LocalNeoStyle.current.fontFamily
                    )
                }

                if (message.isStreaming && settings.geminiStyleStreaming) {
                    Box(
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = cursorAlpha))
                    )
                }
            }
        }

        if (settings.aiFullWidthNoBubble) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
            ) {
                bodyContent()
            }
        } else {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Box(modifier = Modifier.padding(14.dp)) {
                    bodyContent()
                }
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(top = 12.dp),
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        )
    }
}
