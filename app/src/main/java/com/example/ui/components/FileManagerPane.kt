package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Warning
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.LocalAsset
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.StatusWarning
import java.io.File

private val TEXT_EDITABLE_EXTS = setOf("html", "htm", "css", "js", "mjs", "json", "txt", "md")

@Composable
fun FileManagerPane(
    assets: List<LocalAsset>,
    folders: List<String>,
    brokenReferences: List<String>,
    onPickImage: () -> Unit,
    onPickOtherAsset: () -> Unit,
    onOpenFileInEditor: (LocalAsset) -> Unit,
    onRenameAsset: (LocalAsset, String) -> Unit,
    onDuplicateAsset: (LocalAsset) -> Unit,
    onDeleteAsset: (LocalAsset) -> Unit,
    onCreateFolder: (String) -> Unit,
    onCreateFile: (folder: String, fileName: String, content: String) -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit
) {
    var selectedFolder by remember(folders) { mutableStateOf("all") }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<LocalAsset?>(null) }
    var deleteTarget by remember { mutableStateOf<LocalAsset?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("all") }

    val filteredAssets = remember(assets, selectedFolder, searchQuery, selectedType) {
        assets.filter { asset ->
            val inFolder = selectedFolder == "all" || asset.relativePath.startsWith("$selectedFolder/")
            val query = searchQuery.trim()
            val matchesQuery = query.isEmpty() ||
                asset.relativePath.contains(query, ignoreCase = true) ||
                asset.mimeType.contains(query, ignoreCase = true)
            val ext = asset.name.substringAfterLast('.', "").lowercase()
            val matchesType = when (selectedType) {
                "code" -> ext in TEXT_EDITABLE_EXTS
                "images" -> asset.mimeType.startsWith("image/")
                "other" -> ext !in TEXT_EDITABLE_EXTS && !asset.mimeType.startsWith("image/")
                else -> true
            }
            inFolder && matchesQuery && matchesType
        }.sortedBy { it.relativePath.lowercase() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Backup JSON Import / Export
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

        // Media & Folder/File Actions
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
                Text("Upload")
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
                Icon(Icons.Rounded.NoteAdd, contentDescription = "Create file", tint = MaterialTheme.colorScheme.primary)
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it.take(100) },
            modifier = Modifier.fillMaxWidth().testTag("file_manager_search"),
            singleLine = true,
            label = { Text("Search project files") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                    }
                }
            }
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                FilterChip(
                    selected = selectedType == "all",
                    onClick = { selectedType = "all" },
                    label = { Text("All types") }
                )
            }
            item {
                FilterChip(
                    selected = selectedType == "code",
                    onClick = { selectedType = "code" },
                    label = { Text("Code") }
                )
            }
            item {
                FilterChip(
                    selected = selectedType == "images",
                    onClick = { selectedType = "images" },
                    label = { Text("Images") }
                )
            }
            item {
                FilterChip(
                    selected = selectedType == "other",
                    onClick = { selectedType = "other" },
                    label = { Text("Other") }
                )
            }
        }

        // Broken reference warning banner
        if (brokenReferences.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = StatusWarning.copy(alpha = 0.14f)),
                modifier = Modifier.fillMaxWidth().testTag("broken_refs_card")
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = StatusWarning, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            "Missing file references (${brokenReferences.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = StatusWarning
                        )
                        Text(
                            brokenReferences.joinToString(", "),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Folder Tree Chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                FilterChip(
                    selected = selectedFolder == "all",
                    onClick = { selectedFolder = "all" },
                    label = { Text("All (${assets.size})") }
                )
            }
            items(folders) { folder ->
                val count = assets.count { it.relativePath.startsWith("$folder/") }
                FilterChip(
                    selected = selectedFolder == folder,
                    onClick = { selectedFolder = folder },
                    leadingIcon = { Icon(Icons.Rounded.Folder, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("$folder/ ($count)") }
                )
            }
        }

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
                    Text(
                        if (searchQuery.isNotBlank() || selectedType != "all")
                            "No matching files found"
                        else "No files in this folder yet",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        if (searchQuery.isNotBlank() || selectedType != "all")
                            "Try another search term or switch the file type filter."
                        else "Upload images, fonts, or create custom .html/.css/.js files above.",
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
                    val ext = asset.name.substringAfterLast('.', "").lowercase()
                    val isEditable = ext in TEXT_EDITABLE_EXTS

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = isEditable) { onOpenFileInEditor(asset) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (asset.mimeType.startsWith("image/")) {
                                AsyncImage(
                                    model = File(asset.absolutePath),
                                    contentDescription = asset.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(42.dp).clip(RoundedCornerShape(10.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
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
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    asset.relativePath.substringAfterLast('/'),
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${asset.relativePath} · ${(asset.sizeBytes / 1024).coerceAtLeast(1)} KB",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isEditable) {
                                IconButton(onClick = { onOpenFileInEditor(asset) }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Open ${asset.relativePath}", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                }
                            }
                            IconButton(onClick = { renameTarget = asset }) {
                                Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = "Rename ${asset.relativePath}", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDuplicateAsset(asset) }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate ${asset.relativePath}", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { deleteTarget = asset }) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "Delete ${asset.relativePath}",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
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
            dismissButton = { TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancel") } }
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
                            onCreateFile(targetFolder, fileName, "<!-- Created in Nova Builder -->\n")
                        }
                        showNewFileDialog = false
                    },
                    modifier = Modifier.testTag("confirm_create_file_button")
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showNewFileDialog = false }) { Text("Cancel") } }
        )
    }

    renameTarget?.let { target ->
        var newName by remember(target) { mutableStateOf(target.relativePath.substringAfterLast('/')) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename File") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it.take(64) },
                    label = { Text("New file name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newName.isNotBlank()) onRenameAsset(target, newName)
                        renameTarget = null
                    }
                ) { Text("Rename") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete File?") },
            text = {
                Text("Are you sure you want to permanently remove '${target.relativePath}' from this project? References to this file may break.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAsset(target)
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } }
        )
    }
}
