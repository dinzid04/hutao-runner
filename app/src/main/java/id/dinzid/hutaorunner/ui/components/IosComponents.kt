package id.dinzid.hutaorunner.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import id.dinzid.hutaorunner.ui.theme.LocalIosColors

enum class RunnerTab(val label: String) {
    BOT("Bot"),
    TERMINAL("Terminal"),
    FILES("Files"),
    ATUR("Atur")
}

private fun prismaticRimBrush(isDark: Boolean, warmAccent: Boolean = false): Brush {
    val alpha = if (isDark) 0.72f else 0.88f
    return if (warmAccent) {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFFFFFFFF).copy(alpha = 0.82f),
                Color(0xFFFFB7C5).copy(alpha = alpha),
                Color(0xFF7DD3FC).copy(alpha = alpha * 0.85f),
                Color(0xFFD8B4FE).copy(alpha = alpha * 0.80f),
                Color(0xFFFDE68A).copy(alpha = alpha * 0.85f),
                Color(0xFFFFFFFF).copy(alpha = 0.75f)
            ),
            start = Offset(0f, 0f),
            end = Offset(720f, 320f)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFFFFFFFF).copy(alpha = if (isDark) 0.58f else 0.96f),
                Color(0xFF7DD3FC).copy(alpha = alpha * 0.82f),
                Color(0xFFC4B5FD).copy(alpha = alpha * 0.78f),
                Color(0xFFFDA4AF).copy(alpha = alpha * 0.82f),
                Color(0xFFFDE68A).copy(alpha = alpha * 0.72f),
                Color(0xFFFFFFFF).copy(alpha = if (isDark) 0.45f else 0.90f)
            ),
            start = Offset(0f, 0f),
            end = Offset(760f, 280f)
        )
    }
}

@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    elevation: Dp = 10.dp,
    warmAccent: Boolean = false,
    fillColors: List<Color>? = null,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    val c = LocalIosColors.current
    val baseFill = fillColors ?: listOf(c.glassFillTop, c.glassFillBottom)
    val rim = prismaticRimBrush(isDark = c.isDark, warmAccent = warmAccent)
    val specularTop = if (warmAccent) {
        Color.White.copy(alpha = 0.34f)
    } else if (c.isDark) {
        Color.White.copy(alpha = 0.16f)
    } else {
        Color.White.copy(alpha = 0.72f)
    }
    val innerBottomGlow = if (warmAccent) {
        Color(0xFFFF9FB0).copy(alpha = 0.24f)
    } else if (c.isDark) {
        Color(0xFF7DD3FC).copy(alpha = 0.10f)
    } else {
        Color(0xFF93C5FD).copy(alpha = 0.14f)
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = if (warmAccent) Color(0x55C4252B) else Color(0x33000000),
                spotColor = if (warmAccent) Color(0x55C4252B) else Color(0x33000000)
            )
            .clip(shape)
            .background(Brush.verticalGradient(baseFill))
            .drawWithContent {
                drawContent()
                val h = size.height
                val w = size.width
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(specularTop, Color.Transparent),
                        startY = 0f,
                        endY = h * 0.46f
                    ),
                    size = Size(w, h * 0.46f)
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, innerBottomGlow),
                        startY = h * 0.68f,
                        endY = h
                    ),
                    topLeft = Offset(0f, h * 0.68f),
                    size = Size(w, h * 0.32f)
                )
            }
            .border(width = 1.25.dp, brush = rim, shape = shape),
        contentAlignment = contentAlignment,
        content = content
    )
}

