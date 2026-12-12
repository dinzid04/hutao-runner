package id.dinzid.hutaorunner.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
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

    private fun ensureDir(dir: File): File {
        if (dir.exists() && !dir.isDirectory) {
            dir.delete()
        }
        if (!dir.exists() && !dir.mkdirs() && !dir.exists()) {
            throw IllegalStateException("Tidak dapat membuat direktori penyimpanan: ${dir.absolutePath}")
        }
        return dir
    }

    suspend fun installOrUpdateSource(
        onProgress: (stage: String, fraction: Float) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val botDir = ensureDir(BotPaths.botDir(context))
            val dlDir = ensureDir(BotPaths.downloadDir(context))
            val tmpZip = File(dlDir, "hutao-sc.zip")
            if (tmpZip.exists()) tmpZip.delete()

            onProgress("Mengunduh source code HuTao-MD...", 0.06f)
            downloadWithRetry(SC_ZIP_URL, tmpZip) { dl, total ->
                val label = formatDownloadLabel("Mengunduh SC HuTao-MD", dl, total)
                val frac = if (total > 0) (dl.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0.3f
                onProgress(label, 0.06f + frac * 0.48f)
            }

            if (!tmpZip.exists() || tmpZip.length() < 10240) {
                throw IllegalStateException("Berkas SC tidak lengkap di penyimpanan lokal.")
            }

            onProgress("Mengekstrak source code...", 0.58f)
            val preserveNames = setOf("settings.js", "session", "data")
            val hasSettings = File(botDir, "settings.js").exists()

            ZipInputStream(BufferedInputStream(FileInputStream(tmpZip), 65536)).use { zis ->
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
                                dest.parentFile?.let { ensureDir(it) }
                                if (dest.exists() && dest.isDirectory) dest.deleteRecursively()
                                FileOutputStream(dest).use { out -> zis.copyTo(out, 32768) }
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
            val botDir = ensureDir(BotPaths.botDir(context))
            val dlDir = ensureDir(BotPaths.downloadDir(context))
            val tmpTar = File(dlDir, "hutao-deps.tar.gz")

            onProgress("Mengunduh arsip dependensi ARM64...", 0.05f)
            downloadWithRetry(DEPS_TAR_URL, tmpTar) { dl, total ->
                val label = formatDownloadLabel("Mengunduh modul ARM64", dl, total)
                val frac = if (total > 0) (dl.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0.25f
                onProgress(label, 0.05f + frac * 0.55f)
            }

            if (!tmpTar.exists() || tmpTar.length() < 1024 * 1024) {
                throw IllegalStateException("Arsip dependensi belum selesai terunduh (${tmpTar.length()} byte).")
            }

            onProgress("Mengekstrak node_modules tanpa npm install...", 0.64f)
            val targetModules = BotPaths.nodeModulesDir(context)
            if (targetModules.exists()) {
                targetModules.deleteRecursively()
            }

            var extractedCount = 0
            TarArchiveInputStream(
                GzipCompressorInputStream(BufferedInputStream(FileInputStream(tmpTar), 65536))
            ).use { tis ->
                var entry = tis.nextEntry
                while (entry != null) {
                    val cleanName = entry.name.removePrefix("./").trimStart('/')
                    if (cleanName.isNotEmpty() && !cleanName.contains("..")) {
                        val dest = File(botDir, cleanName)
                        when {
                            entry.isDirectory -> {
                                if (dest.exists() && !dest.isDirectory) dest.delete()
                                dest.mkdirs()
                            }
                            entry.isSymbolicLink || entry.isLink -> {
                                dest.parentFile?.mkdirs()
                            }
                            entry.isFile -> {
                                dest.parentFile?.let { ensureDir(it) }
                                if (dest.exists()) {
                                    if (dest.isDirectory) dest.deleteRecursively() else dest.delete()
                                }
                                FileOutputStream(dest).use { out -> tis.copyTo(out, 32768) }
                                if ((entry.mode and 0x49) != 0) {
                                    dest.setExecutable(true, false)
                                }
                            }
                        }
                        extractedCount++
                        if (extractedCount % 200 == 0) {
                            val est = (0.64f + (extractedCount / 14000f).coerceAtMost(0.34f))
                            onProgress("Mengekstrak modul ($extractedCount berkas)...", est)
                        }
                    }
                    entry = tis.nextEntry
                }
            }
            tmpTar.delete()
            onProgress("Bundle modul ARM64 terpasang.", 1f)
        }
    }

    private suspend fun downloadWithRetry(
        urlStr: String,
        target: File,
        onBytes: (downloaded: Long, total: Long) -> Unit
    ) {
        var lastError: Throwable? = null
        for (attempt in 1..3) {
            try {
                target.parentFile?.let { ensureDir(it) }
                downloadFile(urlStr, target, onBytes)
                return
            } catch (err: Throwable) {
                lastError = err
                if (attempt < 3) {
                    delay(1200L * attempt)
                }
            }
        }
        throw lastError ?: IllegalStateException("Gagal mengunduh berkas setelah 3 percobaan.")
    }

    private fun downloadFile(
        urlStr: String,
        target: File,
        onBytes: (downloaded: Long, total: Long) -> Unit
    ) {
        target.parentFile?.let { ensureDir(it) }
        val existingBytes = if (target.exists() && target.isFile) target.length() else 0L

        var currentUrl = urlStr
        var redirects = 0
        var conn: HttpURLConnection? = null
        var resumeOffset = existingBytes

        while (redirects < 8) {
            val c = URL(currentUrl).openConnection() as HttpURLConnection
            c.instanceFollowRedirects = false
            c.connectTimeout = 25000
            c.readTimeout = 90000
            c.setRequestProperty("User-Agent", "HuTaoRunner/1.0.1")
            c.setRequestProperty("Accept-Encoding", "identity")
            if (resumeOffset > 0L) {
                c.setRequestProperty("Range", "bytes=$resumeOffset-")
            }
            val code = c.responseCode
            if (code in 301..308) {
                val loc = c.getHeaderField("Location")
                    ?: throw IllegalStateException("Redirect kosong (HTTP $code)")
                c.disconnect()
                currentUrl = URL(URL(currentUrl), loc).toString()
                redirects++
            } else if (code == 416) {
                c.disconnect()
                if (target.exists() && target.length() > 0L) {
                    return
                }
                resumeOffset = 0L
                target.delete()
                redirects++
            } else if (code == 206 || code in 200..299) {
                if (code == 200 && resumeOffset > 0L) {
                    resumeOffset = 0L
                    target.delete()
                }
                conn = c
                break
            } else {
                c.disconnect()
                throw IllegalStateException("Server mengembalikan HTTP $code saat mengunduh")
            }
        }

        val activeConn = conn ?: throw IllegalStateException("Terlalu banyak pengalihan saat mengunduh")
        try {
            val contentLen = activeConn.contentLengthLong
            val totalExpected = if (contentLen > 0L) resumeOffset + contentLen else -1L
            target.parentFile?.let { ensureDir(it) }
            val appendMode = resumeOffset > 0L && activeConn.responseCode == 206

            BufferedInputStream(activeConn.inputStream, 65536).use { input ->
                FileOutputStream(target, appendMode).use { output ->
                    val buf = ByteArray(65536)
                    var downloaded = resumeOffset
                    var read = input.read(buf)
                    var lastReport = 0L
                    while (read != -1) {
                        output.write(buf, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        if (now - lastReport >= 180L) {
                            lastReport = now
                            onBytes(downloaded, totalExpected)
                        }
                        read = input.read(buf)
                    }
                    output.flush()
                    onBytes(downloaded, totalExpected)
                }
            }
        } finally {
            activeConn.disconnect()
        }
    }

    private fun formatDownloadLabel(prefix: String, downloaded: Long, total: Long): String {
        val dlMb = downloaded / (1024.0 * 1024.0)
        return if (total > 0L) {
            val totMb = total / (1024.0 * 1024.0)
            String.format(Locale.US, "%s (%.1f / %.1f MB)", prefix, dlMb, totMb)
        } else {
            String.format(Locale.US, "%s (%.1f MB)", prefix, dlMb)
        }
    }
}
