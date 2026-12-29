package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily

/**
 * Lightweight Compose AnnotatedString formatter for common AI reply Markdown:
 * headings (#), bullet lists (- / *), **bold**, *italic*, and `inline code`.
 */
fun formatChatMarkdown(
    raw: String,
    textColor: Color,
    accentColor: Color,
    codeBgColor: Color,
    isUser: Boolean = false
): AnnotatedString = buildAnnotatedString {
    val lines = raw.trim().lines()
    lines.forEachIndexed { lineIdx, rawLine ->
        val trimmedStart = rawLine.trimStart()
        val headingMatch = Regex("^(#{1,3})\\s+(.*)").find(trimmedStart)

        when {
            !isUser && headingMatch != null -> {
                val level = headingMatch.groupValues[1].length
                val content = headingMatch.groupValues[2]
                val size = when (level) {
                    1 -> 17.sp
                    2 -> 16.sp
                    else -> 15.sp
                }
                val start = length
                appendInlineMarkdown(content, accentColor, codeBgColor, isUser)
                addStyle(
                    SpanStyle(fontWeight = FontWeight.Bold, fontSize = size, color = accentColor),
                    start = start,
                    end = length
                )
            }
            !isUser && (trimmedStart.startsWith("- ") || trimmedStart.startsWith("* ")) -> {
                val bulletStart = length
                append("•  ")
                addStyle(
                    SpanStyle(color = accentColor, fontWeight = FontWeight.Bold),
                    start = bulletStart,
                    end = length
                )
                appendInlineMarkdown(trimmedStart.drop(2), accentColor, codeBgColor, isUser)
            }
            else -> {
                val start = length
                appendInlineMarkdown(rawLine, accentColor, codeBgColor, isUser)
                if (start < length && isUser) {
                    addStyle(SpanStyle(color = textColor), start = start, end = length)
                }
            }
        }

        if (lineIdx < lines.lastIndex) {
            append("\n")
        }
    }
}

private fun AnnotatedString.Builder.appendInlineMarkdown(
    text: String,
    accentColor: Color,
    codeBgColor: Color,
    isUser: Boolean
) {
    var i = 0
    val n = text.length
    while (i < n) {
        when {
            // **bold**
            i + 1 < n && text[i] == '*' && text[i + 1] == '*' -> {
                val close = text.indexOf("**", startIndex = i + 2)
                if (close != -1 && close > i + 2) {
                    val start = length
                    append(text.substring(i + 2, close))
                    addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, length)
                    i = close + 2
                } else {
                    append(text[i])
                    i++
                }
            }
            // `inline code`
            text[i] == '`' -> {
                val close = text.indexOf('`', startIndex = i + 1)
                if (close != -1 && close > i + 1) {
                    val start = length
                    append(" ${text.substring(i + 1, close)} ")
                    addStyle(
                        SpanStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.5.sp,
                            color = if (isUser) Color.White else accentColor,
                            background = if (isUser) Color.White.copy(alpha = 0.2f) else codeBgColor
                        ),
                        start,
                        length
                    )
                    i = close + 1
                } else {
                    append(text[i])
                    i++
                }
            }
            // *italic*
            text[i] == '*' -> {
                val close = text.indexOf('*', startIndex = i + 1)
                if (close != -1 && close > i + 1 && !text[i + 1].isWhitespace()) {
                    val start = length
                    append(text.substring(i + 1, close))
                    addStyle(SpanStyle(fontStyle = FontStyle.Italic), start, length)
                    i = close + 1
                } else {
                    append(text[i])
                    i++
                }
            }
            else -> {
                append(text[i])
                i++
            }
        }
    }
}
