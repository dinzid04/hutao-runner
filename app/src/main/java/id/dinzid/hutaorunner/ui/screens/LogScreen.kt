package id.dinzid.hutaorunner.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.dinzid.hutaorunner.data.LogEntry
import id.dinzid.hutaorunner.data.LogFilter
import id.dinzid.hutaorunner.data.RunnerUiState
import id.dinzid.hutaorunner.ui.components.IosRowDivider
import id.dinzid.hutaorunner.ui.components.IosSegmentedControl
import id.dinzid.hutaorunner.ui.theme.LocalIosColors

@Composable
fun LogScreen(
    state: RunnerUiState,
    onFilterChange: (LogFilter) -> Unit,
    onClear: () -> Unit,
    onCommandChange: (String) -> Unit,
    onSubmitCommand: () -> Unit
) {
    val c = LocalIosColors.current
    val filtered = state.logs.filter { entry ->
        when (state.logFilter) {
            LogFilter.ALL -> true
            LogFilter.COMMAND -> entry.tag == "WA" || entry.text.startsWith(">")
            LogFilter.ERROR -> entry.tag == "Error"
        }
    }
    val listState = rememberLazyListState()

    LaunchedEffect(filtered.size) {
        if (filtered.isNotEmpty()) {
            listState.animateScrollToItem(filtered.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 92.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Log",
                fontSize = 31.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
                color = c.textPrimary
            )
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onClear() },
                contentAlignment = Alignment.CenterEnd
            ) {
                Text(
                    text = "Bersihkan",
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.accent
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        IosSegmentedControl(
            items = LogFilter.entries,
            selected = state.logFilter,
            labelOf = { it.label },
            onSelect = onFilterChange,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(16.dp),
            color = c.surface,
            border = BorderStroke(0.8.dp, c.hairline)
        ) {
            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (state.running) "Belum ada catatan aktivitas baru." else "Bot sedang berhenti.",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (state.running) {
                                "Log akan muncul otomatis saat bot menerima pesan atau menjalankan perintah."
                            } else {
                                "Jalankan bot dari tab Bot untuk mulai mencatat aktivitas."
                            },
                            fontSize = 13.5.sp,
                            color = c.textSecondary,
                            textAlign = TextAlign.Center,
                            lineHeight = 19.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(filtered, key = { _, it -> it.id }) { idx, entry ->
                        LogRowItem(entry)
                        if (idx < filtered.lastIndex) {
                            IosRowDivider()
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(24.dp),
                color = c.surface,
                border = BorderStroke(0.9.dp, c.hairline)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (state.commandInput.isEmpty()) {
                        Text(
                            text = "Ketik perintah (.ping, .menu)...",
                            fontSize = 14.5.sp,
                            color = c.textSecondary
                        )
                    }
                    BasicTextField(
                        value = state.commandInput,
                        onValueChange = onCommandChange,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { onSubmitCommand() }),
                        textStyle = TextStyle(color = c.textPrimary, fontSize = 14.5.sp),
                        cursorBrush = SolidColor(c.accent),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFC4252B))
                    .clickable(role = Role.Button) { onSubmitCommand() }
                    .semantics { contentDescription = "Kirim perintah" },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(18.dp)) {
                    val stroke = Stroke(width = 2.3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    drawLine(
                        color = Color.White,
                        start = Offset(size.width * 0.5f, size.height * 0.85f),
                        end = Offset(size.width * 0.5f, size.height * 0.18f),
                        strokeWidth = stroke.width,
                        cap = StrokeCap.Round
                    )
                    val arrow = Path().apply {
                        moveTo(size.width * 0.2f, size.height * 0.45f)
                        lineTo(size.width * 0.5f, size.height * 0.15f)
                        lineTo(size.width * 0.8f, size.height * 0.45f)
                    }
                    drawPath(path = arrow, color = Color.White, style = stroke)
                }
            }
        }
    }
}

@Composable
private fun LogRowItem(entry: LogEntry) {
    val c = LocalIosColors.current
    val (tagBg, tagFg) = when (entry.tag) {
        "Error" -> c.accentSoft to c.accent
        "WA" -> c.accentSoft to c.accent
        else -> c.statusGreenBg to c.statusGreen
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = entry.time,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                color = c.textSecondary
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(tagBg)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = entry.tag,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = tagFg
                )
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = entry.text,
            fontSize = 14.sp,
            color = c.textPrimary,
            lineHeight = 19.sp
        )
    }
}
