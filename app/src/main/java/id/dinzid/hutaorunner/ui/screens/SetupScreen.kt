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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.dinzid.hutaorunner.data.PanelConfig
import id.dinzid.hutaorunner.data.RunnerUiState
import id.dinzid.hutaorunner.data.RuntimeMode
import id.dinzid.hutaorunner.ui.components.IosGroupedCard
import id.dinzid.hutaorunner.ui.components.IosPillPrimaryButton
import id.dinzid.hutaorunner.ui.components.IosPillSecondaryButton
import id.dinzid.hutaorunner.ui.components.IosRowDivider
import id.dinzid.hutaorunner.ui.components.IosSectionHeader
import id.dinzid.hutaorunner.ui.components.IosSegmentedControl
import id.dinzid.hutaorunner.ui.theme.LocalIosColors

@Composable
fun SetupScreen(
    state: RunnerUiState,
    onBack: () -> Unit,
    onStartSetup: () -> Unit,
    onRequestBattery: () -> Unit,
    onUpdatePanelConfig: ((PanelConfig) -> PanelConfig) -> Unit,
    onConnectPanel: () -> Unit,
    onSwitchToLocal: () -> Unit,
    onFinishToBot: () -> Unit
) {
    val c = LocalIosColors.current
    val progress = state.setupProgress
    val allLocalReady = state.scReady && state.depsReady
    var selectedMode by remember(state.panelConfig.mode) { mutableStateOf(state.panelConfig.mode) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp)
            .padding(top = 10.dp, bottom = 18.dp)
    ) {
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 64.dp, minHeight = 40.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable { onBack() },
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = "‹ Kembali",
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.accent
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = "Persiapan",
                fontSize = 29.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.6).sp,
                color = c.textPrimary
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = "Pilih menjalankan bot langsung di HP (Node.js 24 lokal) atau menghubungkan langsung ke Panel Pterodactyl Anda.",
                fontSize = 13.5.sp,
                color = c.textSecondary,
                lineHeight = 19.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            IosSegmentedControl(
                items = RuntimeMode.entries,
                selected = selectedMode,
                labelOf = { it.label },
                onSelect = { selectedMode = it },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (selectedMode == RuntimeMode.PANEL) {
                IosSectionHeader("Koneksi Panel Pterodactyl")
                IosGroupedCard {
                    PanelInputRow(
                        label = "Domain Panel",
                        value = state.panelConfig.panelUrl,
                        placeholder = "https://panel.domain.com"
                    ) { v -> onUpdatePanelConfig { it.copy(panelUrl = v) } }
                    IosRowDivider()
                    PanelInputRow(
                        label = "Client API Key",
                        value = state.panelConfig.apiKey,
                        placeholder = "ptlc_xxxxxxxxxxxx"
                    ) { v -> onUpdatePanelConfig { it.copy(apiKey = v) } }
                    IosRowDivider()
                    PanelInputRow(
                        label = "Server ID",
                        value = state.panelConfig.serverId,
                        placeholder = "0fd8c1b0"
                    ) { v -> onUpdatePanelConfig { it.copy(serverId = v) } }
                }

                Spacer(modifier = Modifier.height(12.dp))

                IosGroupedCard {
                    Column(modifier = Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = "Keuntungan Mode Panel",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = c.textPrimary
                        )
                        Text(
                            text = "• Tidak menjalankan proses latar belakang di HP (hemat baterai & RAM).\n• Terminal, File Manager, Code Editor, dan settings.js langsung membaca SC dari panel Anda tanpa unduh ulang dari GitHub.\n• Kapan saja bisa kembali ke Mode Lokal.",
                            fontSize = 12.5.sp,
                            color = c.textSecondary,
                            lineHeight = 18.sp
                        )
                        if (state.isPanelMode && state.panelConnected) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Terhubung aktif ke server: ${state.panelServerName.ifBlank { state.panelConfig.serverId }}",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = c.statusGreen
                            )
                        }
                    }
                }
            } else {
                IosGroupedCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Runtime Node.js 24, FFmpeg & Caller",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = c.textPrimary
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Binary ARM64 lokal tertanam langsung di APK",
                                fontSize = 12.5.sp,
                                color = c.textSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (state.nodeReady && state.ffmpegReady) "Terpasang" else "Belum siap",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (state.nodeReady && state.ffmpegReady) c.statusGreen else c.accent
                        )
                    }

                    IosRowDivider()

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Bundle Modul ARM64 & SC",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = c.textPrimary
                            )
                            Text(
                                text = when {
                                    progress.running -> "Memproses"
                                    allLocalReady -> "Terpasang"
                                    else -> "Belum diunduh"
                                },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (allLocalReady) c.statusGreen else c.textSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (progress.running) progress.stageText else if (allLocalReady) "Arsip dependensi dan source code sudah siap." else "Ketuk tombol di bawah untuk mengunduh dan mengekstrak arsip siap pakai.",
                            fontSize = 12.5.sp,
                            color = c.textSecondary
                        )
                        if (progress.running || progress.fraction > 0f) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(c.divider)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progress.fraction.coerceIn(0.05f, 1f))
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(c.accent)
                                )
                            }
                        }
                    }

                    IosRowDivider()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Layanan Latar Belakang",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = c.textPrimary
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Cegah Android mematikan proses bot lokal",
                                fontSize = 12.5.sp,
                                color = c.textSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        if (state.batteryIgnored) {
                            Text(
                                text = "Diizinkan",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = c.statusGreen
                            )
                        } else {
                            IosPillSecondaryButton(
                                text = "Izinkan",
                                accentText = true,
                                onClick = onRequestBattery
                            )
                        }
                    }
                }

                if (progress.errorText != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = c.errorBg,
                        border = BorderStroke(1.dp, c.errorBorder)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Unduhan arsip terputus",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = c.accent
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = progress.errorText,
                                fontSize = 13.sp,
                                color = c.textPrimary
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            IosPillSecondaryButton(
                                text = "Coba Lagi",
                                accentText = true,
                                onClick = onStartSetup
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (selectedMode == RuntimeMode.PANEL) {
            IosPillPrimaryButton(
                text = if (state.panelConnecting) "Menghubungkan ke Panel..." else "Hubungkan & Pakai Panel",
                enabled = !state.panelConnecting,
                onClick = onConnectPanel,
                modifier = Modifier.fillMaxWidth()
            )
            if (state.isPanelMode) {
                Spacer(modifier = Modifier.height(8.dp))
                IosPillSecondaryButton(
                    text = "Kembali ke Mode Lokal HP",
                    onClick = {
                        onSwitchToLocal()
                        selectedMode = RuntimeMode.LOCAL
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            IosPillPrimaryButton(
                text = when {
                    progress.running -> "Menyiapkan Runtime..."
                    allLocalReady && state.isPanelMode -> "Aktifkan Mode Lokal HP"
                    allLocalReady -> "Lanjutkan ke Halaman Bot"
                    else -> "Unduh & Siapkan Runtime"
                },
                enabled = !progress.running,
                onClick = {
                    if (allLocalReady && state.isPanelMode) {
                        onSwitchToLocal()
                        onFinishToBot()
                    } else if (allLocalReady) {
                        onFinishToBot()
                    } else {
                        onStartSetup()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun PanelInputRow(
    label: String,
    value: String,
    placeholder: String,
    onChange: (String) -> Unit
) {
    val c = LocalIosColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Medium,
            color = c.textPrimary
        )
        Spacer(modifier = Modifier.width(12.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    fontSize = 13.sp,
                    fontFamily = FontFamily.Monospace,
                    color = c.textSecondary
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = c.textPrimary,
                    fontSize = 13.sp,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.End
                ),
                cursorBrush = SolidColor(c.accent),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
