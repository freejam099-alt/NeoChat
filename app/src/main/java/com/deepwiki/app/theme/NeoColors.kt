package com.deepwiki.app.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

object NeoColors {
    // Gemini Material You Light Surface Hierarchy
    val Background = Color(0xFFFFFFFF)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceContainer = Color(0xFFF0F4F9)
    val SurfaceContainerLow = Color(0xFFF8FAFD)
    val SurfaceContainerHigh = Color(0xFFE9EEF6)
    val SurfaceDark = Color(0xFF1E1F20)

    // Borders & Text (WCAG 2.1 High Contrast)
    val BorderDark = Color(0xFF1F1F1F)
    val Hairline = Color(0xFFE1E3E1)
    val TextPrimary = Color(0xFF1F1F1F)
    val TextSecondary = Color(0xFF444746)
    val TextMuted = Color(0xFF747775)

    // Gemini Accents & Tonal Containers
    val GeminiBlue = Color(0xFF1A73E8)
    val GeminiBlueDark = Color(0xFF0B57D0)
    val GeminiBlueContainer = Color(0xFFD3E3FD)
    val GeminiBlueSoft = Color(0xFFE8F0FE)
    val GeminiPurple = Color(0xFF9B72CB)
    val GeminiCoral = Color(0xFFD96570)

    // Neural Expressive Gemini Gradient
    val NeuralGradientColors = listOf(
        Color(0xFF4285F4),
        Color(0xFF9B72CB),
        Color(0xFFD96570)
    )
    val NeuralBorderGradientColors = listOf(
        Color(0xFF4285F4).copy(alpha = 0.65f),
        Color(0xFF9B72CB).copy(alpha = 0.65f),
        Color(0xFFD96570).copy(alpha = 0.55f)
    )
    fun neuralBrush(): Brush = Brush.linearGradient(NeuralGradientColors)
    fun neuralBorderBrush(): Brush = Brush.linearGradient(NeuralBorderGradientColors)

    // Semantic Status Colors (kept compatible with existing references)
    val Yellow = GeminiBlueContainer
    val Cyan = GeminiBlueSoft
    val Mint = Color(0xFFE6F4EA)
    val MintText = Color(0xFF137333)
    val Coral = Color(0xFFFCE8E6)
    val CoralText = Color(0xFFC5221F)
    val Orange = Color(0xFFFEF7E0)
    val Purple = Color(0xFFF3E8FD)
    val Lime = Color(0xFFE6F4EA)

    // Provider Brand Colors
    val Ollama = Color(0xFF64748B)
    val Qwen = Color(0xFF673AB7)
    val OpenRouter = Color(0xFF6366F1)
    val Groq = Color(0xFFF55036)
    val Grok = Color(0xFF1F1F1F)
    val Nvidia = Color(0xFF76B900)
    val Gemini = Color(0xFF1A73E8)
    val OpenAI = Color(0xFF10A37F)
    val DeepSeek = Color(0xFF0066FF)
    val Anthropic = Color(0xFFD97706)
}
