package id.dinzid.hutaorunner.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipInputStream

data class SetupProgress(
    val running: Boolean = false,
    val stageText: String = "Menunggu persiapan...",
    val fraction: Float = 0f,
    val errorText: String? = null
)

class BotSetupManager(private val context: Context) {

    companion object {
        const val SC_ZIP_URL = "https://github.com/dinzid04/HuTao-MD/archive/refs/heads/main.zip"
        const val DEPS_TAR_URL = "https://github.com/dinzid04/hutao-runner/releases/latest/download/hutao-deps-android-arm64.tar.gz"
    }

    suspend fun installOrUpdateSource(
        onProgress: (stage: String, fraction: Float) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val botDir = BotPaths.botDir(context).apply { mkdirs() }
            val tmpZip = File(BotPaths.tmpDir(context).apply { mkdirs() }, "hutao-sc.zip")

            onProgress("Mengunduh source code HuTao-MD...", 0.08f)
            downloadFile(SC_ZIP_URL, tmpZip) { dlFrac ->
                onProgress("Mengunduh source code HuTao-MD...", 0.08f + dlFrac * 0.45f)
            }

            onProgress("Mengekstrak source code...", 0.58f)
            val preserveNames = setOf("settings.js", "session", "data")
            val hasSettings = File(botDir, "settings.js").exists()

            ZipInputStream(BufferedInputStream(FileInputStream(tmpZip))).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val rawName = entry.name
                    val slashIdx = rawName.indexOf('/')
                    val relPath = if (slashIdx >= 0) rawName.substring(slashIdx + 1) else rawName
                    if (relPath.isNotEmpty() && !relPath.contains("..")) {
                        val topSegment = relPath.substringBefore('/')
                        val shouldSkip = (topSegment == "settings.js" && hasSettings) ||
                            (topSegment in preserveNames && topSegment != "settings.js" && File(botDir, relPath).exists())
                        if (!shouldSkip) {
                            val dest = File(botDir, relPath)
                            if (entry.isDirectory) {
                                dest.mkdirs()
                            } else {
                                dest.parentFile?.mkdirs()
                                FileOutputStream(dest).use { out -> zis.copyTo(out) }
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            tmpZip.delete()
            onProgress("Source code HuTao-MD siap.", 1f)
        }
    }

    suspend fun installDepsBundle(
        onProgress: (stage: String, fraction: Float) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val botDir = BotPaths.botDir(context).apply { mkdirs() }
            val tmpTar = File(BotPaths.tmpDir(context).apply { mkdirs() }, "hutao-deps.tar.gz")

            onProgress("Mengunduh arsip dependensi ARM64...", 0.05f)
            downloadFile(DEPS_TAR_URL, tmpTar) { dlFrac ->
                onProgress("Mengunduh arsip dependensi ARM64...", 0.05f + dlFrac * 0.55f)
            }

            onProgress("Mengekstrak node_modules tanpa npm install...", 0.65f)
            val targetModules = BotPaths.nodeModulesDir(context)
            if (targetModules.exists()) {
                targetModules.deleteRecursively()
            }

            var extractedCount = 0
            TarArchiveInputStream(GzipCompressorInputStream(BufferedInputStream(FileInputStream(tmpTar)))).use { tis ->
                var entry = tis.nextEntry
                while (entry != null) {
                    val cleanName = entry.name.removePrefix("./")
                    if (cleanName.isNotEmpty() && !cleanName.contains("..")) {
                        val dest = File(botDir, cleanName)
                        if (entry.isDirectory) {
                            dest.mkdirs()
                        } else if (entry.isSymbolicLink) {
                            dest.parentFile?.mkdirs()
                        } else {
                            dest.parentFile?.mkdirs()
                            FileOutputStream(dest).use { out -> tis.copyTo(out) }
                            if ((entry.mode and 0x49) != 0) {
                                dest.setExecutable(true, false)
                            }
                        }
                        extractedCount++
                        if (extractedCount % 250 == 0) {
                            val est = (0.65f + (extractedCount / 18000f).coerceAtMost(0.32f))
                            onProgress("Mengekstrak node_modules tanpa npm install...", est)
                        }
                    }
                    entry = tis.nextEntry
                }
            }
            tmpTar.delete()
            onProgress("Bundle modul ARM64 terpasang.", 1f)
        }
    }

    private fun downloadFile(urlStr: String, target: File, onFraction: (Float) -> Unit) {
        var currentUrl = urlStr
        var redirects = 0
        var conn: HttpURLConnection? = null
        while (redirects < 6) {
            val c = URL(currentUrl).openConnection() as HttpURLConnection
            c.instanceFollowRedirects = false
            c.connectTimeout = 20000
            c.readTimeout = 45000
            c.setRequestProperty("User-Agent", "HuTaoRunner/1.0")
            val code = c.responseCode
            if (code in 301..308) {
                val loc = c.getHeaderField("Location") ?: throw IllegalStateException("Redirect kosong ($code)")
                c.disconnect()
                currentUrl = loc
                redirects++
            } else if (code in 200..299) {
                conn = c
                break
            } else {
                c.disconnect()
                throw IllegalStateException("Gagal mengunduh berkas (HTTP $code)")
            }
        }
        val activeConn = conn ?: throw IllegalStateException("Terlalu banyak pengalihan saat mengunduh")
        try {
            val total = activeConn.contentLengthLong
            BufferedInputStream(activeConn.inputStream).use { input ->
                FileOutputStream(target).use { output ->
                    val buf = ByteArray(16384)
                    var downloaded = 0L
                    var read = input.read(buf)
                    while (read != -1) {
                        output.write(buf, 0, read)
                        downloaded += read
                        if (total > 0) {
                            onFraction((downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                        }
                        read = input.read(buf)
                    }
                }
            }
        } finally {
            activeConn.disconnect()
        }
    }
}
