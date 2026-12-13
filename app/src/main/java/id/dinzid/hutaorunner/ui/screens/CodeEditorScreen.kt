package id.dinzid.hutaorunner.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.dinzid.hutaorunner.data.CodeEditorState
import id.dinzid.hutaorunner.ui.components.GitHubMarkdownView
import id.dinzid.hutaorunner.ui.theme.LocalIosColors
import id.dinzid.hutaorunner.ui.utils.TerminalHighlighter

@Composable
fun CodeEditorScreen(
    editor: CodeEditorState,
    onContentChange: (String) -> Unit,
    onToggleMarkdownPreview: () -> Unit,
    onSave: () -> Unit,
    onSaveAndReload: () -> Unit,
    onBack: () -> Unit
) {
    val c = LocalIosColors.current
    val isMarkdown = editor.extension == "MD" || editor.extension == "MARKDOWN"
    val isPreview = isMarkdown && editor.markdownPreview
    val isPluginFile = editor.relativePath.contains("plugins/") || editor.extension in listOf("JS", "TS", "MJS", "CJS")

    val topBg = if (isPreview) c.surface else TerminalHighlighter.TermBarBg
    val topFg = if (isPreview) c.textPrimary else TerminalHighlighter.DefaultTermFg
    val topMuted = if (isPreview) c.textSecondary else TerminalHighlighter.TermMuted
    val dividerColor = if (isPreview) c.divider else TerminalHighlighter.TermBorder

    val vScroll = rememberScrollState()
    val hScroll = rememberScrollState()
    val lineCount = remember(editor.content) {
        maxOf(1, editor.content.count { it == '\n' } + 1)
    }
    val visualTransform = remember(editor.extension) {
        TerminalHighlighter.codeVisualTransformation(editor.extension)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isPreview) c.canvas else TerminalHighlighter.DefaultTermBg)
            .navigationBarsPadding()
            .imePadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(topBg)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 40.dp, minHeight = 36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onBack() },
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = "‹",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Medium,
                    color = c.accent
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = editor.fileName,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = topFg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (editor.dirty) {
                        Text(
                            text = "●",
                            fontSize = 9.sp,
                            color = Color(0xFFE3B341)
                        )
                    }
                }
                Text(
                    text = "${editor.relativePath} · $lineCount baris",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.5.sp,
                    color = topMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isMarkdown) {
                    Text(
                        text = if (isPreview) "Kode" else "Pratinjau",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isPreview) c.accent else Color(0xFF58A6FF),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onToggleMarkdownPreview() }
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                    )
                }

                if (!isPreview) {
                    if (isPluginFile) {
                        Text(
                            text = "Reload",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF7EE787),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(enabled = !editor.saving) { onSaveAndReload() }
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                        )
                    }
                    Text(
                        text = if (editor.saving) "..." else "Simpan",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFF7B72),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(enabled = !editor.saving) { onSave() }
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                    )
                }
            }
        }

        HorizontalDivider(thickness = 0.9.dp, color = dividerColor)

        if (isPreview) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(c.surface)
                    .verticalScroll(vScroll)
            ) {
                GitHubMarkdownView(markdown = editor.content)
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(vScroll)
                    .padding(vertical = 10.dp)
            ) {
                val gutterText = remember(lineCount) {
                    (1..lineCount).joinToString("\n")
                }
                Text(
                    text = gutterText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 19.sp,
                    color = Color(0xFF484F58),
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .width(42.dp)
                        .padding(end = 10.dp)
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height((lineCount * 19 + 40).dp)
                        .background(Color(0xFF21262D))
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(hScroll)
                        .padding(horizontal = 12.dp)
                ) {
                    BasicTextField(
                        value = editor.content,
                        onValueChange = onContentChange,
                        textStyle = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            lineHeight = 19.sp,
                            color = TerminalHighlighter.DefaultTermFg
                        ),
                        cursorBrush = SolidColor(Color(0xFFFF7B72)),
                        visualTransformation = visualTransform,
                        modifier = Modifier.defaultMinSize(minWidth = 340.dp, minHeight = 420.dp)
                    )
                }
            }

            HorizontalDivider(thickness = 0.8.dp, color = TerminalHighlighter.TermBorder)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TerminalHighlighter.TermBarBg)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val symbols = listOf(
                    "Tab" to "  ",
                    "{ }" to "{\n  \n}",
                    "( )" to "()",
                    "[ ]" to "[]",
                    "=>" to " => ",
                    "//" to "// ",
                    "' '" to "''",
                    ";" to ";",
                    "async" to "async ",
                    "await" to "await "
                )
                symbols.forEach { (label, insert) ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onContentChange(editor.content + insert) }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TerminalHighlighter.DefaultTermFg
                        )
                    }
                }
            }
        }
    }
}
