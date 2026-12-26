package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiAssistantRepository
import com.example.data.assets.LocalAssetManager
import com.example.data.remote.BuildServerHealth
import com.example.data.remote.RemoteBuildClient
import com.example.data.builder.AndroidProjectExporter
import com.example.data.builder.BuildEngine
import com.example.data.builder.ProjectValidator
import com.example.data.builder.ProjectZipImporter
import com.example.data.builder.VisualBlock
import com.example.data.builder.VisualBuilderEngine
import com.example.data.core.FrameworkRegistry
import com.example.data.github.GitHubCommitSummary
import com.example.data.github.GitHubService
import com.example.data.model.ActiveBuildJob
import com.example.data.model.AiStreamState
import com.example.data.model.AppProject
import com.example.data.model.BuildJobStatus
import com.example.data.model.BuildLog
import com.example.data.model.BuildStage
import com.example.data.model.BuildType
import com.example.data.model.ChatMessage
import com.example.data.model.ConsoleEntry
import com.example.data.model.EditorFileTab
import com.example.data.model.LocalAsset
import com.example.data.model.SupportedAndroidPermissions
import com.example.data.model.UiState
import com.example.data.model.ValidationReport
import com.example.data.repository.ProjectRepository
import com.example.data.security.SecureTokenStore
import com.example.data.security.SigningCredentialStore
import com.example.data.security.SigningIdentitySummary
import com.example.data.templates.AppTemplate
import com.example.data.templates.TemplateCatalog
import com.example.data.templates.UiComponentSnippet
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

enum class StudioDestination(val label: String) {
    STUDIO("Studio"),
    EDITOR("Editor"),
    PREVIEW("Preview"),
    BUILD("Build"),
    ASSISTANT("AI Help")
}

