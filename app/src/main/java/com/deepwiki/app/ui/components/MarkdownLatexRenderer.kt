package com.deepwiki.app.ui.components

import androidx.compose.material3.MaterialTheme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deepwiki.app.theme.LocalNeoStyle
import kotlinx.coroutines.delay

private val NUMBERED_LIST_REGEX = Regex("""^(\d+)\.\s+(.*)$""")
private val TABLE_SEPARATOR_REGEX = Regex("""^\|[\s:\-|]+\|$""")
private val CURRENCY_PREFIX_REGEX = Regex("""^\d+([.,]\d+)?(\s|$)""")

/**
 * Gemini-style clean editorial Markdown & readable LaTeX Math Renderer.
 */
@Composable
fun MarkdownLatexRenderer(
    markdownText: String,
    modifier: Modifier = Modifier,
    enableLatex: Boolean = true
) {
    val lines = markdownText.lines()

    Column(modifier = modifier.fillMaxWidth()) {
        var inCodeBlock = false
        var codeLanguage = ""
        val codeBuffer = StringBuilder()

        var inTable = false
        val tableLines = mutableListOf<String>()

        var inLatexBlock = false
        val latexBuffer = StringBuilder()

        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            val trimmed = line.trim()

            // Display LaTeX block: $$ ... $$
            if (enableLatex && trimmed.startsWith("$$") && trimmed.endsWith("$$") && trimmed.length > 4) {
                val formula = trimmed.removePrefix("$$").removeSuffix("$$").trim()
                LatexDisplayBlock(formula)
                i++
                continue
            } else if (enableLatex && trimmed == "$$") {
                if (inLatexBlock) {
                    LatexDisplayBlock(latexBuffer.toString().trim())
                    latexBuffer.clear()
                    inLatexBlock = false
                } else {
                    inLatexBlock = true
                }
                i++
                continue
            } else if (inLatexBlock) {
                latexBuffer.appendLine(line)
                i++
                continue
            }

            // Code blocks: ```kotlin ... ```
            if (trimmed.startsWith("```")) {
                if (inCodeBlock) {
                    NeoCodeBlock(codeLanguage, codeBuffer.toString().trimEnd())
                    codeBuffer.clear()
                    inCodeBlock = false
                } else {
                    if (inTable) {
                        NeoTableBlock(tableLines, enableLatex)
                        tableLines.clear()
                        inTable = false
                    }
                    inCodeBlock = true
                    codeLanguage = trimmed.removePrefix("```").trim()
                }
                i++
                continue
            }

            if (inCodeBlock) {
                codeBuffer.appendLine(line)
                i++
                continue
            }

            // Tables: | Header | ... |
            if (trimmed.startsWith("|") && trimmed.endsWith("|") && trimmed.length >= 2) {
                tableLines.add(trimmed)
                inTable = true
                i++
                continue
            } else if (inTable) {
                NeoTableBlock(tableLines, enableLatex)
                tableLines.clear()
                inTable = false
            }

            // Horizontal Divider
            if (trimmed == "---" || trimmed == "***") {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 10.dp),
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                i++
                continue
            }

            val numberedMatch = NUMBERED_LIST_REGEX.matchEntire(trimmed)

            when {
                line.startsWith("# ") -> {
                    Text(
                        text = parseInlineMarkdown(line.removePrefix("# "), enableLatex),
                        fontSize = MaterialTheme.typography.titleLarge.fontSize,
                        fontWeight = FontWeight.Bold,
                        lineHeight = MaterialTheme.typography.titleLarge.lineHeight,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                        fontFamily = LocalNeoStyle.current.fontFamily
                    )
                }
                line.startsWith("## ") -> {
                    Text(
                        text = parseInlineMarkdown(line.removePrefix("## "), enableLatex),
                        fontSize = MaterialTheme.typography.titleSmall.fontSize,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = MaterialTheme.typography.titleSmall.lineHeight,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
                        fontFamily = LocalNeoStyle.current.fontFamily
                    )
                }
                line.startsWith("### ") -> {
                    Text(
                        text = parseInlineMarkdown(line.removePrefix("### "), enableLatex),
                        fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = MaterialTheme.typography.bodyMedium.lineHeight,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                        fontFamily = LocalNeoStyle.current.fontFamily
                    )
                }
                line.startsWith("#### ") -> {
                    Text(
                        text = parseInlineMarkdown(line.removePrefix("#### "), enableLatex),
                        fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                        fontFamily = LocalNeoStyle.current.fontFamily
                    )
                }
                line.startsWith("> ") -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(20.dp)
                                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = parseInlineMarkdown(line.removePrefix("> "), enableLatex),
                            fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                            lineHeight = MaterialTheme.typography.bodyMedium.lineHeight,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = LocalNeoStyle.current.fontFamily
                        )
                    }
                }
                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                    Row(modifier = Modifier.padding(vertical = 3.dp, horizontal = 4.dp)) {
                        Text(
                            text = "•  ",
                            fontWeight = FontWeight.Bold,
                            fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = parseInlineMarkdown(trimmed.substring(2), enableLatex),
                            fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                            lineHeight = MaterialTheme.typography.bodyLarge.lineHeight,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontFamily = LocalNeoStyle.current.fontFamily
                        )
                    }
                }
                numberedMatch != null -> {
                    val number = numberedMatch.groupValues[1]
                    val itemText = numberedMatch.groupValues[2]
                    Row(modifier = Modifier.padding(vertical = 3.dp, horizontal = 4.dp)) {
                        Text(
                            text = "$number. ",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                            lineHeight = MaterialTheme.typography.bodyLarge.lineHeight,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontFamily = LocalNeoStyle.current.fontFamily
                        )
                        Text(
                            text = parseInlineMarkdown(itemText, enableLatex),
                            fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                            lineHeight = MaterialTheme.typography.bodyLarge.lineHeight,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontFamily = LocalNeoStyle.current.fontFamily
                        )
                    }
                }
                line.isNotBlank() -> {
                    Text(
                        text = parseInlineMarkdown(line, enableLatex),
                        fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                        lineHeight = MaterialTheme.typography.bodyLarge.lineHeight,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(vertical = 3.dp),
                        fontFamily = LocalNeoStyle.current.fontFamily
                    )
                }
                else -> {
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
            i++
        }

        if (inCodeBlock && codeBuffer.isNotEmpty()) {
            NeoCodeBlock(codeLanguage, codeBuffer.toString().trimEnd())
        }
        if (inTable && tableLines.isNotEmpty()) {
            NeoTableBlock(tableLines, enableLatex)
        }
        if (inLatexBlock && latexBuffer.isNotEmpty()) {
            LatexDisplayBlock(latexBuffer.toString().trim())
        }
    }
}

