package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.AppProject
import com.example.data.model.EditorFileTab
import com.example.data.model.LocalAsset
import com.example.ui.theme.CodeEditorBgDark
import com.example.ui.theme.CodeGutterBgDark
import com.example.ui.theme.CodeGutterText
import com.example.ui.theme.CodeTextPrimary
import com.example.ui.theme.CyanBright
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.JetBrainsMonoFamily
import java.io.File

@Composable
fun EditorScreen(
    project: AppProject?,
    selectedFile: EditorFileTab,
    hasUnsavedChanges: Boolean,
    isSaving: Boolean,
    localAssets: List<LocalAsset>,
    projectFolders: List<String>,
    onSelectFile: (EditorFileTab) -> Unit,
    onUpdateCode: (EditorFileTab, String) -> Unit,
    onSave: () -> Unit,
    onRunPreview: () -> Unit,
    onOpenSnippets: () -> Unit,
    onCreateProject: () -> Unit,
    onImportCodeUri: (Uri, EditorFileTab) -> Unit,
    onImportAssetUri: (Uri) -> Unit,
    onDeleteAsset: (LocalAsset) -> Unit,
    onCreateFolder: (String) -> Unit,
    onCreateFile: (folder: String, fileName: String, content: String) -> Unit,
    onExportProjectJson: (Uri) -> Unit,
    onImportProjectJson: (Uri) -> Unit
) {
    val clipboard = LocalClipboardManager.current

    val codePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportCodeUri(uri, selectedFile)
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onImportAssetUri(uri)
    }

    val anyFileAssetPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportAssetUri(uri)
    }

    val jsonExporter = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportProjectJson(uri)
    }

    val jsonImporter = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportProjectJson(uri)
    }

    if (project == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Rounded.InsertDriveFile,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("No Active Project", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Create a new app or import a project JSON backup to start editing code.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onCreateProject,
                            modifier = Modifier.height(48.dp).testTag("editor_create_project_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Create")
                        }
                        OutlinedButton(
                            onClick = { jsonImporter.launch(arrayOf("application/json", "text/*", "*/*")) },
                            modifier = Modifier.height(48.dp).testTag("editor_import_json_empty_button")
                        ) {
                            Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import JSON")
                        }
                    }
                }
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Editor Header Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = project.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (hasUnsavedChanges) "Unsaved edits" else "Synced to cloud",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hasUnsavedChanges) CyanBright else EmeraldBright
                        )
                    }
                    Button(
                        onClick = onSave,
                        enabled = !isSaving,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (hasUnsavedChanges) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (hasUnsavedChanges) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.height(48.dp).testTag("editor_save_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(if (isSaving) "Saving" else "Save")
                    }
                    Spacer(Modifier.width(6.dp))
                    Button(
                        onClick = onRunPreview,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldBright),
                        modifier = Modifier.height(48.dp).testTag("editor_run_preview_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Run")
                    }
                }

                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(EditorFileTab.entries) { tab ->
                        val active = tab == selectedFile
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectFile(tab) }
                                .testTag("editor_tab_${tab.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tab.fileName,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (active) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        if (selectedFile == EditorFileTab.ASSETS) {
            val slug = project.name.lowercase().replace(Regex("[^a-z0-9]+"), "_").ifBlank { "ng_project" }
            FileAndFolderManagerPane(
                assets = localAssets,
                folders = projectFolders,
                onPickImage = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onPickOtherAsset = { anyFileAssetPicker.launch(arrayOf("*/*")) },
                onDeleteAsset = onDeleteAsset,
                onCreateFolder = onCreateFolder,
                onCreateFile = onCreateFile,
                onExportJson = { jsonExporter.launch("${slug}_backup.json") },
                onImportJson = { jsonImporter.launch(arrayOf("application/json", "text/*", "*/*")) }
            )
        } else {
            val currentCode = when (selectedFile) {
                EditorFileTab.HTML -> project.htmlCode
                EditorFileTab.CSS -> project.cssCode
                EditorFileTab.JS -> project.jsCode
                EditorFileTab.ASSETS -> ""
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CodeGutterBgDark)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                EditorToolButton(
                    icon = Icons.Rounded.ContentPaste,
                    label = "Paste",
                    onClick = {
                        val pasted = clipboard.getText()?.text
                        if (!pasted.isNullOrEmpty()) {
                            onUpdateCode(selectedFile, currentCode + if (currentCode.isBlank()) pasted else "\n$pasted")
                        }
                    }
                )
                EditorToolButton(
                    icon = Icons.Rounded.FolderOpen,
                    label = "Import",
                    onClick = {
                        codePicker.launch(arrayOf("text/*", "application/javascript", "application/json", "*/*"))
                    }
                )
                EditorToolButton(
                    icon = Icons.Rounded.Widgets,
                    label = "Blocks",
                    onClick = onOpenSnippets
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "${currentCode.lines().size} ln",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = CodeGutterText,
                    modifier = Modifier.padding(end = 8.dp)
                )
            }

            val vScroll = rememberScrollState()
            val hScroll = rememberScrollState()
            val lineCount = maxOf(1, currentCode.count { it == '\n' } + 1)

            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(CodeEditorBgDark)
                    .verticalScroll(vScroll)
            ) {
                Column(
                    modifier = Modifier
                        .background(CodeGutterBgDark)
                        .padding(horizontal = 10.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    val lineNumbers = buildString {
                        for (i in 1..lineCount) {
                            append(i)
                            if (i < lineCount) append('\n')
                        }
                    }
                    Text(
                        text = lineNumbers,
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            color = CodeGutterText
                        )
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(hScroll)
                        .padding(horizontal = 12.dp, vertical = 14.dp)
                ) {
                    BasicTextField(
                        value = currentCode,
                        onValueChange = { onUpdateCode(selectedFile, it) },
                        textStyle = TextStyle(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            color = CodeTextPrimary
                        ),
                        cursorBrush = SolidColor(CyanBright),
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight()
                            .testTag("code_editor_input")
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorToolButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = CyanBright, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White)
    }
}

@Composable
private fun FileAndFolderManagerPane(
    assets: List<LocalAsset>,
    folders: List<String>,
    onPickImage: () -> Unit,
    onPickOtherAsset: () -> Unit,
    onDeleteAsset: (LocalAsset) -> Unit,
    onCreateFolder: (String) -> Unit,
    onCreateFile: (folder: String, fileName: String, content: String) -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit
) {
    var selectedFolder by remember(folders) { mutableStateOf("all") }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var showNewFileDialog by remember { mutableStateOf(false) }

    val filteredAssets = remember(assets, selectedFolder) {
        if (selectedFolder == "all") assets
        else assets.filter { it.relativePath.startsWith("$selectedFolder/") }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Backup JSON Import / Export Row
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = onExportJson,
                modifier = Modifier.weight(1f).height(48.dp).testTag("export_project_json_button")
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Export JSON")
            }
            OutlinedButton(
                onClick = onImportJson,
                modifier = Modifier.weight(1f).height(48.dp).testTag("import_project_json_button")
            ) {
                Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Import JSON")
            }
        }

        // Media & Folder Creation Actions
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onPickImage,
                modifier = Modifier.weight(1f).height(48.dp).testTag("pick_image_asset_button")
            ) {
                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Image")
            }
            Button(
                onClick = onPickOtherAsset,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                modifier = Modifier.weight(1f).height(48.dp).testTag("pick_file_asset_button")
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Asset")
            }
            IconButton(
                onClick = { showNewFolderDialog = true },
                modifier = Modifier.testTag("create_folder_button")
            ) {
                Icon(Icons.Rounded.CreateNewFolder, contentDescription = "Create folder", tint = MaterialTheme.colorScheme.primary)
            }
            IconButton(
                onClick = { showNewFileDialog = true },
                modifier = Modifier.testTag("create_file_button")
            ) {
                Icon(Icons.Rounded.NoteAdd, contentDescription = "Create text file", tint = MaterialTheme.colorScheme.primary)
            }
        }

        // Folder Filter Chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                FilterChip(
                    selected = selectedFolder == "all",
                    onClick = { selectedFolder = "all" },
                    label = { Text("All (${assets.size})") }
                )
            }
            items(folders) { folder ->
                FilterChip(
                    selected = selectedFolder == folder,
                    onClick = { selectedFolder = folder },
                    leadingIcon = { Icon(Icons.Rounded.Folder, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("$folder/") }
                )
            }
        }

        Text(
            text = "Files & folders are bundled inside app/src/main/assets/www/ during Android ZIP export.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (filteredAssets.isEmpty()) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(38.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("No files in this folder yet", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Add images, fonts, or create custom pages & scripts above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredAssets, key = { it.relativePath }) { asset ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (asset.mimeType.startsWith("image/")) {
                                AsyncImage(
                                    model = File(asset.absolutePath),
                                    contentDescription = asset.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.InsertDriveFile,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(asset.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${asset.relativePath} · ${(asset.sizeBytes / 1024).coerceAtLeast(1)} KB",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onDeleteAsset(asset) }) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "Delete ${asset.relativePath}",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewFolderDialog) {
        var folderName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text("Create Folder") },
            text = {
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it.take(40) },
                    label = { Text("Folder name (e.g. icons, data)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_folder_name_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (folderName.isNotBlank()) onCreateFolder(folderName)
                        showNewFolderDialog = false
                    },
                    modifier = Modifier.testTag("confirm_create_folder_button")
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showNewFileDialog) {
        var targetFolder by remember { mutableStateOf(if (selectedFolder == "all") folders.firstOrNull() ?: "pages" else selectedFolder) }
        var fileName by remember { mutableStateOf("about.html") }
        AlertDialog(
            onDismissRequest = { showNewFileDialog = false },
            title = { Text("Create Text File") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = targetFolder,
                        onValueChange = { targetFolder = it.take(40) },
                        label = { Text("Folder") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = fileName,
                        onValueChange = { fileName = it.take(60) },
                        label = { Text("File name (.html, .css, .js, .json)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("new_file_name_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (fileName.isNotBlank()) {
                            onCreateFile(targetFolder, fileName, "<!-- Created in NG AppBuilder -->\n")
                        }
                        showNewFileDialog = false
                    },
                    modifier = Modifier.testTag("confirm_create_file_button")
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewFileDialog = false }) { Text("Cancel") }
            }
        )
    }
}
