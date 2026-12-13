package id.dinzid.hutaorunner.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Brush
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
    TERMINAL("Terminal"),
    FILES("Files"),
    ATUR("Atur")
}

@Composable
fun IosGroupedCard(
    modifier: Modifier = Modifier,
    cornerRadius: Int = 18,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = LocalIosColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(cornerRadius.dp),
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
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.5.sp,
        modifier = modifier.padding(start = 14.dp, bottom = 8.dp, top = 4.dp)
    )
}

@Composable
fun IosRowDivider(startPadding: Int = 16) {
    val c = LocalIosColors.current
    HorizontalDivider(
        modifier = Modifier.padding(start = startPadding.dp, end = 16.dp),
        thickness = 0.8.dp,
        color = c.divider
    )
}

@Composable
fun IosPillPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingDot: Boolean = false
) {
    val brush = Brush.verticalGradient(
        colors = listOf(Color(0xFFD92D34), Color(0xFFB51F25))
    )
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(if (enabled) brush else Brush.linearGradient(listOf(Color(0xFFC4252B).copy(alpha = 0.45f), Color(0xFFC4252B).copy(alpha = 0.45f))))
            .clickable(enabled = enabled, role = Role.Button) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 18.dp)
        ) {
            if (leadingDot) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(RoundedCornerShape(2.5.dp))
                        .background(Color.White)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
fun IosPillSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentText: Boolean = false
) {
    val c = LocalIosColors.current
    Surface(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(role = Role.Button) { onClick() },
        shape = RoundedCornerShape(20.dp),
        color = if (accentText) c.accentSoft else c.secondaryBtnBg,
        border = BorderStroke(0.9.dp, if (accentText) c.errorBorder else c.hairline)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
            Text(
                text = text,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (accentText) c.accent else c.textPrimary,
                maxLines = 1
            )
        }
    }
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
            .clip(RoundedCornerShape(11.dp))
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
                    .clip(RoundedCornerShape(8.5.dp))
                    .background(bg)
                    .clickable(role = Role.Tab) { onSelect(item) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = labelOf(item),
                    fontSize = if (compact) 12.sp else 13.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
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
        targetValue = if (checked) Color(0xFF34C759) else c.segmentTrack,
        label = "switchTrack"
    )
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .semantics { contentDescription = contentDesc },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(46.dp)
                .height(27.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(trackColor)
                .padding(2.5.dp),
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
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
            color = c.textSecondary.copy(alpha = 0.65f),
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
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp),
            shape = RoundedCornerShape(31.dp),
            color = c.tabBarBg,
            shadowElevation = 8.dp,
            border = BorderStroke(0.9.dp, c.hairline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RunnerTab.entries.forEach { tab ->
                    val active = tab == current
                    val tint = if (active) c.accent else c.textSecondary
                    val pillColor = if (active) c.accent.copy(alpha = if (c.isDark) 0.18f else 0.11f) else Color.Transparent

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
                            fontSize = 11.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = tint,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TabIcon(tab: RunnerTab, tint: Color, surfaceBg: Color) {
    Canvas(modifier = Modifier.size(19.dp)) {
        val sw = 1.85.dp.toPx()
        when (tab) {
            RunnerTab.BOT -> {
                drawArc(
                    color = tint,
                    startAngle = -55f,
                    sweepAngle = 290f,
                    useCenter = false,
                    topLeft = Offset(size.width * 0.14f, size.height * 0.16f),
                    size = Size(size.width * 0.72f, size.height * 0.72f),
                    style = Stroke(width = sw, cap = StrokeCap.Round)
                )
                drawLine(
                    color = tint,
                    start = Offset(size.width * 0.5f, size.height * 0.08f),
                    end = Offset(size.width * 0.5f, size.height * 0.48f),
                    strokeWidth = sw,
                    cap = StrokeCap.Round
                )
            }
            RunnerTab.TERMINAL -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(size.width * 0.06f, size.height * 0.14f),
                    size = Size(size.width * 0.88f, size.height * 0.72f),
                    cornerRadius = CornerRadius(3.5.dp.toPx()),
                    style = Stroke(width = sw)
                )
                val chevron = Path().apply {
                    moveTo(size.width * 0.26f, size.height * 0.36f)
                    lineTo(size.width * 0.44f, size.height * 0.50f)
                    lineTo(size.width * 0.26f, size.height * 0.64f)
                }
                drawPath(
                    path = chevron,
                    color = tint,
                    style = Stroke(width = sw * 0.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawLine(
                    color = tint,
                    start = Offset(size.width * 0.50f, size.height * 0.64f),
                    end = Offset(size.width * 0.74f, size.height * 0.64f),
                    strokeWidth = sw * 0.9f,
                    cap = StrokeCap.Round
                )
            }
            RunnerTab.FILES -> {
                val folder = Path().apply {
                    moveTo(size.width * 0.08f, size.height * 0.28f)
                    lineTo(size.width * 0.08f, size.height * 0.78f)
                    lineTo(size.width * 0.92f, size.height * 0.78f)
                    lineTo(size.width * 0.92f, size.height * 0.32f)
                    lineTo(size.width * 0.48f, size.height * 0.32f)
                    lineTo(size.width * 0.38f, size.height * 0.20f)
                    lineTo(size.width * 0.08f, size.height * 0.20f)
                    close()
                }
                drawPath(
                    path = folder,
                    color = tint,
                    style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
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
                drawCircle(color = surfaceBg, radius = 2.8.dp.toPx(), center = Offset(size.width * 0.34f, size.height * 0.30f))
                drawCircle(color = tint, radius = 2.8.dp.toPx(), center = Offset(size.width * 0.34f, size.height * 0.30f), style = Stroke(width = sw))
                drawLine(
                    color = tint,
                    start = Offset(size.width * 0.10f, size.height * 0.70f),
                    end = Offset(size.width * 0.90f, size.height * 0.70f),
                    strokeWidth = sw,
                    cap = StrokeCap.Round
                )
                drawCircle(color = surfaceBg, radius = 2.8.dp.toPx(), center = Offset(size.width * 0.68f, size.height * 0.70f))
                drawCircle(color = tint, radius = 2.8.dp.toPx(), center = Offset(size.width * 0.68f, size.height * 0.70f), style = Stroke(width = sw))
            }
        }
    }
}
