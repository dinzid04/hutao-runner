package id.dinzid.hutaorunner.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.dinzid.hutaorunner.data.FileEntry
import id.dinzid.hutaorunner.data.FileManagerRepository
import id.dinzid.hutaorunner.data.PluginTemplate
import id.dinzid.hutaorunner.data.RunnerUiState
import id.dinzid.hutaorunner.ui.components.FileTypeIcon
import id.dinzid.hutaorunner.ui.components.IosGroupedCard
import id.dinzid.hutaorunner.ui.components.IosPillPrimaryButton
import id.dinzid.hutaorunner.ui.components.IosPillSecondaryButton
import id.dinzid.hutaorunner.ui.components.IosRowDivider
import id.dinzid.hutaorunner.ui.components.IosSectionHeader
import id.dinzid.hutaorunner.ui.components.LiquidGlassActionRow
import id.dinzid.hutaorunner.ui.components.LiquidGlassDialog
import id.dinzid.hutaorunner.ui.components.LiquidGlassLoadingOverlay
import id.dinzid.hutaorunner.ui.components.LiquidGlassSurface
import id.dinzid.hutaorunner.ui.theme.LocalIosColors

private enum class CreateDialogMode {
    NONE, PLUGIN_JS, PLUGIN_TS, PLUGIN_ESM, FILE, FOLDER
}

private val ARCHIVE_EXTS = setOf("ZIP", "TAR", "GZ", "TGZ", "RAR", "7Z", "JAR")

