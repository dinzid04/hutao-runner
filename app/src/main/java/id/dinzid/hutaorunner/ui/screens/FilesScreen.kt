package id.dinzid.hutaorunner.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import id.dinzid.hutaorunner.ui.components.IosGroupedCard
import id.dinzid.hutaorunner.ui.components.IosRowDivider
import id.dinzid.hutaorunner.ui.components.IosSectionHeader
import id.dinzid.hutaorunner.ui.theme.LocalIosColors

private enum class CreateDialogMode {
    NONE, PLUGIN_JS, PLUGIN_TS, PLUGIN_ESM, FILE, FOLDER
}

@Composable
fun FilesScreen(
    state: RunnerUiState,
    onSearchChange: (String) -> Unit,
    onOpenDirectory: (String) -> Unit,
    onNavigateUp: () -> Unit,
    onOpenFile: (String) -> Unit,
    onCreatePlugin: (String, String, PluginTemplate) -> Unit,
    onCreateFile: (String) -> Unit,
    onCreateFolder: (String) -> Unit,
    onRenameEntry: (String, String) -> Unit,
    onDuplicateEntry: (String) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onTriggerUpload: () -> Unit
) {
    val c = LocalIosColors.current
    var createMode by remember { mutableStateOf(CreateDialogMode.NONE) }
    var showCreateMenu by remember { mutableStateOf(false) }
    var actionTarget by remember { mutableStateOf<FileEntry?>(null) }
    var renameTarget by remember { mutableStateOf<FileEntry?>(null) }
    var deleteTarget by remember { mutableStateOf<FileEntry?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp)
            .padding(top = 10.dp, bottom = 92.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Files",
                fontSize = 29.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.6).sp,
                color = c.textPrimary
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFFD92D34), Color(0xFFB51F25))))
                    .clickable { showCreateMenu = true }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "+ Baru",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp),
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
                        text = "Cari file, plugin, atau folder...",
                        fontSize = 13.5.sp,
                        color = c.textSecondary
                    )
                }
                BasicTextField(
                    value = state.fileSearch,
                    onValueChange = onSearchChange,
                    singleLine = true,
                    textStyle = TextStyle(color = c.textPrimary, fontSize = 14.sp),
                    cursorBrush = SolidColor(c.accent),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(modifier = Modifier.height(9.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(11.dp),
            color = c.surface,
            border = BorderStroke(0.8.dp, c.hairline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "hutao-md",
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
        }

        Spacer(modifier = Modifier.height(9.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickChip("+ Plugin JS") { createMode = CreateDialogMode.PLUGIN_JS }
            QuickChip("+ Plugin TS") { createMode = CreateDialogMode.PLUGIN_TS }
            QuickChip("+ Folder") { createMode = CreateDialogMode.FOLDER }
            QuickChip("↑ Unggah") { onTriggerUpload() }
            if (state.currentFilePath != "src/plugins") {
                QuickChip("Plugins", accent = true) { onOpenDirectory("src/plugins") }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IosSectionHeader("Isi Direktori (${state.fileEntries.size} item)")
            if (state.currentFilePath.isNotEmpty()) {
                Text(
                    text = "‹ Naik Folder",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = c.accent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onNavigateUp() }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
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
                        fontWeight = FontWeight.Bold,
                        color = c.textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Buat plugin baru, file, atau unggah dari penyimpanan perangkat.",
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
                            onOpen = {
                                if (entry.isDirectory) onOpenDirectory(entry.relativePath)
                                else onOpenFile(entry.relativePath)
                            },
                            onMore = { actionTarget = entry }
                        )
                        if (index < state.fileEntries.lastIndex) {
                            IosRowDivider(startPadding = 68)
                        }
                    }
                }
            }
        }
    }

    if (showCreateMenu) {
        AlertDialog(
            onDismissRequest = { showCreateMenu = false },
            title = { Text("Tambah Baru", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModalMenuItem("Plugin JavaScript (CJS .js)") {
                        showCreateMenu = false
                        createMode = CreateDialogMode.PLUGIN_JS
                    }
                    ModalMenuItem("Plugin TypeScript (.ts)") {
                        showCreateMenu = false
                        createMode = CreateDialogMode.PLUGIN_TS
                    }
                    ModalMenuItem("Plugin ESM (.mjs)") {
                        showCreateMenu = false
                        createMode = CreateDialogMode.PLUGIN_ESM
                    }
                    ModalMenuItem("File Kosong") {
                        showCreateMenu = false
                        createMode = CreateDialogMode.FILE
                    }
                    ModalMenuItem("Folder Baru") {
                        showCreateMenu = false
                        createMode = CreateDialogMode.FOLDER
                    }
                    ModalMenuItem("Unggah File dari HP") {
                        showCreateMenu = false
                        onTriggerUpload()
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCreateMenu = false }) {
                    Text("Tutup", color = c.accent)
                }
            }
        )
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
        AlertDialog(
            onDismissRequest = { createMode = CreateDialogMode.NONE },
            title = { Text(title, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = inputName,
                        onValueChange = { inputName = it },
                        singleLine = true,
                        label = {
                            Text(
                                when {
                                    isPlugin -> "Nama fitur (contoh: cekserver)"
                                    createMode == CreateDialogMode.FOLDER -> "Nama folder"
                                    else -> "Nama file (contoh: helper.js)"
                                }
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (isPlugin) {
                        OutlinedTextField(
                            value = inputCategory,
                            onValueChange = { inputCategory = it },
                            singleLine = true,
                            label = { Text("Kategori (tools, ai, fun, owner, dll)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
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
                    }
                ) {
                    Text("Buat", color = c.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { createMode = CreateDialogMode.NONE }) {
                    Text("Batal", color = c.textSecondary)
                }
            }
        )
    }

    actionTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { actionTarget = null },
            title = { Text(target.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!target.isDirectory) {
                        ModalMenuItem("Buka di Code Editor") {
                            actionTarget = null
                            onOpenFile(target.relativePath)
                        }
                        ModalMenuItem("Duplikat File") {
                            actionTarget = null
                            onDuplicateEntry(target.relativePath)
                        }
                    } else {
                        ModalMenuItem("Buka Folder") {
                            actionTarget = null
                            onOpenDirectory(target.relativePath)
                        }
                    }
                    ModalMenuItem("Ubah Nama") {
                        actionTarget = null
                        renameTarget = target
                    }
                    ModalMenuItem("Hapus", destructive = true) {
                        actionTarget = null
                        deleteTarget = target
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { actionTarget = null }) {
                    Text("Tutup", color = c.textSecondary)
                }
            }
        )
    }

    renameTarget?.let { target ->
        var newName by remember(target) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Ubah Nama", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    label = { Text("Nama baru") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newName.trim().isNotEmpty()) {
                        onRenameEntry(target.relativePath, newName.trim())
                        renameTarget = null
                    }
                }) {
                    Text("Simpan", color = c.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text("Batal", color = c.textSecondary)
                }
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Hapus ${target.name}?", fontWeight = FontWeight.Bold) },
            text = { Text("Tindakan ini akan menghapus ${if (target.isDirectory) "folder beserta seluruh isinya" else "file ini"} secara permanen.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteEntry(target.relativePath)
                    deleteTarget = null
                }) {
                    Text("Hapus", color = c.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("Batal", color = c.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun QuickChip(text: String, accent: Boolean = false, onClick: () -> Unit) {
    val c = LocalIosColors.current
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = if (accent) c.accentSoft else c.surface,
        border = BorderStroke(0.8.dp, if (accent) c.errorBorder else c.hairline)
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (accent) c.accent else c.textPrimary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun ModalMenuItem(label: String, destructive: Boolean = false, onClick: () -> Unit) {
    val c = LocalIosColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = if (destructive) c.errorBg else c.secondaryBtnBg,
        border = BorderStroke(0.7.dp, if (destructive) c.errorBorder else c.hairline)
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (destructive) c.accent else c.textPrimary,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        )
    }
}

@Composable
private fun FileRow(
    entry: FileEntry,
    onOpen: () -> Unit,
    onMore: () -> Unit
) {
    val c = LocalIosColors.current
    val (badgeBg, badgeFg) = when (entry.extension) {
        "DIR" -> Color(0xFFEFF6FF) to Color(0xFF2563EB)
        "JS", "CJS", "MJS" -> Color(0xFFFEF3C7) to Color(0xFFB45309)
        "TS", "TSX" -> Color(0xFFE0F2FE) to Color(0xFF0284C7)
        "JSON" -> Color(0xFFE7F8EE) to Color(0xFF0F7A38)
        "PNG", "JPG", "JPEG", "WEBP" -> Color(0xFFFDECEE) to Color(0xFFC4252B)
        else -> c.secondaryBtnBg to c.textSecondary
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 58.dp)
            .clickable { onOpen() }
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(badgeBg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = entry.extension.take(4),
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = badgeFg
            )
        }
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
            val meta = if (entry.isDirectory) {
                "${entry.childCount} item · ${FileManagerRepository.formatDate(entry.lastModified)}"
            } else {
                "${FileManagerRepository.formatSize(entry.sizeBytes)} · ${FileManagerRepository.formatDate(entry.lastModified)}"
            }
            Text(
                text = meta,
                fontSize = 11.5.sp,
                color = c.textSecondary,
                maxLines = 1
            )
        }
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 40.dp, minHeight = 40.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { onMore() },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "•••",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = c.textSecondary
            )
        }
    }
}
