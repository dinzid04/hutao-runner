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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.dinzid.hutaorunner.data.RunnerUiState
import id.dinzid.hutaorunner.ui.components.IosGroupedCard
import id.dinzid.hutaorunner.ui.components.IosRowDivider
import id.dinzid.hutaorunner.ui.theme.LocalIosColors

@Composable
fun SetupScreen(
    state: RunnerUiState,
    onBack: () -> Unit,
    onStartSetup: () -> Unit,
    onRequestBattery: () -> Unit,
    onFinishToBot: () -> Unit
) {
    val c = LocalIosColors.current
    val progress = state.setupProgress
    val allReady = state.scReady && state.depsReady

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 10.dp, bottom = 18.dp)
    ) {
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 64.dp, minHeight = 44.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable { onBack() },
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = "‹ Kembali",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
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
                fontSize = 31.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
                color = c.textPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Menyiapkan runtime lokal tanpa Termux dan tanpa npm install di perangkat.",
                fontSize = 14.5.sp,
                color = c.textSecondary,
                lineHeight = 20.sp
            )

            Spacer(modifier = Modifier.height(20.dp))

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
                            text = "Runtime Node.js 24 & FFmpeg",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Binary lokal Node.js 24 LTS ARM64 tertanam di aplikasi",
                            fontSize = 13.sp,
                            color = c.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (state.nodeReady && state.ffmpegReady) "Terpasang" else "Belum siap",
                        fontSize = 13.5.sp,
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
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary
                        )
                        Text(
                            text = when {
                                progress.running -> "Memproses"
                                allReady -> "Terpasang"
                                else -> "Belum diunduh"
                            },
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (allReady) c.statusGreen else c.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (progress.running) progress.stageText else if (allReady) "Arsip dependensi dan source code sudah siap." else "Ketuk tombol di bawah untuk mengunduh dan mengekstrak arsip siap pakai.",
                        fontSize = 13.sp,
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
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Cegah Android mematikan proses bot",
                            fontSize = 13.sp,
                            color = c.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    if (state.batteryIgnored) {
                        Text(
                            text = "Diizinkan",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.statusGreen
                        )
                    } else {
                        Surface(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 76.dp, minHeight = 44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onRequestBattery() },
                            shape = RoundedCornerShape(10.dp),
                            color = c.secondaryBtnBg,
                            border = BorderStroke(0.8.dp, c.hairline)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Izinkan",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = c.accent
                                )
                            }
                        }
                    }
                }
            }

            if (progress.errorText != null) {
                Spacer(modifier = Modifier.height(18.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = c.errorBg,
                    border = BorderStroke(1.dp, c.errorBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Unduhan arsip terputus",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = c.accent
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = progress.errorText,
                            fontSize = 13.5.sp,
                            color = c.textPrimary,
                            lineHeight = 19.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 104.dp, minHeight = 44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onStartSetup() },
                            shape = RoundedCornerShape(10.dp),
                            color = c.errorBtnBg,
                            border = BorderStroke(0.8.dp, c.errorBorder)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Coba Lagi",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = c.accent
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = {
                if (allReady && !progress.running) onFinishToBot() else onStartSetup()
            },
            enabled = !progress.running,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFC4252B),
                contentColor = Color.White,
                disabledContainerColor = Color(0xFFC4252B).copy(alpha = 0.55f),
                disabledContentColor = Color.White
            )
        ) {
            Text(
                text = when {
                    progress.running -> "Menyiapkan Runtime..."
                    allReady -> "Lanjutkan ke Tautan WA"
                    else -> "Unduh & Siapkan Runtime"
                },
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
