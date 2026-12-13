package id.dinzid.hutaorunner.data

import android.content.Context
import android.os.Environment
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

enum class ThemePreference(val label: String) {
    LIGHT("Terang"),
    DARK("Gelap"),
    SYSTEM("Sistem")
}

data class PteroServerConfig(
    val domain: String = "",
    val apikey: String = "",
    val capikey: String = "",
    val egg: String = "15",
    val nestid: String = "5",
    val location: String = "1"
)

data class BotConfig(
    val botName: String = "HuTao - MD",
    val ownerName: String = "DinzID",
    val ownerNumber: String = "628990936282",
    val packName: String = "HuTao - MD",
    val asciiName: String = "HuTao - MD",
    val asciiFont: String = "ANSI Shadow",
    val pairingCodeEnabled: Boolean = true,
    val customPairing: String = "12345678",
    val mongoUri: String = "",
    val mongoDbName: String = "shiki_ai",
    val androidRvoSpoof: Boolean = true,
    val audioMenu: Boolean = true,
    val menuImageUrl: String = "",
    val qrisImageUrl: String = "",
    val payDana: String = "",
    val payGopay: String = "",
    val payAn: String = "HuTao - MD",
    val apiDinz: String = "https://docs.lamora.my.id",
    val apikeyDinz: String = "",
    val amApiBase: String = "",
    val amApiKey: String = "",
    val wbEmail: String = "",
    val wbPassword: String = "",
    val wbProfitPercent: String = "0",
    val wbButtonMode: Boolean = true,
    val dgUsername: String = "",
    val dgDevKey: String = "",
    val dgProdKey: String = "",
    val dgMode: String = "development",
    val dgProfitType: String = "fixed",
    val dgProfitValue: String = "1000",
    val dgMinDeposit: String = "5000",
    val qrisProvider: String = "auto",
    val meldapayApiKey: String = "",
    val orkutMerchantId: String = "",
    val orkutApiKey: String = "",
    val pakasirSlug: String = "",
    val pakasirApiKey: String = "",
    val atlanticApiKey: String = "",
    val nokosApiKey: String = "",
    val nokosProfitValue: String = "1500",
    val nokosButtonMode: Boolean = true,
    val telegramEnabled: Boolean = true,
    val telegramToken: String = "",
    val telegramOwnerIds: String = "",
    val ptero1: PteroServerConfig = PteroServerConfig(),
    val ptero2: PteroServerConfig = PteroServerConfig(),
    val ptero3: PteroServerConfig = PteroServerConfig(),
    val messOwner: String = "",
    val messAdmin: String = "",
    val messBotAdmin: String = "",
    val messGroup: String = "",
    val messWait: String = "",
    val messError: String = "",
    val messDone: String = "",
    val messPrem: String = "",
    val messLimit: String = ""
)

class SettingsRepository(private val context: Context) {
    private val prefs = context.getSharedPreferences("hutao_runner_prefs", Context.MODE_PRIVATE)

    fun loadTheme(): ThemePreference {
        val raw = prefs.getString("theme", ThemePreference.LIGHT.name)
        return ThemePreference.entries.firstOrNull { it.name == raw } ?: ThemePreference.LIGHT
    }

    fun saveTheme(theme: ThemePreference) {
        prefs.edit().putString("theme", theme.name).apply()
    }

    fun loadSavedPhone(): String = prefs.getString("pairing_phone", "") ?: ""

    fun savePhone(phone: String) {
        prefs.edit().putString("pairing_phone", phone).apply()
    }

    fun loadPanelConfig(): PanelConfig {
        val rawMode = prefs.getString("runtime_mode", RuntimeMode.LOCAL.name)
        val mode = RuntimeMode.entries.firstOrNull { it.name == rawMode } ?: RuntimeMode.LOCAL
        return PanelConfig(
            mode = mode,
            panelUrl = prefs.getString("panel_url", "") ?: "",
            apiKey = prefs.getString("panel_apikey", "") ?: "",
            serverId = prefs.getString("panel_server_id", "") ?: ""
        )
    }

    fun savePanelConfig(config: PanelConfig) {
        prefs.edit()
            .putString("runtime_mode", config.mode.name)
            .putString("panel_url", config.panelUrl.trim())
            .putString("panel_apikey", config.apiKey.trim())
            .putString("panel_server_id", config.serverId.trim())
            .apply()
    }

    private fun extractString(src: String, key: String, fallback: String = ""): String {
        val re = Regex("""global\.${Regex.escape(key)}\s*=\s*['"]([^'"]*)['"]""")
        return re.find(src)?.groupValues?.getOrNull(1) ?: fallback
    }

