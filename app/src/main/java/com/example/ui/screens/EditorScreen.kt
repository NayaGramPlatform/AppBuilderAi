package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Widgets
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.builder.VisualBlock
import com.example.data.editor.CodeEditorEngine
import com.example.data.editor.CodeLanguage
import com.example.data.editor.UndoRedoStack
import com.example.data.model.AppProject
import com.example.data.model.EditorFileTab
import com.example.data.model.LocalAsset
import com.example.data.model.ValidationReport
import com.example.ui.components.FileManagerPane
import com.example.ui.components.VisualBuilderPane
import com.example.ui.theme.CodeEditorBgDark
import com.example.ui.theme.CodeGutterBgDark
import com.example.ui.theme.CodeGutterText
import com.example.ui.theme.CodeTextPrimary
import com.example.ui.theme.CyanBright
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusWarning

enum class EditorWorkspaceMode(val label: String) {
    CODE("Code"),
    VISUAL("Visual"),
    FILES("Files")
}

@Composable
fun EditorScreen(
    project: AppProject?,
    selectedFile: EditorFileTab,
    openExtraPath: String?,
    extraFileContent: String,
    hasUnsavedChanges: Boolean,
    autoSaveEnabled: Boolean,
    isSaving: Boolean,
    localAssets: List<LocalAsset>,
    projectFolders: List<String>,
    brokenReferences: List<String>,
    validationReport: ValidationReport?,
    onSelectFile: (EditorFileTab) -> Unit,
    onOpenExtraFile: (LocalAsset) -> Unit,
    onCloseExtraFile: () -> Unit,
    onUpdateCode: (EditorFileTab, String) -> Unit,
    onUpdateExtraCode: (String) -> Unit,
    onToggleAutoSave: (Boolean) -> Unit,
    onSave: () -> Unit,
    onRunPreview: () -> Unit,
    onOpenSnippets: () -> Unit,
    onCreateProject: () -> Unit,
    onImportCodeUri: (Uri, EditorFileTab) -> Unit,
    onImportAssetUri: (Uri) -> Unit,
    onRenameAsset: (LocalAsset, String) -> Unit,
    onDuplicateAsset: (LocalAsset) -> Unit,
    onDeleteAsset: (LocalAsset) -> Unit,
    onCreateFolder: (String) -> Unit,
    onCreateFile: (folder: String, fileName: String, content: String) -> Unit,
    onExportProjectJson: (Uri) -> Unit,
    onImportProjectJson: (Uri) -> Unit,
    onUpdateVisualBlocks: (List<VisualBlock>) -> Unit,
    onSyncVisualToCode: (List<VisualBlock>) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var workspaceMode by remember { mutableStateOf(EditorWorkspaceMode.CODE) }
    var showSearchBar by remember { mutableStateOf(false) }
    var autoCloseEnabled by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    var replaceQuery by remember { mutableStateOf("") }
    var matchCase by remember { mutableStateOf(false) }
    var findStatus by remember { mutableStateOf<String?>(null) }

    val codePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportCodeUri(uri, selectedFile)
    }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onImportAssetUri(uri)
    }
    val anyFileAssetPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportAssetUri(uri)
    }
    val jsonExporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) onExportProjectJson(uri)
    }
    val jsonImporter = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportProjectJson(uri)
    }

    if (project == null) {
        EmptyEditorCard(
            onCreateProject = onCreateProject,
            onImportJson = { jsonImporter.launch(arrayOf("application/json", "text/*", "*/*")) }
        )
        return
    }

    val editingExtra = openExtraPath != null
    val activeFileName = openExtraPath?.substringAfterLast('/') ?: selectedFile.fileName
    val language = remember(activeFileName) { CodeEditorEngine.languageForFileName(activeFileName) }
    val currentCode = when {
        editingExtra -> extraFileContent
        selectedFile == EditorFileTab.HTML -> project.htmlCode
        selectedFile == EditorFileTab.CSS -> project.cssCode
        selectedFile == EditorFileTab.JS -> project.jsCode
        else -> ""
    }

    val historyKey = "${project.id}_${openExtraPath ?: selectedFile.name}"
    val undoStack = remember(historyKey) { UndoRedoStack() }
    var tfv by remember(historyKey) {
        mutableStateOf(TextFieldValue(currentCode, TextRange(currentCode.length)))
    }
    // Keep editor in sync when code changes externally (AI insert, Visual sync, template/import)
    if (tfv.text != currentCode) {
        tfv = TextFieldValue(currentCode, TextRange(currentCode.length.coerceAtMost(tfv.selection.end)))
    }

    fun applyTextUpdate(nextText: String, nextCursor: Int = nextText.length, recordUndo: Boolean = true) {
        if (recordUndo && nextText != tfv.text) {
            undoStack.pushSnapshot(tfv.text)
        }
        tfv = TextFieldValue(nextText, TextRange(nextCursor.coerceIn(0, nextText.length)))
        if (editingExtra) onUpdateExtraCode(nextText) else onUpdateCode(selectedFile, nextText)
    }

    val visualTransformation = remember(language) { CodeEditorEngine.visualTransformation(language) }
    val errorCount = validationReport?.errorCount ?: 0
    val warningCount = validationReport?.warningCount ?: 0

    Column(modifier = Modifier.fillMaxSize()) {
        // Header + Mode Switcher
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(project.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = when {
                                    isSaving -> "Saving..."
                                    hasUnsavedChanges -> "Unsaved edits"
                                    else -> "Synced"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hasUnsavedChanges) CyanBright else EmeraldBright
                            )
                            if (errorCount > 0 || warningCount > 0) {
                                Icon(
                                    if (errorCount > 0) Icons.Rounded.Error else Icons.Rounded.Warning,
                                    contentDescription = "Diagnostics",
                                    tint = if (errorCount > 0) StatusError else StatusWarning,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    "$errorCount E · $warningCount W",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (errorCount > 0) StatusError else StatusWarning
                                )
                            }
                        }
                    }
                    Button(
                        onClick = onSave,
                        enabled = !isSaving,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (hasUnsavedChanges) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (hasUnsavedChanges) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.height(48.dp).testTag("editor_save_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save")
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

                // Segmented Workspace Mode Switcher: Code | Visual | Files
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModeTabButton(
                        icon = Icons.Rounded.Code,
                        label = "Code",
                        selected = workspaceMode == EditorWorkspaceMode.CODE,
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f).testTag("mode_tab_code"),
                        onClick = { workspaceMode = EditorWorkspaceMode.CODE }
                    )
                    ModeTabButton(
                        icon = Icons.Rounded.DashboardCustomize,
                        label = "Visual",
                        selected = workspaceMode == EditorWorkspaceMode.VISUAL,
                        accent = PurpleAccent,
                        modifier = Modifier.weight(1f).testTag("mode_tab_visual"),
                        onClick = { workspaceMode = EditorWorkspaceMode.VISUAL }
                    )
                    ModeTabButton(
                        icon = Icons.Rounded.Folder,
                        label = "Files (${3 + localAssets.size})",
                        selected = workspaceMode == EditorWorkspaceMode.FILES,
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f).testTag("mode_tab_files"),
                        onClick = { workspaceMode = EditorWorkspaceMode.FILES }
                    )
                }
            }
        }

        when (workspaceMode) {
            EditorWorkspaceMode.VISUAL -> VisualBuilderPane(
                project = project,
                onBlocksChange = onUpdateVisualBlocks,
                onSyncToCode = { blocks ->
                    onSyncVisualToCode(blocks)
                    workspaceMode = EditorWorkspaceMode.CODE
                }
            )

            EditorWorkspaceMode.FILES -> {
                val slug = project.name.lowercase().replace(Regex("[^a-z0-9]+"), "_").ifBlank { "ng_project" }
                FileManagerPane(
                    assets = localAssets,
                    folders = projectFolders,
                    brokenReferences = brokenReferences,
                    onPickImage = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    onPickOtherAsset = { anyFileAssetPicker.launch(arrayOf("*/*")) },
                    onOpenFileInEditor = { asset ->
                        onOpenExtraFile(asset)
                        workspaceMode = EditorWorkspaceMode.CODE
                    },
                    onRenameAsset = onRenameAsset,
                    onDuplicateAsset = onDuplicateAsset,
                    onDeleteAsset = onDeleteAsset,
                    onCreateFolder = onCreateFolder,
                    onCreateFile = onCreateFile,
                    onExportJson = { jsonExporter.launch("${slug}_backup.json") },
                    onImportJson = { jsonImporter.launch(arrayOf("application/json", "text/*", "*/*")) }
                )
            }

            EditorWorkspaceMode.CODE -> {
                // Multi-file tabs bar
                LazyRow(
                    modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)).padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(listOf(EditorFileTab.HTML, EditorFileTab.CSS, EditorFileTab.JS)) { tab ->
                        val active = !editingExtra && tab == selectedFile
                        FileTabChip(
                            label = tab.fileName,
                            active = active,
                            onClick = {
                                if (editingExtra) onCloseExtraFile()
                                onSelectFile(tab)
                            },
                            modifier = Modifier.testTag("editor_tab_${tab.name.lowercase()}")
                        )
                    }
                    if (openExtraPath != null) {
                        item {
                            FileTabChip(
                                label = activeFileName,
                                active = true,
                                closable = true,
                                onClose = onCloseExtraFile,
                                onClick = {}
                            )
                        }
                    }
                }

                // Pro Code Toolbar (Undo, Redo, Format, Search, Copy/Cut/Paste, Import, Blocks, Toggles)
                LazyRow(
                    modifier = Modifier.fillMaxWidth().background(CodeGutterBgDark),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    item {
                        ToolbarIconBtn(Icons.AutoMirrored.Rounded.Undo, "Undo", enabled = undoStack.canUndo) {
                            undoStack.undo(tfv.text)?.let { prev -> applyTextUpdate(prev, prev.length, recordUndo = false) }
                        }
                    }
                    item {
                        ToolbarIconBtn(Icons.AutoMirrored.Rounded.Redo, "Redo", enabled = undoStack.canRedo) {
                            undoStack.redo(tfv.text)?.let { next -> applyTextUpdate(next, next.length, recordUndo = false) }
                        }
                    }
                    item {
                        ToolbarIconBtn(Icons.Rounded.AutoFixHigh, "Format", testTag = "editor_format_button") {
                            applyTextUpdate(CodeEditorEngine.formatCode(tfv.text, language))
                        }
                    }
                    item {
                        ToolbarIconBtn(Icons.Rounded.Search, "Find & Replace", active = showSearchBar, testTag = "editor_search_toggle") {
                            showSearchBar = !showSearchBar
                        }
                    }
                    item {
                        ToolbarIconBtn(
                            Icons.Rounded.SelectAll,
                            "Select all code",
                            testTag = "editor_select_all_button"
                        ) {
                            tfv = tfv.copy(selection = TextRange(0, tfv.text.length))
                        }
                    }
                    item {
                        ToolbarIconBtn(Icons.Rounded.ContentCopy, "Copy") {
                            val selected = if (tfv.selection.collapsed) tfv.text
                            else tfv.text.substring(tfv.selection.min, tfv.selection.max)
                            clipboard.setText(AnnotatedString(selected))
                        }
                    }
                    item {
                        ToolbarIconBtn(Icons.Rounded.ContentCut, "Cut") {
                            if (!tfv.selection.collapsed) {
                                val min = tfv.selection.min
                                val max = tfv.selection.max
                                clipboard.setText(AnnotatedString(tfv.text.substring(min, max)))
                                applyTextUpdate(tfv.text.removeRange(min, max), min)
                            }
                        }
                    }
                    item {
                        ToolbarIconBtn(Icons.Rounded.ContentPaste, "Paste") {
                            val pasted = clipboard.getText()?.text
                            if (!pasted.isNullOrEmpty()) {
                                val start = tfv.selection.min.coerceIn(0, tfv.text.length)
                                val end = tfv.selection.max.coerceIn(start, tfv.text.length)
                                val updated = tfv.text.replaceRange(start, end, pasted)
                                applyTextUpdate(updated, start + pasted.length)
                            }
                        }
                    }
                    if (!editingExtra) {
                        item {
                            ToolbarIconBtn(Icons.Rounded.FolderOpen, "Import file") {
                                codePicker.launch(arrayOf("text/*", "application/javascript", "application/json", "*/*"))
                            }
                        }
                        item {
                            ToolbarIconBtn(Icons.Rounded.Widgets, "UI Snippets", onClick = onOpenSnippets)
                        }
                    }
                    item {
                        EditorTogglePill(
                            label = "Auto-Close",
                            selected = autoCloseEnabled,
                            onClick = { autoCloseEnabled = !autoCloseEnabled }
                        )
                    }
                    item {
                        EditorTogglePill(
                            label = "Auto-Save",
                            selected = autoSaveEnabled,
                            onClick = { onToggleAutoSave(!autoSaveEnabled) }
                        )
                    }
                }

                // Collapsible Search & Replace Bar
                AnimatedVisibility(visible = showSearchBar) {
                    Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it; findStatus = null },
                                    label = { Text("Find") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("editor_find_input")
                                )
                                OutlinedTextField(
                                    value = replaceQuery,
                                    onValueChange = { replaceQuery = it },
                                    label = { Text("Replace") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                val count = remember(tfv.text, searchQuery, matchCase) {
                                    CodeEditorEngine.countMatches(tfv.text, searchQuery, matchCase)
                                }
                                Text(
                                    text = findStatus ?: "$count match(es)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanBright,
                                    modifier = Modifier.weight(1f)
                                )
                                FilterChip(selected = matchCase, onClick = { matchCase = !matchCase }, label = { Text("Aa") })
                                TextButton(onClick = {
                                    val res = CodeEditorEngine.findAndReplace(tfv.text, searchQuery, replaceQuery, replaceAll = false, matchCase = matchCase)
                                    if (res.replacedCount > 0) applyTextUpdate(res.updatedText)
                                    findStatus = "Replaced ${res.replacedCount}"
                                }) { Text("Replace") }
                                TextButton(onClick = {
                                    val res = CodeEditorEngine.findAndReplace(tfv.text, searchQuery, replaceQuery, replaceAll = true, matchCase = matchCase)
                                    if (res.replacedCount > 0) applyTextUpdate(res.updatedText)
                                    findStatus = "Replaced ${res.replacedCount}"
                                }) { Text("All") }
                            }
                        }
                    }
                }

                // Line-numbered Syntax-Highlighted Editor Canvas
                val vScroll = rememberScrollState()
                val hScroll = rememberScrollState()
                val lineCount = maxOf(1, tfv.text.count { it == '\n' } + 1)

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(CodeEditorBgDark)
                        .verticalScroll(vScroll)
                ) {
                    Column(
                        modifier = Modifier.background(CodeGutterBgDark).padding(horizontal = 10.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        val lineNumbers = remember(lineCount) {
                            buildString {
                                for (i in 1..lineCount) {
                                    append(i)
                                    if (i < lineCount) append('\n')
                                }
                            }
                        }
                        Text(
                            text = lineNumbers,
                            style = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 13.sp, lineHeight = 20.sp, color = CodeGutterText)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(hScroll)
                            .padding(horizontal = 12.dp, vertical = 14.dp)
                    ) {
                        BasicTextField(
                            value = tfv,
                            onValueChange = { incoming ->
                                val processed = if (autoCloseEnabled) {
                                    CodeEditorEngine.applyAutoClose(tfv.text, incoming.text, incoming.selection.end, language)
                                } else {
                                    com.example.data.editor.AutoCloseResult(incoming.text, incoming.selection.end)
                                }
                                if (processed.text != tfv.text) {
                                    undoStack.pushSnapshot(tfv.text)
                                    if (editingExtra) onUpdateExtraCode(processed.text) else onUpdateCode(selectedFile, processed.text)
                                }
                                tfv = TextFieldValue(processed.text, TextRange(processed.cursor.coerceIn(0, processed.text.length)))
                            },
                            visualTransformation = visualTransformation,
                            textStyle = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 13.sp, lineHeight = 20.sp, color = CodeTextPrimary),
                            cursorBrush = SolidColor(CyanBright),
                            modifier = Modifier
                                .defaultMinSize(minWidth = 340.dp, minHeight = 440.dp)
                                .fillMaxWidth()
                                .fillMaxHeight()
                                .testTag("code_editor_input")
                        )
                    }
                }

                // Autocomplete Suggestions + Keyboard Symbol Bar
                val cursorPrefix = remember(tfv.text, tfv.selection) {
                    val end = tfv.selection.end.coerceIn(0, tfv.text.length)
                    val start = (end - 16).coerceAtLeast(0)
                    tfv.text.substring(start, end).substringAfterLast(' ').substringAfterLast('\n').substringAfterLast('<')
                }
                val suggestions = remember(cursorPrefix, language) {
                    CodeEditorEngine.suggestionsFor(cursorPrefix, language)
                }
                LazyRow(
                    modifier = Modifier.fillMaxWidth().background(CodeGutterBgDark).padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(listOf("{", "}", "<", ">", "/", "=", "\"", ";", "  ")) { sym ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White.copy(alpha = 0.1f),
                            modifier = Modifier
                                .height(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    val pos = tfv.selection.min.coerceIn(0, tfv.text.length)
                                    val end = tfv.selection.max.coerceIn(pos, tfv.text.length)
                                    applyTextUpdate(tfv.text.replaceRange(pos, end, sym), pos + sym.length)
                                }
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    if (sym == "  ") "TAB" else sym,
                                    color = CyanBright,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                    items(suggestions) { sug ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = PurpleAccent.copy(alpha = 0.25f),
                            modifier = Modifier
                                .height(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    val pos = tfv.selection.min.coerceIn(0, tfv.text.length)
                                    val end = tfv.selection.max.coerceIn(pos, tfv.text.length)
                                    applyTextUpdate(tfv.text.replaceRange(pos, end, sug.insertText), pos + sug.insertText.length)
                                }
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    sug.label,
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyEditorCard(onCreateProject: () -> Unit, onImportJson: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.InsertDriveFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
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
                    Button(onClick = onCreateProject, modifier = Modifier.height(48.dp).testTag("editor_create_project_button")) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Create")
                    }
                    OutlinedButton(onClick = onImportJson, modifier = Modifier.height(48.dp).testTag("editor_import_json_empty_button")) {
                        Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import JSON")
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeTabButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = modifier.height(48.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick)
    ) {
        Row(modifier = Modifier.padding(horizontal = 8.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = label, tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(5.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun FileTabChip(
    label: String,
    active: Boolean,
    closable: Boolean = false,
    modifier: Modifier = Modifier,
    onClose: () -> Unit = {},
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        modifier = modifier.height(40.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick)
    ) {
        Row(modifier = Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal),
                color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (closable) {
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Rounded.Close, contentDescription = "Close $label", modifier = Modifier.size(15.dp).clickable(onClick = onClose))
            }
        }
    }
}

@Composable
private fun ToolbarIconBtn(
    icon: ImageVector,
    description: String,
    enabled: Boolean = true,
    active: Boolean = false,
    testTag: String? = null,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
    ) {
        Icon(
            icon,
            contentDescription = description,
            tint = when {
                !enabled -> CodeGutterText.copy(alpha = 0.45f)
                active -> EmeraldBright
                else -> CyanBright
            },
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun EditorTogglePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) EmeraldBright.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.07f),
        border = BorderStroke(
            1.dp,
            if (selected) EmeraldBright.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.16f)
        ),
        modifier = Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) EmeraldBright else Color.White.copy(alpha = 0.78f),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
