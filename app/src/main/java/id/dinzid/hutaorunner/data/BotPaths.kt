package id.dinzid.hutaorunner.data

import android.content.Context
import java.io.File

object BotPaths {
    fun botDir(context: Context): File = File(context.filesDir, "hutao-md")
    fun tmpDir(context: Context): File = File(context.filesDir, "tmp")
    fun downloadDir(context: Context): File = File(context.filesDir, "downloads")
    fun settingsFile(context: Context): File = File(botDir(context), "settings.js")
    fun sessionDir(context: Context): File = File(botDir(context), "session")
    fun nodeModulesDir(context: Context): File = File(botDir(context), "node_modules")

    fun isSourceReady(context: Context): Boolean = File(botDir(context), "index.js").exists()

    fun isDepsReady(context: Context): Boolean {
        val nm = nodeModulesDir(context)
        return nm.isDirectory && File(nm, "@whiskeysockets/baileys").exists()
    }

    fun isFfmpegReady(context: Context): Boolean {
        val libDir = context.applicationInfo.nativeLibraryDir
        return File(libDir, "libffmpeg.so").exists()
    }

    fun isNodeReady(context: Context): Boolean {
        val libDir = context.applicationInfo.nativeLibraryDir
        return File(libDir, "libnode_bin.so").exists()
    }

    fun isCanvasOrSharpReady(context: Context): Boolean {
        val nm = nodeModulesDir(context)
        return File(nm, "@napi-rs/canvas").exists() ||
            File(nm, "sharp").exists() ||
            File(nm, "canvas").exists()
    }
}
