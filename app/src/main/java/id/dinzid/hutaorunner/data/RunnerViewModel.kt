package id.dinzid.hutaorunner.data

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class LogEntry(
    val id: Int,
    val time: String,
    val tag: String,
    val text: String
)

enum class LogFilter(val label: String) {
    ALL("Semua"),
    COMMAND("Perintah"),
    ERROR("Error")
}

data class RunnerUiState(
    val running: Boolean = false,
    val online: Boolean = false,
    val bootError: String = "",
    val version: String = "v2.0.2",
    val botNumber: String = "",
    val rssMb: Int? = null,
    val startedAt: String = "--:--",
    val pairingCode: String = "",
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
    val setupProgress: SetupProgress = SetupProgress(),
    val bannerMessage: String? = null
)

class RunnerViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val settingsRepo = SettingsRepository(appContext)
    private val setupManager = BotSetupManager(appContext)

    private val _uiState = MutableStateFlow(RunnerUiState())
    val uiState: StateFlow<RunnerUiState> = _uiState.asStateFlow()

    private var lastLogId = 0

    init {
        refreshLocalReadiness()
        _uiState.update {
            it.copy(
                theme = settingsRepo.loadTheme(),
                botConfig = settingsRepo.loadBotConfig(),
                phoneInput = settingsRepo.loadSavedPhone()
            )
        }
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
                delay(1800)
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
                            val entry = LogEntry(
                                id = item.optInt("id"),
                                time = item.optString("time", "--:--"),
                                tag = item.optString("tag", "Sistem"),
                                text = item.optString("text", "")
                            )
                            if (entry.id > lastLogId) lastLogId = entry.id
                            incoming.add(entry)
                        }
                    }
                }
                _uiState.update { prev ->
                    val merged = if (incoming.isEmpty()) prev.logs else (prev.logs + incoming).takeLast(300)
                    prev.copy(
                        running = obj.optBoolean("running", true),
                        online = obj.optBoolean("online", false),
                        bootError = obj.optString("bootError", ""),
                        version = obj.optString("version", prev.version).ifBlank { prev.version },
                        botNumber = obj.optString("botNumber", prev.botNumber),
                        rssMb = obj.optInt("rssMb", -1).takeIf { it >= 0 },
                        startedAt = obj.optString("startedAt", "--:--"),
                        pairingCode = obj.optString("pairingCode", prev.pairingCode),
                        logs = merged
                    )
                }
            } else {
                _uiState.update { prev ->
                    val errFile = java.io.File(appContext.filesDir, "last-runtime-error.txt")
                    val earlyErr = if (errFile.exists()) errFile.readText().trim() else prev.bootError
                    prev.copy(running = false, online = false, bootError = earlyErr, rssMb = null)
                }
            }
        } catch (_: Exception) {
            _uiState.update { prev ->
                val errFile = java.io.File(appContext.filesDir, "last-runtime-error.txt")
                val earlyErr = if (errFile.exists()) errFile.readText().trim() else prev.bootError
                prev.copy(running = false, online = false, bootError = earlyErr, rssMb = null)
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
        val errFile = java.io.File(appContext.filesDir, "last-runtime-error.txt")
        if (errFile.exists()) errFile.delete()
        lastLogId = 0
        _uiState.update { it.copy(bootError = "", pairingCode = "", logs = emptyList()) }
        BotRuntimeService.start(appContext, if (digits.length >= 9) digits else "")
        showBanner(
            if (digits.length >= 9) {
                "Menjalankan bot Node.js 24 dan menyiapkan pairing untuk +$digits..."
            } else {
                "Menjalankan runtime Node.js 24 LTS ARM64..."
            }
        )
    }

    fun stopBot() {
        BotRuntimeService.stop(appContext)
        _uiState.update { it.copy(running = false, online = false, bootError = "", rssMb = null) }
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
        val cm = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("HuTao Pairing Code", code))
        showBanner("Kode pairing $code disalin ke papan klip.")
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

    fun updateTheme(theme: ThemePreference) {
        settingsRepo.saveTheme(theme)
        _uiState.update { it.copy(theme = theme) }
    }

    fun updateBotConfig(transform: (BotConfig) -> BotConfig) {
        _uiState.update { it.copy(botConfig = transform(it.botConfig)) }
    }

    fun saveBotConfig() {
        val result = settingsRepo.saveBotConfig(_uiState.value.botConfig)
        if (result.isSuccess) {
            showBanner("Pengaturan tersimpan. Mulai ulang bot agar perubahan aktif.")
        } else {
            showBanner("Gagal menyimpan pengaturan: ${result.exceptionOrNull()?.message}")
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
                _uiState.update {
                    it.copy(
                        botConfig = settingsRepo.loadBotConfig(),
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
            conn.connectTimeout = 1000
            conn.readTimeout = 1500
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
