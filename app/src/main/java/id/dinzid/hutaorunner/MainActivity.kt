package id.dinzid.hutaorunner

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.dinzid.hutaorunner.data.RunnerViewModel
import id.dinzid.hutaorunner.ui.components.IosFloatingTabBar
import id.dinzid.hutaorunner.ui.components.RunnerTab
import id.dinzid.hutaorunner.ui.screens.BotScreen
import id.dinzid.hutaorunner.ui.screens.CodeEditorScreen
import id.dinzid.hutaorunner.ui.screens.FilesScreen
import id.dinzid.hutaorunner.ui.screens.SettingsScreen
import id.dinzid.hutaorunner.ui.screens.SetupScreen
import id.dinzid.hutaorunner.ui.screens.TerminalScreen
import id.dinzid.hutaorunner.ui.theme.HuTaoRunnerTheme
import id.dinzid.hutaorunner.ui.theme.LocalIosColors
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val vm: RunnerViewModel by viewModels()

    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    private val fileUploadLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            vm.importFileFromUri(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            val state by vm.uiState.collectAsState()
            HuTaoRunnerTheme(preference = state.theme) {
                val colors = LocalIosColors.current
                LaunchedEffect(colors.isDark) {
                    val style = if (colors.isDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    }
                    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                }

                HuTaoRunnerApp(
                    vm = vm,
                    onRequestBattery = { openBatteryOptimizationPrompt() },
                    onPickUploadFile = { fileUploadLauncher.launch(arrayOf("*/*")) }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.refreshLocalReadiness()
    }

    @SuppressLint("BatteryLife")
    private fun openBatteryOptimizationPrompt() {
        try {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        } catch (_: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            } catch (_: Exception) {
            }
        }
    }
}

@Composable
private fun HuTaoRunnerApp(
    vm: RunnerViewModel,
    onRequestBattery: () -> Unit,
    onPickUploadFile: () -> Unit
) {
    val state by vm.uiState.collectAsState()
    val c = LocalIosColors.current
    var activeTab by rememberSaveable { mutableStateOf(RunnerTab.BOT) }
    var showSetup by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.bannerMessage) {
        if (state.bannerMessage != null) {
            delay(3600)
            vm.dismissBanner()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.canvas)
            .statusBarsPadding()
    ) {
        when {
            state.editor.isOpen -> {
                CodeEditorScreen(
                    editor = state.editor,
                    onContentChange = { vm.updateEditorContent(it) },
                    onToggleMarkdownPreview = { vm.toggleMarkdownPreview() },
                    onSave = { vm.saveEditorFile(reloadPlugins = false) },
                    onSaveAndReload = { vm.saveEditorFile(reloadPlugins = true) },
                    onBack = { vm.closeEditor() }
                )
            }
            showSetup -> {
                SetupScreen(
                    state = state,
                    onBack = { showSetup = false },
                    onStartSetup = { vm.runFullSetup() },
                    onRequestBattery = onRequestBattery,
                    onUpdatePanelConfig = { vm.updatePanelConfigFields(it) },
                    onConnectPanel = { vm.connectAndActivatePanel() },
                    onSwitchToLocal = { vm.switchToLocalMode() },
                    onFinishToBot = {
                        showSetup = false
                        activeTab = RunnerTab.BOT
                    }
                )
            }
            else -> {
                when (activeTab) {
                    RunnerTab.BOT -> BotScreen(
                        state = state,
                        onStart = { vm.startBot() },
                        onStop = { vm.stopBot() },
                        onRestart = { vm.restartBot() },
                        onPhoneChange = { vm.updatePhoneInput(it) },
                        onRequestPairing = { vm.requestPairingCode() },
                        onCopyPairing = { vm.copyPairingCode() },
                        onUpdateSc = { vm.updateSourceOnly() },
                        onOpenSetup = { showSetup = true },
                        onOpenTerminal = { activeTab = RunnerTab.TERMINAL },
                        onOpenSettings = { activeTab = RunnerTab.ATUR },
                        onToggleAudioMenu = { vm.toggleAudioMenuQuick(it) },
                        onToggleTelegram = { vm.toggleTelegramQuick(it) },
                        onSelectMenuStyle = { vm.setMenuStyleQuick(it) }
                    )
                    RunnerTab.TERMINAL -> TerminalScreen(
                        state = state,
                        onFilterChange = { vm.setLogFilter(it) },
                        onCopyLogs = { vm.copyAllLogs() },
                        onClear = { vm.clearLogs() },
                        onCommandChange = { vm.updateCommandInput(it) },
                        onSubmitCommand = { vm.submitCommand() }
                    )
                    RunnerTab.FILES -> FilesScreen(
                        state = state,
                        onSearchChange = { vm.updateFileSearch(it) },
                        onOpenDirectory = { vm.openDirectory(it) },
                        onNavigateUp = { vm.navigateUpDirectory() },
                        onRefresh = { vm.refreshFileList(showLoading = true) },
                        onOpenFile = { vm.openFileInEditor(it) },
                        onCreatePlugin = { n, cat, tpl -> vm.createPluginFromTemplate(n, cat, tpl) },
                        onCreateFile = { vm.createEmptyFile(it) },
                        onCreateFolder = { vm.createFolder(it) },
                        onRenameEntry = { rel, n -> vm.renameFileEntry(rel, n) },
                        onDuplicateEntry = { vm.duplicateFileEntry(it) },
                        onCopyEntry = { vm.setFileClipboard(it, isMove = false) },
                        onMoveEntry = { vm.setFileClipboard(it, isMove = true) },
                        onPasteClipboard = { vm.pasteClipboardHere() },
                        onClearClipboard = { vm.clearFileClipboard() },
                        onOpenZip = { vm.openZipInspector(it) },
                        onCloseZip = { vm.closeZipInspector() },
                        onOpenZipEntry = { vm.openZipEntryPreview(it) },
                        onExtractArchive = { vm.extractArchive(it) },
                        onCompressItem = { vm.compressItem(it) },
                        onDeleteEntry = { vm.deleteFileEntry(it) },
                        onTriggerUpload = onPickUploadFile
                    )
                    RunnerTab.ATUR -> SettingsScreen(
                        state = state,
                        onConfigChange = { vm.updateBotConfig(it) },
                        onSaveConfig = { vm.saveBotConfig() },
                        onThemeChange = { vm.updateTheme(it) },
                        onOpenSetup = { showSetup = true },
                        onOpenRawSettings = { vm.openFileInEditor("settings.js") },
                        onBackupSession = { vm.backupSession() }
                    )
                }

                IosFloatingTabBar(
                    current = activeTab,
                    onSelect = { tab ->
                        activeTab = tab
                        if (tab == RunnerTab.FILES) {
                            vm.refreshFileList()
                        }
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }

        AnimatedVisibility(
            visible = state.bannerMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { vm.dismissBanner() },
                shape = RoundedCornerShape(14.dp),
                color = if (c.isDark) Color(0xFF2C2C2E) else Color(0xFF1C1C1E),
                shadowElevation = 8.dp,
                border = BorderStroke(0.6.dp, Color(0xFF48484A))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = state.bannerMessage ?: "",
                        color = Color(0xFFF5F5F7),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Tutup",
                        color = Color(0xFFFF6B6E),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
