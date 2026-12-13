package id.dinzid.hutaorunner.ui.utils

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

object TerminalHighlighter {

    val DefaultTermFg = Color(0xFFF1F5F9)
    val DefaultTermBg = Color(0xFF0E1117)
    val TermBarBg = Color(0xFF161B22)
    val TermBorder = Color(0xFF252B36)
    val TermMuted = Color(0xFF94A3B8)

    private val AnsiRegex = Regex("""\u001B\[([0-9;]*)m""")

    private val StandardColors = mapOf(
        30 to Color(0xFF64748B),
        31 to Color(0xFFFB7185),
        32 to Color(0xFF4ADE80),
        33 to Color(0xFFFBBF24),
        34 to Color(0xFF60A5FA),
        35 to Color(0xFFC084FC),
        36 to Color(0xFF38BDF8),
        37 to Color(0xFFF1F5F9),
        90 to Color(0xFF94A3B8),
        91 to Color(0xFFF43F5E),
        92 to Color(0xFF34D399),
        93 to Color(0xFFFDE047),
        94 to Color(0xFF93C5FD),
        95 to Color(0xFFD8B4FE),
        96 to Color(0xFF67E8F9),
        97 to Color(0xFFFFFFFF)
    )

    private val StandardBgColors = mapOf(
        40 to Color(0xFF1E293B),
        41 to Color(0xFF881337),
        42 to Color(0xFF14532D),
        43 to Color(0xFF78350F),
        44 to Color(0xFF1E3A8A),
        45 to Color(0xFF581C87),
        46 to Color(0xFF164E63),
        47 to Color(0xFF334155),
        100 to Color(0xFF334155),
        101 to Color(0xFFBE123C),
        102 to Color(0xFF15803D),
        103 to Color(0xFFA16207),
        104 to Color(0xFF1D4ED8),
        105 to Color(0xFF7E22CE),
        106 to Color(0xFF0E7490),
        107 to Color(0xFF475569)
    )

    private fun ansi256ToColor(code: Int): Color {
        if (code < 0 || code > 255) return DefaultTermFg
        if (code < 16) {
            val std = if (code < 8) 30 + code else 90 + (code - 8)
            return StandardColors[std] ?: DefaultTermFg
        }
        if (code >= 232) {
            val gray = 8 + (code - 232) * 10
            return Color(gray, gray, gray)
        }
        val idx = code - 16
        val r = idx / 36
        val g = (idx % 36) / 6
        val b = idx % 6
        val levels = intArrayOf(0, 95, 135, 175, 215, 255)
        return Color(levels[r], levels[g], levels[b])
    }

    fun parseAnsiLine(raw: String): AnnotatedString {
        if (!raw.contains('\u001B')) {
            return AnnotatedString(raw, SpanStyle(color = DefaultTermFg))
        }
        return buildAnnotatedString {
            var fg = DefaultTermFg
            var bg = Color.Unspecified
            var weight = FontWeight.Normal
            var style = FontStyle.Normal
            var cursor = 0

            for (match in AnsiRegex.findAll(raw)) {
                val start = match.range.first
                if (start > cursor) {
                    val segment = raw.substring(cursor, start)
                    pushStyle(SpanStyle(color = fg, background = bg, fontWeight = weight, fontStyle = style))
                    append(segment)
                    pop()
                }
                val paramsRaw = match.groupValues[1]
                val codes = if (paramsRaw.isEmpty()) listOf(0) else paramsRaw.split(';').mapNotNull { it.toIntOrNull() }
                var i = 0
                while (i < codes.size) {
                    when (val c = codes[i]) {
                        0 -> {
                            fg = DefaultTermFg
                            bg = Color.Unspecified
                            weight = FontWeight.Normal
                            style = FontStyle.Normal
                        }
                        1 -> weight = FontWeight.Bold
                        2 -> fg = fg.copy(alpha = 0.72f)
                        3 -> style = FontStyle.Italic
                        22 -> weight = FontWeight.Normal
                        23 -> style = FontStyle.Normal
                        39 -> fg = DefaultTermFg
                        49 -> bg = Color.Unspecified
                        38 -> {
                            if (i + 2 < codes.size && codes[i + 1] == 5) {
                                fg = ansi256ToColor(codes[i + 2])
                                i += 2
                            } else if (i + 4 < codes.size && codes[i + 1] == 2) {
                                fg = Color(
                                    codes[i + 2].coerceIn(0, 255),
                                    codes[i + 3].coerceIn(0, 255),
                                    codes[i + 4].coerceIn(0, 255)
                                )
                                i += 4
                            }
                        }
                        48 -> {
                            if (i + 2 < codes.size && codes[i + 1] == 5) {
                                bg = ansi256ToColor(codes[i + 2])
                                i += 2
                            } else if (i + 4 < codes.size && codes[i + 1] == 2) {
                                bg = Color(
                                    codes[i + 2].coerceIn(0, 255),
                                    codes[i + 3].coerceIn(0, 255),
                                    codes[i + 4].coerceIn(0, 255)
                                )
                                i += 4
                            }
                        }
                        else -> {
                            StandardColors[c]?.let { fg = it }
                            StandardBgColors[c]?.let { bg = it }
                        }
                    }
                    i++
                }
                cursor = match.range.last + 1
            }
            if (cursor < raw.length) {
                pushStyle(SpanStyle(color = fg, background = bg, fontWeight = weight, fontStyle = style))
                append(raw.substring(cursor))
                pop()
            }
        }
    }

