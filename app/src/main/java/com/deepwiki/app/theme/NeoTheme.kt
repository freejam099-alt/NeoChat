package com.deepwiki.app.theme

import android.os.Build
import android.animation.ValueAnimator
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
    val cornerRadius: Dp = 24.dp,
    val borderWidth: Dp = 0.dp,
    val shadowOffset: Dp = 0.dp,
    val borderColor: Color = Color.Transparent,
    val fontFamily: FontFamily = FontFamily.SansSerif
)

val LocalNeoStyle = staticCompositionLocalOf { NeoStyleConfig() }
val LocalReduceMotion = staticCompositionLocalOf { false }

object MotionTokens {
    @Composable
    fun <T> spatialSpring(): FiniteAnimationSpec<T> =
        if (LocalReduceMotion.current) snap() else spring(
            dampingRatio = 0.78f,
            stiffness = 560f
        )

    @Composable
    fun <T> effectsSpring(): FiniteAnimationSpec<T> =
        if (LocalReduceMotion.current) snap() else spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = 1_400f
        )

    @Composable
    fun <T> fastSpatial(): FiniteAnimationSpec<T> =
        if (LocalReduceMotion.current) snap() else spring(
            dampingRatio = 0.84f,
            stiffness = 1_200f
        )
}

/** Backwards-compatible token names; all are interruptible springs. */
object ExpressiveMotion {
    @Composable fun <T> spatialSpring(): FiniteAnimationSpec<T> = MotionTokens.spatialSpring()
    @Composable fun <T> effectsSpring(): FiniteAnimationSpec<T> = MotionTokens.effectsSpring()
    @Composable fun <T> fastSpatial(): FiniteAnimationSpec<T> = MotionTokens.fastSpatial()
    @Composable fun <T> defaultSpatial(): FiniteAnimationSpec<T> = MotionTokens.spatialSpring()
    @Composable fun <T> fastEffects(): FiniteAnimationSpec<T> = MotionTokens.effectsSpring()
    @Composable fun <T> defaultEffects(): FiniteAnimationSpec<T> = MotionTokens.effectsSpring()
}

@Composable
fun neuralBrush(): Brush {
    val colors = MaterialTheme.colorScheme
    return Brush.linearGradient(
        listOf(colors.primary.copy(alpha = 0.82f), colors.tertiary, colors.secondary.copy(alpha = 0.82f))
    )
}

@Composable
fun neuralBorderBrush(): Brush {
    val colors = MaterialTheme.colorScheme
    return Brush.linearGradient(
        listOf(colors.primary.copy(alpha = 0.45f), colors.tertiary.copy(alpha = 0.42f))
    )
}

private val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

private fun themedTypography(fontFamily: FontFamily): Typography {
    val base = Typography()
    return base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = fontFamily),
        displayMedium = base.displayMedium.copy(fontFamily = fontFamily),
        displaySmall = base.displaySmall.copy(fontFamily = fontFamily),
        headlineLarge = base.headlineLarge.copy(fontFamily = fontFamily),
        headlineMedium = base.headlineMedium.copy(fontFamily = fontFamily),
        headlineSmall = base.headlineSmall.copy(fontFamily = fontFamily),
        titleLarge = base.titleLarge.copy(fontFamily = fontFamily),
        titleMedium = base.titleMedium.copy(fontFamily = fontFamily),
        titleSmall = base.titleSmall.copy(fontFamily = fontFamily),
        bodyLarge = base.bodyLarge.copy(fontFamily = fontFamily),
        bodyMedium = base.bodyMedium.copy(fontFamily = fontFamily),
        bodySmall = base.bodySmall.copy(fontFamily = fontFamily),
        labelLarge = base.labelLarge.copy(fontFamily = fontFamily),
        labelMedium = base.labelMedium.copy(fontFamily = fontFamily),
        labelSmall = base.labelSmall.copy(fontFamily = fontFamily)
    )
}

@Composable
fun GeminiNeuralTheme(
    fontOption: CustomFontOption = CustomFontOption.NEO_GROTESK,
    dynamicColor: Boolean = true,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val supportsDynamicColor = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val colorScheme = when {
        supportsDynamicColor && darkTheme -> dynamicDarkColorScheme(context)
        supportsDynamicColor -> dynamicLightColorScheme(context)
        darkTheme -> darkColorScheme(
            primary = Color(0xFFB4C5FF),
            onPrimary = Color(0xFF1B2E60),
            primaryContainer = Color(0xFF334779),
            onPrimaryContainer = Color(0xFFDCE1FF),
            secondary = Color(0xFFE0B9F5),
            onSecondary = Color(0xFF40254E),
            tertiary = Color(0xFFFFB7A5),
            onTertiary = Color(0xFF5C1D13)
        )
        else -> lightColorScheme(
            primary = Color(0xFF405A93),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFDCE1FF),
            onPrimaryContainer = Color(0xFF001849),
            secondary = Color(0xFF715685),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFF1DAFF),
            onSecondaryContainer = Color(0xFF29113B),
            tertiary = Color(0xFF8D4F40),
            onTertiary = Color.White
        )
    }
    val reduceMotion = rememberReduceMotion()
    val styleConfig = NeoStyleConfig(fontFamily = fontOption.fontFamily)

    CompositionLocalProvider(
        LocalNeoStyle provides styleConfig,
        LocalReduceMotion provides reduceMotion
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = themedTypography(fontOption.fontFamily),
            shapes = ExpressiveShapes,
            content = content
        )
    }
}

@Composable
private fun rememberReduceMotion(): Boolean {
    // Android's system "Remove animations" setting disables ValueAnimator on API 26+.
    return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !ValueAnimator.areAnimatorsEnabled()
}
