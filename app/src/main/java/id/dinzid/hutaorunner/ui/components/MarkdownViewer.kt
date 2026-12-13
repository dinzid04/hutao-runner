package id.dinzid.hutaorunner.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.dinzid.hutaorunner.ui.theme.LocalIosColors
import id.dinzid.hutaorunner.ui.utils.TerminalHighlighter

private sealed class MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock()
    data class CodeBlock(val lang: String, val code: String) : MdBlock()
    data class Quote(val text: String) : MdBlock()
    data class Bullet(val marker: String, val text: String) : MdBlock()
    data class Table(val headers: List<String>, val rows: List<List<String>>) : MdBlock()
    data object Divider : MdBlock()
    data class Paragraph(val text: String) : MdBlock()
}

private fun parseMarkdownBlocks(source: String): List<MdBlock> {
    val lines = source.replace("\r\n", "\n").split("\n")
    val out = mutableListOf<MdBlock>()
    var i = 0
    while (i < lines.size) {
        val raw = lines[i]
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            i++
            continue
        }
        if (trimmed.startsWith("```")) {
            val lang = trimmed.removePrefix("```").trim().ifBlank { "JS" }
            val buf = StringBuilder()
            i++
            while (i < lines.size && !lines[i].trim().startsWith("```")) {
                if (buf.isNotEmpty()) buf.append('\n')
                buf.append(lines[i])
                i++
            }
            if (i < lines.size) i++
            out.add(MdBlock.CodeBlock(lang, buf.toString()))
            continue
        }
        val headingMatch = Regex("""^(#{1,6})\s+(.+)$""").find(trimmed)
        if (headingMatch != null) {
            out.add(MdBlock.Heading(headingMatch.groupValues[1].length, headingMatch.groupValues[2].trim()))
            i++
            continue
        }
        if (Regex("""^([-*_])\1{2,}$""").matches(trimmed)) {
            out.add(MdBlock.Divider)
            i++
            continue
        }
        if (trimmed.startsWith("|") && i + 1 < lines.size && lines[i + 1].trim().contains("---")) {
            val headers = trimmed.trim('|').split("|").map { it.trim() }
            i += 2
            val rows = mutableListOf<List<String>>()
            while (i < lines.size && lines[i].trim().startsWith("|")) {
                rows.add(lines[i].trim().trim('|').split("|").map { it.trim() })
                i++
            }
            out.add(MdBlock.Table(headers, rows))
            continue
        }
        if (trimmed.startsWith(">")) {
            val qBuf = StringBuilder()
            while (i < lines.size && lines[i].trim().startsWith(">")) {
                if (qBuf.isNotEmpty()) qBuf.append('\n')
                qBuf.append(lines[i].trim().removePrefix(">").trim())
                i++
            }
            out.add(MdBlock.Quote(qBuf.toString()))
            continue
        }
        val bulletMatch = Regex("""^([-*+])\s+(.+)$""").find(trimmed)
        if (bulletMatch != null) {
            out.add(MdBlock.Bullet("•", bulletMatch.groupValues[2].trim()))
            i++
            continue
        }
        val numMatch = Regex("""^(\d+\.)\s+(.+)$""").find(trimmed)
        if (numMatch != null) {
            out.add(MdBlock.Bullet(numMatch.groupValues[1], numMatch.groupValues[2].trim()))
            i++
            continue
        }
        val pBuf = StringBuilder()
        while (i < lines.size) {
            val t = lines[i].trim()
            if (t.isEmpty() || t.startsWith("#") || t.startsWith("```") || t.startsWith(">") ||
                Regex("""^([-*+]|\d+\.)\s+""").containsMatchIn(t) ||
                Regex("""^([-*_])\1{2,}$""").matches(t)
            ) {
                break
            }
            if (pBuf.isNotEmpty()) pBuf.append(' ')
            pBuf.append(t)
            i++
        }
        if (pBuf.isNotEmpty()) {
            out.add(MdBlock.Paragraph(pBuf.toString()))
        }
    }
    return out
}

private val InlineMdRegex = Regex(
    """(`[^`]+`)|(\*\*[^*]+\*\*|__[^_]+__)|(\*[^*\n]+\*|_[^_\n]+_)|(\[([^\]]+)\]\(([^)]+)\))"""
)

