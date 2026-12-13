package id.dinzid.hutaorunner.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.dinzid.hutaorunner.data.CodeEditorState
import id.dinzid.hutaorunner.ui.components.GitHubMarkdownView
import id.dinzid.hutaorunner.ui.components.LiquidGlassLoadingOverlay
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
    val focusManager = LocalFocusManager.current
    val isMarkdown = editor.extension == "MD" || editor.extension == "MARKDOWN"
    val isPreview = isMarkdown && editor.markdownPreview
    val isPluginFile = !editor.readOnly && (editor.relativePath.contains("plugins/") || editor.extension in listOf("JS", "TS", "MJS", "CJS"))

    val topBg = if (isPreview) c.surface else TerminalHighlighter.TermBarBg
    val topFg = if (isPreview) c.textPrimary else TerminalHighlighter.DefaultTermFg
    val topMuted = if (isPreview) c.textSecondary else TerminalHighlighter.TermMuted
    val dividerColor = if (isPreview) c.divider else TerminalHighlighter.TermBorder

    var fieldValue by remember(editor.relativePath) {
        mutableStateOf(TextFieldValue(editor.content, TextRange(0)))
    }
    LaunchedEffect(editor.content) {
        if (fieldValue.text != editor.content) {
            val pos = fieldValue.selection.start.coerceIn(0, editor.content.length)
            fieldValue = TextFieldValue(editor.content, TextRange(pos))
        }
    }

    val undoStack = remember(editor.relativePath) { mutableStateListOf<TextFieldValue>() }
    val redoStack = remember(editor.relativePath) { mutableStateListOf<TextFieldValue>() }
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    fun applyEdit(next: TextFieldValue, recordUndo: Boolean = true) {
        if (editor.readOnly) {
            fieldValue = fieldValue.copy(selection = next.selection)
            return
        }
        if (recordUndo && next.text != fieldValue.text) {
            undoStack.add(fieldValue)
            if (undoStack.size > 40) undoStack.removeAt(0)
            redoStack.clear()
        }
        fieldValue = next
        if (next.text != editor.content) {
            onContentChange(next.text)
        }
    }

    fun insertAtCursor(insert: String, cursorOffsetBack: Int = 0) {
        if (editor.readOnly) return
        val text = fieldValue.text
        val start = fieldValue.selection.min.coerceIn(0, text.length)
        val end = fieldValue.selection.max.coerceIn(0, text.length)
        val updated = text.substring(0, start) + insert + text.substring(end)
        val nextCursor = (start + insert.length - cursorOffsetBack).coerceIn(0, updated.length)
        applyEdit(TextFieldValue(updated, TextRange(nextCursor)))
    }

    fun moveCursorHorizontal(delta: Int) {
        val pos = (fieldValue.selection.end + delta).coerceIn(0, fieldValue.text.length)
        fieldValue = fieldValue.copy(selection = TextRange(pos))
    }

    fun moveCursorLineEdge(toEnd: Boolean) {
        val text = fieldValue.text
        val pos = fieldValue.selection.end.coerceIn(0, text.length)
        val nextPos = if (toEnd) {
            val nl = text.indexOf('\n', pos)
            if (nl == -1) text.length else nl
        } else {
            val nl = text.lastIndexOf('\n', (pos - 1).coerceAtLeast(0))
            if (nl == -1 || pos == 0) 0 else nl + 1
        }
        fieldValue = fieldValue.copy(selection = TextRange(nextPos))
    }

    fun moveCursorVertical(dir: Int) {
        val text = fieldValue.text
        val pos = fieldValue.selection.end.coerceIn(0, text.length)
        val lineStart = text.lastIndexOf('\n', (pos - 1).coerceAtLeast(0)).let { if (it == -1 || pos == 0) 0 else it + 1 }
        val col = pos - lineStart
        val target = if (dir < 0) {
            if (lineStart == 0) 0
            else {
                val prevEnd = lineStart - 1
                val prevStart = text.lastIndexOf('\n', (prevEnd - 1).coerceAtLeast(0)).let { if (it == -1 || prevEnd == 0) 0 else it + 1 }
                (prevStart + col).coerceAtMost(prevEnd)
            }
        } else {
            val lineEnd = text.indexOf('\n', pos)
            if (lineEnd == -1) text.length
            else {
                val nextStart = lineEnd + 1
                val nextEnd = text.indexOf('\n', nextStart).let { if (it == -1) text.length else it }
                (nextStart + col).coerceAtMost(nextEnd)
            }
        }
        fieldValue = fieldValue.copy(selection = TextRange(target.coerceIn(0, text.length)))
    }

    fun jumpNextMatch() {
        val q = searchQuery.trim()
        if (q.isEmpty()) return
        val text = fieldValue.text
        val from = (fieldValue.selection.end).coerceIn(0, text.length)
        var idx = text.indexOf(q, startIndex = from, ignoreCase = true)
        if (idx == -1) idx = text.indexOf(q, startIndex = 0, ignoreCase = true)
        if (idx >= 0) {
            fieldValue = fieldValue.copy(selection = TextRange(idx, idx + q.length))
        }
    }

    val vScroll = rememberScrollState()
    val hScroll = rememberScrollState()
    val lineCount = remember(fieldValue.text) {
        maxOf(1, fieldValue.text.count { it == '\n' } + 1)
    }
    val visualTransform = remember(editor.extension) {
        TerminalHighlighter.codeVisualTransformation(editor.extension)
    }

    Box(modifier = Modifier.fillMaxSize()) {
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
                        .defaultMinSize(minWidth = 38.dp, minHeight = 36.dp)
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
                        if (editor.readOnly) {
                            Text(
                                text = "ZIP",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF59E0B)
                            )
                        } else if (editor.dirty) {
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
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

                    if (!isPreview && !editor.readOnly) {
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

            if (showSearchBar && !isPreview) {
                HorizontalDivider(thickness = 0.8.dp, color = TerminalHighlighter.TermBorder)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF161B22))
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF0D1117))
                            .border(0.8.dp, Color(0xFF30363D), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text("Cari teks dalam kode...", fontSize = 12.5.sp, color = TerminalHighlighter.TermMuted)
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(color = TerminalHighlighter.DefaultTermFg, fontSize = 13.sp, fontFamily = FontFamily.Monospace),
                            cursorBrush = SolidColor(Color(0xFFFF7B72)),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    ExtraKeyChip("Cari", accent = true) { jumpNextMatch() }
                    ExtraKeyChip("×") {
                        showSearchBar = false
                        searchQuery = ""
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
                    GitHubMarkdownView(markdown = fieldValue.text)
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
                            value = fieldValue,
                            onValueChange = { applyEdit(it) },
                            readOnly = editor.readOnly,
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

                if (!editor.readOnly) {
                    HorizontalDivider(thickness = 0.8.dp, color = TerminalHighlighter.TermBorder)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(TerminalHighlighter.TermBarBg)
                            .padding(vertical = 5.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ExtraKeyChip("ESC") { focusManager.clearFocus() }
                            ExtraKeyChip("TAB") { insertAtCursor("  ") }
                            ExtraKeyChip("←") { moveCursorHorizontal(-1) }
                            ExtraKeyChip("↑") { moveCursorVertical(-1) }
                            ExtraKeyChip("↓") { moveCursorVertical(1) }
                            ExtraKeyChip("→") { moveCursorHorizontal(1) }
                            ExtraKeyChip("HOME") { moveCursorLineEdge(false) }
                            ExtraKeyChip("END") { moveCursorLineEdge(true) }
                            ExtraKeyChip("UNDO", enabled = undoStack.isNotEmpty()) {
                                if (undoStack.isNotEmpty()) {
                                    redoStack.add(fieldValue)
                                    val prev = undoStack.removeAt(undoStack.lastIndex)
                                    applyEdit(prev, recordUndo = false)
                                }
                            }
                            ExtraKeyChip("REDO", enabled = redoStack.isNotEmpty()) {
                                if (redoStack.isNotEmpty()) {
                                    undoStack.add(fieldValue)
                                    val nxt = redoStack.removeAt(redoStack.lastIndex)
                                    applyEdit(nxt, recordUndo = false)
                                }
                            }
                            ExtraKeyChip("CARI", accent = showSearchBar) { showSearchBar = !showSearchBar }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val pairs = listOf(
                                Triple("{ }", "{}", 1),
                                Triple("( )", "()", 1),
                                Triple("[ ]", "[]", 1),
                                Triple("< >", "<>", 1),
                                Triple("' '", "''", 1),
                                Triple("\" \"", "\"\"", 1),
                                Triple("` `", "``", 1),
                                Triple(";", ";", 0),
                                Triple(":", ":", 0),
                                Triple("=", " = ", 0),
                                Triple("=>", " => ", 0),
                                Triple("/", "/", 0),
                                Triple("\\", "\\", 0),
                                Triple("|", "|", 0),
                                Triple("&", "&", 0),
                                Triple("$", "$", 0),
                                Triple("!", "!", 0),
                                Triple("?", "?", 0),
                                Triple("_", "_", 0),
                                Triple("-", "-", 0),
                                Triple("+", "+", 0),
                                Triple("*", "*", 0),
                                Triple("//", "// ", 0),
                                Triple("const", "const ", 0),
                                Triple("async", "async ", 0),
                                Triple("await", "await ", 0),
                                Triple("return", "return ", 0)
                            )
                            pairs.forEach { (label, ins, back) ->
                                ExtraKeyChip(label) { insertAtCursor(ins, back) }
                            }
                        }
                    }
                }
            }
        }

        if (editor.saving) {
            LiquidGlassLoadingOverlay(message = "Menyimpan ${editor.fileName}...")
        }
    }
}

@Composable
private fun ExtraKeyChip(
    label: String,
    accent: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val bg = when {
        !enabled -> Color(0xFF14181F)
        accent -> Color(0xFF3A1D21)
        else -> Color(0xFF21262D)
    }
    val fg = when {
        !enabled -> Color(0xFF484F58)
        accent -> Color(0xFFFF7B72)
        else -> TerminalHighlighter.DefaultTermFg
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(bg)
            .border(0.7.dp, Color(0xFF30363D), RoundedCornerShape(7.dp))
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = fg
        )
    }
}
