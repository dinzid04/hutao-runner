package id.dinzid.hutaorunner.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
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
import id.dinzid.hutaorunner.data.BotConfig
import id.dinzid.hutaorunner.data.PteroServerConfig
import id.dinzid.hutaorunner.data.RunnerUiState
import id.dinzid.hutaorunner.data.ThemePreference
import id.dinzid.hutaorunner.ui.components.IosChevron
import id.dinzid.hutaorunner.ui.components.IosGroupedCard
import id.dinzid.hutaorunner.ui.components.IosRowDivider
import id.dinzid.hutaorunner.ui.components.IosSectionHeader
import id.dinzid.hutaorunner.ui.components.IosSegmentedControl
import id.dinzid.hutaorunner.ui.components.IosToggleSwitch
import id.dinzid.hutaorunner.ui.theme.LocalIosColors

private enum class SettingsSubDialog {
    NONE, MEDIA_URLS, PAYMENT, PPOB, QRIS_PG, NOKOS, TELEGRAM, PTERO, API_KEYS, MESS_TEMPLATES
}

@Composable
fun SettingsScreen(
    state: RunnerUiState,
    onConfigChange: ((BotConfig) -> BotConfig) -> Unit,
    onSaveConfig: () -> Unit,
    onThemeChange: (ThemePreference) -> Unit,
    onOpenSetup: () -> Unit,
    onOpenRawSettings: () -> Unit,
    onBackupSession: () -> Unit
) {
    val c = LocalIosColors.current
    val cfg = state.botConfig
    var activeDialog by remember { mutableStateOf(SettingsSubDialog.NONE) }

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
            Text(
                text = "Atur",
                fontSize = 29.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.6).sp,
                color = c.textPrimary
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFFD92D34), Color(0xFFB51F25))))
                    .clickable { onSaveConfig() }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Simpan",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        IosSectionHeader("Identitas Bot & Owner (settings.js)")

        IosGroupedCard {
            InlineTextRow("Nama Bot", cfg.botName, "HuTao - MD") { v -> onConfigChange { it.copy(botName = v) } }
            IosRowDivider()
            InlineTextRow("Nama Owner", cfg.ownerName, "DinzID") { v -> onConfigChange { it.copy(ownerName = v) } }
            IosRowDivider()
            InlineTextRow("Nomor Owner", cfg.ownerNumber, "628xxxxxxxxxx", KeyboardType.Phone, mono = true) { v ->
                onConfigChange { it.copy(ownerNumber = v.filter { ch -> ch.isDigit() }.take(16)) }
            }
            IosRowDivider()
            InlineTextRow("Pack Stiker", cfg.packName, "HuTao - MD") { v -> onConfigChange { it.copy(packName = v) } }
            IosRowDivider()
            InlineTextRow("Banner ASCII", cfg.asciiName, "HuTao - MD") { v -> onConfigChange { it.copy(asciiName = v) } }
            IosRowDivider()
            InlineTextRow("Font ASCII", cfg.asciiFont, "ANSI Shadow") { v -> onConfigChange { it.copy(asciiFont = v) } }
        }

        Spacer(modifier = Modifier.height(18.dp))
        IosSectionHeader("Koneksi & Database")

        IosGroupedCard {
            SwitchRow("Pairing Code Otomatis", cfg.pairingCodeEnabled) { v ->
                onConfigChange { it.copy(pairingCodeEnabled = v) }
            }
            IosRowDivider()
            InlineTextRow("Kode Custom (8 digit)", cfg.customPairing, "12345678", mono = true) { v ->
                onConfigChange { it.copy(customPairing = v.take(8)) }
            }
            IosRowDivider()
            SwitchRow("Android RVO Spoof", cfg.androidRvoSpoof) { v ->
                onConfigChange { it.copy(androidRvoSpoof = v) }
            }
            IosRowDivider()
            InlineTextRow("MongoDB Cloud URI", cfg.mongoUri, "Kosong = lokal JSON", mono = true) { v ->
                onConfigChange { it.copy(mongoUri = v.trim()) }
            }
            IosRowDivider()
            InlineTextRow("Nama Database", cfg.mongoDbName, "shiki_ai", mono = true) { v ->
                onConfigChange { it.copy(mongoDbName = v.trim()) }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
        IosSectionHeader("Media & Tampilan Menu")

        IosGroupedCard {
            SwitchRow("Audio Menu (VN Otomatis)", cfg.audioMenu) { v ->
                onConfigChange { it.copy(audioMenu = v) }
            }
            IosRowDivider()
            NavRow(
                label = "URL Foto Menu & QRIS",
                detail = if (cfg.menuImageUrl.isNotBlank()) "Terpasang" else "Belum diatur",
                onClick = { activeDialog = SettingsSubDialog.MEDIA_URLS }
            )
        }

        Spacer(modifier = Modifier.height(18.dp))
        IosSectionHeader("Pembayaran, PPOB & Nokos")

        IosGroupedCard {
            NavRow(
                label = "Payment (DANA / GoPay / QRIS)",
                detail = cfg.payAn.ifBlank { "Atur" },
                onClick = { activeDialog = SettingsSubDialog.PAYMENT }
            )
            IosRowDivider()
            NavRow(
                label = "Wiboostore & Digiflazz",
                detail = "Margin ${cfg.dgProfitValue}",
                onClick = { activeDialog = SettingsSubDialog.PPOB }
            )
            IosRowDivider()
            NavRow(
                label = "Auto-QRIS (Meldapay / Orkut)",
                detail = "Mode: ${cfg.qrisProvider}",
                onClick = { activeDialog = SettingsSubDialog.QRIS_PG }
            )
            IosRowDivider()
            NavRow(
                label = "Nokos OTP Meldapay",
                detail = "Margin Rp ${cfg.nokosProfitValue}",
                onClick = { activeDialog = SettingsSubDialog.NOKOS }
            )
        }

        Spacer(modifier = Modifier.height(18.dp))
        IosSectionHeader("Integrasi, CPanel & Respon")

        IosGroupedCard {
            SwitchRow("Bot Telegram Unified", cfg.telegramEnabled) { v ->
                onConfigChange { it.copy(telegramEnabled = v) }
            }
            IosRowDivider()
            NavRow(
                label = "Token & Owner ID Telegram",
                detail = if (cfg.telegramToken.isNotBlank()) "Terisi" else "Kosong",
                onClick = { activeDialog = SettingsSubDialog.TELEGRAM }
            )
            IosRowDivider()
            val activePtero = listOf(cfg.ptero1, cfg.ptero2, cfg.ptero3).count { it.domain.isNotBlank() }
            NavRow(
                label = "Pterodactyl CPanel (V1-V3)",
                detail = "$activePtero/3 server",
                onClick = { activeDialog = SettingsSubDialog.PTERO }
            )
            IosRowDivider()
            NavRow(
                label = "API Dinz & Alight Motion",
                detail = cfg.apiDinz.removePrefix("https://").take(20),
                onClick = { activeDialog = SettingsSubDialog.API_KEYS }
            )
            IosRowDivider()
            NavRow(
                label = "Pesan Respon (global.mess)",
                detail = "9 template",
                onClick = { activeDialog = SettingsSubDialog.MESS_TEMPLATES }
            )
        }

        Spacer(modifier = Modifier.height(18.dp))
        IosSectionHeader("Aplikasi & Utilitas")

        IosGroupedCard {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(
                    text = "Tema Aplikasi",
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                IosSegmentedControl(
                    items = ThemePreference.entries,
                    selected = state.theme,
                    labelOf = { it.label },
                    onSelect = onThemeChange,
                    compact = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            IosRowDivider()
            NavRow(
                label = "Edit settings.js Manual",
                detail = "Buka Editor",
                accentDetail = true,
                onClick = onOpenRawSettings
            )
            IosRowDivider()
            NavRow(
                label = "Cadangkan Sesi WA (.zip)",
                detail = "Export",
                onClick = onBackupSession
            )
            IosRowDivider()
            NavRow(
                label = "Mode Runtime & Persiapan",
                detail = if (state.isPanelMode) "Panel Pterodactyl" else "Lokal Node 24",
                accentDetail = state.isPanelMode,
                onClick = onOpenSetup
            )
        }
    }

    when (activeDialog) {
        SettingsSubDialog.MEDIA_URLS -> ConfigSheetDialog(
            title = "URL Foto Menu & QRIS",
            onDismiss = { activeDialog = SettingsSubDialog.NONE },
            onSave = {
                onSaveConfig()
                activeDialog = SettingsSubDialog.NONE
            }
        ) {
            DialogField("URL Foto Menu", cfg.menuImageUrl) { v -> onConfigChange { it.copy(menuImageUrl = v) } }
            DialogField("URL Foto QRIS", cfg.qrisImageUrl) { v -> onConfigChange { it.copy(qrisImageUrl = v) } }
        }

        SettingsSubDialog.PAYMENT -> ConfigSheetDialog(
            title = "Pengaturan Payment",
            onDismiss = { activeDialog = SettingsSubDialog.NONE },
            onSave = {
                onSaveConfig()
                activeDialog = SettingsSubDialog.NONE
            }
        ) {
            DialogField("Atas Nama (a/n)", cfg.payAn) { v -> onConfigChange { it.copy(payAn = v) } }
            DialogField("Nomor DANA", cfg.payDana) { v -> onConfigChange { it.copy(payDana = v) } }
            DialogField("Nomor GoPay", cfg.payGopay) { v -> onConfigChange { it.copy(payGopay = v) } }
            DialogField("URL QRIS", cfg.qrisImageUrl) { v -> onConfigChange { it.copy(qrisImageUrl = v) } }
        }

        SettingsSubDialog.PPOB -> ConfigSheetDialog(
            title = "Wiboostore & Digiflazz",
            onDismiss = { activeDialog = SettingsSubDialog.NONE },
            onSave = {
                onSaveConfig()
                activeDialog = SettingsSubDialog.NONE
            }
        ) {
            DialogField("Wiboostore Email", cfg.wbEmail) { v -> onConfigChange { it.copy(wbEmail = v) } }
            DialogField("Wiboostore Password", cfg.wbPassword) { v -> onConfigChange { it.copy(wbPassword = v) } }
            DialogField("Wiboostore Profit (%)", cfg.wbProfitPercent) { v -> onConfigChange { it.copy(wbProfitPercent = v) } }
            DialogField("Digiflazz Username", cfg.dgUsername) { v -> onConfigChange { it.copy(dgUsername = v) } }
            DialogField("Digiflazz Dev Key", cfg.dgDevKey) { v -> onConfigChange { it.copy(dgDevKey = v) } }
            DialogField("Digiflazz Prod Key", cfg.dgProdKey) { v -> onConfigChange { it.copy(dgProdKey = v) } }
            DialogField("Mode (development / production)", cfg.dgMode) { v -> onConfigChange { it.copy(dgMode = v) } }
            DialogField("Tipe Profit (fixed / percent)", cfg.dgProfitType) { v -> onConfigChange { it.copy(dgProfitType = v) } }
            DialogField("Nilai Profit", cfg.dgProfitValue) { v -> onConfigChange { it.copy(dgProfitValue = v) } }
            DialogField("Minimal Deposit User", cfg.dgMinDeposit) { v -> onConfigChange { it.copy(dgMinDeposit = v) } }
        }

        SettingsSubDialog.QRIS_PG -> ConfigSheetDialog(
            title = "Auto-QRIS Payment Gateway",
            onDismiss = { activeDialog = SettingsSubDialog.NONE },
            onSave = {
                onSaveConfig()
                activeDialog = SettingsSubDialog.NONE
            }
        ) {
            DialogField("Provider (auto/meldapay/orkut/pakasir/atlantic)", cfg.qrisProvider) { v ->
                onConfigChange { it.copy(qrisProvider = v) }
            }
            DialogField("Meldapay API Key", cfg.meldapayApiKey) { v -> onConfigChange { it.copy(meldapayApiKey = v) } }
            DialogField("Orkut Merchant ID", cfg.orkutMerchantId) { v -> onConfigChange { it.copy(orkutMerchantId = v) } }
            DialogField("Orkut API Key", cfg.orkutApiKey) { v -> onConfigChange { it.copy(orkutApiKey = v) } }
            DialogField("Pakasir Slug", cfg.pakasirSlug) { v -> onConfigChange { it.copy(pakasirSlug = v) } }
            DialogField("Pakasir API Key", cfg.pakasirApiKey) { v -> onConfigChange { it.copy(pakasirApiKey = v) } }
            DialogField("Atlantic API Key", cfg.atlanticApiKey) { v -> onConfigChange { it.copy(atlanticApiKey = v) } }
        }

        SettingsSubDialog.NOKOS -> ConfigSheetDialog(
            title = "Nokos OTP Meldapay",
            onDismiss = { activeDialog = SettingsSubDialog.NONE },
            onSave = {
                onSaveConfig()
                activeDialog = SettingsSubDialog.NONE
            }
        ) {
            DialogField("Nokos API Key", cfg.nokosApiKey) { v -> onConfigChange { it.copy(nokosApiKey = v) } }
            DialogField("Margin Profit (Rp)", cfg.nokosProfitValue) { v -> onConfigChange { it.copy(nokosProfitValue = v) } }
        }

        SettingsSubDialog.TELEGRAM -> ConfigSheetDialog(
            title = "Bot Telegram Unified",
            onDismiss = { activeDialog = SettingsSubDialog.NONE },
            onSave = {
                onSaveConfig()
                activeDialog = SettingsSubDialog.NONE
            }
        ) {
            DialogField("Bot Token", cfg.telegramToken) { v -> onConfigChange { it.copy(telegramToken = v) } }
            DialogField("Owner IDs (pisah koma)", cfg.telegramOwnerIds) { v -> onConfigChange { it.copy(telegramOwnerIds = v) } }
        }

        SettingsSubDialog.PTERO -> {
            var srvIdx by remember { mutableStateOf(1) }
            val srv = when (srvIdx) {
                2 -> cfg.ptero2
                3 -> cfg.ptero3
                else -> cfg.ptero1
            }
            val updateSrv: ((PteroServerConfig) -> PteroServerConfig) -> Unit = { fn ->
                onConfigChange {
                    when (srvIdx) {
                        2 -> it.copy(ptero2 = fn(it.ptero2))
                        3 -> it.copy(ptero3 = fn(it.ptero3))
                        else -> it.copy(ptero1 = fn(it.ptero1))
                    }
                }
            }
            ConfigSheetDialog(
                title = "Pterodactyl CPanel",
                onDismiss = { activeDialog = SettingsSubDialog.NONE },
                onSave = {
                    onSaveConfig()
                    activeDialog = SettingsSubDialog.NONE
                }
            ) {
                IosSegmentedControl(
                    items = listOf(1, 2, 3),
                    selected = srvIdx,
                    labelOf = { "Server V$it" },
                    onSelect = { srvIdx = it },
                    compact = true,
                    modifier = Modifier.fillMaxWidth()
                )
                DialogField("Domain Panel", srv.domain) { v -> updateSrv { it.copy(domain = v) } }
                DialogField("Application API Key (ptla_)", srv.apikey) { v -> updateSrv { it.copy(apikey = v) } }
                DialogField("Client API Key (ptlc_)", srv.capikey) { v -> updateSrv { it.copy(capikey = v) } }
                DialogField("Egg ID", srv.egg) { v -> updateSrv { it.copy(egg = v) } }
                DialogField("Nest ID", srv.nestid) { v -> updateSrv { it.copy(nestid = v) } }
                DialogField("Location ID", srv.location) { v -> updateSrv { it.copy(location = v) } }
            }
        }

        SettingsSubDialog.API_KEYS -> ConfigSheetDialog(
            title = "API Dinz & Alight Motion",
            onDismiss = { activeDialog = SettingsSubDialog.NONE },
            onSave = {
                onSaveConfig()
                activeDialog = SettingsSubDialog.NONE
            }
        ) {
            DialogField("Base URL API Dinz", cfg.apiDinz) { v -> onConfigChange { it.copy(apiDinz = v) } }
            DialogField("API Key Dinz", cfg.apikeyDinz) { v -> onConfigChange { it.copy(apikeyDinz = v) } }
            DialogField("Base URL Alight Motion", cfg.amApiBase) { v -> onConfigChange { it.copy(amApiBase = v) } }
            DialogField("API Key Alight Motion", cfg.amApiKey) { v -> onConfigChange { it.copy(amApiKey = v) } }
        }

        SettingsSubDialog.MESS_TEMPLATES -> ConfigSheetDialog(
            title = "Pesan Respon (global.mess)",
            onDismiss = { activeDialog = SettingsSubDialog.NONE },
            onSave = {
                onSaveConfig()
                activeDialog = SettingsSubDialog.NONE
            }
        ) {
            DialogField("Khusus Owner", cfg.messOwner, singleLine = false) { v -> onConfigChange { it.copy(messOwner = v) } }
            DialogField("Khusus Admin", cfg.messAdmin, singleLine = false) { v -> onConfigChange { it.copy(messAdmin = v) } }
            DialogField("Bot Harus Admin", cfg.messBotAdmin, singleLine = false) { v -> onConfigChange { it.copy(messBotAdmin = v) } }
            DialogField("Khusus Grup", cfg.messGroup, singleLine = false) { v -> onConfigChange { it.copy(messGroup = v) } }
            DialogField("Sedang Memproses", cfg.messWait, singleLine = false) { v -> onConfigChange { it.copy(messWait = v) } }
            DialogField("Error Sistem", cfg.messError, singleLine = false) { v -> onConfigChange { it.copy(messError = v) } }
            DialogField("Sukses", cfg.messDone, singleLine = false) { v -> onConfigChange { it.copy(messDone = v) } }
            DialogField("Khusus Premium", cfg.messPrem, singleLine = false) { v -> onConfigChange { it.copy(messPrem = v) } }
            DialogField("Limit Habis", cfg.messLimit, singleLine = false) { v -> onConfigChange { it.copy(messLimit = v) } }
        }

        SettingsSubDialog.NONE -> Unit
    }
}

@Composable
private fun ConfigSheetDialog(
    title: String,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    content: @Composable () -> Unit
) {
    val c = LocalIosColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                content()
            }
        },
        confirmButton = {
            TextButton(onClick = onSave) {
                Text("Simpan", color = c.accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup", color = c.textSecondary)
            }
        }
    )
}

