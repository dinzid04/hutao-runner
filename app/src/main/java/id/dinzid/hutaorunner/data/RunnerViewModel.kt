package id.dinzid.hutaorunner.data

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.os.PowerManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.dinzid.hutaorunner.runtime.BotRuntimeService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class LogEntry(
    val id: Int,
    val time: String,
    val tag: String,
    val text: String,
    val raw: String = text
)

enum class LogFilter(val label: String) {
    ALL("Semua"),
    WA("Pesan WA"),
    ERROR("Error")
}

data class CodeEditorState(
    val isOpen: Boolean = false,
    val relativePath: String = "",
    val absolutePath: String = "",
    val fileName: String = "",
    val extension: String = "JS",
    val content: String = "",
    val dirty: Boolean = false,
    val saving: Boolean = false
)

data class RunnerUiState(
    val running: Boolean = false,
    val online: Boolean = false,
    val bootError: String = "",
    val version: String = "v2.0.2",
    val nodeVersion: String = "v24.23.0",
    val botNumber: String = "",
    val rssMb: Int? = null,
    val uptimeSec: Int = 0,
    val startedAt: String = "--:--",
    val pairingCode: String = "",
    val pluginCount: Int = 0,
    val menuStyle: Int = 1,
    val mongoConnected: Boolean = false,
    val phoneInput: String = "",
    val nodeReady: Boolean = false,
    val ffmpegReady: Boolean = false,
    val scReady: Boolean = false,
    val depsReady: Boolean = false,
    val canvasReady: Boolean = false,
    val batteryIgnored: Boolean = false,
    val theme: ThemePreference = ThemePreference.LIGHT,
    val botConfig: BotConfig = BotConfig(),
    val logs: List<LogEntry> = emptyList(),
    val logFilter: LogFilter = LogFilter.ALL,
    val commandInput: String = "",
    val currentFilePath: String = "",
    val fileSearch: String = "",
    val fileEntries: List<FileEntry> = emptyList(),
    val editor: CodeEditorState = CodeEditorState(),
    val setupProgress: SetupProgress = SetupProgress(),
    val bannerMessage: String? = null
)

class RunnerViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val settingsRepo = SettingsRepository(appContext)
    private val setupManager = BotSetupManager(appContext)
    private val fileRepo = FileManagerRepository(appContext)

    private val _uiState = MutableStateFlow(RunnerUiState())
    val uiState: StateFlow<RunnerUiState> = _uiState.asStateFlow()

    private var lastLogId = 0

    init {
        refreshLocalReadiness()
        val loadedConfig = settingsRepo.loadBotConfig()
        _uiState.update {
            it.copy(
                theme = settingsRepo.loadTheme(),
                botConfig = loadedConfig,
                mongoConnected = loadedConfig.mongoUri.isNotBlank(),
                phoneInput = settingsRepo.loadSavedPhone()
            )
        }
        refreshFileList()
        startPollingLoop()
    }

    fun refreshLocalReadiness() {
        val pm = appContext.getSystemService(Context.POWER_SERVICE) as PowerManager
        val ignored = pm.isIgnoringBatteryOptimizations(appContext.packageName)
        _uiState.update {
            it.copy(
                nodeReady = BotPaths.isNodeReady(appContext),
                ffmpegReady = BotPaths.isFfmpegReady(appContext),
                scReady = BotPaths.isSourceReady(appContext),
                depsReady = BotPaths.isDepsReady(appContext),
                canvasReady = BotPaths.isCanvasOrSharpReady(appContext),
                batteryIgnored = ignored
            )
        }
    }

    private fun startPollingLoop() {
        viewModelScope.launch {
            while (isActive) {
                pollRuntime()
                delay(1600)
            }
        }
    }

    private suspend fun pollRuntime() = withContext(Dispatchers.IO) {
        try {
            val statusJson = httpGet("http://127.0.0.1:${BotRuntimeService.CONTROL_PORT}/status")
            if (statusJson != null) {
                val obj = JSONObject(statusJson)
                val logsJson = httpGet("http://127.0.0.1:${BotRuntimeService.CONTROL_PORT}/logs?since=$lastLogId")
                val incoming = mutableListOf<LogEntry>()
                if (logsJson != null) {
                    val arr = JSONObject(logsJson).optJSONArray("logs")
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val item = arr.getJSONObject(i)
                            val plain = item.optString("text", "")
                            val raw = item.optString("raw", plain).ifEmpty { plain }
                            val entry = LogEntry(
                                id = item.optInt("id"),
                                time = item.optString("time", "--:--"),
                                tag = item.optString("tag", "Sistem"),
                                text = plain,
                                raw = raw
                            )
                            if (entry.id > lastLogId) lastLogId = entry.id
                            incoming.add(entry)
                        }
                    }
                }
                _uiState.update { prev ->
                    val merged = if (incoming.isEmpty()) prev.logs else (prev.logs + incoming).takeLast(450)
                    prev.copy(
                        running = obj.optBoolean("running", true),
                        online = obj.optBoolean("online", false),
                        bootError = obj.optString("bootError", ""),
                        version = obj.optString("version", prev.version).ifBlank { prev.version },
                        nodeVersion = obj.optString("nodeVersion", prev.nodeVersion).ifBlank { prev.nodeVersion },
                        botNumber = obj.optString("botNumber", prev.botNumber),
                        rssMb = obj.optInt("rssMb", -1).takeIf { it >= 0 },
                        uptimeSec = obj.optInt("uptimeSec", 0),
                        startedAt = obj.optString("startedAt", "--:--"),
                        pairingCode = obj.optString("pairingCode", prev.pairingCode),
                        pluginCount = obj.optInt("pluginCount", prev.pluginCount),
                        menuStyle = obj.optInt("menuStyle", prev.menuStyle),
                        mongoConnected = obj.optBoolean("mongoConnected", prev.mongoConnected),
                        logs = merged
                    )
                }
            } else {
                _uiState.update { prev ->
                    val errFile = File(appContext.filesDir, "last-runtime-error.txt")
                    val earlyErr = if (errFile.exists()) errFile.readText().trim() else prev.bootError
                    prev.copy(running = false, online = false, bootError = earlyErr, rssMb = null, uptimeSec = 0)
                }
            }
        } catch (_: Exception) {
            _uiState.update { prev ->
                val errFile = File(appContext.filesDir, "last-runtime-error.txt")
                val earlyErr = if (errFile.exists()) errFile.readText().trim() else prev.bootError
                prev.copy(running = false, online = false, bootError = earlyErr, rssMb = null, uptimeSec = 0)
            }
        }
    }

    fun startBot() {
        refreshLocalReadiness()
        val st = _uiState.value
        if (!st.scReady || !st.depsReady) {
            showBanner("Lengkapi Persiapan runtime dan source code terlebih dahulu.")
            return
        }
        val digits = st.phoneInput.filter { it.isDigit() }
        val errFile = File(appContext.filesDir, "last-runtime-error.txt")
        if (errFile.exists()) errFile.delete()
        lastLogId = 0
        _uiState.update { it.copy(bootError = "", pairingCode = "", logs = emptyList()) }
        BotRuntimeService.start(appContext, if (digits.length >= 9) digits else "")
        showBanner(
            if (digits.length >= 9) {
                "Menjalankan Node.js 24 dan menyiapkan pairing +$digits..."
            } else {
                "Menjalankan runtime Node.js 24 LTS ARM64..."
            }
        )
    }

    fun stopBot() {
        BotRuntimeService.stop(appContext)
        _uiState.update { it.copy(running = false, online = false, bootError = "", rssMb = null, uptimeSec = 0) }
        showBanner("Menghentikan bot lokal...")
    }

    fun restartBot() {
        viewModelScope.launch {
            stopBot()
            delay(900)
            startBot()
        }
    }

    fun updatePhoneInput(value: String) {
        val clean = value.filter { it.isDigit() || it == '+' }.take(18)
        settingsRepo.savePhone(clean)
        _uiState.update { it.copy(phoneInput = clean) }
    }

    fun requestPairingCode() {
        val digits = _uiState.value.phoneInput.filter { it.isDigit() }
        if (digits.length < 9) {
            showBanner("Masukkan nomor WhatsApp yang valid (contoh: 628xxxxxxxxxx).")
            return
        }
        if (!_uiState.value.running) {
            startBot()
            return
        }
        if (_uiState.value.bootError.isNotBlank()) {
            restartBot()
            return
        }
        sendCommand(digits, "Nomor dikirim ke proses pairing. Tunggu kode 8 digit muncul.")
    }

    fun copyPairingCode() {
        val code = _uiState.value.pairingCode
        if (code.isBlank()) {
            showBanner("Belum ada kode pairing yang tersedia.")
            return
        }
        copyText("HuTao Pairing Code", code, "Kode pairing $code disalin ke papan klip.")
    }

    fun copyAllLogs() {
        val text = _uiState.value.logs.joinToString("\n") { it.text }.trim()
        if (text.isEmpty()) {
            showBanner("Belum ada isi terminal untuk disalin.")
            return
        }
        copyText("HuTao Terminal Log", text, "Isi terminal disalin ke papan klip.")
    }

    private fun copyText(label: String, text: String, feedback: String) {
        val cm = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        showBanner(feedback)
    }

    fun toggleAudioMenuQuick(enabled: Boolean) {
        updateBotConfig { it.copy(audioMenu = enabled) }
        saveBotConfig(silent = true)
        if (_uiState.value.running) {
            viewModelScope.launch(Dispatchers.IO) {
                val body = JSONObject().put("audioMenu", enabled).toString()
                httpPost("http://127.0.0.1:${BotRuntimeService.CONTROL_PORT}/quick-setting", body)
            }
        }
        showBanner("Audio Menu ${if (enabled) "diaktifkan" else "dinonaktifkan"}.")
    }

    fun toggleTelegramQuick(enabled: Boolean) {
        updateBotConfig { it.copy(telegramEnabled = enabled) }
        saveBotConfig(silent = true)
        showBanner("Bot Telegram ${if (enabled) "diaktifkan" else "dinonaktifkan"} di settings.js.")
    }

    fun setMenuStyleQuick(styleId: Int) {
        _uiState.update { it.copy(menuStyle = styleId) }
        if (_uiState.value.running) {
            viewModelScope.launch(Dispatchers.IO) {
                val body = JSONObject().put("menuStyle", styleId).toString()
                httpPost("http://127.0.0.1:${BotRuntimeService.CONTROL_PORT}/quick-setting", body)
            }
        }
        showBanner("Style Menu diatur ke Style $styleId.")
    }

    fun updateCommandInput(value: String) {
        _uiState.update { it.copy(commandInput = value) }
    }

    fun submitCommand() {
        val cmd = _uiState.value.commandInput.trim()
        if (cmd.isEmpty()) return
        if (!_uiState.value.running) {
            showBanner("Bot sedang berhenti. Jalankan bot untuk mengirim perintah.")
            return
        }
        _uiState.update { it.copy(commandInput = "") }
        sendCommand(cmd, null)
    }

    private fun sendCommand(text: String, feedback: String?) {
        viewModelScope.launch(Dispatchers.IO) {
            val payload = JSONObject().put("text", text).toString()
            val ok = httpPost("http://127.0.0.1:${BotRuntimeService.CONTROL_PORT}/command", payload)
            withContext(Dispatchers.Main) {
                if (ok) {
                    if (feedback != null) showBanner(feedback)
                } else {
                    showBanner("Gagal mengirim input ke proses bot.")
                }
            }
        }
    }

    fun setLogFilter(filter: LogFilter) {
        _uiState.update { it.copy(logFilter = filter) }
    }

    fun clearLogs() {
        _uiState.update { it.copy(logs = emptyList()) }
        viewModelScope.launch(Dispatchers.IO) {
            httpPost("http://127.0.0.1:${BotRuntimeService.CONTROL_PORT}/clear-logs", "{}")
        }
    }

    fun refreshFileList(path: String = _uiState.value.currentFilePath, query: String = _uiState.value.fileSearch) {
        viewModelScope.launch(Dispatchers.IO) {
            val list = runCatching { fileRepo.listDirectory(path, query) }.getOrDefault(emptyList())
            withContext(Dispatchers.Main) {
                _uiState.update {
                    it.copy(
                        currentFilePath = path,
                        fileSearch = query,
                        fileEntries = list
                    )
                }
            }
        }
    }

    fun updateFileSearch(query: String) {
        refreshFileList(_uiState.value.currentFilePath, query)
    }

    fun openDirectory(relativePath: String) {
        refreshFileList(relativePath, "")
    }

    fun navigateUpDirectory() {
        val cur = _uiState.value.currentFilePath.trim('/')
        if (cur.isEmpty()) return
        val parent = cur.substringBeforeLast('/', "")
        refreshFileList(parent, "")
    }

    fun openFileInEditor(relativePath: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = fileRepo.readFileText(relativePath)
            withContext(Dispatchers.Main) {
                res.onSuccess { text ->
                    val fname = relativePath.substringAfterLast('/')
                    val ext = fname.substringAfterLast('.', "TXT").uppercase()
                    val abs = File(BotPaths.botDir(appContext), relativePath).absolutePath
                    _uiState.update {
                        it.copy(
                            editor = CodeEditorState(
                                isOpen = true,
                                relativePath = relativePath,
                                absolutePath = abs,
                                fileName = fname,
                                extension = ext,
                                content = text,
                                dirty = false,
                                saving = false
                            )
                        )
                    }
                }.onFailure { err ->
                    showBanner(err.message ?: "Gagal membuka file.")
                }
            }
        }
    }

    fun updateEditorContent(newText: String) {
        _uiState.update { it.copy(editor = it.editor.copy(content = newText, dirty = true)) }
    }

    fun closeEditor() {
        _uiState.update { it.copy(editor = CodeEditorState()) }
        refreshFileList()
        _uiState.update { it.copy(botConfig = settingsRepo.loadBotConfig()) }
    }

    fun saveEditorFile(reloadPlugins: Boolean = false) {
        val ed = _uiState.value.editor
        if (!ed.isOpen) return
        _uiState.update { it.copy(editor = it.editor.copy(saving = true)) }
        viewModelScope.launch(Dispatchers.IO) {
            val res = fileRepo.writeFileText(ed.relativePath, ed.content)
            var reloaded = false
            if (res.isSuccess && reloadPlugins && _uiState.value.running) {
                val payload = JSONObject().put("filePath", ed.absolutePath).toString()
                reloaded = httpPost("http://127.0.0.1:${BotRuntimeService.CONTROL_PORT}/reload-plugins", payload)
            }
            withContext(Dispatchers.Main) {
                res.onSuccess {
                    val refreshedCfg = if (ed.relativePath == "settings.js") settingsRepo.loadBotConfig() else _uiState.value.botConfig
                    _uiState.update {
                        it.copy(
                            botConfig = refreshedCfg,
                            editor = it.editor.copy(dirty = false, saving = false)
                        )
                    }
                    refreshFileList()
                    showBanner(
                        when {
                            reloadPlugins && reloaded -> "${ed.fileName} disimpan & plugin dimuat ulang."
                            reloadPlugins -> "${ed.fileName} disimpan. Jalankan bot untuk memuat plugin."
                            else -> "${ed.fileName} berhasil disimpan."
                        }
                    )
                }.onFailure { err ->
                    _uiState.update { it.copy(editor = it.editor.copy(saving = false)) }
                    showBanner("Gagal menyimpan: ${err.message}")
                }
            }
        }
    }

    fun createPluginFromTemplate(name: String, category: String, template: PluginTemplate) {
        val curPath = _uiState.value.currentFilePath
        viewModelScope.launch(Dispatchers.IO) {
            val res = fileRepo.createPluginFromTemplate(curPath, name, category, template)
            withContext(Dispatchers.Main) {
                res.onSuccess { created ->
                    val rel = created.canonicalFile.relativeTo(BotPaths.botDir(appContext).canonicalFile).path.replace("\\", "/")
                    val parentRel = rel.substringBeforeLast('/', "")
                    refreshFileList(parentRel, "")
                    openFileInEditor(rel)
                    showBanner("Plugin ${created.name} dibuat.")
                }.onFailure { err ->
                    showBanner(err.message ?: "Gagal membuat plugin.")
                }
            }
        }
    }

    fun createEmptyFile(name: String) {
        val curPath = _uiState.value.currentFilePath
        viewModelScope.launch(Dispatchers.IO) {
            val res = fileRepo.createEmptyFile(curPath, name)
            withContext(Dispatchers.Main) {
                res.onSuccess { created ->
                    val rel = created.canonicalFile.relativeTo(BotPaths.botDir(appContext).canonicalFile).path.replace("\\", "/")
                    refreshFileList(curPath, "")
                    openFileInEditor(rel)
                    showBanner("File ${created.name} dibuat.")
                }.onFailure { err ->
                    showBanner(err.message ?: "Gagal membuat file.")
                }
            }
        }
    }

    fun createFolder(name: String) {
        val curPath = _uiState.value.currentFilePath
        viewModelScope.launch(Dispatchers.IO) {
            val res = fileRepo.createFolder(curPath, name)
            withContext(Dispatchers.Main) {
                res.onSuccess { created ->
                    refreshFileList(curPath, "")
                    showBanner("Folder ${created.name} dibuat.")
                }.onFailure { err ->
                    showBanner(err.message ?: "Gagal membuat folder.")
                }
            }
        }
    }

    fun renameFileEntry(relativePath: String, newName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = fileRepo.renameEntry(relativePath, newName)
            withContext(Dispatchers.Main) {
                res.onSuccess {
                    refreshFileList()
                    showBanner("Nama diubah menjadi $newName.")
                }.onFailure { err ->
                    showBanner(err.message ?: "Gagal mengubah nama.")
                }
            }
        }
    }

    fun duplicateFileEntry(relativePath: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = fileRepo.duplicateEntry(relativePath)
            withContext(Dispatchers.Main) {
                res.onSuccess { copyFile ->
                    refreshFileList()
                    showBanner("Duplikat dibuat: ${copyFile.name}")
                }.onFailure { err ->
                    showBanner(err.message ?: "Gagal menduplikasi file.")
                }
            }
        }
    }

    fun deleteFileEntry(relativePath: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = fileRepo.deleteEntry(relativePath)
            withContext(Dispatchers.Main) {
                res.onSuccess {
                    refreshFileList()
                    showBanner("Item berhasil dihapus.")
                }.onFailure { err ->
                    showBanner(err.message ?: "Gagal menghapus item.")
                }
            }
        }
    }

    fun importFileFromUri(uri: Uri) {
        val curPath = _uiState.value.currentFilePath
        viewModelScope.launch(Dispatchers.IO) {
            val res = fileRepo.importFromUri(curPath, uri)
            withContext(Dispatchers.Main) {
                res.onSuccess { dest ->
                    refreshFileList(curPath, "")
                    showBanner("File ${dest.name} berhasil diunggah.")
                }.onFailure { err ->
                    showBanner(err.message ?: "Gagal mengunggah file.")
                }
            }
        }
    }

    fun updateTheme(theme: ThemePreference) {
        settingsRepo.saveTheme(theme)
        _uiState.update { it.copy(theme = theme) }
    }

    fun updateBotConfig(transform: (BotConfig) -> BotConfig) {
        _uiState.update { prev ->
            val updated = transform(prev.botConfig)
            prev.copy(
                botConfig = updated,
                mongoConnected = updated.mongoUri.isNotBlank()
            )
        }
    }

    fun saveBotConfig(silent: Boolean = false) {
        val result = settingsRepo.saveBotConfig(_uiState.value.botConfig)
        if (!silent) {
            if (result.isSuccess) {
                showBanner("settings.js tersimpan. Bot auto-reload atau mulai ulang agar aktif penuh.")
            } else {
                showBanner("Gagal menyimpan settings.js: ${result.exceptionOrNull()?.message}")
            }
        }
    }

    fun backupSession() {
        viewModelScope.launch(Dispatchers.IO) {
            val result = settingsRepo.backupSessionZip()
            withContext(Dispatchers.Main) {
                result.onSuccess { file ->
                    showBanner("Cadangan sesi disimpan di ${file.name}")
                }.onFailure { err ->
                    showBanner(err.message ?: "Gagal mencadangkan sesi WA.")
                }
            }
        }
    }

    fun runFullSetup() {
        if (_uiState.value.setupProgress.running) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    setupProgress = SetupProgress(
                        running = true,
                        stageText = "Memulai penyiapan runtime...",
                        fraction = 0.04f,
                        errorText = null
                    )
                )
            }
            if (!BotPaths.isSourceReady(appContext)) {
                val scRes = setupManager.installOrUpdateSource { stage, frac ->
                    _uiState.update {
                        it.copy(
                            setupProgress = it.setupProgress.copy(
                                stageText = stage,
                                fraction = frac * 0.45f
                            )
                        )
                    }
                }
                if (scRes.isFailure) {
                    _uiState.update {
                        it.copy(
                            setupProgress = SetupProgress(
                                running = false,
                                stageText = "Gagal mengunduh source code.",
                                fraction = 0f,
                                errorText = scRes.exceptionOrNull()?.message ?: "Koneksi terputus saat mengunduh SC."
                            )
                        )
                    }
                    return@launch
                }
            }

            val depsRes = setupManager.installDepsBundle { stage, frac ->
                _uiState.update {
                    it.copy(
                        setupProgress = it.setupProgress.copy(
                            stageText = stage,
                            fraction = 0.45f + frac * 0.55f
                        )
                    )
                }
            }
            refreshLocalReadiness()
            if (depsRes.isFailure) {
                _uiState.update {
                    it.copy(
                        setupProgress = SetupProgress(
                            running = false,
                            stageText = "Gagal memasang bundle modul.",
                            fraction = 0.45f,
                            errorText = depsRes.exceptionOrNull()?.message ?: "Unduhan arsip terputus."
                        )
                    )
                }
            } else {
                val cfg = settingsRepo.loadBotConfig()
                refreshFileList("")
                _uiState.update {
                    it.copy(
                        botConfig = cfg,
                        mongoConnected = cfg.mongoUri.isNotBlank(),
                        setupProgress = SetupProgress(
                            running = false,
                            stageText = "Semua komponen lokal siap dijalankan.",
                            fraction = 1f,
                            errorText = null
                        )
                    )
                }
                showBanner("Persiapan selesai. Bot siap dijalankan.")
            }
        }
    }

    fun updateSourceOnly() {
        if (_uiState.value.setupProgress.running) return
        viewModelScope.launch {
            showBanner("Memperbarui source code dari GitHub...")
            val res = setupManager.installOrUpdateSource { _, _ -> }
            refreshLocalReadiness()
            res.onSuccess {
                refreshFileList()
                _uiState.update { it.copy(botConfig = settingsRepo.loadBotConfig()) }
                showBanner("SC HuTao-MD berhasil diperbarui.")
            }.onFailure { err ->
                showBanner("Gagal memperbarui SC: ${err.message}")
            }
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
    }

    private fun showBanner(message: String) {
        _uiState.update { it.copy(bannerMessage = message) }
    }

    private fun httpGet(urlStr: String): String? {
        return try {
            val conn = URL(urlStr).openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.connectTimeout = 900
            conn.readTimeout = 1200
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }.also { conn.disconnect() }
        } catch (_: Exception) {
            null
        }
    }

    private fun httpPost(urlStr: String, body: String): Boolean {
        return try {
            val conn = URL(urlStr).openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.doOutput = true
            conn.connectTimeout = 1200
            conn.readTimeout = 2000
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            OutputStreamWriter(conn.outputStream).use { it.write(body) }
            val ok = conn.responseCode in 200..299
            conn.disconnect()
            ok
        } catch (_: Exception) {
            false
        }
    }
}