private fun renderInlineMarkdown(
    text: String,
    codeBg: Color,
    codeFg: Color,
    linkFg: Color
): AnnotatedString {
    return buildAnnotatedString {
        var cursor = 0
        for (m in InlineMdRegex.findAll(text)) {
            if (m.range.first > cursor) {
                append(text.substring(cursor, m.range.first))
            }
            val codeGrp = m.groups[1]
            val boldGrp = m.groups[2]
            val italicGrp = m.groups[3]
            val linkLabel = m.groups[5]
            when {
                codeGrp != null -> {
                    val inner = codeGrp.value.removeSurrounding("`")
                    pushStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = codeBg, color = codeFg, fontSize = 12.5.sp))
                    append(" $inner ")
                    pop()
                }
                boldGrp != null -> {
                    val inner = boldGrp.value.drop(2).dropLast(2)
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                    append(inner)
                    pop()
                }
                italicGrp != null -> {
                    val inner = italicGrp.value.drop(1).dropLast(1)
                    pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                    append(inner)
                    pop()
                }
                linkLabel != null -> {
                    pushStyle(SpanStyle(color = linkFg, fontWeight = FontWeight.Medium))
                    append(linkLabel.value)
                    pop()
                }
            }
            cursor = m.range.last + 1
        }
        if (cursor < text.length) {
            append(text.substring(cursor))
        }
    }
}

@Composable
fun GitHubMarkdownView(
    markdown: String,
    modifier: Modifier = Modifier
) {
    val c = LocalIosColors.current
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }
    val inlineCodeBg = if (c.isDark) Color(0xFF21262D) else Color(0xFFEBEDF0)
    val inlineCodeFg = if (c.isDark) Color(0xFFFF7B72) else Color(0xFFC4252B)
    val linkFg = if (c.isDark) Color(0xFF58A6FF) else Color(0xFF0969DA)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        blocks.forEach { block ->
            when (block) {
                is MdBlock.Heading -> {
                    val size = when (block.level) {
                        1 -> 23.sp
                        2 -> 19.sp
                        3 -> 16.5.sp
                        else -> 15.sp
                    }
                    Column {
                        Spacer(modifier = Modifier.height(if (block.level <= 2) 6.dp else 2.dp))
                        Text(
                            text = renderInlineMarkdown(block.text, inlineCodeBg, inlineCodeFg, linkFg),
                            fontSize = size,
                            fontWeight = FontWeight.Bold,
                            color = c.textPrimary,
                            lineHeight = (size.value + 6f).sp
                        )
                        if (block.level <= 2) {
                            Spacer(modifier = Modifier.height(6.dp))
                            HorizontalDivider(thickness = 0.9.dp, color = c.divider)
                        }
                    }
                }
                is MdBlock.Paragraph -> {
                    Text(
                        text = renderInlineMarkdown(block.text, inlineCodeBg, inlineCodeFg, linkFg),
                        fontSize = 14.5.sp,
                        lineHeight = 22.sp,
                        color = c.textPrimary
                    )
                }
                is MdBlock.Bullet -> {
                    Row(modifier = Modifier.fillMaxWidth().padding(start = 6.dp)) {
                        Text(
                            text = block.marker,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = c.textSecondary,
                            modifier = Modifier.width(22.dp)
                        )
                        Text(
                            text = renderInlineMarkdown(block.text, inlineCodeBg, inlineCodeFg, linkFg),
                            fontSize = 14.5.sp,
                            lineHeight = 21.sp,
                            color = c.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                is MdBlock.Quote -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (c.isDark) Color(0xFF161B22) else Color(0xFFF6F8FA))
                            .padding(vertical = 8.dp, horizontal = 10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(22.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(c.accent)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = renderInlineMarkdown(block.text, inlineCodeBg, inlineCodeFg, linkFg),
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = c.textSecondary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                is MdBlock.CodeBlock -> {
                    val highlighted = remember(block.code, block.lang) {
                        TerminalHighlighter.highlightCode(block.code, block.lang)
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = TerminalHighlighter.DefaultTermBg,
                        border = BorderStroke(0.8.dp, TerminalHighlighter.TermBorder)
                    ) {
                        Column {
                            Text(
                                text = block.lang.uppercase(),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = TerminalHighlighter.TermMuted,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(TerminalHighlighter.TermBarBg)
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = highlighted,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
                is MdBlock.Table -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = c.surface,
                        border = BorderStroke(0.8.dp, c.divider)
                    ) {
                        Column(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            Row(
                                modifier = Modifier
                                    .background(c.secondaryBtnBg)
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                block.headers.forEach { h ->
                                    Text(
                                        text = h,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = c.textPrimary,
                                        modifier = Modifier.width(120.dp)
                                    )
                                }
                            }
                            block.rows.forEach { row ->
                                HorizontalDivider(thickness = 0.7.dp, color = c.divider)
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    row.forEach { cell ->
                                        Text(
                                            text = renderInlineMarkdown(cell, inlineCodeBg, inlineCodeFg, linkFg),
                                            fontSize = 12.5.sp,
                                            color = c.textPrimary,
                                            modifier = Modifier.width(120.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                MdBlock.Divider -> {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        thickness = 1.dp,
                        color = c.divider
                    )
                }
            }
        }
    }
}
