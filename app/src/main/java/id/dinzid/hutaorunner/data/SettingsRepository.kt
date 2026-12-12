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

data class BotConfig(
    val botName: String = "HuTao-MD",
    val ownerNumber: String = "",
    val prefix: String = ".",
    val publicMode: Boolean = true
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

    fun loadBotConfig(): BotConfig {
        val file = BotPaths.settingsFile(context)
        if (!file.exists()) {
            return BotConfig(
                botName = prefs.getString("cfg_name", "HuTao-MD") ?: "HuTao-MD",
                ownerNumber = prefs.getString("cfg_owner", "") ?: "",
                prefix = prefs.getString("cfg_prefix", ".") ?: ".",
                publicMode = prefs.getBoolean("cfg_public", true)
            )
        }
        val text = runCatching { file.readText() }.getOrDefault("")
        val botName = Regex("""global\.botname\s*=\s*['"]([^'"]+)['"]""").find(text)?.groupValues?.get(1)
            ?: prefs.getString("cfg_name", "HuTao-MD") ?: "HuTao-MD"
        val owner = Regex("""global\.owner\s*=\s*\[?\s*['"]([0-9]{6,18})['"]""").find(text)?.groupValues?.get(1)
            ?: prefs.getString("cfg_owner", "") ?: ""
        val prefix = Regex("""global\.prefix\s*=\s*['"]([^'"]{1,3})['"]""").find(text)?.groupValues?.get(1)
            ?: prefs.getString("cfg_prefix", ".") ?: "."
        val isPublic = when {
            Regex("""global\.public\s*=\s*false""").containsMatchIn(text) -> false
            Regex("""global\.public\s*=\s*true""").containsMatchIn(text) -> true
            else -> prefs.getBoolean("cfg_public", true)
        }
        return BotConfig(
            botName = botName,
            ownerNumber = owner,
            prefix = prefix,
            publicMode = isPublic
        )
    }

    fun saveBotConfig(config: BotConfig): Result<Unit> = runCatching {
        prefs.edit()
            .putString("cfg_name", config.botName)
            .putString("cfg_owner", config.ownerNumber)
            .putString("cfg_prefix", config.prefix)
            .putBoolean("cfg_public", config.publicMode)
            .apply()

        val file = BotPaths.settingsFile(context)
        if (file.exists()) {
            var text = file.readText()
            val safeName = config.botName.replace("'", "\\'")
            val safePrefix = config.prefix.ifBlank { "." }.replace("'", "\\'")
            val safeOwner = config.ownerNumber.filter { it.isDigit() }

            if (Regex("""global\.botname\s*=""").containsMatchIn(text)) {
                text = text.replace(Regex("""global\.botname\s*=\s*['"][^'"]*['"]"""), "global.botname = '$safeName'")
            }
            if (safeOwner.isNotEmpty() && Regex("""global\.owner\s*=""").containsMatchIn(text)) {
                text = text.replace(
                    Regex("""global\.owner\s*=\s*\[?\s*['"][^'"]*['"]\s*\]?"""),
                    "global.owner = ['$safeOwner']"
                )
            }
            if (Regex("""global\.prefix\s*=""").containsMatchIn(text)) {
                text = text.replace(Regex("""global\.prefix\s*=\s*['"][^'"]*['"]"""), "global.prefix = '$safePrefix'")
            }
            if (Regex("""global\.public\s*=""").containsMatchIn(text)) {
                text = text.replace(Regex("""global\.public\s*=\s*(true|false)"""), "global.public = ${config.publicMode}")
            }
            file.writeText(text)
        }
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
