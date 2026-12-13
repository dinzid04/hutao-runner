package id.dinzid.hutaorunner.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class FileEntry(
    val name: String,
    val relativePath: String,
    val absolutePath: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val childCount: Int,
    val lastModified: Long,
    val extension: String
)

data class ZipEntryItem(
    val name: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val compressedBytes: Long
)

data class FileClipboard(
    val sourcePath: String,
    val name: String,
    val isDirectory: Boolean,
    val isMove: Boolean
)

enum class PluginTemplate(val label: String, val ext: String) {
    CJS("Plugin CJS (.js)", "js"),
    ESM("Plugin ESM (.mjs)", "mjs"),
    TSX("Plugin TS (.ts)", "ts")
}

class FileManagerRepository(private val context: Context) {

    private val rootDir: File
        get() = BotPaths.botDir(context).apply { mkdirs() }

    private fun resolveSafe(relativePath: String): File {
        val clean = relativePath.trim().trimStart('/').replace("\\", "/")
        val target = if (clean.isEmpty()) rootDir else File(rootDir, clean)
        val rootCanonical = rootDir.canonicalFile
        val targetCanonical = target.canonicalFile
        if (targetCanonical != rootCanonical && !targetCanonical.path.startsWith(rootCanonical.path + File.separator)) {
            throw SecurityException("Akses di luar folder bot ditolak.")
        }
        return target
    }

