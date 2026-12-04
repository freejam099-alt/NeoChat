package com.deepwiki.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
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
import com.deepwiki.app.R
import com.deepwiki.app.theme.LocalNeoStyle
import com.deepwiki.app.theme.ExpressiveMotion
import com.deepwiki.app.theme.NeoColors

enum class NavigationTab(
    val label: String,
    @DrawableRes val iconRes: Int
) {
    CHAT("Chat", R.drawable.ic_gemini_nav_chat),
    TOOLS("Tools", R.drawable.ic_gemini_nav_tools),
    SETTINGS("Setelan", R.drawable.ic_gemini_nav_settings)
}

/**
 * Optimized Neural Expressive Gemini Floating Pill Bottom Navigation Bar.
 */
@Composable
fun NeoFloatingNavbar(
    currentTab: NavigationTab,
    onTabSelected: (NavigationTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val spatialSpec = ExpressiveMotion.fastSpatial()
    val effectsSpec = ExpressiveMotion.fastEffects()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 32.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 316.dp)
                .fillMaxWidth()
                .height(56.dp),
            shape = CircleShape,
            color = NeoColors.Surface.copy(alpha = 0.97f),
            shadowElevation = 10.dp,
            border = BorderStroke(1.dp, NeoColors.neuralBorderBrush())
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NavigationTab.values().forEach { tab ->
                    val isSelected = tab == currentTab
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()

                    val scale by animateFloatAsState(
                        targetValue = when {
                            isPressed -> 0.90f
                            isSelected -> 1.02f
                            else -> 1f
                        },
                        animationSpec = spatialSpec,
                        label = "navScale"
                    )

                    val pillColor by animateColorAsState(
                        targetValue = if (isSelected) NeoColors.GeminiBlueContainer else Color.Transparent,
                        animationSpec = effectsSpec,
                        label = "navPillColor"
                    )

                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) Color(0xFF041E49) else NeoColors.TextSecondary,
                        animationSpec = effectsSpec,
                        label = "navContentColor"
                    )

                    Row(
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .clip(CircleShape)
                            .background(pillColor)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTabSelected(tab)
                            }
                            .padding(horizontal = if (isSelected) 16.dp else 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            painter = painterResource(id = tab.iconRes),
                            contentDescription = tab.label,
                            tint = if (tab == NavigationTab.CHAT && isSelected) Color.Unspecified else contentColor,
                            modifier = Modifier.size(20.dp)
                        )
                        AnimatedVisibility(
                            visible = isSelected,
                            enter = expandHorizontally(
                                animationSpec = ExpressiveMotion.fastSpatial()
                            ) + fadeIn(
                                animationSpec = ExpressiveMotion.fastEffects()
                            ),
                            exit = shrinkHorizontally(
                                animationSpec = ExpressiveMotion.fastSpatial()
                            ) + fadeOut(
                                animationSpec = ExpressiveMotion.fastEffects()
                            )
                        ) {
                            Row {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = tab.label,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp,
                                    color = contentColor,
                                    fontFamily = LocalNeoStyle.current.fontFamily
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
