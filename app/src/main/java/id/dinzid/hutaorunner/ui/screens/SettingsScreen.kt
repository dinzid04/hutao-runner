package id.dinzid.hutaorunner.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.dinzid.hutaorunner.data.BotConfig
import id.dinzid.hutaorunner.data.RunnerUiState
import id.dinzid.hutaorunner.data.ThemePreference
import id.dinzid.hutaorunner.ui.components.IosChevron
import id.dinzid.hutaorunner.ui.components.IosGroupedCard
import id.dinzid.hutaorunner.ui.components.IosRowDivider
import id.dinzid.hutaorunner.ui.components.IosSectionHeader
import id.dinzid.hutaorunner.ui.components.IosSegmentedControl
import id.dinzid.hutaorunner.ui.components.IosToggleSwitch
import id.dinzid.hutaorunner.ui.theme.LocalIosColors

@Composable
fun SettingsScreen(
    state: RunnerUiState,
    onConfigChange: ((BotConfig) -> BotConfig) -> Unit,
    onSaveConfig: () -> Unit,
    onThemeChange: (ThemePreference) -> Unit,
    onOpenSetup: () -> Unit,
    onUpdateSc: () -> Unit,
    onBackupSession: () -> Unit
) {
    val c = LocalIosColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 104.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Atur",
                fontSize = 31.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
                color = c.textPrimary
            )
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSaveConfig() },
                contentAlignment = Alignment.CenterEnd
            ) {
                Text(
                    text = "Simpan",
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.accent
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        IosSectionHeader("Identitas Bot")

        IosGroupedCard {
            EditableRow(
                label = "Nama Bot",
                value = state.botConfig.botName,
                placeholder = "HuTao-MD",
                onValueChange = { v -> onConfigChange { it.copy(botName = v) } }
            )
            IosRowDivider()
            EditableRow(
                label = "Nomor Owner",
                value = state.botConfig.ownerNumber,
                placeholder = "Masukkan nomor",
                keyboardType = KeyboardType.Phone,
                onValueChange = { v -> onConfigChange { it.copy(ownerNumber = v.filter { ch -> ch.isDigit() }) } }
            )
            IosRowDivider()
            EditableRow(
                label = "Prefix",
                value = state.botConfig.prefix,
                placeholder = ".",
                mono = true,
                onValueChange = { v -> onConfigChange { it.copy(prefix = v.take(2)) } }
            )
            IosRowDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Mode Publik",
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = c.textPrimary
                )
                IosToggleSwitch(
                    checked = state.botConfig.publicMode,
                    onCheckedChange = { on -> onConfigChange { it.copy(publicMode = on) } },
                    contentDesc = "Ubah mode publik bot"
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))
        IosSectionHeader("Tampilan")

        IosGroupedCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 58.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tema",
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = c.textPrimary
                )
                Spacer(modifier = Modifier.width(12.dp))
                IosSegmentedControl(
                    items = ThemePreference.entries,
                    selected = state.theme,
                    labelOf = { it.label },
                    onSelect = onThemeChange,
                    modifier = Modifier.width(204.dp),
                    compact = true
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))
        IosSectionHeader("Runtime Lokal ARM64")

        IosGroupedCard {
            DisclosureRow(
                label = "Node.js & FFmpeg",
                trailing = if (state.nodeReady && state.ffmpegReady) "Siap" else "Cek",
                trailingPositive = state.nodeReady && state.ffmpegReady,
                onClick = onOpenSetup
            )
            IosRowDivider()
            DisclosureRow(
                label = "Canvas & Sharp",
                trailing = if (state.canvasReady) "Pre-built ARM64" else "Bridge Android",
                trailingPositive = false,
                onClick = onOpenSetup
            )
            IosRowDivider()
            DisclosureRow(
                label = "Perbarui SC GitHub",
                trailing = "",
                trailingPositive = false,
                onClick = onUpdateSc
            )
            IosRowDivider()
            DisclosureRow(
                label = "Cadangkan Sesi WA",
                trailing = "",
                trailingPositive = false,
                onClick = onBackupSession
            )
        }
    }
}

@Composable
private fun EditableRow(
    label: String,
    value: String,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    mono: Boolean = false,
    onValueChange: (String) -> Unit
) {
    val c = LocalIosColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Medium,
            color = c.textPrimary
        )
        Spacer(modifier = Modifier.width(12.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    fontSize = 15.sp,
                    color = c.textSecondary
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                textStyle = TextStyle(
                    color = c.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = if (mono) FontWeight.Bold else FontWeight.Normal,
                    fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default,
                    textAlign = TextAlign.End
                ),
                cursorBrush = SolidColor(c.accent),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun DisclosureRow(
    label: String,
    trailing: String,
    trailingPositive: Boolean,
    onClick: () -> Unit
) {
    val c = LocalIosColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Medium,
            color = c.textPrimary
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (trailing.isNotEmpty()) {
                Text(
                    text = trailing,
                    fontSize = 14.sp,
                    fontWeight = if (trailingPositive) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (trailingPositive) c.statusGreen else c.textSecondary
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            IosChevron()
        }
    }
}
