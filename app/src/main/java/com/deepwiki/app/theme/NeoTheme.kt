package com.deepwiki.app.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.serialization.Serializable

@Serializable
enum class CustomFontOption(val displayName: String, val fontFamily: FontFamily) {
    NEO_GROTESK("Gemini Sans", FontFamily.SansSerif),
    MONOSPACE("Code Mono", FontFamily.Monospace),
    SERIF("Editorial Serif", FontFamily.Serif),
    SANS_SERIF("System", FontFamily.Default)
}

data class NeoStyleConfig(
    val cornerRadius: Dp = 22.dp,
    val borderWidth: Dp = 1.dp,
    val shadowOffset: Dp = 0.dp,
    val borderColor: Color = NeoColors.Hairline,
    val fontFamily: FontFamily = FontFamily.SansSerif
)

val LocalNeoStyle = staticCompositionLocalOf { NeoStyleConfig() }

/**
 * Material 3 Expressive Physics-Based Spring Tokens (compatible with Compose BOM 2024.10.01 / compileSdk 35).
 * Spatial springs have subtle bounce; Effects springs are critically damped without overshoot.
 */
object ExpressiveMotion {
    fun <T> fastSpatial(): FiniteAnimationSpec<T> = spring(
        dampingRatio = 0.72f,
        stiffness = 1400f
    )

    fun <T> defaultSpatial(): FiniteAnimationSpec<T> = spring(
        dampingRatio = 0.80f,
        stiffness = 700f
    )

    fun <T> fastEffects(): FiniteAnimationSpec<T> = spring(
        dampingRatio = 1.0f,
        stiffness = 3800f
    )

    fun <T> defaultEffects(): FiniteAnimationSpec<T> = spring(
        dampingRatio = 1.0f,
        stiffness = 1600f
    )
}

private val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun GeminiNeuralTheme(
    fontOption: CustomFontOption = CustomFontOption.NEO_GROTESK,
    accentColor: Color = NeoColors.GeminiBlue,
    cornerRadius: Dp = 22.dp,
    borderWidth: Dp = 1.dp,
    content: @Composable () -> Unit
) {
    val styleConfig = NeoStyleConfig(
        cornerRadius = cornerRadius,
        borderWidth = borderWidth,
        shadowOffset = 0.dp,
        borderColor = NeoColors.Hairline,
        fontFamily = fontOption.fontFamily
    )

    val colorScheme = lightColorScheme(
        primary = accentColor,
        onPrimary = Color.White,
        primaryContainer = NeoColors.GeminiBlueContainer,
        onPrimaryContainer = Color(0xFF041E49),
        secondary = NeoColors.GeminiPurple,
        onSecondary = Color.White,
        background = NeoColors.Background,
        onBackground = NeoColors.TextPrimary,
        surface = NeoColors.Surface,
        onSurface = NeoColors.TextPrimary,
        surfaceVariant = NeoColors.SurfaceContainer,
        onSurfaceVariant = NeoColors.TextSecondary,
        outline = NeoColors.Hairline
    )

    CompositionLocalProvider(
        LocalNeoStyle provides styleConfig
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = ExpressiveShapes,
            content = content
        )
    }
}
