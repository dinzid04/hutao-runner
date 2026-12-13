package id.dinzid.hutaorunner.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.dinzid.hutaorunner.data.RunnerUiState
import id.dinzid.hutaorunner.ui.components.IosChevron
import id.dinzid.hutaorunner.ui.components.IosGroupedCard
import id.dinzid.hutaorunner.ui.components.IosPillPrimaryButton
import id.dinzid.hutaorunner.ui.components.IosPillSecondaryButton
import id.dinzid.hutaorunner.ui.components.IosRowDivider
import id.dinzid.hutaorunner.ui.components.IosSectionHeader
import id.dinzid.hutaorunner.ui.components.IosToggleSwitch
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
            .padding(top = 10.dp, bottom = 104.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "HuTao Runner",
                fontSize = 29.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.6).sp,
                color = c.textPrimary
            )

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
                        .clip(RoundedCornerShape(14.dp))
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
                        fontWeight = FontWeight.Bold,
                        color = pillFg
                    )
                }

                Surface(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable { onOpenSetup() },
                    shape = CircleShape,
                    color = c.surface,
                    border = BorderStroke(0.8.dp, c.hairline)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "↓",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = c.accent
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (state.bootError.isNotBlank()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenTerminal() },
                shape = RoundedCornerShape(16.dp),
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
                shape = RoundedCornerShape(16.dp),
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
                            text = "Unduh source code dan bundel modul ARM64 siap pakai.",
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

        IosGroupedCard(cornerRadius = 22) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val initials = state.botConfig.botName
                        .split(" ", "-")
                        .filter { it.isNotBlank() }
                        .take(2)
                        .joinToString("") { it.first().uppercase() }
                        .ifBlank { "HT" }
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFFD92D34), Color(0xFFB51F25)))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.botConfig.botName.ifBlank { "HuTao - MD" },
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = c.textPrimary,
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
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = c.textSecondary,
                            maxLines = 1
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = c.secondaryBtnBg,
                        border = BorderStroke(0.7.dp, c.hairline)
                    ) {
                        Text(
                            text = state.version,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = c.textPrimary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = c.secondaryBtnBg,
                    border = BorderStroke(0.7.dp, c.divider)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TelemetryCell(
                            label = "MEMORI",
                            value = state.rssMb?.let { "$it MB" } ?: "-- MB",
                            valueColor = c.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Box(modifier = Modifier.width(1.dp).height(30.dp).background(c.divider))
                        TelemetryCell(
                            label = "UPTIME",
                            value = if (state.running) formatUptime(state.uptimeSec) else "--",
                            valueColor = c.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Box(modifier = Modifier.width(1.dp).height(30.dp).background(c.divider))
                        TelemetryCell(
                            label = if (state.isPanelMode) "CPU" else "PLUGIN",
                            value = if (state.isPanelMode) {
                                String.format(java.util.Locale.US, "%.1f%%", state.panelCpuPercent)
                            } else if (state.pluginCount > 0) {
                                "${state.pluginCount} aktif"
                            } else {
                                "--"
                            },
                            valueColor = if (state.isPanelMode || state.pluginCount > 0) c.statusGreen else c.textSecondary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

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
                        text = "↻ Mulai Ulang",
                        onClick = onRestart,
                        modifier = Modifier.weight(1f)
                    )
                    IosPillSecondaryButton(
                        text = if (state.isPanelMode) "↓ Update SC" else "↓ Sync GitHub",
                        onClick = onUpdateSc,
                        modifier = Modifier.weight(1f)
                    )
                }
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
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { if (hasCode) onCopyPairing() else onRequestPairing() },
                        shape = RoundedCornerShape(14.dp),
                        color = c.accentSoft
                    ) {
                        Text(
                            text = if (hasCode) "Salin" else "Minta",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = c.accent,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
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
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                color = c.textSecondary
            )
            Text(
                text = "Buka Terminal ›",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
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
                .clip(RoundedCornerShape(16.dp))
                .clickable { onOpenTerminal() },
            shape = RoundedCornerShape(16.dp),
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
                        text = if (state.running) "Menunggu output dari Node.js 24..." else "Bot berhenti. Tekan Mulai Bot untuk melihat output ANSI.",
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
        AlertDialog(
            onDismissRequest = { showMenuStylePicker = false },
            title = { Text("Pilih Style Menu", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MENU_STYLE_LABELS.forEach { (id, label) ->
                        val selected = id == state.menuStyle
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onSelectMenuStyle(id)
                                    showMenuStylePicker = false
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) c.accentSoft else c.secondaryBtnBg,
                            border = BorderStroke(0.8.dp, if (selected) c.accent else c.hairline)
                        ) {
                            Text(
                                text = label,
                                fontSize = 14.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) c.accent else c.textPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMenuStylePicker = false }) {
                    Text("Tutup", color = c.accent, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}

@Composable
private fun TelemetryCell(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val c = LocalIosColors.current
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.4.sp,
            color = c.textSecondary
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            fontSize = 14.5.sp,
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
        shape = RoundedCornerShape(16.dp),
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
                    fontWeight = FontWeight.Bold,
                    color = c.textPrimary,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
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
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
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
                fontWeight = FontWeight.Bold,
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