@Composable
fun FilesScreen(
    state: RunnerUiState,
    onSearchChange: (String) -> Unit,
    onOpenDirectory: (String) -> Unit,
    onNavigateUp: () -> Unit,
    onRefresh: () -> Unit,
    onOpenFile: (String) -> Unit,
    onCreatePlugin: (String, String, PluginTemplate) -> Unit,
    onCreateFile: (String) -> Unit,
    onCreateFolder: (String) -> Unit,
    onRenameEntry: (String, String) -> Unit,
    onDuplicateEntry: (String) -> Unit,
    onCopyEntry: (FileEntry) -> Unit,
    onMoveEntry: (FileEntry) -> Unit,
    onPasteClipboard: () -> Unit,
    onClearClipboard: () -> Unit,
    onOpenZip: (String) -> Unit,
    onCloseZip: () -> Unit,
    onOpenZipEntry: (String) -> Unit,
    onExtractArchive: (String) -> Unit,
    onCompressItem: (String) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onTriggerUpload: () -> Unit
) {
    val c = LocalIosColors.current
    var createMode by remember { mutableStateOf(CreateDialogMode.NONE) }
    var showCreateMenu by remember { mutableStateOf(false) }
    var actionTarget by remember { mutableStateOf<FileEntry?>(null) }
    var renameTarget by remember { mutableStateOf<FileEntry?>(null) }
    var deleteTarget by remember { mutableStateOf<FileEntry?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp)
                .padding(top = 10.dp, bottom = 96.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Files",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.6).sp,
                    color = c.textPrimary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiquidGlassSurface(
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onTriggerUpload() },
                        shape = RoundedCornerShape(18.dp),
                        elevation = 4.dp
                    ) {
                        Text(
                            text = "Unggah",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary,
                            modifier = Modifier.padding(horizontal = 13.dp)
                        )
                    }
                    LiquidGlassSurface(
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { showCreateMenu = true },
                        shape = RoundedCornerShape(18.dp),
                        elevation = 6.dp,
                        warmAccent = true,
                        fillColors = listOf(Color(0xFFE83A41), Color(0xFFB71B22))
                    ) {
                        Text(
                            text = "+ Baru",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp),
                shape = RoundedCornerShape(12.dp),
                color = c.segmentTrack
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (state.fileSearch.isEmpty()) {
                        Text(
                            text = "Cari file, plugin, arsip, atau folder...",
                            fontSize = 13.5.sp,
                            color = c.textSecondary
                        )
                    }
                    BasicTextField(
                        value = state.fileSearch,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        textStyle = TextStyle(color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                        cursorBrush = SolidColor(c.accent),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val rootLabel = if (state.isPanelMode) "panel" else "hutao-md"
                Text(
                    text = rootLabel,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (state.currentFilePath.isEmpty()) c.accent else c.textSecondary,
                    modifier = Modifier.clickable { onOpenDirectory("") }
                )
                val segs = state.currentFilePath.split("/").filter { it.isNotBlank() }
                segs.forEachIndexed { idx, seg ->
                    Text(
                        text = " / ",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = c.textSecondary
                    )
                    val pathTo = segs.take(idx + 1).joinToString("/")
                    val isLast = idx == segs.lastIndex
                    Text(
                        text = seg,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = if (isLast) FontWeight.Bold else FontWeight.Medium,
                        color = if (isLast) c.accent else c.textSecondary,
                        modifier = Modifier.clickable { onOpenDirectory(pathTo) }
                    )
                }
            }

            state.fileClipboard?.let { clip ->
                Spacer(modifier = Modifier.height(6.dp))
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    elevation = 6.dp,
                    warmAccent = clip.isMove
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 13.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (clip.isMove) "Mode Pindah" else "Mode Salin",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = c.accent
                            )
                            Text(
                                text = clip.name,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = c.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(c.segmentTrack)
                                    .clickable { onClearClipboard() }
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Text("Batal", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = c.textSecondary)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(c.accent)
                                    .clickable { onPasteClipboard() }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = if (clip.isMove) "Pindah Sini" else "Tempel Sini",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val sourceTag = if (state.isPanelMode) "Panel · ${state.fileEntries.size} item" else "${state.fileEntries.size} item"
                IosSectionHeader("Direktori ($sourceTag)")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Segarkan",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textSecondary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onRefresh() }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                    if (state.currentFilePath != "src/plugins") {
                        Text(
                            text = "Plugins",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textSecondary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onOpenDirectory("src/plugins") }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                    if (state.currentFilePath.isNotEmpty()) {
                        Text(
                            text = "‹ Naik",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = c.accent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onNavigateUp() }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (state.fileEntries.isEmpty()) {
                IosGroupedCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Folder kosong",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Ketuk + Baru untuk membuat plugin, file, atau folder.",
                            fontSize = 13.sp,
                            color = c.textSecondary
                        )
                    }
                }
            } else {
                IosGroupedCard(modifier = Modifier.weight(1f)) {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        itemsIndexed(state.fileEntries, key = { _, item -> item.relativePath }) { index, entry ->
                            FileRow(
                                entry = entry,
                                isPanelMode = state.isPanelMode,
                                onOpen = {
                                    if (entry.isDirectory) onOpenDirectory(entry.relativePath)
                                    else onOpenFile(entry.relativePath)
                                },
                                onMore = { actionTarget = entry }
                            )
                            if (index < state.fileEntries.lastIndex) {
                                IosRowDivider(startPadding = 64)
                            }
                        }
                    }
                }
            }
        }

        state.fileBusyMessage?.let { busy ->
            LiquidGlassLoadingOverlay(message = busy)
        }
    }

    if (showCreateMenu) {
        LiquidGlassDialog(
            title = "Tambah Item Baru",
            subtitle = "Pilih template plugin, file baru, atau unggah",
            onDismiss = { showCreateMenu = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LiquidGlassActionRow("Plugin JavaScript (.js)", "Format CommonJS siap jalan") {
                    showCreateMenu = false
                    createMode = CreateDialogMode.PLUGIN_JS
                }
                LiquidGlassActionRow("Plugin TypeScript (.ts)", "Typed context otomatis") {
                    showCreateMenu = false
                    createMode = CreateDialogMode.PLUGIN_TS
                }
                LiquidGlassActionRow("Plugin ESM (.mjs)", "ECMAScript module modern") {
                    showCreateMenu = false
                    createMode = CreateDialogMode.PLUGIN_ESM
                }
                LiquidGlassActionRow("File Kosong", "Buat file kode atau konfigurasi") {
                    showCreateMenu = false
                    createMode = CreateDialogMode.FILE
                }
                LiquidGlassActionRow("Folder Baru", "Buat direktori di lokasi saat ini") {
                    showCreateMenu = false
                    createMode = CreateDialogMode.FOLDER
                }
                LiquidGlassActionRow("Unggah File dari HP", "Dukung kode, gambar, dan arsip ZIP", accent = true) {
                    showCreateMenu = false
                    onTriggerUpload()
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            IosPillSecondaryButton(
                text = "Batal",
                onClick = { showCreateMenu = false },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (createMode != CreateDialogMode.NONE) {
        var inputName by remember(createMode) { mutableStateOf("") }
        var inputCategory by remember(createMode) { mutableStateOf("tools") }
        val isPlugin = createMode in listOf(CreateDialogMode.PLUGIN_JS, CreateDialogMode.PLUGIN_TS, CreateDialogMode.PLUGIN_ESM)
        val title = when (createMode) {
            CreateDialogMode.PLUGIN_JS -> "Buat Plugin JS Baru"
            CreateDialogMode.PLUGIN_TS -> "Buat Plugin TypeScript"
            CreateDialogMode.PLUGIN_ESM -> "Buat Plugin ESM"
            CreateDialogMode.FILE -> "Buat File Baru"
            CreateDialogMode.FOLDER -> "Buat Folder Baru"
            CreateDialogMode.NONE -> ""
        }
        LiquidGlassDialog(
            title = title,
            subtitle = if (state.currentFilePath.isBlank()) "Lokasi: /" else "Lokasi: /${state.currentFilePath}",
            onDismiss = { createMode = CreateDialogMode.NONE }
        ) {
            GlassTextField(
                value = inputName,
                onValueChange = { inputName = it },
                placeholder = when {
                    isPlugin -> "Nama fitur (contoh: cekserver)"
                    createMode == CreateDialogMode.FOLDER -> "Nama folder"
                    else -> "Nama file (contoh: helper.js)"
                }
            )
            if (isPlugin) {
                Spacer(modifier = Modifier.height(10.dp))
                GlassTextField(
                    value = inputCategory,
                    onValueChange = { inputCategory = it },
                    placeholder = "Kategori (tools, ai, fun, owner)"
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IosPillSecondaryButton(
                    text = "Batal",
                    onClick = { createMode = CreateDialogMode.NONE },
                    modifier = Modifier.weight(1f)
                )
                IosPillPrimaryButton(
                    text = "Buat",
                    onClick = {
                        val trimmed = inputName.trim()
                        if (trimmed.isNotEmpty()) {
                            when (createMode) {
                                CreateDialogMode.PLUGIN_JS -> onCreatePlugin(trimmed, inputCategory, PluginTemplate.CJS)
                                CreateDialogMode.PLUGIN_TS -> onCreatePlugin(trimmed, inputCategory, PluginTemplate.TSX)
                                CreateDialogMode.PLUGIN_ESM -> onCreatePlugin(trimmed, inputCategory, PluginTemplate.ESM)
                                CreateDialogMode.FILE -> onCreateFile(trimmed)
                                CreateDialogMode.FOLDER -> onCreateFolder(trimmed)
                                CreateDialogMode.NONE -> Unit
                            }
                            createMode = CreateDialogMode.NONE
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    actionTarget?.let { target ->
        val isZip = !target.isDirectory && target.extension in setOf("ZIP", "JAR", "APK")
        val isArchive = !target.isDirectory && target.extension in ARCHIVE_EXTS
        val metaLine = if (target.isDirectory) {
            "Folder · /${target.relativePath}"
        } else {
            "${FileManagerRepository.formatSize(target.sizeBytes)} · /${target.relativePath}"
        }

        LiquidGlassDialog(
            title = target.name,
            subtitle = metaLine,
            onDismiss = { actionTarget = null }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (target.isDirectory) {
                    LiquidGlassActionRow("Buka Folder", accent = true) {
                        actionTarget = null
                        onOpenDirectory(target.relativePath)
                    }
                } else if (isZip) {
                    LiquidGlassActionRow("Lihat Isi ZIP", "Telusuri file di dalam arsip", accent = true) {
                        actionTarget = null
                        onOpenZip(target.relativePath)
                    }
                } else {
                    LiquidGlassActionRow("Buka di Editor", accent = true) {
                        actionTarget = null
                        onOpenFile(target.relativePath)
                    }
                }

                if (isArchive) {
                    LiquidGlassActionRow("Ekstrak Arsip di Sini", "Unpack ke folder saat ini") {
                        actionTarget = null
                        onExtractArchive(target.relativePath)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IosPillSecondaryButton(
                        text = "Salin",
                        onClick = {
                            actionTarget = null
                            onCopyEntry(target)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    IosPillSecondaryButton(
                        text = "Pindah",
                        onClick = {
                            actionTarget = null
                            onMoveEntry(target)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (!target.isDirectory) {
                    LiquidGlassActionRow("Duplikat File") {
                        actionTarget = null
                        onDuplicateEntry(target.relativePath)
                    }
                }

                if (!isArchive) {
                    LiquidGlassActionRow("Kompres ke ZIP", "Bungkus menjadi file arsip") {
                        actionTarget = null
                        onCompressItem(target.relativePath)
                    }
                }

                LiquidGlassActionRow("Ubah Nama") {
                    actionTarget = null
                    renameTarget = target
                }

                LiquidGlassActionRow("Hapus Permanen", destructive = true) {
                    actionTarget = null
                    deleteTarget = target
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            IosPillSecondaryButton(
                text = "Tutup",
                onClick = { actionTarget = null },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    renameTarget?.let { target ->
        var newName by remember(target) { mutableStateOf(target.name) }
        LiquidGlassDialog(
            title = "Ubah Nama",
            subtitle = "Item: ${target.name}",
            onDismiss = { renameTarget = null }
        ) {
            GlassTextField(
                value = newName,
                onValueChange = { newName = it },
                placeholder = "Masukkan nama baru"
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IosPillSecondaryButton(
                    text = "Batal",
                    onClick = { renameTarget = null },
                    modifier = Modifier.weight(1f)
                )
                IosPillPrimaryButton(
                    text = "Simpan",
                    onClick = {
                        if (newName.trim().isNotEmpty()) {
                            onRenameEntry(target.relativePath, newName.trim())
                            renameTarget = null
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    deleteTarget?.let { target ->
        LiquidGlassDialog(
            title = "Hapus ${target.name}?",
            subtitle = "Tindakan ini menghapus ${if (target.isDirectory) "folder beserta seluruh isinya" else "file ini"} secara permanen.",
            onDismiss = { deleteTarget = null }
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IosPillSecondaryButton(
                    text = "Batal",
                    onClick = { deleteTarget = null },
                    modifier = Modifier.weight(1f)
                )
                IosPillPrimaryButton(
                    text = "Hapus",
                    onClick = {
                        onDeleteEntry(target.relativePath)
                        deleteTarget = null
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (state.zipInspector.isOpen) {
        val zip = state.zipInspector
        LiquidGlassDialog(
            title = zip.archiveName,
            subtitle = if (zip.loading) "Memuat isi arsip..." else "${zip.entries.size} item di dalam arsip ZIP",
            onDismiss = onCloseZip
        ) {
            if (zip.loading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp), color = c.accent, strokeWidth = 2.8.dp)
                }
            } else if (!zip.error.isNullOrBlank()) {
                Text(
                    text = zip.error,
                    fontSize = 13.5.sp,
                    color = c.accent,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else if (zip.entries.isEmpty()) {
                Text(
                    text = "Arsip ZIP ini kosong.",
                    fontSize = 13.5.sp,
                    color = c.textSecondary,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(zip.entries) { _, item ->
                        val ext = if (item.isDirectory) "DIR" else item.name.substringAfterLast('.', "").uppercase()
                        val displayName = item.name.trimEnd('/')
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (c.isDark) Color(0x33FFFFFF) else Color(0xB8FFFFFF))
                                .clickable(enabled = !item.isDirectory) { onOpenZipEntry(item.name) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FileTypeIcon(
                                isDirectory = item.isDirectory,
                                extension = ext,
                                fileName = displayName.substringAfterLast('/'),
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = displayName,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = c.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (item.isDirectory) "Folder" else FileManagerRepository.formatSize(item.sizeBytes),
                                    fontSize = 11.sp,
                                    color = c.textSecondary
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IosPillSecondaryButton(
                    text = "Tutup",
                    onClick = onCloseZip,
                    modifier = Modifier.weight(1f)
                )
                IosPillPrimaryButton(
                    text = "Ekstrak Semua",
                    onClick = { onExtractArchive(zip.archivePath) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String
) {
    val c = LocalIosColors.current
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (c.isDark) Color(0x4D000000) else Color(0xD9FFFFFF))
            .border(1.dp, if (c.isDark) Color.White.copy(alpha = 0.2f) else c.hairline, shape)
            .padding(horizontal = 14.dp, vertical = 13.dp)
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                fontSize = 14.sp,
                color = c.textSecondary
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(
                color = c.textPrimary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold
            ),
            cursorBrush = SolidColor(c.accent),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun FileRow(
    entry: FileEntry,
    isPanelMode: Boolean,
    onOpen: () -> Unit,
    onMore: () -> Unit
) {
    val c = LocalIosColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 58.dp)
            .clickable { onOpen() }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FileTypeIcon(
            isDirectory = entry.isDirectory,
            extension = entry.extension,
            fileName = entry.name
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.name,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val dateStr = FileManagerRepository.formatDate(entry.lastModified)
            val meta = when {
                entry.isDirectory && isPanelMode -> if (dateStr.isNotEmpty()) "Folder · $dateStr" else "Folder"
                entry.isDirectory -> "${entry.childCount} item · $dateStr"
                else -> "${FileManagerRepository.formatSize(entry.sizeBytes)} · $dateStr"
            }
            Text(
                text = meta,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = c.textSecondary,
                maxLines = 1
            )
        }
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 38.dp, minHeight = 38.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { onMore() },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "•••",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = c.textSecondary
            )
        }
    }
}