@Composable
fun IosGroupedCard(
    modifier: Modifier = Modifier,
    cornerRadius: Int = 20,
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
        fontWeight = FontWeight.SemiBold,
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
    val shape = RoundedCornerShape(25.dp)
    val fill = if (enabled) {
        listOf(Color(0xFFE83A41), Color(0xFFB71B22))
    } else {
        listOf(Color(0xFFC4252B).copy(alpha = 0.45f), Color(0xFF9F191F).copy(alpha = 0.45f))
    }
    LiquidGlassSurface(
        modifier = modifier
            .height(50.dp)
            .clip(shape)
            .clickable(enabled = enabled, role = Role.Button) { onClick() },
        shape = shape,
        elevation = if (enabled) 10.dp else 0.dp,
        warmAccent = true,
        fillColors = fill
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
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.White)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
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
    val shape = RoundedCornerShape(22.dp)
    val fill = when {
        accentText && c.isDark -> listOf(Color(0xCC4A1F22), Color(0xB3341416))
        accentText -> listOf(Color(0xE8FFF0F1), Color(0xD9FDE2E4))
        c.isDark -> listOf(Color(0xCC34343B), Color(0xBF222227))
        else -> listOf(Color(0xF0FFFFFF), Color(0xD9EDF0F7))
    }
    LiquidGlassSurface(
        modifier = modifier
            .height(43.dp)
            .clip(shape)
            .clickable(role = Role.Button) { onClick() },
        shape = shape,
        elevation = 5.dp,
        warmAccent = accentText,
        fillColors = fill
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
            Text(
                text = text,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (accentText) c.accent else c.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun LiquidGlassDialog(
    title: String,
    subtitle: String? = null,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = LocalIosColors.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (c.isDark) 0.56f else 0.34f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onDismiss() }
                .padding(horizontal = 22.dp),
            contentAlignment = Alignment.Center
        ) {
            LiquidGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { },
                shape = RoundedCornerShape(28.dp),
                elevation = 20.dp,
                fillColors = listOf(c.glassModalBg, if (c.isDark) Color(0xE0141418) else Color(0xE6EEF1F8)),
                contentAlignment = Alignment.TopStart
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 20.dp)
                ) {
                    Text(
                        text = title,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = subtitle,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = c.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    content()
                }
            }
        }
    }
}

@Composable
fun LiquidGlassActionRow(
    label: String,
    detail: String? = null,
    destructive: Boolean = false,
    accent: Boolean = false,
    onClick: () -> Unit
) {
    val c = LocalIosColors.current
    val shape = RoundedCornerShape(15.dp)
    val bg = when {
        destructive -> if (c.isDark) Color(0x4D7F1D1D) else Color(0xCCFFE4E6)
        accent -> if (c.isDark) Color(0x3D1D4ED8) else Color(0xCCE0F2FE)
        else -> if (c.isDark) Color(0x40FFFFFF) else Color(0xB8FFFFFF)
    }
    val border = when {
        destructive -> c.accent.copy(alpha = 0.45f)
        accent -> Color(0xFF0A84FF).copy(alpha = 0.40f)
        else -> if (c.isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.85f)
    }
    val fg = when {
        destructive -> c.accent
        accent -> Color(0xFF0A84FF)
        else -> c.textPrimary
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg)
            .border(0.9.dp, border, shape)
            .clickable { onClick() }
            .padding(horizontal = 15.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!detail.isNullOrBlank()) {
                Text(
                    text = detail,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = c.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        IosChevron()
    }
}

@Composable
fun LiquidGlassLoadingOverlay(
    message: String,
    modifier: Modifier = Modifier
) {
    val c = LocalIosColors.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (c.isDark) 0.45f else 0.22f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { },
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassSurface(
            modifier = Modifier.padding(horizontal = 36.dp),
            shape = RoundedCornerShape(24.dp),
            elevation = 16.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.6.dp,
                    color = c.accent
                )
                Text(
                    text = message,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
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
            .clip(RoundedCornerShape(12.dp))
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
                    .clip(RoundedCornerShape(9.dp))
                    .background(bg)
                    .clickable(role = Role.Tab) { onSelect(item) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = labelOf(item),
                    fontSize = if (compact) 12.sp else 13.sp,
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
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            shape = RoundedCornerShape(32.dp),
            elevation = 14.dp,
            fillColors = if (c.isDark) {
                listOf(Color(0xD92B2B32), Color(0xCC16161B))
            } else {
                listOf(Color(0xE8FFFFFF), Color(0xD4EDF1F8))
            }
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
                    val pillShape = RoundedCornerShape(26.dp)

                    val tabModifier = if (active) {
                        Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(pillShape)
                            .background(
                                Brush.verticalGradient(
                                    if (c.isDark) {
                                        listOf(Color(0x52FF6B6E), Color(0x28C4252B))
                                    } else {
                                        listOf(Color(0x2EFF5A60), Color(0x1AC4252B))
                                    }
                                )
                            )
                            .border(
                                width = 1.dp,
                                brush = prismaticRimBrush(c.isDark, warmAccent = true),
                                shape = pillShape
                            )
                            .clickable(role = Role.Tab) { onSelect(tab) }
                    } else {
                        Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(pillShape)
                            .clickable(role = Role.Tab) { onSelect(tab) }
                    }

                    Column(
                        modifier = tabModifier,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        TabIcon(tab = tab, tint = tint, surfaceBg = c.surface)
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = tab.label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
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
