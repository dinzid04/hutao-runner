package id.dinzid.hutaorunner.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.dinzid.hutaorunner.R
import id.dinzid.hutaorunner.data.RunnerUiState
import id.dinzid.hutaorunner.ui.components.IosChevron
import id.dinzid.hutaorunner.ui.components.IosGroupedCard
import id.dinzid.hutaorunner.ui.components.IosPillPrimaryButton
import id.dinzid.hutaorunner.ui.components.IosPillSecondaryButton
import id.dinzid.hutaorunner.ui.components.IosRowDivider
import id.dinzid.hutaorunner.ui.components.IosSectionHeader
import id.dinzid.hutaorunner.ui.components.IosToggleSwitch
import id.dinzid.hutaorunner.ui.components.LiquidGlassActionRow
import id.dinzid.hutaorunner.ui.components.LiquidGlassDialog
import id.dinzid.hutaorunner.ui.components.LiquidGlassSurface
import id.dinzid.hutaorunner.ui.theme.LocalIosColors
import id.dinzid.hutaorunner.ui.utils.TerminalHighlighter

private val MENU_STYLE_LABELS = listOf(
    1 to "Style 1 · Clean List",
    2 to "Style 2 · Image Clean",
    3 to "Style 3 · Quick Reply",
    4 to "Style 4 · Document Card",
    5 to "Style 5 · Dual Select",
    6 to "Style 6 · Offer Banner",
    7 to "Style 7 · Location Card",
    8 to "Style 8 · Elsyaa Button",
    9 to "Style 9 · Nested Dual"
)

private fun formatUptime(sec: Int): String {
    if (sec <= 0) return "--"
    val h = sec / 3600
    val m = (sec % 3600) / 60
    val s = sec % 60
    return when {
        h > 0 -> "${h}j ${m}m"
        m > 0 -> "${m}m ${s}d"
        else -> "${s}d"
    }
}

