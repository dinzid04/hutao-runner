package id.dinzid.hutaorunner.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.dinzid.hutaorunner.ui.theme.LocalIosColors

enum class RunnerTab(val label: String) {
    BOT("Bot"),
    LOG("Log"),
    ATUR("Atur")
}

@Composable
fun IosGroupedCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = LocalIosColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = c.surface,
        border = BorderStroke(0.8.dp, c.hairline)
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
fun IosSectionHeader(title: String, modifier: Modifier = Modifier) {
    val c = LocalIosColors.current
    Text(
        text = title.uppercase(),
        color = c.textSecondary,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier.padding(start = 14.dp, bottom = 8.dp, top = 4.dp)
    )
}

@Composable
fun IosRowDivider() {
    val c = LocalIosColors.current
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        thickness = 0.8.dp,
        color = c.divider
    )
}

@Composable
fun <T> IosSegmentedControl(
    items: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val c = LocalIosColors.current
    val trackHeight = if (compact) 34.dp else 38.dp
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(c.segmentTrack)
            .padding(3.dp)
            .height(trackHeight),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { item ->
            val active = item == selected
            val bg by animateColorAsState(
                targetValue = if (active) c.segmentActive else Color.Transparent,
                label = "segBg"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(trackHeight - 6.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(bg)
                    .clickable(role = Role.Tab) { onSelect(item) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = labelOf(item),
                    fontSize = if (compact) 12.5.sp else 13.5.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (active) c.textPrimary else c.textSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun IosToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    contentDesc: String
) {
    val c = LocalIosColors.current
    val trackColor by animateColorAsState(
        targetValue = if (checked) c.statusGreen else c.segmentTrack,
        label = "switchTrack"
    )
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 52.dp, minHeight = 44.dp)
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .semantics { contentDescription = contentDesc },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(50.dp)
                .height(30.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(trackColor)
                .padding(2.5.dp),
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .size(25.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}

@Composable
fun IosChevron(modifier: Modifier = Modifier) {
    val c = LocalIosColors.current
    Canvas(modifier = modifier.size(14.dp)) {
        val path = Path().apply {
            moveTo(size.width * 0.35f, size.height * 0.18f)
            lineTo(size.width * 0.72f, size.height * 0.5f)
            lineTo(size.width * 0.35f, size.height * 0.82f)
        }
        drawPath(
            path = path,
            color = c.textSecondary.copy(alpha = 0.7f),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun IosFloatingTabBar(
    current: RunnerTab,
    onSelect: (RunnerTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalIosColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            shape = RoundedCornerShape(30.dp),
            color = c.tabBarBg,
            shadowElevation = 6.dp,
            border = BorderStroke(0.8.dp, c.hairline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RunnerTab.entries.forEach { tab ->
                    val active = tab == current
                    val tint = if (active) c.accent else c.textSecondary
                    val pillColor = if (active) c.accent.copy(alpha = if (c.isDark) 0.16f else 0.10f) else Color.Transparent

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .clip(RoundedCornerShape(25.dp))
                            .background(pillColor)
                            .clickable(role = Role.Tab) { onSelect(tab) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        TabIcon(tab = tab, tint = tint, surfaceBg = c.surface)
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = tab.label,
                            fontSize = 11.5.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = tint
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TabIcon(tab: RunnerTab, tint: Color, surfaceBg: Color) {
    Canvas(modifier = Modifier.size(20.dp)) {
        val sw = 1.9.dp.toPx()
        when (tab) {
            RunnerTab.BOT -> {
                drawCircle(
                    color = tint,
                    radius = size.minDimension * 0.40f,
                    style = Stroke(width = sw)
                )
                drawLine(
                    color = tint,
                    start = Offset(size.width * 0.5f, size.height * 0.08f),
                    end = Offset(size.width * 0.5f, size.height * 0.48f),
                    strokeWidth = sw,
                    cap = StrokeCap.Round
                )
            }
            RunnerTab.LOG -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(size.width * 0.08f, size.height * 0.12f),
                    size = Size(size.width * 0.84f, size.height * 0.76f),
                    cornerRadius = CornerRadius(3.5.dp.toPx()),
                    style = Stroke(width = sw)
                )
                drawLine(
                    color = tint,
                    start = Offset(size.width * 0.28f, size.height * 0.40f),
                    end = Offset(size.width * 0.72f, size.height * 0.40f),
                    strokeWidth = sw * 0.9f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(size.width * 0.28f, size.height * 0.62f),
                    end = Offset(size.width * 0.58f, size.height * 0.62f),
                    strokeWidth = sw * 0.9f,
                    cap = StrokeCap.Round
                )
            }
            RunnerTab.ATUR -> {
                drawLine(
                    color = tint,
                    start = Offset(size.width * 0.10f, size.height * 0.30f),
                    end = Offset(size.width * 0.90f, size.height * 0.30f),
                    strokeWidth = sw,
                    cap = StrokeCap.Round
                )
                drawCircle(color = surfaceBg, radius = 3.dp.toPx(), center = Offset(size.width * 0.34f, size.height * 0.30f))
                drawCircle(color = tint, radius = 3.dp.toPx(), center = Offset(size.width * 0.34f, size.height * 0.30f), style = Stroke(width = sw))
                drawLine(
                    color = tint,
                    start = Offset(size.width * 0.10f, size.height * 0.70f),
                    end = Offset(size.width * 0.90f, size.height * 0.70f),
                    strokeWidth = sw,
                    cap = StrokeCap.Round
                )
                drawCircle(color = surfaceBg, radius = 3.dp.toPx(), center = Offset(size.width * 0.68f, size.height * 0.70f))
                drawCircle(color = tint, radius = 3.dp.toPx(), center = Offset(size.width * 0.68f, size.height * 0.70f), style = Stroke(width = sw))
            }
        }
    }
}
