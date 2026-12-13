package id.dinzid.hutaorunner.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import id.dinzid.hutaorunner.ui.components.IosPillPrimaryButton
import id.dinzid.hutaorunner.ui.theme.LocalIosColors
import id.dinzid.hutaorunner.ui.utils.TerminalHighlighter

@Composable
fun CodeEditorScreen(
    editor: CodeEditorState,
    onContentChange: (String) -> Unit,
    onSave: () -> Unit,
    onSaveAndReload: () -> Unit,
    onBack: () -> Unit
) {
    val c = LocalIosColors.current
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
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 64.dp, minHeight = 40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onBack() },
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = "‹ Files",
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.accent
                )
            }

            Column(
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = editor.fileName,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = c.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${editor.relativePath} · ${editor.extension}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.5.sp,
                    color = c.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(15.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFFD92D34), Color(0xFFB51F25))))
                    .clickable(enabled = !editor.saving) { onSave() }
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Text(
                    text = if (editor.saving) "..." else "Simpan",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(18.dp),
            color = TerminalHighlighter.DefaultTermBg,
            border = BorderStroke(1.dp, TerminalHighlighter.TermBorder)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TerminalHighlighter.TermBarBg)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFF2A2416)) {
                            Text(
                                text = editor.extension.take(4),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFBBF24),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = if (editor.dirty) "Belum disimpan" else "Tersimpan",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = if (editor.dirty) Color(0xFFFBBF24) else Color(0xFF4ADE80)
                        )
                    }
                    Text(
                        text = "$lineCount baris · UTF-8",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.5.sp,
                        color = TerminalHighlighter.TermMuted
                    )
                }
                HorizontalDivider(thickness = 1.dp, color = TerminalHighlighter.TermBorder)

                Row(
                    modifier = Modifier
                        .fillMaxSize()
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
                        color = Color(0xFF4B5563),
                        textAlign = TextAlign.End,
                        modifier = Modifier
                            .width(42.dp)
                            .padding(end = 8.dp)
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height((lineCount * 19 + 40).dp)
                            .background(Color(0xFF1E2430))
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(hScroll)
                            .padding(horizontal = 10.dp)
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
                            cursorBrush = SolidColor(Color(0xFFFB7185)),
                            visualTransformation = visualTransform,
                            modifier = Modifier.defaultMinSize(minWidth = 320.dp, minHeight = 320.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val symbols = listOf(
                "{ }" to "{\n  \n}",
                "( )" to "()",
                "=>" to " => ",
                "' '" to "''",
                ";" to ";",
                "Tab" to "  ",
                "async" to "async ",
                "await" to "await "
            )
            symbols.forEach { (label, insert) ->
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onContentChange(editor.content + insert) },
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF1C222D),
                    border = BorderStroke(0.8.dp, Color(0xFF2D3646))
                ) {
                    Text(
                        text = label,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFE2E8F0),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        IosPillPrimaryButton(
            text = if (editor.saving) "Menyimpan..." else "Simpan & Muat Ulang Plugin",
            onClick = onSaveAndReload,
            enabled = !editor.saving,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