@OptIn(ExperimentalCoroutinesApi::class)
class BuilderViewModel(
    private val appContext: Context,
    private val projectRepository: ProjectRepository,
    private val aiRepository: AiAssistantRepository = AiAssistantRepository(),
    private val gitHubService: GitHubService = GitHubService(),
    private val tokenStore: SecureTokenStore = SecureTokenStore(appContext),
    private val assetManager: LocalAssetManager = LocalAssetManager(appContext),
    private val signingStore: SigningCredentialStore = SigningCredentialStore(appContext),
    private val remoteBuildClient: RemoteBuildClient = RemoteBuildClient()
) : ViewModel() {

    val projectsState: StateFlow<UiState<List<AppProject>>> =
        projectRepository.observeProjects()
            .map<List<AppProject>, UiState<List<AppProject>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                emit(UiState.Error(root.message ?: "Failed to load projects."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    private val _currentTab = MutableStateFlow(StudioDestination.STUDIO)
    val currentTab: StateFlow<StudioDestination> = _currentTab.asStateFlow()

    private val _activeProjectId = MutableStateFlow<String?>(null)
    val activeProjectId: StateFlow<String?> = _activeProjectId.asStateFlow()

    private val _draftProject = MutableStateFlow<AppProject?>(null)
    val draftProject: StateFlow<AppProject?> = _draftProject.asStateFlow()

    private val _hasUnsavedChanges = MutableStateFlow(false)
    val hasUnsavedChanges: StateFlow<Boolean> = _hasUnsavedChanges.asStateFlow()

    private val _editorFileTab = MutableStateFlow(EditorFileTab.HTML)
    val editorFileTab: StateFlow<EditorFileTab> = _editorFileTab.asStateFlow()

    private val _consoleEntries = MutableStateFlow<List<ConsoleEntry>>(emptyList())
    val consoleEntries: StateFlow<List<ConsoleEntry>> = _consoleEntries.asStateFlow()

    private val _validationReport = MutableStateFlow<ValidationReport?>(null)
    val validationReport: StateFlow<ValidationReport?> = _validationReport.asStateFlow()

    private val _localAssets = MutableStateFlow<List<LocalAsset>>(emptyList())
    val localAssets: StateFlow<List<LocalAsset>> = _localAssets.asStateFlow()

    private val _activeAppIconPath = MutableStateFlow<String?>(null)
    val activeAppIconPath: StateFlow<String?> = _activeAppIconPath.asStateFlow()

    private val _projectFolders = MutableStateFlow<List<String>>(listOf("assets", "pages", "components", "css", "js"))
    val projectFolders: StateFlow<List<String>> = _projectFolders.asStateFlow()

    private val _brokenReferences = MutableStateFlow<List<String>>(emptyList())
    val brokenReferences: StateFlow<List<String>> = _brokenReferences.asStateFlow()

    private val _openExtraPath = MutableStateFlow<String?>(null)
    val openExtraPath: StateFlow<String?> = _openExtraPath.asStateFlow()

    private val _extraFileContent = MutableStateFlow("")
    val extraFileContent: StateFlow<String> = _extraFileContent.asStateFlow()

    private val _autoSaveEnabled = MutableStateFlow(true)
    val autoSaveEnabled: StateFlow<Boolean> = _autoSaveEnabled.asStateFlow()

    private var autoSaveJob: Job? = null

    private val _buildStages = MutableStateFlow<List<BuildStage>>(emptyList())
    val buildStages: StateFlow<List<BuildStage>> = _buildStages.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _isGitHubBusy = MutableStateFlow(false)
    val isGitHubBusy: StateFlow<Boolean> = _isGitHubBusy.asStateFlow()

    private val _gitHubTokenSaved = MutableStateFlow(tokenStore.hasToken())
    val gitHubTokenSaved: StateFlow<Boolean> = _gitHubTokenSaved.asStateFlow()

    private val _gitHubUserLogin = MutableStateFlow<String?>(null)
    val gitHubUserLogin: StateFlow<String?> = _gitHubUserLogin.asStateFlow()

    private val _gitHubBranches = MutableStateFlow<List<String>>(emptyList())
    val gitHubBranches: StateFlow<List<String>> = _gitHubBranches.asStateFlow()

    private val _gitHubCommits = MutableStateFlow<List<GitHubCommitSummary>>(emptyList())
    val gitHubCommits: StateFlow<List<GitHubCommitSummary>> = _gitHubCommits.asStateFlow()

    private val _gitHubFeedback = MutableStateFlow<String?>(null)
    val gitHubFeedback: StateFlow<String?> = _gitHubFeedback.asStateFlow()

    private val _previewReloadKey = MutableStateFlow(0)
    val previewReloadKey: StateFlow<Int> = _previewReloadKey.asStateFlow()

    private val _activeBuildJob = MutableStateFlow<ActiveBuildJob?>(null)
    val activeBuildJob: StateFlow<ActiveBuildJob?> = _activeBuildJob.asStateFlow()

    private val _buildServerUrl = MutableStateFlow(tokenStore.getBuildServerUrl().orEmpty())
    val buildServerUrl: StateFlow<String> = _buildServerUrl.asStateFlow()

    private val _buildServerTokenSaved = MutableStateFlow(!tokenStore.getBuildServerToken().isNullOrBlank())
    val buildServerTokenSaved: StateFlow<Boolean> = _buildServerTokenSaved.asStateFlow()

    private val _buildServerHealth = MutableStateFlow<BuildServerHealth?>(null)
    val buildServerHealth: StateFlow<BuildServerHealth?> = _buildServerHealth.asStateFlow()

    private val _isBuildServerBusy = MutableStateFlow(false)
    val isBuildServerBusy: StateFlow<Boolean> = _isBuildServerBusy.asStateFlow()

    private val _buildServerFeedback = MutableStateFlow<String?>(null)
    val buildServerFeedback: StateFlow<String?> = _buildServerFeedback.asStateFlow()

    private val _signingSummary = MutableStateFlow(SigningIdentitySummary(false, "", 0L))
    val signingSummary: StateFlow<SigningIdentitySummary> = _signingSummary.asStateFlow()

    private var buildPollJob: Job? = null

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _darkThemeOverride = MutableStateFlow<Boolean?>(null)
    val darkThemeOverride: StateFlow<Boolean?> = _darkThemeOverride.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                id = "welcome",
                isUser = false,
                text = "Welcome to Nova Builder AI! Ask me to explain any HTML/CSS/JS error, check your Android build settings, or write a mobile UI component. বাংলা বা ইংরেজিতে প্রশ্ন করতে পারেন।"
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _aiStreamState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val aiStreamState: StateFlow<AiStreamState> = _aiStreamState.asStateFlow()

    val buildLogsState: StateFlow<UiState<List<BuildLog>>> =
        _activeProjectId
            .flatMapLatest { pid ->
                if (pid.isNullOrBlank()) {
                    flowOf<UiState<List<BuildLog>>>(UiState.Success(emptyList()))
                } else {
                    projectRepository.observeBuildLogs(pid)
                        .map<List<BuildLog>, UiState<List<BuildLog>>> { UiState.Success(it) }
                        .catch { error ->
                            val fsError = generateSequence(error) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            if (fsError == null && error is CancellationException) throw error
                            emit(UiState.Error((fsError ?: error).message ?: "Failed to load build logs."))
                        }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Success(emptyList())
            )

    fun selectTab(tab: StudioDestination) {
        _currentTab.value = tab
    }

    fun selectEditorFile(fileTab: EditorFileTab) {
        _editorFileTab.value = fileTab
    }

    fun toggleDarkTheme(currentlyDark: Boolean) {
        _darkThemeOverride.value = !currentlyDark
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun openProject(project: AppProject, goToEditor: Boolean = true) {
        _activeProjectId.value = project.id
        _draftProject.value = project
        _hasUnsavedChanges.value = false
        _openExtraPath.value = null
        _extraFileContent.value = ""
        _consoleEntries.value = emptyList()
        _validationReport.value = ProjectValidator.validate(project)
        _signingSummary.value = signingStore.getSummary(project.id)
        _activeAppIconPath.value = assetManager.getProjectAppIconPath(project.id)
        loadAssets(project.id)
        if (goToEditor) _currentTab.value = StudioDestination.EDITOR
    }

    fun syncDraftIfNone(projects: List<AppProject>) {
        if (_draftProject.value == null && projects.isNotEmpty()) {
            openProject(projects.first(), goToEditor = false)
        }
    }

    fun createFromTemplate(template: AppTemplate, openAfter: Boolean = true) {
        viewModelScope.launch {
            _isSaving.value = true
            val base = TemplateCatalog.toProject(template)
            val result = projectRepository.createProject(base)
            _isSaving.value = false
            result.onSuccess { newId ->
                val created = base.copy(id = newId)
                _activeProjectId.value = newId
                _draftProject.value = created
                _hasUnsavedChanges.value = false
                _validationReport.value = ProjectValidator.validate(created)
                loadAssets(newId)
                if (openAfter) _currentTab.value = StudioDestination.EDITOR
                showMessage("Created '${created.name}'")
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Failed to create project.")
            }
        }
    }

    fun createCustomProject(
        name: String,
        packageName: String,
        themeColorHex: String
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val blankTemplate = TemplateCatalog.templates.firstOrNull { it.id == "blank_starter" }
                ?: TemplateCatalog.templates.first()
            val starter = TemplateCatalog.toProject(blankTemplate).copy(
                name = name.trim().ifBlank { "My App" }.take(60),
                packageName = packageName.trim().lowercase().ifBlank { "com.novabuilder.myapp" },
                themeColorHex = themeColorHex.trim().ifBlank { "#1D4ED8" }
            )
            val result = projectRepository.createProject(starter)
            _isSaving.value = false
            result.onSuccess { newId ->
                val created = starter.copy(id = newId)
                _activeProjectId.value = newId
                _draftProject.value = created
                _hasUnsavedChanges.value = false
                _openExtraPath.value = null
                _validationReport.value = ProjectValidator.validate(created)
                loadAssets(newId)
                _currentTab.value = StudioDestination.EDITOR
                showMessage("Project '${created.name}' ready!")
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Could not create project.")
            }
        }
    }

    fun updateDraft(transform: (AppProject) -> AppProject) {
        val current = _draftProject.value ?: return
        val updated = transform(current)
        _draftProject.value = updated
        _hasUnsavedChanges.value = true
        _brokenReferences.value = LocalAssetManager.detectBrokenReferences(
            updated.htmlCode, updated.cssCode, _localAssets.value
        )
        scheduleAutoSave()
    }

    fun toggleAutoSave(enabled: Boolean) {
        _autoSaveEnabled.value = enabled
        if (!enabled) autoSaveJob?.cancel()
    }

    private fun scheduleAutoSave() {
        if (!_autoSaveEnabled.value) return
        val projectId = _activeProjectId.value ?: return
        if (projectId.isBlank()) return
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            delay(2000L)
            if (_openExtraPath.value != null) {
                val path = _openExtraPath.value ?: return@launch
                assetManager.writeProjectTextFile(projectId, path, _extraFileContent.value)
            }
            if (_hasUnsavedChanges.value) {
                val project = _draftProject.value ?: return@launch
                if (project.id.isNotBlank()) {
                    _isSaving.value = true
                    projectRepository.updateProject(project).onSuccess {
                        _hasUnsavedChanges.value = false
                        _validationReport.value = ProjectValidator.validate(project, _consoleEntries.value)
                    }
                    _isSaving.value = false
                }
            }
        }
    }

    fun updateVisualBlocks(blocks: List<VisualBlock>) {
        updateDraft { it.copy(visualBlocksJson = VisualBuilderEngine.toJson(blocks)) }
    }

    fun syncVisualBlocksToCode(blocks: List<VisualBlock>) {
        val current = _draftProject.value ?: return
        val generated = VisualBuilderEngine.generateHtmlAndCss(
            blocks = blocks,
            appName = current.name,
            primaryHex = current.themeColorHex,
            secondaryHex = current.secondaryColorHex
        )
        _openExtraPath.value = null
        _editorFileTab.value = EditorFileTab.HTML
        updateDraft {
            it.copy(
                htmlCode = generated.htmlCode,
                cssCode = generated.cssCode,
                visualBlocksJson = VisualBuilderEngine.toJson(blocks)
            )
        }
        _previewReloadKey.value += 1
        showMessage("Visual design synced to index.html & styles.css!")
    }

    fun insertSnippet(snippet: UiComponentSnippet) {
        val current = _draftProject.value ?: run {
            showMessage("Open or create a project first.")
            return
        }
        val updated = when (snippet.target) {
            "CSS" -> current.copy(cssCode = current.cssCode + "\n\n" + snippet.code)
            "JS" -> current.copy(jsCode = current.jsCode + "\n\n" + snippet.code)
            else -> {
                val html = current.htmlCode
                val bodyCloseIdx = html.indexOf("</body>", ignoreCase = true)
                if (bodyCloseIdx >= 0) {
                    current.copy(
                        htmlCode = html.substring(0, bodyCloseIdx) +
                            "${snippet.code}\n</body>" +
                            html.substring(bodyCloseIdx + "</body>".length)
                    )
                } else {
                    current.copy(htmlCode = html + "\n\n" + snippet.code)
                }
            }
        }
        _draftProject.value = updated
        _hasUnsavedChanges.value = true
        _editorFileTab.value = when (snippet.target) {
            "CSS" -> EditorFileTab.CSS
            "JS" -> EditorFileTab.JS
            else -> EditorFileTab.HTML
        }
        _currentTab.value = StudioDestination.EDITOR
        showMessage("Inserted '${snippet.title}' into ${snippet.target}.")
    }

    fun saveActiveProject(onSaved: (() -> Unit)? = null) {
        val project = _draftProject.value ?: return
        if (project.id.isBlank()) return
        autoSaveJob?.cancel()
        viewModelScope.launch {
            _isSaving.value = true
            val extraPath = _openExtraPath.value
            if (extraPath != null) {
                assetManager.writeProjectTextFile(project.id, extraPath, _extraFileContent.value)
            }
            val result = projectRepository.updateProject(project)
            _isSaving.value = false
            result.onSuccess {
                _hasUnsavedChanges.value = false
                _validationReport.value = ProjectValidator.validate(project, _consoleEntries.value)
                _previewReloadKey.value += 1
                showMessage(if (extraPath != null) "Saved '${extraPath}' & project." else "Saved '${project.name}' to cloud.")
                onSaved?.invoke()
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Failed to save project.")
            }
        }
    }

    fun duplicateProject(project: AppProject) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = projectRepository.duplicateProject(project)
            _isSaving.value = false
            result.onSuccess {
                showMessage("Duplicated '${project.name}'.")
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Failed to duplicate project.")
            }
        }
    }

    fun deleteProject(project: AppProject) {
        viewModelScope.launch {
            val result = projectRepository.deleteProject(project.id)
            result.onSuccess {
                assetManager.deleteProjectDirectory(project.id)
                signingStore.clearSigningIdentity(project.id)
                if (_activeProjectId.value == project.id) {
                    _activeProjectId.value = null
                    _draftProject.value = null
                    _hasUnsavedChanges.value = false
                    _localAssets.value = emptyList()
                    _signingSummary.value = SigningIdentitySummary(false, "", 0L)
                }
                showMessage("Deleted '${project.name}'.")
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Failed to delete project.")
            }
        }
    }

    fun recordConsoleEntry(entry: ConsoleEntry) {
        val updated = (_consoleEntries.value + entry).takeLast(50)
        _consoleEntries.value = updated
    }

    fun clearConsole() {
        _consoleEntries.value = emptyList()
    }

    fun reloadPreview() {
        _previewReloadKey.value += 1
    }

    fun runBuildValidation(buildType: BuildType = BuildType.VALIDATION) {
        val project = _draftProject.value ?: return
        val adapter = FrameworkRegistry.resolve(project.framework)
        val report = adapter.validate(project, _consoleEntries.value)
        _validationReport.value = report

        _buildStages.value = BuildEngine.evaluateBuildStages(report)

        viewModelScope.launch {
            val updatedStatus = if (report.errorCount == 0) "validated" else "draft"
            if (project.id.isNotBlank()) {
                projectRepository.updateProject(project.copy(status = updatedStatus))
                _draftProject.value = project.copy(status = updatedStatus)
                _hasUnsavedChanges.value = false
                projectRepository.addBuildLog(
                    projectId = project.id,
                    buildType = buildType,
                    status = report.status,
                    summary = report.summary,
                    logText = report.logText,
                    errorCount = report.errorCount,
                    warningCount = report.warningCount
                )
            }
            showMessage(report.summary)
        }
    }

    fun togglePermission(permissionId: String, enabled: Boolean) {
        updateDraft { current ->
            val set = SupportedAndroidPermissions.parse(current.requestedPermissions).toMutableSet()
            if (enabled) set.add(permissionId) else set.remove(permissionId)
            current.copy(requestedPermissions = SupportedAndroidPermissions.serialize(set))
        }
    }

    fun exportProjectZip(destinationUri: Uri) {
        val project = _draftProject.value ?: return
        viewModelScope.launch {
            try {
                val assets = assetManager.listAllProjectFiles(project.id)
                val fileCount = withContext(Dispatchers.IO) {
                    val os = appContext.contentResolver.openOutputStream(destinationUri)
                        ?: throw IllegalStateException("Cannot open export destination.")
                    os.use { AndroidProjectExporter.writeZip(project, assets, it) }
                }
                if (project.id.isNotBlank()) {
                    projectRepository.updateProject(project.copy(status = "exported"))
                    _draftProject.value = project.copy(status = "exported")
                    projectRepository.addBuildLog(
                        projectId = project.id,
                        buildType = BuildType.EXPORT_ZIP,
                        status = "passed",
                        summary = "Exported Android Gradle ZIP ($fileCount files).",
                        logText = "Generated complete Android Gradle Kotlin DSL project with splash screen, permissions, and GitHub Actions APK/AAB workflow.\nTotal files bundled: $fileCount\nPackage: ${project.packageName}",
                        errorCount = 0,
                        warningCount = 0
                    )
                }
                showMessage("Exported Android project ZIP ($fileCount files).")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showMessage("ZIP export failed: ${e.localizedMessage ?: "Unknown error"}")
            }
        }
    }

    fun exportProjectJson(destinationUri: Uri) {
        val project = _draftProject.value ?: return
        viewModelScope.launch {
            val json = AndroidProjectExporter.serializeProjectJson(project)
            assetManager.writeTextToUri(destinationUri, json)
                .onSuccess { showMessage("Saved project backup JSON.") }
                .onFailure { err -> showMessage(err.localizedMessage ?: "Export failed.") }
        }
    }

    fun importProjectJson(sourceUri: Uri) {
        viewModelScope.launch {
            assetManager.readTextFromUri(sourceUri)
                .onSuccess { raw ->
                    AndroidProjectExporter.parseProjectJson(raw)
                        .onSuccess { imported ->
                            projectRepository.createProject(imported).onSuccess { newId ->
                                openProject(imported.copy(id = newId), goToEditor = true)
                                showMessage("Imported project '${imported.name}'.")
                            }.onFailure { err ->
                                showMessage(err.localizedMessage ?: "Failed to save imported project.")
                            }
                        }
                        .onFailure { err -> showMessage(err.message ?: "Invalid project JSON.") }
                }
                .onFailure { err -> showMessage(err.localizedMessage ?: "Could not read file.") }
        }
    }

    fun importProjectZip(sourceUri: Uri) {
        viewModelScope.launch {
            _isSaving.value = true
            val bytesResult = assetManager.readBytesFromUri(sourceUri, maxBytes = 25L * 1024L * 1024L)
            bytesResult.onSuccess { zipBytes ->
                ProjectZipImporter.parseZipBytes(zipBytes).onSuccess { bundle ->
                    projectRepository.createProject(bundle.project).onSuccess { newId ->
                        bundle.assets.forEach { asset ->
                            assetManager.writeExtractedProjectFile(newId, asset.relativePath, asset.bytes)
                        }
                        projectRepository.addBuildLog(
                            projectId = newId,
                            buildType = BuildType.IMPORT_ZIP,
                            status = if (bundle.warnings.isEmpty()) "passed" else "warning",
                            summary = "Imported ZIP (${bundle.entryCount} entries, ${bundle.assets.size} asset(s)).",
                            logText = buildString {
                                appendLine("ZIP Import Complete (${bundle.totalBytes} bytes)")
                                bundle.warnings.forEach { appendLine("[WARN] $it") }
                            },
                            errorCount = 0,
                            warningCount = bundle.warnings.size
                        )
                        openProject(bundle.project.copy(id = newId), goToEditor = false)
                        showMessage("Imported ZIP project '${bundle.project.name}'.")
                    }.onFailure { err ->
                        showMessage(err.localizedMessage ?: "Failed to save imported ZIP project.")
                    }
                }.onFailure { err ->
                    showMessage(err.message ?: "Invalid ZIP archive.")
                }
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Could not read ZIP archive.")
            }
            _isSaving.value = false
        }
    }

    fun importAppIcon(uri: Uri) {
        val projectId = _activeProjectId.value ?: run {
            showMessage("Open or create a project first.")
            return
        }
        viewModelScope.launch {
            val savedIcon = assetManager.saveProjectAppIcon(projectId, uri)
            val assetResult = assetManager.importUri(projectId, uri)
            savedIcon.onSuccess { iconFile ->
                _activeAppIconPath.value = iconFile.absolutePath
                loadAssets(projectId)
                val assetPath = assetResult.getOrNull()?.relativePath ?: iconFile.name
                showMessage("App icon saved & preview updated ($assetPath)")
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Could not save app icon.")
            }
        }
    }

    fun clearAppIcon() {
        val projectId = _activeProjectId.value ?: return
        assetManager.clearProjectAppIcon(projectId)
        _activeAppIconPath.value = null
        showMessage("Custom app icon removed.")
    }

    fun applyAiCodeBlock(language: String, code: String) {
        val current = _draftProject.value ?: run {
            showMessage("Open or create a project first to apply AI code.")
            return
        }
        val cleanLang = language.trim().lowercase()
        val updated = when (cleanLang) {
            "html", "htm" -> {
                val isStandalone = code.contains("<style", ignoreCase = true) &&
                    code.contains("<script", ignoreCase = true)
                _editorFileTab.value = EditorFileTab.HTML
                if (isStandalone) {
                    current.copy(htmlCode = code, cssCode = "", jsCode = "")
                } else {
                    current.copy(htmlCode = code)
                }
            }
            "css" -> {
                _editorFileTab.value = EditorFileTab.CSS
                current.copy(cssCode = code)
            }
            "js", "javascript" -> {
                _editorFileTab.value = EditorFileTab.JS
                current.copy(jsCode = code)
            }
            else -> {
                showMessage("Copy this block manually into the matching file.")
                return
            }
        }
        _draftProject.value = updated
        _hasUnsavedChanges.value = true
        _validationReport.value = ProjectValidator.validate(updated)
        scheduleAutoSave()
        _previewReloadKey.value += 1
        val targetFile = when (cleanLang) {
            "html", "htm" -> "index.html"
            "css" -> "styles.css"
            else -> "app.js"
        }
        showMessage("Applied AI code to $targetFile!")
    }

    fun saveSigningIdentity(
        keystoreUri: Uri,
        alias: String,
        storePassword: String,
        keyPassword: String,
        overwriteConfirmed: Boolean
    ) {
        val project = _draftProject.value ?: return
        viewModelScope.launch {
            assetManager.readBytesFromUri(keystoreUri, maxBytes = 1_048_576L)
                .onSuccess { bytes ->
                    signingStore.saveSigningIdentity(
                        projectId = project.id,
                        keystoreBytes = bytes,
                        alias = alias,
                        storePassword = storePassword,
                        keyPassword = keyPassword,
                        overwriteConfirmed = overwriteConfirmed
                    ).onSuccess { summary ->
                        _signingSummary.value = summary
                        val updated = project.copy(signingAlias = summary.alias, signingConfigured = true)
                        _draftProject.value = updated
                        projectRepository.updateProject(updated)
                        showMessage("Signing identity '${summary.alias}' saved securely on-device.")
                    }.onFailure { err ->
                        showMessage(err.message ?: "Could not save signing identity.")
                    }
                }
                .onFailure { err ->
                    showMessage(err.localizedMessage ?: "Could not read keystore file.")
                }
        }
    }

    fun clearSigningIdentity() {
        val project = _draftProject.value ?: return
        signingStore.clearSigningIdentity(project.id)
        _signingSummary.value = SigningIdentitySummary(false, "", 0L)
        viewModelScope.launch {
            val updated = project.copy(signingAlias = "", signingConfigured = false)
            _draftProject.value = updated
            projectRepository.updateProject(updated)
            showMessage("Removed local signing identity.")
        }
    }

    fun saveBuildServerConfig(rawUrl: String, rawToken: String) {
        val cleanUrl = rawUrl.trim()
        if (cleanUrl.isNotBlank()) {
            remoteBuildClient.validateServerUrl(cleanUrl).onFailure { err ->
                _buildServerFeedback.value = err.message
                return
            }
            tokenStore.saveBuildServerUrl(cleanUrl)
            _buildServerUrl.value = cleanUrl
        }
        if (rawToken.isNotBlank()) {
            tokenStore.saveBuildServerToken(rawToken)
            _buildServerTokenSaved.value = true
        }
        _buildServerFeedback.value = "Build server settings saved encrypted on-device."
    }

    fun clearBuildServerConfig() {
        tokenStore.clearBuildServerConfig()
        _buildServerUrl.value = ""
        _buildServerTokenSaved.value = false
        _buildServerHealth.value = null
        _buildServerFeedback.value = "Cleared remote build server settings."
    }

    fun testBuildServerHealth() {
        val url = _buildServerUrl.value
        if (url.isBlank()) {
            _buildServerFeedback.value = "Configure an HTTPS build server URL first."
            return
        }
        viewModelScope.launch {
            _isBuildServerBusy.value = true
            remoteBuildClient.checkHealth(url, tokenStore.getBuildServerToken())
                .onSuccess { health ->
                    _buildServerHealth.value = health
                    _buildServerFeedback.value = health.message
                }
                .onFailure { err ->
                    _buildServerHealth.value = null
                    _buildServerFeedback.value = err.message ?: "Server unreachable."
                }
            _isBuildServerBusy.value = false
        }
    }

    fun submitRemoteBuild(buildType: BuildType) {
        val project = _draftProject.value ?: return
        val url = _buildServerUrl.value
        if (url.isBlank()) {
            runBuildValidation(buildType)
            _buildServerFeedback.value = "No remote build server configured. Use Export ZIP or GitHub Actions, or connect backend-build-service below."
            showMessage("No remote build server configured. Audit ran instead.")
            return
        }
        val token = tokenStore.getBuildServerToken()
        buildPollJob?.cancel()
        viewModelScope.launch {
            _isBuildServerBusy.value = true
            val assets = assetManager.listAllProjectFiles(project.id)
            val result = withContext(Dispatchers.IO) {
                BuildEngine.submitRemoteBuild(
                    client = remoteBuildClient,
                    serverUrl = url,
                    bearerToken = token,
                    project = project,
                    localAssets = assets,
                    buildType = buildType,
                    consoleEntries = _consoleEntries.value
                )
            }
            _isBuildServerBusy.value = false
            result.onSuccess { (job, archiveSha) ->
                _activeBuildJob.value = job
                _buildServerFeedback.value = "Submitted ${buildType.label} (${job.jobId}). Archive SHA-256: ${archiveSha.take(12)}…"
                startPollingBuildJob(url, token, project.id, job)
            }.onFailure { err ->
                _buildServerFeedback.value = err.message ?: "Remote build failed."
                showMessage(err.message ?: "Remote build failed.")
            }
        }
    }

    private fun startPollingBuildJob(
        url: String,
        token: String?,
        projectId: String,
        initialJob: ActiveBuildJob
    ) {
        buildPollJob?.cancel()
        buildPollJob = viewModelScope.launch {
            var current = initialJob
            while (current.status in setOf(BuildJobStatus.QUEUED, BuildJobStatus.PREPARING, BuildJobStatus.BUILDING)) {
                delay(2500L)
                val poll = remoteBuildClient.fetchBuildStatus(url, token, current.jobId)
                val snapshot = poll.getOrElse { err ->
                    _activeBuildJob.value = current.copy(message = "Polling warning: ${err.message}")
                    continue
                }
                current = BuildEngine.toActiveBuildJob(current.buildType, snapshot, current.startedAtMs)
                _activeBuildJob.value = current
            }
            if (projectId.isNotBlank()) {
                projectRepository.addBuildLog(
                    projectId = projectId,
                    buildType = current.buildType,
                    status = current.status.id,
                    summary = current.message.ifBlank { "${current.buildType.label} ${current.status.label}" }.take(280),
                    logText = current.logTail.ifBlank { current.message },
                    errorCount = if (current.status == BuildJobStatus.FAILED) 1 else 0,
                    warningCount = 0,
                    buildDurationMs = current.durationMs,
                    artifactName = current.artifactName,
                    jobId = current.jobId
                )
            }
            showMessage("${current.buildType.label}: ${current.status.label}")
        }
    }

    fun cancelActiveBuild() {
        val job = _activeBuildJob.value ?: return
        val url = _buildServerUrl.value
        if (url.isBlank() || job.jobId.isBlank()) return
        viewModelScope.launch {
            remoteBuildClient.cancelBuild(url, tokenStore.getBuildServerToken(), job.jobId)
                .onSuccess { snapshot ->
                    _activeBuildJob.value = BuildEngine.toActiveBuildJob(job.buildType, snapshot, job.startedAtMs)
                }
                .onFailure { err ->
                    showMessage(err.message ?: "Could not cancel build.")
                }
        }
    }

    fun dismissActiveBuildJob() {
        _activeBuildJob.value = null
    }

    fun loadAssets(projectId: String) {
        viewModelScope.launch {
            _projectFolders.value = assetManager.listProjectFolders(projectId)
            val files = assetManager.listAllProjectFiles(projectId)
            _localAssets.value = files
            val project = _draftProject.value
            _brokenReferences.value = if (project != null) {
                LocalAssetManager.detectBrokenReferences(project.htmlCode, project.cssCode, files)
            } else {
                emptyList()
            }
        }
    }

    fun openExtraFile(asset: LocalAsset) {
        val projectId = _activeProjectId.value ?: return
        viewModelScope.launch {
            assetManager.readProjectTextFile(projectId, asset.relativePath)
                .onSuccess { text ->
                    _openExtraPath.value = asset.relativePath
                    _extraFileContent.value = text
                }
                .onFailure { err -> showMessage(err.message ?: "Could not open file.") }
        }
    }

    fun closeExtraFile() {
        val projectId = _activeProjectId.value
        val path = _openExtraPath.value
        if (projectId != null && path != null) {
            viewModelScope.launch {
                assetManager.writeProjectTextFile(projectId, path, _extraFileContent.value)
                loadAssets(projectId)
            }
        }
        _openExtraPath.value = null
        _extraFileContent.value = ""
    }

    fun updateExtraFileContent(content: String) {
        _extraFileContent.value = content
        _hasUnsavedChanges.value = true
        scheduleAutoSave()
    }

    fun renameAsset(asset: LocalAsset, newName: String) {
        val projectId = _activeProjectId.value ?: return
        viewModelScope.launch {
            assetManager.renameRelativePath(projectId, asset.relativePath, newName)
                .onSuccess { renamed ->
                    if (_openExtraPath.value == asset.relativePath) {
                        _openExtraPath.value = renamed.relativePath
                    }
                    loadAssets(projectId)
                    showMessage("Renamed to '${renamed.relativePath}'.")
                }
                .onFailure { err -> showMessage(err.message ?: "Rename failed.") }
        }
    }

    fun duplicateAsset(asset: LocalAsset) {
        val projectId = _activeProjectId.value ?: return
        viewModelScope.launch {
            assetManager.duplicateRelativePath(projectId, asset.relativePath)
                .onSuccess { copy ->
                    loadAssets(projectId)
                    showMessage("Created copy '${copy.relativePath}'.")
                }
                .onFailure { err -> showMessage(err.message ?: "Duplicate failed.") }
        }
    }

    fun createProjectFolder(folderName: String) {
        val projectId = _activeProjectId.value ?: return
        viewModelScope.launch {
            assetManager.createFolder(projectId, folderName)
                .onSuccess { created ->
                    loadAssets(projectId)
                    showMessage("Created folder '$created/'.")
                }
                .onFailure { err -> showMessage(err.message ?: "Could not create folder.") }
        }
    }

    fun createProjectFile(folder: String, fileName: String, content: String = "") {
        val projectId = _activeProjectId.value ?: return
        viewModelScope.launch {
            assetManager.createTextFile(projectId, folder, fileName, content)
                .onSuccess { file ->
                    loadAssets(projectId)
                    showMessage("Created '${file.relativePath}'.")
                }
                .onFailure { err -> showMessage(err.message ?: "Could not create file.") }
        }
    }

    fun importAssetUri(uri: Uri) {
        val projectId = _activeProjectId.value ?: run {
            showMessage("Select a project before adding assets.")
            return
        }
        viewModelScope.launch {
            assetManager.importUri(projectId, uri)
                .onSuccess { asset ->
                    loadAssets(projectId)
                    showMessage("Added asset '${asset.name}'. Reference: ${asset.relativePath}")
                }
                .onFailure { err ->
                    showMessage(err.localizedMessage ?: "Failed to import asset.")
                }
        }
    }

    fun deleteAsset(asset: LocalAsset) {
        val projectId = _activeProjectId.value ?: return
        viewModelScope.launch {
            assetManager.deleteRelativePath(projectId, asset.relativePath)
            if (_openExtraPath.value == asset.relativePath) {
                _openExtraPath.value = null
                _extraFileContent.value = ""
            }
            loadAssets(projectId)
            showMessage("Removed '${asset.relativePath}'.")
        }
    }

    fun importCodeFile(uri: Uri, targetTab: EditorFileTab) {
        viewModelScope.launch {
            assetManager.readTextFromUri(uri)
                .onSuccess { content ->
                    updateDraft { current ->
                        when (targetTab) {
                            EditorFileTab.HTML -> current.copy(htmlCode = content)
                            EditorFileTab.CSS -> current.copy(cssCode = content)
                            EditorFileTab.JS -> current.copy(jsCode = content)
                            EditorFileTab.ASSETS -> current
                        }
                    }
                    showMessage("Imported code into ${targetTab.fileName}.")
                }
                .onFailure { err ->
                    showMessage(err.localizedMessage ?: "Failed to import code file.")
                }
        }
    }

    // --- GitHub Integration ---
    fun saveGitHubToken(rawToken: String) {
        val trimmed = rawToken.trim()
        if (trimmed.isEmpty()) {
            clearGitHubToken()
            return
        }
        viewModelScope.launch {
            _isGitHubBusy.value = true
            _gitHubFeedback.value = null
            tokenStore.saveGitHubToken(trimmed)
            _gitHubTokenSaved.value = true
            gitHubService.verifyToken(trimmed)
                .onSuccess { user ->
                    _gitHubUserLogin.value = user.login
                    _gitHubFeedback.value = "Connected as @${user.login}. Token encrypted on device."
                }
                .onFailure { err ->
                    _gitHubUserLogin.value = null
                    _gitHubFeedback.value = "Token saved locally, verification warning: ${err.message}"
                }
            _isGitHubBusy.value = false
        }
    }

    fun clearGitHubToken() {
        tokenStore.clearGitHubToken()
        _gitHubTokenSaved.value = false
        _gitHubUserLogin.value = null
        _gitHubBranches.value = emptyList()
        _gitHubCommits.value = emptyList()
        _gitHubFeedback.value = "GitHub token removed from device."
    }

    fun createGitHubRepo(repoName: String, isPrivate: Boolean) {
        val token = tokenStore.getGitHubToken()
        if (token.isNullOrBlank()) {
            _gitHubFeedback.value = "Save a GitHub token first to create a repository."
            return
        }
        viewModelScope.launch {
            _isGitHubBusy.value = true
            _gitHubFeedback.value = "Creating repository '$repoName'..."
            gitHubService.createRepository(token, repoName, isPrivate)
                .onSuccess { created ->
                    updateDraft { it.copy(githubRepo = created.full_name, githubBranch = created.default_branch) }
                    _gitHubBranches.value = listOf(created.default_branch)
                    _gitHubFeedback.value = "Created ${created.full_name} (${created.default_branch})."
                    showMessage("Created GitHub repo ${created.full_name}")
                }
                .onFailure { err ->
                    _gitHubFeedback.value = err.message ?: "Repo creation failed."
                }
            _isGitHubBusy.value = false
        }
    }

    fun loadGitHubBranchesAndHistory(repoInput: String, branch: String) {
        viewModelScope.launch {
            _isGitHubBusy.value = true
            val token = tokenStore.getGitHubToken()
            gitHubService.listBranches(repoInput, token)
                .onSuccess { branches ->
                    _gitHubBranches.value = branches
                    val target = branch.ifBlank { branches.firstOrNull() ?: "main" }
                    gitHubService.listCommitHistory(repoInput, target, token)
                        .onSuccess { _gitHubCommits.value = it }
                    _gitHubFeedback.value = "Loaded ${branches.size} branch(es) from $repoInput."
                }
                .onFailure { err ->
                    _gitHubFeedback.value = err.message ?: "Could not load branches."
                }
            _isGitHubBusy.value = false
        }
    }

    fun createGitHubBranch(repoInput: String, baseBranch: String, newBranch: String) {
        val token = tokenStore.getGitHubToken()
        if (token.isNullOrBlank()) {
            _gitHubFeedback.value = "Save a GitHub token first to create branches."
            return
        }
        viewModelScope.launch {
            _isGitHubBusy.value = true
            gitHubService.createBranch(repoInput, token, baseBranch, newBranch)
                .onSuccess { created ->
                    updateDraft { it.copy(githubBranch = created) }
                    _gitHubBranches.value = (_gitHubBranches.value + created).distinct()
                    _gitHubFeedback.value = "Created & switched to branch '$created'."
                    showMessage("Branch '$created' created!")
                }
                .onFailure { err ->
                    _gitHubFeedback.value = err.message ?: "Branch creation failed."
                }
            _isGitHubBusy.value = false
        }
    }

    fun importFromGitHub(repoInput: String, branch: String = "main") {
        viewModelScope.launch {
            _isGitHubBusy.value = true
            _gitHubFeedback.value = "Pulling from GitHub ($branch)..."
            val token = tokenStore.getGitHubToken()
            gitHubService.importWebProject(repoInput, branch, token)
                .onSuccess { res ->
                    val current = _draftProject.value
                    if (current != null) {
                        val updated = current.copy(
                            htmlCode = res.htmlCode ?: current.htmlCode,
                            cssCode = res.cssCode ?: current.cssCode,
                            jsCode = res.jsCode ?: current.jsCode,
                            githubRepo = res.repoFullName,
                            githubBranch = res.branch
                        )
                        _draftProject.value = updated
                        _hasUnsavedChanges.value = true
                        projectRepository.updateProject(updated)
                        projectRepository.addBuildLog(
                            projectId = updated.id,
                            buildType = BuildType.GITHUB_SYNC,
                            status = "passed",
                            summary = "Pulled ${res.importedFiles.size} file(s) from ${res.repoFullName}@${res.branch}.",
                            logText = "Source: ${res.repoFullName} (${res.branch})\nFiles imported:\n${res.importedFiles.joinToString("\n")}",
                            errorCount = 0,
                            warningCount = 0
                        )
                    } else {
                        val newProject = AppProject(
                            name = res.repoFullName.substringAfter('/').take(40),
                            packageName = "com.github.${res.repoFullName.replace(Regex("[^a-zA-Z0-9]"), "").lowercase().take(24)}",
                            htmlCode = res.htmlCode.orEmpty(),
                            cssCode = res.cssCode.orEmpty(),
                            jsCode = res.jsCode.orEmpty(),
                            githubRepo = res.repoFullName,
                            githubBranch = res.branch,
                            iconLabel = res.repoFullName.substringAfter('/').take(2).uppercase()
                        )
                        projectRepository.createProject(newProject).onSuccess { id ->
                            openProject(newProject.copy(id = id), goToEditor = true)
                        }
                    }
                    _gitHubFeedback.value = "Imported ${res.importedFiles.joinToString(", ")} from ${res.repoFullName}@${res.branch}."
                    showMessage("GitHub pull complete!")
                }
                .onFailure { err ->
                    _gitHubFeedback.value = err.message ?: "Import failed."
                }
            _isGitHubBusy.value = false
        }
    }

    fun exportToGitHub(repoInput: String, branch: String = "main", commitMessage: String = "") {
        val project = _draftProject.value ?: run {
            _gitHubFeedback.value = "Open a project first before pushing to GitHub."
            return
        }
        val token = tokenStore.getGitHubToken()
        if (token.isNullOrBlank()) {
            _gitHubFeedback.value = "Save a GitHub token first to commit & push files."
            return
        }
        viewModelScope.launch {
            _isGitHubBusy.value = true
            _gitHubFeedback.value = "Committing & pushing to $repoInput ($branch)..."
            gitHubService.exportProjectToRepo(repoInput, branch, commitMessage, token, project)
                .onSuccess { res ->
                    val updated = project.copy(
                        githubRepo = res.repoFullName,
                        githubBranch = res.branch,
                        status = "exported"
                    )
                    _draftProject.value = updated
                    _hasUnsavedChanges.value = false
                    if (updated.id.isNotBlank()) {
                        projectRepository.updateProject(updated)
                        projectRepository.addBuildLog(
                            projectId = updated.id,
                            buildType = BuildType.GITHUB_SYNC,
                            status = if (res.failedFiles.isEmpty()) "passed" else "warning",
                            summary = "Pushed ${res.pushedFiles.size} file(s) to ${res.repoFullName}@${res.branch}.",
                            logText = "Branch: ${res.branch}\nPushed:\n${res.pushedFiles.joinToString("\n")}" +
                                if (res.failedFiles.isNotEmpty()) "\n\nFailed:\n${res.failedFiles.joinToString("\n")}" else "",
                            errorCount = res.failedFiles.size,
                            warningCount = 0
                        )
                    }
                    _gitHubFeedback.value = "Pushed ${res.pushedFiles.size} files to ${res.repoFullName}@${res.branch}. Run GitHub Actions tab to compile APK/AAB!"
                    showMessage("Pushed project to GitHub!")
                }
                .onFailure { err ->
                    _gitHubFeedback.value = err.message ?: "Push failed."
                }
            _isGitHubBusy.value = false
        }
    }

    // --- Smart Error & AI Coding Assistant (Firebase AI Logic) ---
    fun sendAiMessage(prompt: String) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty() || _aiStreamState.value is AiStreamState.Thinking || _aiStreamState.value is AiStreamState.Streaming) {
            return
        }
        val historySnapshot = _chatMessages.value
        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = cleanPrompt
        )
        _chatMessages.value = historySnapshot + userMsg
        _aiStreamState.value = AiStreamState.Thinking

        viewModelScope.launch {
            try {
                val reply = aiRepository.streamReply(
                    history = historySnapshot,
                    userPrompt = cleanPrompt,
                    activeProject = _draftProject.value,
                    validationReport = _validationReport.value,
                    consoleLogs = _consoleEntries.value,
                    onChunk = { partial ->
                        _aiStreamState.value = AiStreamState.Streaming(partial)
                    }
                )
                if (reply.isNotBlank()) {
                    _chatMessages.value = _chatMessages.value + ChatMessage(
                        id = UUID.randomUUID().toString(),
                        isUser = false,
                        text = reply
                    )
                    _aiStreamState.value = AiStreamState.Idle
                } else {
                    val emptyMsg = "AI returned an empty response. Please try again."
                    _chatMessages.value = _chatMessages.value + ChatMessage(
                        id = UUID.randomUUID().toString(),
                        isUser = false,
                        text = emptyMsg,
                        isError = true
                    )
                    _aiStreamState.value = AiStreamState.Error(emptyMsg)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e("BuilderViewModel", "AI request timed out", e)
                val msg = "AI request timed out. Please try again."
                _chatMessages.value = _chatMessages.value + ChatMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = false,
                    text = msg,
                    isError = true
                )
                _aiStreamState.value = AiStreamState.Error(msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("BuilderViewModel", "AI assistant error", e)
                val msg = e.localizedMessage ?: "AI Assistant request failed."
                _chatMessages.value = _chatMessages.value + ChatMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = false,
                    text = msg,
                    isError = true
                )
                _aiStreamState.value = AiStreamState.Error(msg)
            }
        }
    }

    fun explainCurrentErrorsWithAi() {
        _currentTab.value = StudioDestination.ASSISTANT
        val report = _validationReport.value
        val prompt = if (report != null && (report.errorCount > 0 || report.warningCount > 0)) {
            "Analyze the errors and warnings in my active Nova Builder project and explain how to fix each one with exact code."
        } else {
            "Review my active Nova Builder HTML, CSS, and JavaScript code for potential bugs, mobile responsiveness issues, and improvements."
        }
        sendAiMessage(prompt)
    }

    fun clearChat() {
        _chatMessages.value = listOf(
            ChatMessage(
                id = UUID.randomUUID().toString(),
                isUser = false,
                text = "Chat cleared. Ask anything about your app code, errors, or Android build configuration."
            )
        )
        _aiStreamState.value = AiStreamState.Idle
    }
}