    fun listDirectory(relativePath: String, query: String = ""): List<FileEntry> {
        val dir = resolveSafe(relativePath)
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        val rootCanonical = rootDir.canonicalFile
        val needle = query.trim().lowercase(Locale.ROOT)
        val rawFiles = dir.listFiles()?.toList().orEmpty()
        return rawFiles
            .filter { f ->
                if (needle.isEmpty()) true else f.name.lowercase(Locale.ROOT).contains(needle)
            }
            .sortedWith(compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase(Locale.ROOT) })
            .map { f ->
                val rel = f.canonicalFile.relativeTo(rootCanonical).path.replace("\\", "/")
                val ext = if (f.isDirectory) "DIR" else f.extension.uppercase(Locale.ROOT).ifBlank { "FILE" }
                val children = if (f.isDirectory) (f.listFiles()?.size ?: 0) else 0
                FileEntry(
                    name = f.name,
                    relativePath = rel,
                    absolutePath = f.absolutePath,
                    isDirectory = f.isDirectory,
                    sizeBytes = if (f.isFile) f.length() else 0L,
                    childCount = children,
                    lastModified = f.lastModified(),
                    extension = ext
                )
            }
    }

    fun readFileText(relativePath: String): Result<String> = runCatching {
        val file = resolveSafe(relativePath)
        if (!file.exists() || !file.isFile) throw IllegalArgumentException("File tidak ditemukan.")
        if (file.length() > 1_500_000L) throw IllegalStateException("Ukuran file terlalu besar untuk editor teks (> 1,5 MB).")
        file.readText(Charsets.UTF_8)
    }

    fun writeFileText(relativePath: String, content: String): Result<File> = runCatching {
        val file = resolveSafe(relativePath)
        file.parentFile?.mkdirs()
        file.writeText(content, Charsets.UTF_8)
        file
    }

    fun createFolder(parentRelative: String, folderName: String): Result<File> = runCatching {
        val safeName = sanitizeName(folderName)
        val parent = resolveSafe(parentRelative)
        val dir = resolveSafe(joinPath(parentRelative, safeName))
        if (dir.exists()) throw IllegalStateException("Folder sudah ada.")
        if (!parent.exists()) parent.mkdirs()
        if (!dir.mkdirs()) throw IllegalStateException("Gagal membuat folder.")
        dir
    }

    fun createEmptyFile(parentRelative: String, fileName: String, initialContent: String = ""): Result<File> = runCatching {
        val safeName = sanitizeName(fileName)
        val file = resolveSafe(joinPath(parentRelative, safeName))
        if (file.exists()) throw IllegalStateException("File sudah ada.")
        file.parentFile?.mkdirs()
        file.writeText(initialContent, Charsets.UTF_8)
        file
    }

    fun createPluginFromTemplate(
        parentRelative: String,
        rawName: String,
        category: String,
        template: PluginTemplate
    ): Result<File> = runCatching {
        val base = rawName.trim()
            .lowercase(Locale.ROOT)
            .replace(Regex("""\.(js|mjs|cjs|ts|tsx)$"""), "")
            .replace(Regex("""[^a-z0-9_-]"""), "")
        if (base.isBlank()) throw IllegalArgumentException("Nama plugin tidak valid.")
        val safeCat = category.trim().lowercase(Locale.ROOT).replace(Regex("""[^a-z0-9_-]"""), "").ifBlank { "tools" }
        val targetDirRel = if (parentRelative.isBlank()) "src/plugins/$safeCat" else parentRelative
        val fileName = "$base.${template.ext}"
        val file = resolveSafe(joinPath(targetDirRel, fileName))
        if (file.exists()) throw IllegalStateException("Plugin $fileName sudah ada.")
        file.parentFile?.mkdirs()
        file.writeText(buildPluginTemplateContent(base, safeCat, template), Charsets.UTF_8)
        file
    }

    fun renameEntry(relativePath: String, newName: String): Result<File> = runCatching {
        val safeName = sanitizeName(newName)
        val source = resolveSafe(relativePath)
        if (!source.exists()) throw IllegalArgumentException("Item tidak ditemukan.")
        val parentRel = relativePath.substringBeforeLast('/', "")
        val target = resolveSafe(joinPath(parentRel, safeName))
        if (target.exists()) throw IllegalStateException("Nama tujuan sudah dipakai.")
        if (!source.renameTo(target)) throw IllegalStateException("Gagal mengganti nama.")
        target
    }

    fun duplicateEntry(relativePath: String): Result<File> = runCatching {
        val source = resolveSafe(relativePath)
        if (!source.exists()) throw IllegalArgumentException("Item tidak ditemukan.")
        val base = if (source.isDirectory) source.name else source.nameWithoutExtension
        val ext = if (source.isDirectory) "" else source.extension
        val parentRel = relativePath.substringBeforeLast('/', "")
        var idx = 1
        var target: File
        do {
            val candidate = if (ext.isNotBlank()) "${base}_copy$idx.$ext" else "${base}_copy$idx"
            target = resolveSafe(joinPath(parentRel, candidate))
            idx++
        } while (target.exists())
        if (source.isDirectory) {
            source.copyRecursively(target, overwrite = false)
        } else {
            source.copyTo(target, overwrite = false)
        }
        target
    }

    fun copyEntryTo(sourceRelative: String, destDirRelative: String): Result<File> = runCatching {
        val source = resolveSafe(sourceRelative)
        if (!source.exists()) throw IllegalArgumentException("Sumber tidak ditemukan.")
        val destDir = resolveSafe(destDirRelative)
        if (!destDir.exists()) destDir.mkdirs()
        var target = resolveSafe(joinPath(destDirRelative, source.name))
        if (target.canonicalFile == source.canonicalFile || target.exists()) {
            val base = if (source.isDirectory) source.name else source.nameWithoutExtension
            val ext = if (source.isDirectory) "" else source.extension
            var idx = 1
            do {
                val cand = if (ext.isNotBlank()) "${base}_copy$idx.$ext" else "${base}_copy$idx"
                target = resolveSafe(joinPath(destDirRelative, cand))
                idx++
            } while (target.exists())
        }
        if (source.isDirectory && target.canonicalPath.startsWith(source.canonicalPath + File.separator)) {
            throw IllegalArgumentException("Tidak bisa menyalin folder ke dalam dirinya sendiri.")
        }
        if (source.isDirectory) {
            source.copyRecursively(target, overwrite = false)
        } else {
            source.copyTo(target, overwrite = false)
        }
        target
    }

    fun moveEntryTo(sourceRelative: String, destDirRelative: String): Result<File> = runCatching {
        val source = resolveSafe(sourceRelative)
        if (!source.exists()) throw IllegalArgumentException("Sumber tidak ditemukan.")
        val destDir = resolveSafe(destDirRelative)
        if (!destDir.exists()) destDir.mkdirs()
        val target = resolveSafe(joinPath(destDirRelative, source.name))
        if (target.canonicalFile == source.canonicalFile) return@runCatching target
        if (source.isDirectory && target.canonicalPath.startsWith(source.canonicalPath + File.separator)) {
            throw IllegalArgumentException("Tidak bisa memindahkan folder ke dalam dirinya sendiri.")
        }
        if (target.exists()) throw IllegalStateException("File atau folder dengan nama sama sudah ada di tujuan.")
        if (!source.renameTo(target)) {
            if (source.isDirectory) {
                source.copyRecursively(target, overwrite = false)
                source.deleteRecursively()
            } else {
                source.copyTo(target, overwrite = false)
                source.delete()
            }
        }
        target
    }

    fun listZipEntries(relativePath: String): Result<List<ZipEntryItem>> = runCatching {
        val file = resolveSafe(relativePath)
        if (!file.exists() || !file.isFile) throw IllegalArgumentException("File ZIP tidak ditemukan.")
        listZipEntriesFromFile(file)
    }

    fun readZipEntryText(relativePath: String, entryName: String): Result<String> = runCatching {
        val file = resolveSafe(relativePath)
        readZipEntryTextFromFile(file, entryName)
    }

    fun extractZip(relativePath: String): Result<File> = runCatching {
        val zipFile = resolveSafe(relativePath)
        if (!zipFile.exists() || !zipFile.isFile) throw IllegalArgumentException("File ZIP tidak ditemukan.")
        val parentDir = zipFile.parentFile ?: rootDir
        val destCanonical = parentDir.canonicalFile
        ZipInputStream(FileInputStream(zipFile)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val outFile = File(parentDir, entry.name)
                val outCanonical = outFile.canonicalFile
                if (!outCanonical.path.startsWith(destCanonical.path + File.separator) && outCanonical != destCanonical) {
                    throw SecurityException("Path tidak valid di dalam ZIP: ${entry.name}")
                }
                if (entry.isDirectory) {
                    outFile.mkdirs()
                } else {
                    outFile.parentFile?.mkdirs()
                    FileOutputStream(outFile).use { fos -> zis.copyTo(fos) }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        parentDir
    }

    fun compressToZip(relativePath: String): Result<File> = runCatching {
        val source = resolveSafe(relativePath)
        if (!source.exists()) throw IllegalArgumentException("Item tidak ditemukan.")
        val parentRel = relativePath.substringBeforeLast('/', "")
        val baseName = if (source.isDirectory) source.name else source.nameWithoutExtension
        var zipTarget = resolveSafe(joinPath(parentRel, "$baseName.zip"))
        var idx = 1
        while (zipTarget.exists()) {
            zipTarget = resolveSafe(joinPath(parentRel, "${baseName}_$idx.zip"))
            idx++
        }
        ZipOutputStream(FileOutputStream(zipTarget)).use { zos ->
            fun addRec(file: File, basePath: String) {
                if (file.isDirectory) {
                    val dirEntry = if (basePath.endsWith("/")) basePath else "$basePath/"
                    zos.putNextEntry(ZipEntry(dirEntry))
                    zos.closeEntry()
                    file.listFiles()?.forEach { child ->
                        addRec(child, "$dirEntry${child.name}")
                    }
                } else {
                    zos.putNextEntry(ZipEntry(basePath))
                    FileInputStream(file).use { fis -> fis.copyTo(zos) }
                    zos.closeEntry()
                }
            }
            addRec(source, source.name)
        }
        zipTarget
    }

    fun deleteEntry(relativePath: String): Result<Unit> = runCatching {
        val target = resolveSafe(relativePath)
        if (target.canonicalFile == rootDir.canonicalFile) {
            throw SecurityException("Folder utama bot tidak boleh dihapus.")
        }
        if (!target.exists()) return@runCatching
        val deleted = if (target.isDirectory) target.deleteRecursively() else target.delete()
        if (!deleted) throw IllegalStateException("Gagal menghapus ${target.name}.")
    }

    fun importFromUri(parentRelative: String, uri: Uri): Result<File> = runCatching {
        val displayName = resolveDisplayName(uri) ?: "upload_${System.currentTimeMillis()}.bin"
        val safeName = sanitizeName(displayName)
        val dest = resolveSafe(joinPath(parentRelative, safeName))
        dest.parentFile?.mkdirs()
        context.contentResolver.openInputStream(uri)?.use { input ->
            dest.outputStream().use { output ->
                input.copyTo(output)
            }
        } ?: throw IllegalStateException("Gagal membaca file yang dipilih.")
        dest
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            }
        }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/')
    }

    private fun sanitizeName(raw: String): String {
        val cleaned = raw.trim().replace("/", "").replace("\\", "")
        if (cleaned.isEmpty() || cleaned == "." || cleaned == "..") {
            throw IllegalArgumentException("Nama file atau folder tidak valid.")
        }
        return cleaned
    }

    private fun joinPath(parent: String, child: String): String {
        val cleanParent = parent.trim().trim('/')
        return if (cleanParent.isEmpty()) child else "$cleanParent/$child"
    }

    private fun buildPluginTemplateContent(name: String, category: String, template: PluginTemplate): String {
        return when (template) {
            PluginTemplate.CJS -> """
                module.exports = {
                    name: '$name',
                    category: '$category',
                    commands: ['$name'],

                    async execute({ Reply, text }) {
                        const pesan = text ? `Halo: ${'$'}{text}` : 'Fitur $name aktif di HuTao Runner.';
                        await Reply(pesan);
                    }
                };
            """.trimIndent() + "\n"

            PluginTemplate.ESM -> """
                export default {
                    name: '$name',
                    category: '$category',
                    commands: ['$name'],

                    async execute({ Reply, text }) {
                        const pesan = text ? `Halo: ${'$'}{text}` : 'Plugin ESM $name aktif.';
                        await Reply(pesan);
                    }
                };
            """.trimIndent() + "\n"

            PluginTemplate.TSX -> """
                interface PluginContext {
                    Reply: (msg: string) => Promise<void>;
                    text: string;
                }

                export default {
                    name: '$name',
                    category: '$category',
                    commands: ['$name'],

                    async execute({ Reply, text }: PluginContext): Promise<void> {
                        const out = text ? `Output: ${'$'}{text}` : 'Plugin TypeScript $name aktif.';
                        await Reply(out);
                    }
                };
            """.trimIndent() + "\n"
        }
    }

    companion object {
        fun listZipEntriesFromFile(file: File): List<ZipEntryItem> {
            val out = mutableListOf<ZipEntryItem>()
            ZipFile(file).use { zf ->
                val en = zf.entries()
                while (en.hasMoreElements()) {
                    val e = en.nextElement()
                    out.add(
                        ZipEntryItem(
                            name = e.name,
                            isDirectory = e.isDirectory,
                            sizeBytes = maxOf(0L, e.size),
                            compressedBytes = maxOf(0L, e.compressedSize)
                        )
                    )
                }
            }
            return out.sortedWith(compareBy<ZipEntryItem> { !it.isDirectory }.thenBy { it.name.lowercase(Locale.ROOT) })
        }

        fun readZipEntryTextFromFile(file: File, entryName: String): String {
            ZipFile(file).use { zf ->
                val entry = zf.getEntry(entryName) ?: throw IllegalArgumentException("Entry tidak ditemukan di ZIP.")
                if (entry.size > 1_000_000L) throw IllegalStateException("File di dalam ZIP terlalu besar untuk pratinjau (> 1 MB).")
                return zf.getInputStream(entry).bufferedReader(Charsets.UTF_8).use { it.readText() }
            }
        }

        fun formatSize(bytes: Long): String {
            return when {
                bytes < 1024L -> "$bytes B"
                bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
                else -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
            }
        }

        fun formatDate(millis: Long): String {
            if (millis <= 0L) return ""
            return SimpleDateFormat("dd MMM HH:mm", Locale("id", "ID")).format(Date(millis))
        }
    }
}