/**
 * Gemini-style Dark Rounded Code Block with copy feedback
 */
@Composable
fun NeoCodeBlock(language: String, code: String) {
    val clipboardManager = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1800)
            copied = false
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = language.ifBlank { "code" }.lowercase(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = MaterialTheme.typography.labelSmall.fontSize,
                    fontWeight = FontWeight.Medium,
                    fontFamily = FontFamily.Monospace
                )
                IconButton(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(code))
                        copied = true
                    },
                    modifier = Modifier.size(26.dp)
                ) {
                    Icon(
                        imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = "Salin Kode",
                        tint = if (copied) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            Text(
                text = code,
                color = MaterialTheme.colorScheme.onSurface,
                fontFamily = FontFamily.Monospace,
                fontSize = MaterialTheme.typography.bodySmall.fontSize,
                lineHeight = MaterialTheme.typography.bodySmall.lineHeight,
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(14.dp)
            )
        }
    }
}

/**
 * Gemini-style Clean Rounded Table Block
 */
@Composable
fun NeoTableBlock(lines: List<String>, enableLatex: Boolean = true) {
    val scrollState = rememberScrollState()
    val dataRows = lines.filterNot { raw ->
        TABLE_SEPARATOR_REGEX.matches(raw) && raw.contains("-")
    }
    if (dataRows.isEmpty()) return

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Box(modifier = Modifier.horizontalScroll(scrollState)) {
            Column {
                dataRows.forEachIndexed { index, rawRow ->
                    val cells = rawRow
                        .removePrefix("|")
                        .removeSuffix("|")
                        .split("|")
                        .map { it.trim() }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (index == 0) MaterialTheme.colorScheme.surfaceContainer else Color.Transparent)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        cells.forEach { cell ->
                            Text(
                                text = parseInlineMarkdown(cell, enableLatex),
                                fontSize = MaterialTheme.typography.bodySmall.fontSize,
                                fontWeight = if (index == 0) FontWeight.SemiBold else FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .widthIn(min = 96.dp)
                                    .padding(end = 14.dp)
                            )
                        }
                    }
                    if (index < dataRows.size - 1) {
                        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }
}

/**
 * Clean Display LaTeX Math Block that formats common LaTeX commands into readable math notation.
 */
@Composable
fun LatexDisplayBlock(formula: String) {
    val formatted = remember(formula) { formatLatexToReadable(formula) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = formatted,
                fontSize = MaterialTheme.typography.bodyLarge.fontSize,
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.Serif,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/**
 * Converts common LaTeX expressions into clean Unicode mathematical notation
 * so users never see raw ugly backslashes like \mathrm{Attention} or \frac.
 */
fun formatLatexToReadable(raw: String): String {
    var s = raw.trim()

    // Convert \frac{a}{b} -> (a) / (b)
    val fracRegex = Regex("""\\frac\{([^{}]+)\}\{([^{}]+)\}""")
    while (fracRegex.containsMatchIn(s)) {
        s = fracRegex.replace(s) { m -> "${m.groupValues[1]} / ${m.groupValues[2]}" }
    }

    // Convert \sqrt{x} -> √(x)
    s = Regex("""\\sqrt\{([^{}]+)\}""").replace(s) { m -> "√(${m.groupValues[1]})" }

    // Unwrap text/style wrappers: \mathrm{...}, \mathbf{...}, \text{...}, \mathcal{...}
    val styleRegex = Regex("""\\(?:mathrm|mathbf|mathit|text|textbf|mathcal|mathbb)\{([^{}]+)\}""")
    while (styleRegex.containsMatchIn(s)) {
        s = styleRegex.replace(s) { m -> m.groupValues[1] }
    }

    // Replace common LaTeX symbols with Unicode math glyphs
    val replacements = listOf(
        "\\left(" to "(", "\\right)" to ")",
        "\\left[" to "[", "\\right]" to "]",
        "\\left\\{" to "{", "\\right\\}" to "}",
        "\\left|" to "|", "\\right|" to "|",
        "\\|" to "‖",
        "\\oint" to "∮", "\\iint" to "∬", "\\int" to "∫",
        "\\sum" to "∑", "\\prod" to "∏",
        "\\partial" to "∂", "\\nabla" to "∇", "\\infty" to "∞",
        "\\cdot" to "·", "\\times" to "×", "\\div" to "÷", "\\pm" to "±",
        "\\leq" to "≤", "\\geq" to "≥", "\\neq" to "≠", "\\approx" to "≈",
        "\\rightarrow" to "→", "\\to" to "→", "\\Rightarrow" to "⇒",
        "\\alpha" to "α", "\\beta" to "β", "\\gamma" to "γ", "\\delta" to "δ",
        "\\epsilon" to "ε", "\\theta" to "θ", "\\lambda" to "λ", "\\mu" to "μ",
        "\\pi" to "π", "\\sigma" to "σ", "\\Sigma" to "Σ", "\\Omega" to "Ω",
        "\\omega" to "ω", "\\phi" to "φ", "\\hat{y}" to "ŷ", "\\bar{x}" to "x̄"
    )
    for ((k, v) in replacements) {
        s = s.replace(k, v)
    }

    // Clean up simple ^{2} or _{i} braces
    s = s.replace("^2", "²").replace("^3", "³").replace("^T", "ᵀ")
    s = Regex("""_\{([^{}]+)\}""").replace(s) { m -> "_${m.groupValues[1]}" }
    s = Regex("""\^\{([^{}]+)\}""").replace(s) { m -> "^${m.groupValues[1]}" }

    return s.replace(Regex("""\s+"""), " ").trim()
}

/**
 * Parses bold **text**, italic *text*, inline code `code`, and inline LaTeX $math$
 */
@Composable
fun parseInlineMarkdown(text: String, enableLatex: Boolean = true): AnnotatedString {
    return buildAnnotatedString {
        var idx = 0
        while (idx < text.length) {
            when {
                text[idx] == '\\' && idx + 1 < text.length && text[idx + 1] in charArrayOf('*', '$', '`', '\\') -> {
                    append(text[idx + 1])
                    idx += 2
                }
                enableLatex && text.startsWith("$", idx) && !text.startsWith("$$", idx) -> {
                    val end = text.indexOf('$', idx + 1)
                    val inner = if (end != -1) text.substring(idx + 1, end) else ""
                    val looksLikeCurrency = CURRENCY_PREFIX_REGEX.containsMatchIn(inner)
                    if (end != -1 && inner.isNotBlank() && !inner.startsWith(" ") && !looksLikeCurrency) {
                        pushStyle(SpanStyle(fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic, fontWeight = FontWeight.SemiBold))
                        append(formatLatexToReadable(inner))
                        pop()
                        idx = end + 1
                    } else {
                        append(text[idx])
                        idx++
                    }
                }
                text.startsWith("**", idx) -> {
                    val end = text.indexOf("**", idx + 2)
                    if (end != -1) {
                        pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                        append(text.substring(idx + 2, end))
                        pop()
                        idx = end + 2
                    } else {
                        append(text[idx])
                        idx++
                    }
                }
                text.startsWith("`", idx) -> {
                    val end = text.indexOf('`', idx + 1)
                    if (end != -1) {
                        pushStyle(SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            background = MaterialTheme.colorScheme.surfaceContainer,
                            fontWeight = FontWeight.Medium
                        ))
                        append(" ${text.substring(idx + 1, end)} ")
                        pop()
                        idx = end + 1
                    } else {
                        append(text[idx])
                        idx++
                    }
                }
                text.startsWith("*", idx) -> {
                    val end = text.indexOf('*', idx + 1)
                    if (end != -1) {
                        pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                        append(text.substring(idx + 1, end))
                        pop()
                        idx = end + 1
                    } else {
                        append(text[idx])
                        idx++
                    }
                }
                else -> {
                    append(text[idx])
                    idx++
                }
            }
        }
    }
}