    private val JsTokenRegex = Regex(
        """(`(?:\\.|[^`\\])*`|'(?:\\.|[^'\\])*'|"(?:\\.|[^"\\])*")|(\b(?:const|let|var|function|async|await|return|if|else|for|while|switch|case|break|continue|try|catch|finally|throw|new|class|extends|import|export|default|from|interface|type|typeof|instanceof|true|false|null|undefined|module|exports|require|global|process)\b)|(\b\d+(?:\.\d+)?\b)|(\b[A-Za-z_][A-Za-z0-9_]*(?=\s*\())"""
    )

    private val JsonTokenRegex = Regex(
        """("(?:\\.|[^"\\])*")(\s*:)?|(\b(?:true|false|null)\b)|(-?\b\d+(?:\.\d+)?\b)"""
    )

    fun highlightCode(source: String, extension: String): AnnotatedString {
        if (source.length > 80_000) {
            return AnnotatedString(source, SpanStyle(color = DefaultTermFg))
        }
        val ext = extension.uppercase()
        return buildAnnotatedString {
            append(source)
            addStyle(SpanStyle(color = DefaultTermFg), 0, source.length)
            if (ext == "JSON") {
                for (m in JsonTokenRegex.findAll(source)) {
                    val strGrp = m.groups[1]
                    val colonGrp = m.groups[2]
                    val boolGrp = m.groups[3]
                    val numGrp = m.groups[4]
                    when {
                        strGrp != null && colonGrp != null -> addStyle(SpanStyle(color = Color(0xFF38BDF8)), strGrp.range.first, strGrp.range.last + 1)
                        strGrp != null -> addStyle(SpanStyle(color = Color(0xFF4ADE80)), strGrp.range.first, strGrp.range.last + 1)
                        boolGrp != null -> addStyle(SpanStyle(color = Color(0xFFC084FC), fontWeight = FontWeight.SemiBold), boolGrp.range.first, boolGrp.range.last + 1)
                        numGrp != null -> addStyle(SpanStyle(color = Color(0xFFFBBF24)), numGrp.range.first, numGrp.range.last + 1)
                    }
                }
            } else {
                for (m in JsTokenRegex.findAll(source)) {
                    val strGrp = m.groups[1]
                    val kwGrp = m.groups[2]
                    val numGrp = m.groups[3]
                    val fnGrp = m.groups[4]
                    when {
                        strGrp != null -> addStyle(SpanStyle(color = Color(0xFF4ADE80)), strGrp.range.first, strGrp.range.last + 1)
                        kwGrp != null -> addStyle(SpanStyle(color = Color(0xFFC084FC), fontWeight = FontWeight.SemiBold), kwGrp.range.first, kwGrp.range.last + 1)
                        numGrp != null -> addStyle(SpanStyle(color = Color(0xFFFBBF24)), numGrp.range.first, numGrp.range.last + 1)
                        fnGrp != null -> addStyle(SpanStyle(color = Color(0xFF38BDF8)), fnGrp.range.first, fnGrp.range.last + 1)
                    }
                }
            }
        }
    }

    fun codeVisualTransformation(extension: String): VisualTransformation {
        return VisualTransformation { text ->
            TransformedText(highlightCode(text.text, extension), OffsetMapping.Identity)
        }
    }
}
