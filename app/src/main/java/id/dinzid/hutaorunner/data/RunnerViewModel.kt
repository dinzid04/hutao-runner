package id.dinzid.hutaorunner.data

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.os.PowerManager
import android.provider.OpenableColumns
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    val saving: Boolean = false,
    val markdownPreview: Boolean = false,
    val readOnly: Boolean = false
)

data class ZipInspectorState(
    val isOpen: Boolean = false,
    val archivePath: String = "",
    val archiveName: String = "",
    val cachedLocalPath: String = "",
    val entries: List<ZipEntryItem> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null
)

data class RunnerUiState(
    val panelConfig: PanelConfig = PanelConfig(),
    val panelConnected: Boolean = false,
    val panelServerName: String = "",
    val panelCpuPercent: Double = 0.0,
    val panelConnecting: Boolean = false,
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
    val fileBusyMessage: String? = null,
    val fileClipboard: FileClipboard? = null,
    val zipInspector: ZipInspectorState = ZipInspectorState(),
    val editor: CodeEditorState = CodeEditorState(),
    val setupProgress: SetupProgress = SetupProgress(),
    val bannerMessage: String? = null
) {
    val isPanelMode: Boolean
        get() = panelConfig.mode == RuntimeMode.PANEL && panelConfig.isConfigured
}

class RunnerViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val settingsRepo = SettingsRepository(appContext)
    private val setupManager = BotSetupManager(appContext)
    private val fileRepo = FileManagerRepository(appContext)
    private val pteroClient = PterodactylClient()

    private val _uiState = MutableStateFlow(RunnerUiState())
    val uiState: StateFlow<RunnerUiState> = _uiState.asStateFlow()

    private var lastLogId = 0
    private var panelLogSeq = 1
    private val ansiStripRegex = Regex("""\u001B\[[0-9;?]*[ -/]*[@-~]""")

    init {
        refreshLocalReadiness()
        val savedPanel = settingsRepo.loadPanelConfig()
        val loadedConfig = settingsRepo.loadBotConfig()
        _uiState.update {
            it.copy(
                panelConfig = savedPanel,
                theme = settingsRepo.loadTheme(),
                botConfig = loadedConfig,
                mongoConnected = loadedConfig.mongoUri.isNotBlank(),
                phoneInput = settingsRepo.loadSavedPhone()
            )
        }
        if (savedPanel.mode == RuntimeMode.PANEL && savedPanel.isConfigured) {
            connectPanelRuntime(savedPanel, silent = true)
        } else {
            refreshFileList()
        }
        startPollingLoop()
    }

    override fun onCleared() {
        pteroClient.disconnectConsole()
        super.onCleared()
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

    fun updatePanelConfigFields(transform: (PanelConfig) -> PanelConfig) {
        _uiState.update { it.copy(panelConfig = transform(it.panelConfig)) }
    }

    fun switchToLocalMode() {
        pteroClient.disconnectConsole()
        val next = _uiState.value.panelConfig.copy(mode = RuntimeMode.LOCAL)
        settingsRepo.savePanelConfig(next)
        val localCfg = settingsRepo.loadBotConfig()
        _uiState.update {
            it.copy(
                panelConfig = next,
                panelConnected = false,
                panelServerName = "",
                running = false,
                online = false,
                rssMb = null,
                uptimeSec = 0,
                logs = emptyList(),
                currentFilePath = "",
                botConfig = localCfg,
                mongoConnected = localCfg.mongoUri.isNotBlank()
            )
        }
        lastLogId = 0
        refreshLocalReadiness()
        refreshFileList("")
        showBanner("Beralih ke Mode Lokal (Node.js 24 ARM64 di HP).")
    }

    fun connectAndActivatePanel() {
        val cfg = _uiState.value.panelConfig.copy(mode = RuntimeMode.PANEL)
        if (!cfg.isConfigured) {
            showBanner("Isi Domain Panel (https://...), Client API Key (ptlc_), dan Server ID.")
            return
        }
        connectPanelRuntime(cfg, silent = false)
    }

    private fun connectPanelRuntime(cfg: PanelConfig, silent: Boolean) {
        _uiState.update { it.copy(panelConnecting = true, bootError = "") }
        viewModelScope.launch(Dispatchers.IO) {
            val testRes = pteroClient.testConnection(cfg)
            if (testRes.isFailure) {
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(panelConnecting = false, panelConnected = false) }
                    if (!silent) {
                        showBanner("Gagal terhubung ke panel: ${testRes.exceptionOrNull()?.message}")
                    }
                }
                return@launch
            }
            val srvName = testRes.getOrDefault(cfg.serverId)
            settingsRepo.savePanelConfig(cfg)
            BotRuntimeService.stop(appContext)

            val settingsSrc = pteroClient.readFile(cfg, "settings.js").getOrNull()
            val parsedCfg = if (!settingsSrc.isNullOrBlank()) {
                settingsRepo.parseBotConfigFromSource(settingsSrc)
            } else {
                _uiState.value.botConfig
            }

            withContext(Dispatchers.Main) {
                _uiState.update {
                    it.copy(
                        panelConfig = cfg,
                        panelConnected = true,
                        panelConnecting = false,
                        panelServerName = srvName,
                        botConfig = parsedCfg,
                        mongoConnected = parsedCfg.mongoUri.isNotBlank(),
                        logs = emptyList(),
                        currentFilePath = "",
                        bootError = ""
                    )
                }
                if (!silent) {
                    showBanner("Terhubung ke Panel: $srvName (hemat baterai, tanpa background lokal).")
                }
            }
            refreshFileList("")
            pteroClient.connectConsole(
                cfg = cfg,
                onLine = { rawLine -> ingestPanelLine(rawLine) },
                onStatus = { st ->
                    _uiState.update {
                        it.copy(
                            running = st == "running" || st == "starting",
                            online = st == "running"
                        )
                    }
                },
                onError = { msg ->
                    ingestPanelLine("\u001B[38;2;255;123;114m[Panel WS] $msg\u001B[0m")
                }
            )
        }
    }

    private fun ingestPanelLine(rawChunk: String) {
        val now = SimpleDateFormat("HH:mm", Locale.US).format(Date())
        val lines = rawChunk.replace("\r", "").split("\n")
        val batch = mutableListOf<LogEntry>()
        var detectedCode: String? = null
        var detectedNum: String? = null

        for (line in lines) {
            val plain = ansiStripRegex.replace(line, "")
            val trimmed = plain.trim()
            if (trimmed.isEmpty()) continue
            val pairMatch = Regex("""PAIRING\s*CODE\s*:\s*([A-Z0-9]{4}-[A-Z0-9]{4}|[A-Z0-9]{8})""", RegexOption.IGNORE_CASE).find(trimmed)
            if (pairMatch != null) {
                val rawC = pairMatch.groupValues[1].uppercase().replace("-", "")
                detectedCode = if (rawC.length == 8) "${rawC.substring(0, 4)}-${rawC.substring(4)}" else pairMatch.groupValues[1]
            }
            val numMatch = Regex("""Nomor\s*:\s*(\+?\d{8,16})""", RegexOption.IGNORE_CASE).find(trimmed)
            if (numMatch != null) detectedNum = numMatch.groupValues[1]

            val tag = when {
                Regex("""error|gagal|exception|fatal|crash|bad mac""", RegexOption.IGNORE_CASE).containsMatchIn(trimmed) -> "Error"
                Regex("""OWNER|PRIVATE|GROUP|Pesan|Pairing|ONLINE|Kontak|Lokasi|JID""", RegexOption.IGNORE_CASE).containsMatchIn(trimmed) -> "WA"
                else -> "Sistem"
            }
            batch.add(LogEntry(id = panelLogSeq++, time = now, tag = tag, text = plain.take(600), raw = line.take(1400)))
        }
        if (batch.isEmpty()) return
        _uiState.update { prev ->
            prev.copy(
                pairingCode = detectedCode ?: prev.pairingCode,
                botNumber = detectedNum ?: prev.botNumber,
                logs = (prev.logs + batch).takeLast(450)
            )
        }
    }

    private fun startPollingLoop() {
        viewModelScope.launch {
            while (isActive) {
                if (_uiState.value.isPanelMode) {
                    pollPanelRuntime()
                    delay(3200)
                } else {
                    pollLocalRuntime()
                    delay(1600)
                }
            }
        }
    }

    private suspend fun pollPanelRuntime() = withContext(Dispatchers.IO) {
        val cfg = _uiState.value.panelConfig
        if (!cfg.isConfigured) return@withContext
        val res = pteroClient.fetchResources(cfg)
        res.onSuccess { r ->
            _uiState.update { prev ->
                prev.copy(
                    panelConnected = true,
                    running = r.state == "running" || r.state == "starting",
                    online = r.state == "running",
                    rssMb = r.memoryMb,
                    panelCpuPercent = r.cpuPercent,
                    uptimeSec = r.uptimeSec,
                    bootError = ""
                )
            }
        }.onFailure {
            _uiState.update { prev -> prev.copy(panelConnected = false) }
        }
    }

    private suspend fun pollLocalRuntime() = withContext(Dispatchers.IO) {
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
        if (_uiState.value.isPanelMode) {
            sendPanelPower("start", "Mengirim sinyal Start ke server Panel...")
            return
        }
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
        if (_uiState.value.isPanelMode) {
            sendPanelPower("stop", "Mengirim sinyal Stop ke server Panel...")
            return
        }
        BotRuntimeService.stop(appContext)
        _uiState.update { it.copy(running = false, online = false, bootError = "", rssMb = null, uptimeSec = 0) }
        showBanner("Menghentikan bot lokal...")
    }

    fun restartBot() {
        if (_uiState.value.isPanelMode) {
            sendPanelPower("restart", "Memulai ulang server Panel...")
            return
        }
        viewModelScope.launch {
            stopBot()
            delay(900)
            startBot()
        }
    }

    private fun sendPanelPower(signal: String, msg: String) {
        val cfg = _uiState.value.panelConfig
        showBanner(msg)
        viewModelScope.launch(Dispatchers.IO) {
            val res = pteroClient.sendPower(cfg, signal)
            withContext(Dispatchers.Main) {
                res.onFailure { err -> showBanner(err.message ?: "Perintah panel gagal.") }
            }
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
        if (!_uiState.value.isPanelMode && _uiState.value.bootError.isNotBlank()) {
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
        if (!_uiState.value.isPanelMode && _uiState.value.running) {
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
        if (_uiState.value.isPanelMode) {
            sendCommand(".setmenu $styleId", "Perintah .setmenu $styleId dikirim ke Panel.")
            return
        }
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
            val ok = if (_uiState.value.isPanelMode) {
                ingestPanelLine("\u001B[38;2;255;123;114m>\u001B[0m $text")
                pteroClient.sendCommand(_uiState.value.panelConfig, text).isSuccess
            } else {
                val payload = JSONObject().put("text", text).toString()
                httpPost("http://127.0.0.1:${BotRuntimeService.CONTROL_PORT}/command", payload)
            }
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
        if (!_uiState.value.isPanelMode) {
            viewModelScope.launch(Dispatchers.IO) {
                httpPost("http://127.0.0.1:${BotRuntimeService.CONTROL_PORT}/clear-logs", "{}")
            }
        }
    }

    fun refreshFileList(
        path: String = _uiState.value.currentFilePath,
        query: String = _uiState.value.fileSearch,
        showLoading: Boolean = false
    ) {
        val label = if (path.isBlank()) "root" else path.substringAfterLast('/')
        if (showLoading) {
            _uiState.update { it.copy(fileBusyMessage = "Memuat folder $label...") }
        }
        viewModelScope.launch(Dispatchers.IO) {
            val list = if (_uiState.value.isPanelMode) {
                pteroClient.listFiles(_uiState.value.panelConfig, path, query).getOrDefault(emptyList())
            } else {
                runCatching { fileRepo.listDirectory(path, query) }.getOrDefault(emptyList())
            }
            withContext(Dispatchers.Main) {
                _uiState.update {
                    it.copy(
                        currentFilePath = path,
                        fileSearch = query,
                        fileEntries = list,
                        fileBusyMessage = if (showLoading) null else it.fileBusyMessage
                    )
                }
            }
        }
    }

    fun updateFileSearch(query: String) {
        refreshFileList(_uiState.value.currentFilePath, query, showLoading = false)
    }

    fun openDirectory(relativePath: String) {
        refreshFileList(relativePath, "", showLoading = true)
    }

    fun navigateUpDirectory() {
        val cur = _uiState.value.currentFilePath.trim('/')
        if (cur.isEmpty()) return
        val parent = cur.substringBeforeLast('/', "")
        refreshFileList(parent, "", showLoading = true)
    }

    fun openFileInEditor(relativePath: String) {
        val fname = relativePath.substringAfterLast('/')
        val ext = fname.substringAfterLast('.', "TXT").uppercase(Locale.ROOT)
        if (ext == "ZIP" || ext == "JAR" || ext == "APK") {
            openZipInspector(relativePath)
            return
        }
        _uiState.update { it.copy(fileBusyMessage = "Membuka $fname...") }
        viewModelScope.launch(Dispatchers.IO) {
            val res = if (_uiState.value.isPanelMode) {
                pteroClient.readFile(_uiState.value.panelConfig, relativePath)
            } else {
                fileRepo.readFileText(relativePath)
            }
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(fileBusyMessage = null) }
                res.onSuccess { text ->
                    val isMd = ext == "MD" || ext == "MARKDOWN"
                    val abs = if (_uiState.value.isPanelMode) {
                        "/${relativePath.trim('/')}"
                    } else {
                        File(BotPaths.botDir(appContext), relativePath).absolutePath
                    }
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
                                saving = false,
                                markdownPreview = isMd,
                                readOnly = false
                            )
                        )
                    }
                }.onFailure { err ->
                    showBanner(err.message ?: "Gagal membuka file.")
                }
            }
        }
    }

    fun openZipInspector(relativePath: String) {
        val fname = relativePath.substringAfterLast('/')
        _uiState.update {
            it.copy(
                fileBusyMessage = "Membuka arsip $fname...",
                zipInspector = ZipInspectorState(
                    isOpen = true,
                    archivePath = relativePath,
                    archiveName = fname,
                    loading = true
                )
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            val result = runCatching {
                if (_uiState.value.isPanelMode) {
                    val cacheFile = File(appContext.cacheDir, "zip_preview_${System.currentTimeMillis()}.zip")
                    pteroClient.downloadFileToTemp(_uiState.value.panelConfig, relativePath, cacheFile).getOrThrow()
                    val entries = FileManagerRepository.listZipEntriesFromFile(cacheFile)
                    cacheFile.absolutePath to entries
                } else {
                    val entries = fileRepo.listZipEntries(relativePath).getOrThrow()
                    val localFile = File(BotPaths.botDir(appContext), relativePath)
                    localFile.absolutePath to entries
                }
            }
            withContext(Dispatchers.Main) {
                result.onSuccess { (localPath, entries) ->
                    _uiState.update {
                        it.copy(
                            fileBusyMessage = null,
                            zipInspector = ZipInspectorState(
                                isOpen = true,
                                archivePath = relativePath,
                                archiveName = fname,
                                cachedLocalPath = localPath,
                                entries = entries,
                                loading = false,
                                error = null
                            )
                        )
                    }
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(
                            fileBusyMessage = null,
                            zipInspector = it.zipInspector.copy(
                                loading = false,
                                error = err.message ?: "Gagal membaca isi arsip ZIP."
                            )
                        )
                    }
                }
            }
        }
    }

    fun openZipEntryPreview(entryName: String) {
        val zipState = _uiState.value.zipInspector
        if (zipState.cachedLocalPath.isBlank()) return
        val fname = entryName.substringAfterLast('/')
        _uiState.update { it.copy(fileBusyMessage = "Membaca $fname dari ZIP...") }
        viewModelScope.launch(Dispatchers.IO) {
            val res = runCatching {
                FileManagerRepository.readZipEntryTextFromFile(File(zipState.cachedLocalPath), entryName)
            }
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(fileBusyMessage = null) }
                res.onSuccess { text ->
                    val ext = fname.substringAfterLast('.', "TXT").uppercase(Locale.ROOT)
                    _uiState.update {
                        it.copy(
                            editor = CodeEditorState(
                                isOpen = true,
                                relativePath = "${zipState.archiveName} :: $entryName",
                                absolutePath = "",
                                fileName = fname,
                                extension = ext,
                                content = text,
                                dirty = false,
                                saving = false,
                                markdownPreview = ext == "MD" || ext == "MARKDOWN",
                                readOnly = true
                            )
                        )
                    }
                }.onFailure { err ->
                    showBanner(err.message ?: "File di dalam ZIP tidak bisa dibuka sebagai teks.")
                }
            }
        }
    }

    fun closeZipInspector() {
        val cached = _uiState.value.zipInspector.cachedLocalPath
        if (cached.startsWith(appContext.cacheDir.absolutePath)) {
            runCatching { File(cached).delete() }
        }
        _uiState.update { it.copy(zipInspector = ZipInspectorState()) }
    }

    fun extractArchive(relativePath: String) {
        val fname = relativePath.substringAfterLast('/')
        _uiState.update { it.copy(fileBusyMessage = "Mengekstrak $fname...") }
        viewModelScope.launch(Dispatchers.IO) {
            val res = if (_uiState.value.isPanelMode) {
                pteroClient.decompressArchive(_uiState.value.panelConfig, relativePath)
            } else {
                fileRepo.extractZip(relativePath).map { Unit }
            }
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(fileBusyMessage = null) }
                res.onSuccess {
                    closeZipInspector()
                    refreshFileList(showLoading = true)
                    showBanner("Arsip $fname berhasil diekstrak.")
                }.onFailure { err ->
                    showBanner(err.message ?: "Gagal mengekstrak arsip.")
                }
            }
        }
    }

    fun compressItem(relativePath: String) {
        val fname = relativePath.substringAfterLast('/')
        _uiState.update { it.copy(fileBusyMessage = "Mengompres $fname ke ZIP...") }
        viewModelScope.launch(Dispatchers.IO) {
            val res = if (_uiState.value.isPanelMode) {
                pteroClient.compressItem(_uiState.value.panelConfig, relativePath)
            } else {
                fileRepo.compressToZip(relativePath).map { Unit }
            }
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(fileBusyMessage = null) }
                res.onSuccess {
                    refreshFileList(showLoading = true)
                    showBanner("$fname berhasil dikompres menjadi arsip.")
                }.onFailure { err ->
                    showBanner(err.message ?: "Gagal mengompres item.")
                }
            }
        }
    }

    fun setFileClipboard(entry: FileEntry, isMove: Boolean) {
        _uiState.update {
            it.copy(
                fileClipboard = FileClipboard(
                    sourcePath = entry.relativePath,
                    name = entry.name,
                    isDirectory = entry.isDirectory,
                    isMove = isMove
                )
            )
        }
        val verb = if (isMove) "Siap dipindahkan" else "Disalin ke clipboard"
        showBanner("$verb: ${entry.name}. Buka folder tujuan lalu ketuk Tempel.")
    }

    fun clearFileClipboard() {
        _uiState.update { it.copy(fileClipboard = null) }
    }

    fun pasteClipboardHere() {
        val clip = _uiState.value.fileClipboard ?: return
        val destDir = _uiState.value.currentFilePath
        val verb = if (clip.isMove) "Memindahkan" else "Menyalin"
        _uiState.update { it.copy(fileBusyMessage = "$verb ${clip.name}...") }
        viewModelScope.launch(Dispatchers.IO) {
            val res = if (_uiState.value.isPanelMode) {
                if (clip.isMove) {
                    pteroClient.moveFile(_uiState.value.panelConfig, clip.sourcePath, destDir)
                } else {
                    pteroClient.copyFileTo(_uiState.value.panelConfig, clip.sourcePath, destDir, clip.isDirectory)
                }
            } else {
                if (clip.isMove) {
                    fileRepo.moveEntryTo(clip.sourcePath, destDir).map { Unit }
                } else {
                    fileRepo.copyEntryTo(clip.sourcePath, destDir).map { Unit }
                }
            }
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(fileBusyMessage = null) }
                res.onSuccess {
                    _uiState.update { it.copy(fileClipboard = null) }
                    refreshFileList(destDir, "", showLoading = true)
                    showBanner("${clip.name} berhasil ${if (clip.isMove) "dipindahkan" else "disalin"}.")
                }.onFailure { err ->
                    showBanner(err.message ?: "Gagal menempel ${clip.name}.")
                }
            }
        }
    }

    fun toggleMarkdownPreview() {
        _uiState.update {
            it.copy(editor = it.editor.copy(markdownPreview = !it.editor.markdownPreview))
        }
    }

    fun updateEditorContent(newText: String) {
        _uiState.update { it.copy(editor = it.editor.copy(content = newText, dirty = true)) }
    }

    fun closeEditor() {
        _uiState.update { it.copy(editor = CodeEditorState()) }
        refreshFileList()
        if (!_uiState.value.isPanelMode) {
            _uiState.update { it.copy(botConfig = settingsRepo.loadBotConfig()) }
        }
    }

    fun saveEditorFile(reloadPlugins: Boolean = false) {
        val ed = _uiState.value.editor
        if (!ed.isOpen) return
        _uiState.update { it.copy(editor = it.editor.copy(saving = true)) }
        viewModelScope.launch(Dispatchers.IO) {
            val isPanel = _uiState.value.isPanelMode
            val res = if (isPanel) {
                pteroClient.writeFile(_uiState.value.panelConfig, ed.relativePath, ed.content)
            } else {
                fileRepo.writeFileText(ed.relativePath, ed.content).map { Unit }
            }
            var reloaded = false
            if (res.isSuccess && reloadPlugins && _uiState.value.running) {
                if (isPanel) {
                    reloaded = pteroClient.sendPower(_uiState.value.panelConfig, "restart").isSuccess
                } else {
                    val payload = JSONObject().put("filePath", ed.absolutePath).toString()
                    reloaded = httpPost("http://127.0.0.1:${BotRuntimeService.CONTROL_PORT}/reload-plugins", payload)
                }
            }
            withContext(Dispatchers.Main) {
                res.onSuccess {
                    val refreshedCfg = if (ed.relativePath.trim('/') == "settings.js") {
                        settingsRepo.parseBotConfigFromSource(ed.content)
                    } else {
                        _uiState.value.botConfig
                    }
                    _uiState.update {
                        it.copy(
                            botConfig = refreshedCfg,
                            editor = it.editor.copy(dirty = false, saving = false)
                        )
                    }
                    refreshFileList()
                    showBanner(
                        when {
                            reloadPlugins && isPanel && reloaded -> "${ed.fileName} disimpan ke Panel & server direstart."
                            reloadPlugins && reloaded -> "${ed.fileName} disimpan & plugin dimuat ulang."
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
        _uiState.update { it.copy(fileBusyMessage = "Membuat plugin $name...") }
        viewModelScope.launch(Dispatchers.IO) {
            if (_uiState.value.isPanelMode) {
                val base = name.trim().lowercase(Locale.ROOT).replace(Regex("""\.(js|mjs|cjs|ts|tsx)$"""), "").replace(Regex("""[^a-z0-9_-]"""), "")
                val safeCat = category.trim().lowercase(Locale.ROOT).replace(Regex("""[^a-z0-9_-]"""), "").ifBlank { "tools" }
                val targetDir = if (curPath.isBlank()) "src/plugins/$safeCat" else curPath.trim('/')
                val rel = "$targetDir/$base.${template.ext}"
                val content = buildQuickPluginContent(base, safeCat, template)
                val res = pteroClient.writeFile(_uiState.value.panelConfig, rel, content)
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(fileBusyMessage = null) }
                    res.onSuccess {
                        refreshFileList(targetDir, "")
                        openFileInEditor(rel)
                        showBanner("Plugin $base.${template.ext} dibuat di Panel.")
                    }.onFailure { err -> showBanner(err.message ?: "Gagal membuat plugin di Panel.") }
                }
            } else {
                val res = fileRepo.createPluginFromTemplate(curPath, name, category, template)
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(fileBusyMessage = null) }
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
    }

    private fun buildQuickPluginContent(name: String, category: String, template: PluginTemplate): String {
        return when (template) {
            PluginTemplate.CJS -> "module.exports = {\n    name: '$name',\n    category: '$category',\n    commands: ['$name'],\n\n    async execute({ Reply, text }) {\n        await Reply(text ? `Halo: \${text}` : 'Fitur $name aktif.');\n    }\n};\n"
            PluginTemplate.ESM -> "export default {\n    name: '$name',\n    category: '$category',\n    commands: ['$name'],\n\n    async execute({ Reply, text }) {\n        await Reply(text ? `Halo: \${text}` : 'Plugin ESM $name aktif.');\n    }\n};\n"
            PluginTemplate.TSX -> "export default {\n    name: '$name',\n    category: '$category',\n    commands: ['$name'],\n\n    async execute({ Reply, text }: { Reply: (m: string) => Promise<void>; text: string }) {\n        await Reply(text ? `Output: \${text}` : 'Plugin TS $name aktif.');\n    }\n};\n"
        }
    }

    fun createEmptyFile(name: String) {
        val curPath = _uiState.value.currentFilePath
        _uiState.update { it.copy(fileBusyMessage = "Membuat file $name...") }
        viewModelScope.launch(Dispatchers.IO) {
            if (_uiState.value.isPanelMode) {
                val clean = name.trim().replace("/", "")
                val rel = if (curPath.isBlank()) clean else "${curPath.trim('/')}/$clean"
                val res = pteroClient.writeFile(_uiState.value.panelConfig, rel, "")
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(fileBusyMessage = null) }
                    res.onSuccess {
                        refreshFileList(curPath, "")
                        openFileInEditor(rel)
                        showBanner("File $clean dibuat di Panel.")
                    }.onFailure { err -> showBanner(err.message ?: "Gagal membuat file.") }
                }
            } else {
                val res = fileRepo.createEmptyFile(curPath, name)
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(fileBusyMessage = null) }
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
    }

    fun createFolder(name: String) {
        val curPath = _uiState.value.currentFilePath
        _uiState.update { it.copy(fileBusyMessage = "Membuat folder $name...") }
        viewModelScope.launch(Dispatchers.IO) {
            val res = if (_uiState.value.isPanelMode) {
                pteroClient.createFolder(_uiState.value.panelConfig, curPath, name)
            } else {
                fileRepo.createFolder(curPath, name).map { Unit }
            }
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(fileBusyMessage = null) }
                res.onSuccess {
                    refreshFileList(curPath, "", showLoading = true)
                    showBanner("Folder $name dibuat.")
                }.onFailure { err ->
                    showBanner(err.message ?: "Gagal membuat folder.")
                }
            }
        }
    }

    fun renameFileEntry(relativePath: String, newName: String) {
        _uiState.update { it.copy(fileBusyMessage = "Mengubah nama ke $newName...") }
        viewModelScope.launch(Dispatchers.IO) {
            val res = if (_uiState.value.isPanelMode) {
                pteroClient.renameFile(_uiState.value.panelConfig, relativePath, newName)
            } else {
                fileRepo.renameEntry(relativePath, newName).map { Unit }
            }
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(fileBusyMessage = null) }
                res.onSuccess {
                    refreshFileList(showLoading = true)
                    showBanner("Nama diubah menjadi $newName.")
                }.onFailure { err ->
                    showBanner(err.message ?: "Gagal mengubah nama.")
                }
            }
        }
    }

    fun duplicateFileEntry(relativePath: String) {
        val fname = relativePath.substringAfterLast('/')
        _uiState.update { it.copy(fileBusyMessage = "Menduplikasi $fname...") }
        viewModelScope.launch(Dispatchers.IO) {
            val res = if (_uiState.value.isPanelMode) {
                pteroClient.duplicateFile(_uiState.value.panelConfig, relativePath)
            } else {
                fileRepo.duplicateEntry(relativePath).map { Unit }
            }
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(fileBusyMessage = null) }
                res.onSuccess {
                    refreshFileList(showLoading = true)
                    showBanner("$fname berhasil diduplikasi.")
                }.onFailure { err ->
                    showBanner(err.message ?: "Gagal menduplikasi file.")
                }
            }
        }
    }

    fun deleteFileEntry(relativePath: String) {
        val fname = relativePath.substringAfterLast('/')
        _uiState.update { it.copy(fileBusyMessage = "Menghapus $fname...") }
        viewModelScope.launch(Dispatchers.IO) {
            val res = if (_uiState.value.isPanelMode) {
                pteroClient.deleteFile(_uiState.value.panelConfig, relativePath)
            } else {
                fileRepo.deleteEntry(relativePath)
            }
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(fileBusyMessage = null) }
                res.onSuccess {
                    refreshFileList(showLoading = true)
                    showBanner("$fname berhasil dihapus.")
                }.onFailure { err ->
                    showBanner(err.message ?: "Gagal menghapus item.")
                }
            }
        }
    }

    fun importFileFromUri(uri: Uri) {
        val curPath = _uiState.value.currentFilePath
        _uiState.update { it.copy(fileBusyMessage = "Mengunggah file...") }
        viewModelScope.launch(Dispatchers.IO) {
            if (_uiState.value.isPanelMode) {
                val fname = runCatching {
                    appContext.contentResolver.query(uri, null, null, null, null)?.use { c ->
                        val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0 && c.moveToFirst()) c.getString(idx) else null
                    }
                }.getOrNull() ?: "upload_${System.currentTimeMillis()}.bin"
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(fileBusyMessage = "Mengunggah $fname ke Panel...") }
                }
                val bytes = runCatching {
                    appContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                }.getOrNull()
                if (bytes == null) {
                    withContext(Dispatchers.Main) {
                        _uiState.update { it.copy(fileBusyMessage = null) }
                        showBanner("Gagal membaca file yang dipilih.")
                    }
                    return@launch
                }
                val res = pteroClient.uploadBinaryFile(_uiState.value.panelConfig, curPath, fname, bytes)
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(fileBusyMessage = null) }
                    res.onSuccess {
                        refreshFileList(curPath, "", showLoading = true)
                        showBanner("File $fname berhasil diunggah ke Panel.")
                    }.onFailure { err -> showBanner(err.message ?: "Gagal mengunggah ke Panel.") }
                }
            } else {
                val res = fileRepo.importFromUri(curPath, uri)
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(fileBusyMessage = null) }
                    res.onSuccess { dest ->
                        refreshFileList(curPath, "", showLoading = true)
                        showBanner("File ${dest.name} berhasil diunggah.")
                    }.onFailure { err ->
                        showBanner(err.message ?: "Gagal mengunggah file.")
                    }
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
        val cfg = _uiState.value.botConfig
        if (_uiState.value.isPanelMode) {
            viewModelScope.launch(Dispatchers.IO) {
                val panelCfg = _uiState.value.panelConfig
                val orig = pteroClient.readFile(panelCfg, "settings.js").getOrElse { err ->
                    if (!silent) withContext(Dispatchers.Main) { showBanner("Gagal baca settings.js Panel: ${err.message}") }
                    return@launch
                }
                val updated = settingsRepo.applyBotConfigToSource(orig, cfg)
                val saveRes = pteroClient.writeFile(panelCfg, "settings.js", updated)
                if (!silent) {
                    withContext(Dispatchers.Main) {
                        if (saveRes.isSuccess) showBanner("settings.js langsung tersimpan ke Panel.")
                        else showBanner("Gagal menyimpan ke Panel: ${saveRes.exceptionOrNull()?.message}")
                    }
                }
            }
            return
        }
        val result = settingsRepo.saveBotConfig(cfg)
        if (!silent) {
            if (result.isSuccess) {
                showBanner("settings.js tersimpan. Bot auto-reload atau mulai ulang agar aktif penuh.")
            } else {
                showBanner("Gagal menyimpan settings.js: ${result.exceptionOrNull()?.message}")
            }
        }
    }

    fun backupSession() {
        if (_uiState.value.isPanelMode) {
            showBanner("Di Mode Panel, session WA sudah tersimpan aman di server Pterodactyl.")
            return
        }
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
        if (_uiState.value.isPanelMode) {
            sendCommand(".updatesc", "Perintah .updatesc dikirim ke server Panel.")
            return
        }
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
