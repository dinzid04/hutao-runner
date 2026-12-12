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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.dinzid.hutaorunner.data.RunnerUiState
import id.dinzid.hutaorunner.ui.components.IosChevron
import id.dinzid.hutaorunner.ui.components.IosGroupedCard
import id.dinzid.hutaorunner.ui.components.IosRowDivider
import id.dinzid.hutaorunner.ui.components.IosSectionHeader
import id.dinzid.hutaorunner.ui.theme.LocalIosColors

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
    onOpenLogs: () -> Unit
) {
    val c = LocalIosColors.current
    val readyToRun = state.scReady && state.depsReady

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
                text = "HuTao Runner",
                fontSize = 31.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
                color = c.textPrimary
            )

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
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = pillFg
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (state.bootError.isNotBlank()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenLogs() },
                shape = RoundedCornerShape(16.dp),
                color = c.errorBg,
                border = BorderStroke(0.8.dp, c.errorBorder)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Bot gagal dimuat",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = c.accent
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = state.bootError.take(160),
                            fontSize = 13.sp,
                            color = c.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    IosChevron()
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        if (!readyToRun) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenSetup() },
                shape = RoundedCornerShape(16.dp),
                color = c.accentSoft,
                border = BorderStroke(0.8.dp, c.errorBorder)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Persiapan runtime belum selesai",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = c.accent
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Unduh source code dan arsip dependensi ARM64 tanpa Termux.",
                            fontSize = 13.sp,
                            color = c.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    IosChevron()
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        IosGroupedCard {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = state.botConfig.botName.ifBlank { "HuTao-MD" },
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = c.textPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                val sub = buildString {
                    append("Lokal ARM64  •  ")
                    append(state.version)
                    if (state.botNumber.isNotBlank()) {
                        append("  •  ")
                        append(state.botNumber)
                    }
                }
                Text(
                    text = sub,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = c.textSecondary
                )
            }

            IosRowDivider()
            KeyValueRow(
                label = "Runtime",
                value = if (state.ffmpegReady) "Node.js 24 & FFmpeg" else "Node.js 24 ARM64",
                mono = false
            )
            IosRowDivider()
            KeyValueRow(
                label = "Memori",
                value = state.rssMb?.let { "$it MB" } ?: "-- MB",
                mono = true
            )
            IosRowDivider()
            KeyValueRow(
                label = "Aktif Sejak",
                value = if (state.running) state.startedAt else "--:--",
                mono = true
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { if (state.running) onStop() else onStart() },
                    modifier = Modifier
                        .weight(1.45f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFC4252B),
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = if (state.running) "Hentikan Bot" else "Mulai Bot",
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onRestart() },
                    shape = RoundedCornerShape(12.dp),
                    color = c.secondaryBtnBg,
                    border = BorderStroke(0.8.dp, c.hairline)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Mulai Ulang",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))
        IosSectionHeader("Tautkan WhatsApp")

        IosGroupedCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Nomor WA",
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = c.textPrimary
                )
                Spacer(modifier = Modifier.width(12.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                    if (state.phoneInput.isEmpty()) {
                        Text(
                            text = "628xxxxxxxxxx",
                            fontSize = 15.sp,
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
                            fontSize = 15.sp,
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
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = c.textPrimary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = state.pairingCode.ifBlank { "XXXX-XXXX" },
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = if (state.pairingCode.isNotBlank()) c.textPrimary else c.textSecondary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    val actionLabel = if (state.pairingCode.isNotBlank()) "Salin" else "Minta"
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                if (state.pairingCode.isNotBlank()) onCopyPairing() else onRequestPairing()
                            },
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Text(
                            text = actionLabel,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.accent
                        )
                    }
                }
            }
        }

        Text(
            text = "Isi nomor WhatsApp lalu ketuk Mulai Bot atau Minta untuk menerima kode tautan 8 digit secara otomatis.",
            fontSize = 13.sp,
            color = c.textSecondary,
            lineHeight = 18.sp,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        )

        Spacer(modifier = Modifier.height(6.dp))

        IosGroupedCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .clickable { onUpdateSc() }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Perbarui SC dari GitHub",
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = c.textPrimary
                )
                IosChevron()
            }
        }
    }
}

@Composable
private fun KeyValueRow(label: String, value: String, mono: Boolean) {
    val c = LocalIosColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 44.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Medium,
            color = c.textPrimary
        )
        Text(
            text = value,
            fontSize = if (mono) 14.sp else 15.sp,
            fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default,
            color = c.textSecondary
        )
    }
}