@Composable
private fun DialogField(
    label: String,
    value: String,
    singleLine: Boolean = true,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = singleLine,
        maxLines = if (singleLine) 1 else 4,
        label = { Text(label, fontSize = 12.sp) },
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun InlineTextRow(
    label: String,
    value: String,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    mono: Boolean = false,
    onChange: (String) -> Unit
) {
    val c = LocalIosColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 50.dp)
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
                    fontSize = 13.5.sp,
                    fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default,
                    color = c.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                textStyle = TextStyle(
                    color = c.textSecondary,
                    fontSize = if (mono) 13.sp else 14.sp,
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
private fun SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val c = LocalIosColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 50.dp)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Medium,
            color = c.textPrimary,
            modifier = Modifier.weight(1f)
        )
        IosToggleSwitch(checked = checked, onCheckedChange = onCheckedChange, contentDesc = label)
    }
}

@Composable
private fun NavRow(
    label: String,
    detail: String,
    accentDetail: Boolean = false,
    onClick: () -> Unit
) {
    val c = LocalIosColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 50.dp)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Medium,
            color = c.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = detail,
                fontSize = 13.5.sp,
                fontWeight = if (accentDetail) FontWeight.SemiBold else FontWeight.Normal,
                color = if (accentDetail) c.accent else c.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(6.dp))
            IosChevron()
        }
    }
}
