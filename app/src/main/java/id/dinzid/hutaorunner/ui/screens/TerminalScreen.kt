package id.dinzid.hutaorunner.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.dinzid.hutaorunner.data.LogFilter
import id.dinzid.hutaorunner.data.RunnerUiState
import id.dinzid.hutaorunner.ui.components.IosSegmentedControl
import id.dinzid.hutaorunner.ui.theme.LocalIosColors
import id.dinzid.hutaorunner.ui.utils.TerminalHighlighter

@Composable
fun TerminalScreen(
    state: RunnerUiState,
    onFilterChange: (LogFilter) -> Unit,
    onCopyLogs: () -> Unit,
    onClear: () -> Unit,
    onCommandChange: (String) -> Unit,
    onSubmitCommand: () -> Unit
) {
    val c = LocalIosColors.current
    val filtered = remember(state.logs, state.logFilter) {
        when (state.logFilter) {
            LogFilter.ALL -> state.logs
            LogFilter.WA -> state.logs.filter { it.tag == "WA" || it.text.trimStart().startsWith(">") }
            LogFilter.ERROR -> state.logs.filter { it.tag == "Error" }
        }
    }
    val listState = rememberLazyListState()
    val horizontalScrollState = rememberScrollState()

    LaunchedEffect(filtered.size) {
        if (filtered.isNotEmpty()) {
            listState.scrollToItem(filtered.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .padding(top = 10.dp, bottom = 92.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Terminal",
                fontSize = 29.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.6).sp,
                color = c.textPrimary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onCopyLogs() },
                    shape = RoundedCornerShape(14.dp),
                    color = c.surface,
                    border = BorderStroke(0.8.dp, c.hairline)
                ) {
                    Text(
                        text = "Salin",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                    )
                }
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onClear() },
                    shape = RoundedCornerShape(14.dp),
                    color = c.accentSoft
                ) {
                    Text(
                        text = "Hapus",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.accent,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        IosSegmentedControl(
            items = LogFilter.entries,
            selected = state.logFilter,
            labelOf = { it.label },
            onSelect = onFilterChange,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(20.dp),
            color = TerminalHighlighter.DefaultTermBg,
            border = BorderStroke(1.dp, TerminalHighlighter.TermBorder)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TerminalHighlighter.TermBarBg)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(Color(0xFFFF5F56)))
                        Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(Color(0xFFFFBD2E)))
                        Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(Color(0xFF27C93F)))
                    }
                    Text(
                        text = "node ${state.nodeVersion} · hutao-md",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TerminalHighlighter.TermMuted
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF21262D)
                    ) {
                        Text(
                            text = "ANSI",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF38BDF8),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = TerminalHighlighter.TermBorder)

                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (state.running) "Menunggu output terminal..." else "Terminal kosong",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = TerminalHighlighter.DefaultTermFg
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (state.running) {
                                    "Output ANSI berwarna dari Node.js 24 akan tampil utuh di sini."
                                } else {
                                    "Jalankan bot di tab Bot untuk melihat log langsung."
                                },
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.5.sp,
                                color = TerminalHighlighter.TermMuted
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .horizontalScroll(horizontalScrollState)
                    ) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            items(filtered, key = { it.id }) { entry ->
                                val annotated = remember(entry.id, entry.raw) {
                                    TerminalHighlighter.parseAnsiLine(entry.raw)
                                }
                                Text(
                                    text = annotated,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp),
                shape = RoundedCornerShape(23.dp),
                color = c.surface,
                border = BorderStroke(0.9.dp, c.hairline)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (state.commandInput.isEmpty()) {
                        Text(
                            text = "Ketik perintah (.ping, .menu)...",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            color = c.textSecondary
                        )
                    }
                    BasicTextField(
                        value = state.commandInput,
                        onValueChange = onCommandChange,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { onSubmitCommand() }),
                        textStyle = TextStyle(
                            color = c.textPrimary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.5.sp
                        ),
                        cursorBrush = SolidColor(c.accent),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(Color(0xFFD92D34), Color(0xFFB51F25))))
                    .clickable { onSubmitCommand() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "↑",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}
