package com.deepwiki.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deepwiki.app.model.AiProvider
import com.deepwiki.app.theme.LocalNeoStyle
import com.deepwiki.app.theme.ExpressiveMotion
import com.deepwiki.app.theme.NeoColors

/**
 * Floating Pill #1: Neural Expressive Horizontal Provider Pill Container.
 */
@Composable
fun NeoTabBar(
    selectedProvider: AiProvider,
    onProviderSelected: (AiProvider) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val haptic = LocalHapticFeedback.current
    val spatialSpec = ExpressiveMotion.fastSpatial()
    val effectsSpec = ExpressiveMotion.fastEffects()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        shape = CircleShape,
        color = NeoColors.Surface,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, NeoColors.Hairline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
                .padding(horizontal = 6.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AiProvider.values().forEach { provider ->
                val isSelected = provider == selectedProvider
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()

                val scale by animateFloatAsState(
                    targetValue = if (isPressed) 0.92f else 1f,
                    animationSpec = spatialSpec,
                    label = "tabScale"
                )

                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) NeoColors.GeminiBlueContainer else NeoColors.SurfaceContainerLow,
                    animationSpec = effectsSpec,
                    label = "tabBg"
                )

                val textColor by animateColorAsState(
                    targetValue = if (isSelected) Color(0xFF041E49) else NeoColors.TextSecondary,
                    animationSpec = effectsSpec,
                    label = "tabText"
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
                            indication = null
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onProviderSelected(provider)
                        },
                    shape = CircleShape,
                    color = bgColor,
                    border = if (isSelected) BorderStroke(1.dp, NeoColors.GeminiBlue.copy(alpha = 0.35f)) else null
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(id = provider.getIconRes()),
                            contentDescription = provider.displayName,
                            tint = if (isSelected) NeoColors.GeminiBlueDark else provider.getAccentColor(),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = provider.displayName,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = textColor,
                            fontFamily = LocalNeoStyle.current.fontFamily
                        )
                    }
                }
            }
        }
    }
}