    private fun extractBool(src: String, key: String, fallback: Boolean): Boolean {
        val re = Regex("""global\.${Regex.escape(key)}\s*=\s*(true|false)""")
        return re.find(src)?.groupValues?.getOrNull(1)?.let { it == "true" } ?: fallback
    }

    private fun extractBlock(src: String, blockName: String): String {
        val startRe = Regex("""${Regex.escape(blockName)}\s*[:=]\s*\{""")
        val m = startRe.find(src) ?: return ""
        var depth = 0
        var idx = m.range.last
        while (idx < src.length) {
            when (src[idx]) {
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) return src.substring(m.range.first, idx + 1)
                }
            }
            idx++
        }
        return ""
    }

    private fun propStr(block: String, key: String, fallback: String = ""): String {
        val re = Regex("""\b${Regex.escape(key)}\s*:\s*['"]([^'"]*)['"]""")
        return re.find(block)?.groupValues?.getOrNull(1) ?: fallback
    }

    private fun propBacktick(block: String, key: String, fallback: String = ""): String {
        val re = Regex("""\b${Regex.escape(key)}\s*:\s*`([^`]*)`""")
        return re.find(block)?.groupValues?.getOrNull(1) ?: propStr(block, key, fallback)
    }

    private fun propNum(block: String, key: String, fallback: String): String {
        val re = Regex("""\b${Regex.escape(key)}\s*:\s*([0-9]+)""")
        return re.find(block)?.groupValues?.getOrNull(1) ?: fallback
    }

    private fun propBool(block: String, key: String, fallback: Boolean): Boolean {
        val re = Regex("""\b${Regex.escape(key)}\s*:\s*(true|false)""")
        return re.find(block)?.groupValues?.getOrNull(1)?.let { it == "true" } ?: fallback
    }

    private fun propNumArray(block: String, key: String): String {
        val re = Regex("""\b${Regex.escape(key)}\s*:\s*\[([^\]]*)\]""")
        return re.find(block)?.groupValues?.getOrNull(1)?.replace(" ", "") ?: ""
    }

    private fun loadPteroServer(pteroBlock: String, srvKey: String): PteroServerConfig {
        val sub = extractBlock(pteroBlock, srvKey)
        if (sub.isEmpty()) return PteroServerConfig()
        return PteroServerConfig(
            domain = propStr(sub, "domain"),
            apikey = propStr(sub, "apikey"),
            capikey = propStr(sub, "capikey"),
            egg = propStr(sub, "egg", "15"),
            nestid = propStr(sub, "nestid", "5"),
            location = propStr(sub, "location", "1")
        )
    }

    fun loadBotConfig(): BotConfig {
        val file = BotPaths.settingsFile(context)
        if (!file.exists()) return BotConfig()
        val src = runCatching { file.readText(Charsets.UTF_8) }.getOrDefault("")
        return parseBotConfigFromSource(src)
    }

    fun parseBotConfigFromSource(src: String): BotConfig {
        if (src.isBlank()) return BotConfig()

        val ownerDirect = Regex("""global\.owner\s*=\s*\[?\s*['"]([0-9]{6,18})['"]""").find(src)?.groupValues?.getOrNull(1)
            ?: "628990936282"

        val wbBlock = extractBlock(src, "global.wiboostore")
        val dgBlock = extractBlock(src, "global.digiflazz")
        val qrisBlock = extractBlock(src, "global.qrisAutoPay")
        val meldaBlock = extractBlock(qrisBlock, "meldapay")
        val orkutBlock = extractBlock(qrisBlock, "orkut")
        val pakasirBlock = extractBlock(qrisBlock, "pakasir")
        val atlanticBlock = extractBlock(qrisBlock, "atlantic")
        val nokosBlock = extractBlock(src, "global.nokosMeldapay")
        val tgBlock = extractBlock(src, "global.telegram")
        val imgBlock = extractBlock(src, "global.image")
        val payBlock = extractBlock(src, "global.payment")
        val pteroBlock = extractBlock(src, "global.pterodactyl")
        val messBlock = extractBlock(src, "global.mess")

        return BotConfig(
            botName = extractString(src, "botname", "HuTao - MD"),
            ownerName = extractString(src, "namaOwner", "DinzID"),
            ownerNumber = ownerDirect,
            packName = extractString(src, "packname", "HuTao - MD"),
            asciiName = extractString(src, "asciiName", "HuTao - MD"),
            asciiFont = extractString(src, "asciiFont", "ANSI Shadow"),
            pairingCodeEnabled = extractBool(src, "pairing_code", true),
            customPairing = extractString(src, "custompairing", "12345678"),
            mongoUri = extractString(src, "mongoUri", ""),
            mongoDbName = extractString(src, "mongoDbName", "shiki_ai"),
            androidRvoSpoof = extractBool(src, "enableAndroidClientSpoof", true),
            audioMenu = extractBool(src, "audiomenu", true),
            menuImageUrl = propStr(imgBlock, "menu"),
            qrisImageUrl = propStr(imgBlock, "qris"),
            payDana = propStr(payBlock, "dana"),
            payGopay = propStr(payBlock, "gopay"),
            payAn = propStr(payBlock, "an", "HuTao - MD"),
            apiDinz = extractString(src, "apiDinz", "https://docs.lamora.my.id"),
            apikeyDinz = extractString(src, "ApikeyDinz", ""),
            amApiBase = extractString(src, "amApiBase", ""),
            amApiKey = extractString(src, "amApiKey", ""),
            wbEmail = propStr(wbBlock, "email"),
            wbPassword = propStr(wbBlock, "password"),
            wbProfitPercent = propNum(wbBlock, "profitPercent", "0"),
            wbButtonMode = propBool(wbBlock, "buttonMode", true),
            dgUsername = propStr(dgBlock, "username"),
            dgDevKey = propStr(dgBlock, "devKey"),
            dgProdKey = propStr(dgBlock, "prodKey"),
            dgMode = propStr(dgBlock, "mode", "development"),
            dgProfitType = propStr(dgBlock, "profitType", "fixed"),
            dgProfitValue = propNum(dgBlock, "profitValue", "1000"),
            dgMinDeposit = propNum(dgBlock, "minDepositUser", "5000"),
            qrisProvider = propStr(qrisBlock, "provider", "auto"),
            meldapayApiKey = propStr(meldaBlock, "apiKey"),
            orkutMerchantId = propStr(orkutBlock, "merchantId"),
            orkutApiKey = propStr(orkutBlock, "apiKey"),
            pakasirSlug = propStr(pakasirBlock, "slug"),
            pakasirApiKey = propStr(pakasirBlock, "apiKey"),
            atlanticApiKey = propStr(atlanticBlock, "apiKey"),
            nokosApiKey = propStr(nokosBlock, "apiKey"),
            nokosProfitValue = propNum(nokosBlock, "profitValue", "1500"),
            nokosButtonMode = propBool(nokosBlock, "buttonMode", true),
            telegramEnabled = propBool(tgBlock, "enabled", true),
            telegramToken = propStr(tgBlock, "token"),
            telegramOwnerIds = propNumArray(tgBlock, "ownerIds"),
            ptero1 = loadPteroServer(pteroBlock, "server1"),
            ptero2 = loadPteroServer(pteroBlock, "server2"),
            ptero3 = loadPteroServer(pteroBlock, "server3"),
            messOwner = propBacktick(messBlock, "owner"),
            messAdmin = propBacktick(messBlock, "admin"),
            messBotAdmin = propBacktick(messBlock, "botAdmin"),
            messGroup = propBacktick(messBlock, "group"),
            messWait = propBacktick(messBlock, "wait"),
            messError = propBacktick(messBlock, "error"),
            messDone = propBacktick(messBlock, "done"),
            messPrem = propBacktick(messBlock, "prem"),
            messLimit = propBacktick(messBlock, "limit")
        )
    }

    private fun escSingle(v: String): String = v.replace("\\", "\\\\").replace("'", "\\'")
    private fun escBacktick(v: String): String = v.replace("`", "\\`")

    private fun replaceGlobalStr(src: String, key: String, value: String): String {
        val re = Regex("""global\.${Regex.escape(key)}\s*=\s*['"][^'"]*['"]""")
        return if (re.containsMatchIn(src)) {
            src.replaceFirst(re, Regex.escapeReplacement("global.$key = '${escSingle(value)}'"))
        } else {
            src
        }
    }

    private fun replaceGlobalBool(src: String, key: String, value: Boolean): String {
        val re = Regex("""global\.${Regex.escape(key)}\s*=\s*(true|false)""")
        return if (re.containsMatchIn(src)) {
            src.replaceFirst(re, "global.$key = $value")
        } else {
            src
        }
    }

    private fun transformBlock(src: String, blockName: String, transform: (String) -> String): String {
        val block = extractBlock(src, blockName)
        if (block.isEmpty()) return src
        val updated = transform(block)
        return src.replace(block, updated)
    }

    private fun replaceFirstMatch(re: Regex, input: String, transform: (MatchResult) -> String): String {
        val m = re.find(input) ?: return input
        return input.replaceRange(m.range, transform(m))
    }

    private fun replacePropStr(block: String, key: String, value: String): String {
        val re = Regex("""(\b${Regex.escape(key)}\s*:\s*)(['"])[^'"]*\2""")
        return replaceFirstMatch(re, block) { m -> "${m.groupValues[1]}'${escSingle(value)}'" }
    }

    private fun replacePropBacktick(block: String, key: String, value: String): String {
        if (value.isBlank()) return block
        val re = Regex("""(\b${Regex.escape(key)}\s*:\s*)`[^`]*`""")
        return replaceFirstMatch(re, block) { m -> "${m.groupValues[1]}`${escBacktick(value)}`" }
    }

    private fun replacePropNum(block: String, key: String, value: String): String {
        val digits = value.filter { it.isDigit() }.ifBlank { "0" }
        val re = Regex("""(\b${Regex.escape(key)}\s*:\s*)[0-9]+""")
        return replaceFirstMatch(re, block) { m -> "${m.groupValues[1]}$digits" }
    }

    private fun replacePropBool(block: String, key: String, value: Boolean): String {
        val re = Regex("""(\b${Regex.escape(key)}\s*:\s*)(true|false)""")
        return replaceFirstMatch(re, block) { m -> "${m.groupValues[1]}$value" }
    }

    private fun replacePteroServer(pteroBlock: String, srvKey: String, cfg: PteroServerConfig): String {
        return transformBlock(pteroBlock, srvKey) { sub ->
            var s = sub
            s = replacePropStr(s, "domain", cfg.domain)
            s = replacePropStr(s, "apikey", cfg.apikey)
            s = replacePropStr(s, "capikey", cfg.capikey)
            s = replacePropStr(s, "egg", cfg.egg.ifBlank { "15" })
            s = replacePropStr(s, "nestid", cfg.nestid.ifBlank { "5" })
            s = replacePropStr(s, "location", cfg.location.ifBlank { "1" })
            s
        }
    }

    fun saveBotConfig(config: BotConfig): Result<Unit> = runCatching {
        val file = BotPaths.settingsFile(context)
        if (!file.exists()) {
            throw IllegalStateException("File settings.js belum ada. Jalankan Persiapan terlebih dahulu.")
        }
        val updated = applyBotConfigToSource(file.readText(Charsets.UTF_8), config)
        file.writeText(updated, Charsets.UTF_8)
    }

    fun applyBotConfigToSource(initialSrc: String, config: BotConfig): String {
        var src = initialSrc

        val safeOwner = config.ownerNumber.filter { it.isDigit() }
        if (safeOwner.isNotEmpty()) {
            src = src.replaceFirst(
                Regex("""global\.owner\s*=\s*\[?\s*['"][^'"]*['"]\s*\]?"""),
                "global.owner = '$safeOwner'"
            )
        }
        src = replaceGlobalStr(src, "namaOwner", config.ownerName)
        src = replaceGlobalStr(src, "botname", config.botName)
        src = replaceGlobalStr(src, "packname", config.packName)
        src = replaceGlobalStr(src, "asciiName", config.asciiName)
        src = replaceGlobalStr(src, "asciiFont", config.asciiFont)
        src = replaceGlobalBool(src, "pairing_code", config.pairingCodeEnabled)
        src = replaceGlobalStr(src, "custompairing", config.customPairing.take(8))
        src = replaceGlobalStr(src, "mongoUri", config.mongoUri)
        src = replaceGlobalStr(src, "mongoDbName", config.mongoDbName)
        src = replaceGlobalBool(src, "enableAndroidClientSpoof", config.androidRvoSpoof)
        src = replaceGlobalBool(src, "audiomenu", config.audioMenu)
        src = replaceGlobalStr(src, "apiDinz", config.apiDinz)
        src = replaceGlobalStr(src, "ApikeyDinz", config.apikeyDinz)
        src = replaceGlobalStr(src, "amApiBase", config.amApiBase)
        src = replaceGlobalStr(src, "amApiKey", config.amApiKey)

        src = transformBlock(src, "global.image") { b ->
            var x = replacePropStr(b, "menu", config.menuImageUrl)
            x = replacePropStr(x, "qris", config.qrisImageUrl)
            x
        }
        src = transformBlock(src, "global.payment") { b ->
            var x = replacePropStr(b, "qris", config.qrisImageUrl)
            x = replacePropStr(x, "dana", config.payDana)
            x = replacePropStr(x, "gopay", config.payGopay)
            x = replacePropStr(x, "an", config.payAn)
            x
        }
        src = transformBlock(src, "global.wiboostore") { b ->
            var x = replacePropStr(b, "email", config.wbEmail)
            x = replacePropStr(x, "password", config.wbPassword)
            x = replacePropNum(x, "profitPercent", config.wbProfitPercent)
            x = replacePropBool(x, "buttonMode", config.wbButtonMode)
            x
        }
        src = transformBlock(src, "global.digiflazz") { b ->
            var x = replacePropStr(b, "username", config.dgUsername)
            x = replacePropStr(x, "devKey", config.dgDevKey)
            x = replacePropStr(x, "prodKey", config.dgProdKey)
            x = replacePropStr(x, "mode", config.dgMode)
            x = replacePropStr(x, "profitType", config.dgProfitType)
            x = replacePropNum(x, "profitValue", config.dgProfitValue)
            x = replacePropNum(x, "minDepositUser", config.dgMinDeposit)
            x
        }
        src = transformBlock(src, "global.qrisAutoPay") { b ->
            var x = replacePropStr(b, "provider", config.qrisProvider)
            x = transformBlock(x, "meldapay") { m -> replacePropStr(m, "apiKey", config.meldapayApiKey) }
            x = transformBlock(x, "orkut") { o ->
                replacePropStr(replacePropStr(o, "merchantId", config.orkutMerchantId), "apiKey", config.orkutApiKey)
            }
            x = transformBlock(x, "pakasir") { p ->
                replacePropStr(replacePropStr(p, "slug", config.pakasirSlug), "apiKey", config.pakasirApiKey)
            }
            x = transformBlock(x, "atlantic") { a -> replacePropStr(a, "apiKey", config.atlanticApiKey) }
            x
        }
        src = transformBlock(src, "global.nokosMeldapay") { b ->
            var x = replacePropStr(b, "apiKey", config.nokosApiKey)
            x = replacePropNum(x, "profitValue", config.nokosProfitValue)
            x = replacePropBool(x, "buttonMode", config.nokosButtonMode)
            x
        }
        src = transformBlock(src, "global.telegram") { b ->
            var x = replacePropBool(b, "enabled", config.telegramEnabled)
            x = replacePropStr(x, "token", config.telegramToken)
            val ids = config.telegramOwnerIds
                .split(",")
                .map { it.filter { ch -> ch.isDigit() } }
                .filter { it.isNotEmpty() }
                .joinToString(", ")
            val arrRe = Regex("""(\bownerIds\s*:\s*)\[[^\]]*\]""")
            x = replaceFirstMatch(arrRe, x) { m -> "${m.groupValues[1]}[$ids]" }
            x
        }
        src = transformBlock(src, "global.pterodactyl") { b ->
            var x = replacePteroServer(b, "server1", config.ptero1)
            x = replacePteroServer(x, "server2", config.ptero2)
            x = replacePteroServer(x, "server3", config.ptero3)
            x
        }
        src = transformBlock(src, "global.mess") { b ->
            var x = replacePropBacktick(b, "owner", config.messOwner)
            x = replacePropBacktick(x, "admin", config.messAdmin)
            x = replacePropBacktick(x, "botAdmin", config.messBotAdmin)
            x = replacePropBacktick(x, "group", config.messGroup)
            x = replacePropBacktick(x, "wait", config.messWait)
            x = replacePropBacktick(x, "error", config.messError)
            x = replacePropBacktick(x, "done", config.messDone)
            x = replacePropBacktick(x, "prem", config.messPrem)
            x = replacePropBacktick(x, "limit", config.messLimit)
            x
        }

        return src
    }

    fun backupSessionZip(): Result<File> = runCatching {
        val sessionDir = BotPaths.sessionDir(context)
        if (!sessionDir.exists() || sessionDir.listFiles().isNullOrEmpty()) {
            throw IllegalStateException("Folder session belum ada. Tautkan WhatsApp terlebih dahulu.")
        }
        val outDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
        outDir.mkdirs()
        val outFile = File(outDir, "HuTao-Session-Backup.zip")
        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            sessionDir.walkTopDown().filter { it.isFile }.forEach { f ->
                val rel = f.relativeTo(sessionDir).path
                zos.putNextEntry(ZipEntry(rel))
                f.inputStream().use { it.copyTo(zos) }
                zos.closeEntry()
            }
        }
        outFile
    }
}