@Composable
fun BotScreen(
    state: RunnerUiState,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onRestart: () -> Unit,
    onPhoneChange: (String) -> Unit,
    onRequestPairing: () -> Unit,
    onCopyPairing: () -> Unit,
    onUpdateSc: () -> Unit,
    onOpenSetup: () -> Unit,
    onOpenTerminal: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleAudioMenu: (Boolean) -> Unit,
    onToggleTelegram: (Boolean) -> Unit,
    onSelectMenuStyle: (Int) -> Unit
) {
    val c = LocalIosColors.current
    val readyToRun = state.isPanelMode || (state.scReady && state.depsReady)
    var showMenuStylePicker by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(top = 10.dp, bottom = 108.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "HuTao Runner",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.6).sp,
                    color = c.textPrimary
                )
                Text(
                    text = if (state.isPanelMode) "Mode Panel Pterodactyl" else "Runtime Lokal ARM64",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textSecondary
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val hasBootErr = state.bootError.isNotBlank()
                val pillBg = when {
                    hasBootErr -> c.errorBg
                    state.running -> c.statusGreenBg
                    else -> c.segmentTrack
                }
                val pillFg = when {
                    hasBootErr -> c.accent
                    state.running -> c.statusGreen
                    else -> c.textSecondary
                }
                val pillLabel = when {
                    hasBootErr -> "Error"
                    state.online -> "Online"
                    state.running -> "Aktif"
                    else -> "Berhenti"
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(pillBg)
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(pillFg)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = pillLabel,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = pillFg
                    )
                }

                LiquidGlassSurface(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable { onOpenSetup() },
                    shape = CircleShape,
                    elevation = 4.dp
                ) {
                    Text(
                        text = "↓",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.accent
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (state.bootError.isNotBlank()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenTerminal() },
                shape = RoundedCornerShape(18.dp),
                color = c.errorBg,
                border = BorderStroke(0.9.dp, c.errorBorder)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Bot gagal dimuat",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = c.accent
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = state.bootError.take(150),
                            fontSize = 12.5.sp,
                            color = c.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    IosChevron()
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        if (!readyToRun) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenSetup() },
                shape = RoundedCornerShape(18.dp),
                color = c.accentSoft,
                border = BorderStroke(0.9.dp, c.errorBorder)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Persiapan runtime belum selesai",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = c.accent
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Hubungkan Panel Pterodactyl atau unduh runtime lokal ARM64.",
                            fontSize = 12.5.sp,
                            color = c.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    IosChevron()
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(14.dp, RoundedCornerShape(26.dp), ambientColor = Color(0x448B1418), spotColor = Color(0x448B1418))
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xFF160B0E))
                .border(
                    width = 1.15.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.55f),
                            Color(0xFFFF8DA8).copy(alpha = 0.55f),
                            Color(0xFF7DD3FC).copy(alpha = 0.45f),
                            Color(0xFFFDE68A).copy(alpha = 0.50f)
                        )
                    ),
                    shape = RoundedCornerShape(26.dp)
                )
        ) {
            Image(
                painter = painterResource(id = R.drawable.hutao_banner_art),
                contentDescription = "HuTao Banner",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(238.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(238.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xEB14080B),
                                Color(0xC91A0A0E),
                                Color(0x6614080B)
                            )
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(238.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0xE614080B)
                            ),
                            startY = 260f
                        )
                    )
            )

            Image(
                painter = painterResource(id = R.drawable.hutao_mascot_full),
                contentDescription = "HuTao Full Body Mascot",
                contentScale = ContentScale.Fit,
                alignment = Alignment.BottomEnd,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .height(234.dp)
                    .width(154.dp)
                    .padding(top = 6.dp, end = 4.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth(0.66f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.hutao_bot_thumb),
                        contentDescription = "Bot Thumbnail",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.2.dp, Color.White.copy(alpha = 0.72f), RoundedCornerShape(14.dp))
                    )
                    Spacer(modifier = Modifier.width(11.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.botConfig.botName.ifBlank { "HuTao - MD" },
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val subtitle = buildString {
                            if (state.isPanelMode) {
                                append("Panel · ${state.panelServerName.ifBlank { state.panelConfig.serverId }}")
                            } else {
                                if (state.botNumber.isNotBlank()) {
                                    append("+${state.botNumber.trimStart('+')}")
                                    append(" · ")
                                }
                                append("Node ${state.nodeVersion.removePrefix("v").substringBefore(".")} LTS")
                            }
                        }
                        Text(
                            text = subtitle,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFFFD8DC),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(0.62f),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                            .border(0.7.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = state.version,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace,
                            color = Color.White
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                            .border(0.7.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = state.botConfig.ownerName.ifBlank { "DinzID" },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFFDE68A),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.64f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black.copy(alpha = 0.48f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(16.dp))
                        .padding(vertical = 9.dp, horizontal = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HeroTelemetryCell(
                            label = "RAM",
                            value = state.rssMb?.let { "${it}M" } ?: "--",
                            valueColor = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        Box(modifier = Modifier.width(1.dp).height(26.dp).background(Color.White.copy(alpha = 0.2f)))
                        HeroTelemetryCell(
                            label = "UPTIME",
                            value = if (state.running) formatUptime(state.uptimeSec) else "--",
                            valueColor = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        Box(modifier = Modifier.width(1.dp).height(26.dp).background(Color.White.copy(alpha = 0.2f)))
                        HeroTelemetryCell(
                            label = if (state.isPanelMode) "CPU" else "PLUGIN",
                            value = if (state.isPanelMode) {
                                String.format(java.util.Locale.US, "%.0f%%", state.panelCpuPercent)
                            } else if (state.pluginCount > 0) {
                                "${state.pluginCount}"
                            } else {
                                "--"
                            },
                            valueColor = Color(0xFF6EE7B7),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (c.isDark) Color(0xFF1C1C1E) else Color(0xFFFDFDFE))
                        .padding(12.dp)
                ) {
                    IosPillPrimaryButton(
                        text = if (state.running) "Hentikan Bot" else "Mulai Bot",
                        onClick = { if (state.running) onStop() else onStart() },
                        leadingDot = state.running,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(9.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IosPillSecondaryButton(
                            text = "Mulai Ulang",
                            onClick = onRestart,
                            modifier = Modifier.weight(1f)
                        )
                        IosPillSecondaryButton(
                            text = if (state.isPanelMode) "Update SC" else "Sync GitHub",
                            onClick = onUpdateSc,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        IosSectionHeader("Thumbnail Menu Script")

        IosGroupedCard(cornerRadius = 20) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenSettings() }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.hutao_bot_thumb),
                    contentDescription = "Thumbnail Menu",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(96.dp)
                        .height(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(0.8.dp, c.hairline, RoundedCornerShape(12.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.botConfig.botName.ifBlank { "HuTao - MD" },
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Foto menu & identitas bot aktif dari settings.js",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = c.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                IosChevron()
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
        IosSectionHeader("Tautkan WhatsApp")

        IosGroupedCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 50.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Nomor WA",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary
                )
                Spacer(modifier = Modifier.width(12.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                    if (state.phoneInput.isEmpty()) {
                        Text(
                            text = "628xxxxxxxxxx",
                            fontSize = 14.5.sp,
                            fontFamily = FontFamily.Monospace,
                            color = c.textSecondary
                        )
                    }
                    BasicTextField(
                        value = state.phoneInput,
                        onValueChange = onPhoneChange,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        textStyle = TextStyle(
                            color = c.textPrimary,
                            fontSize = 14.5.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.End
                        ),
                        cursorBrush = SolidColor(c.accent),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            IosRowDivider()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Kode Pairing",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = c.secondaryBtnBg,
                        border = BorderStroke(0.7.dp, c.hairline)
                    ) {
                        Text(
                            text = state.pairingCode.ifBlank { "XXXX-XXXX" },
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = if (state.pairingCode.isNotBlank()) c.textPrimary else c.textSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    val hasCode = state.pairingCode.isNotBlank()
                    LiquidGlassSurface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { if (hasCode) onCopyPairing() else onRequestPairing() },
                        shape = RoundedCornerShape(16.dp),
                        elevation = 3.dp,
                        warmAccent = true,
                        fillColors = if (c.isDark) listOf(Color(0xCC4A1F22), Color(0xB3341416)) else listOf(Color(0xF0FFF1F2), Color(0xE0FDE2E4))
                    ) {
                        Text(
                            text = if (hasCode) "Salin" else "Minta",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.accent,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
        IosSectionHeader("Kontrol Cepat")

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickSwitchTile(
                title = "Audio Menu",
                subtitle = if (state.botConfig.audioMenu) "VN otomatis" else "Nonaktif",
                checked = state.botConfig.audioMenu,
                onCheckedChange = onToggleAudioMenu,
                modifier = Modifier.weight(1f)
            )
            QuickSwitchTile(
                title = "Bot Telegram",
                subtitle = if (state.botConfig.telegramEnabled) "Unified aktif" else "Nonaktif",
                checked = state.botConfig.telegramEnabled,
                onCheckedChange = onToggleTelegram,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val styleLabel = MENU_STYLE_LABELS.firstOrNull { it.first == state.menuStyle }?.second ?: "Style ${state.menuStyle}"
            QuickActionTile(
                title = "Style Menu",
                value = "$styleLabel ›",
                valueColor = c.accent,
                onClick = { showMenuStylePicker = true },
                modifier = Modifier.weight(1f)
            )
            QuickActionTile(
                title = "Database",
                value = if (state.mongoConnected) "MongoDB Aktif ›" else "Lokal JSON ›",
                valueColor = if (state.mongoConnected) c.statusGreen else c.textSecondary,
                onClick = onOpenSettings,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "AKTIVITAS TERBARU",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.sp,
                color = c.textSecondary
            )
            Text(
                text = "Buka Terminal ›",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onOpenTerminal() }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable { onOpenTerminal() },
            shape = RoundedCornerShape(18.dp),
            color = TerminalHighlighter.DefaultTermBg,
            border = BorderStroke(1.dp, TerminalHighlighter.TermBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 13.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val preview = state.logs.takeLast(4)
                if (preview.isEmpty()) {
                    Text(
                        text = if (state.running) "Menunggu output dari server bot..." else "Bot berhenti. Tekan Mulai Bot untuk melihat output ANSI.",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.5.sp,
                        color = TerminalHighlighter.TermMuted
                    )
                } else {
                    preview.forEach { entry ->
                        val styled = remember(entry.id, entry.raw) {
                            TerminalHighlighter.parseAnsiLine(entry.raw)
                        }
                        Text(
                            text = styled,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (showMenuStylePicker) {
        LiquidGlassDialog(
            title = "Pilih Style Menu",
            subtitle = "Berlaku untuk tampilan .menu WhatsApp",
            onDismiss = { showMenuStylePicker = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MENU_STYLE_LABELS.forEach { (id, label) ->
                    val selected = id == state.menuStyle
                    LiquidGlassActionRow(
                        label = label,
                        detail = if (selected) "Aktif sekarang" else null,
                        accent = selected,
                        onClick = {
                            onSelectMenuStyle(id)
                            showMenuStylePicker = false
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            IosPillSecondaryButton(
                text = "Tutup",
                onClick = { showMenuStylePicker = false },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun HeroTelemetryCell(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.4.sp,
            color = Color(0xFFD4C4C7)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = valueColor,
            maxLines = 1
        )
    }
}

@Composable
private fun QuickSwitchTile(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalIosColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = c.surface,
        border = BorderStroke(0.8.dp, c.hairline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = c.textSecondary,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            IosToggleSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                contentDesc = title
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    value: String,
    valueColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalIosColors.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        color = c.surface,
        border = BorderStroke(0.8.dp, c.hairline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 12.dp)
        ) {
            Text(
                text = title,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.textPrimary,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = value,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
