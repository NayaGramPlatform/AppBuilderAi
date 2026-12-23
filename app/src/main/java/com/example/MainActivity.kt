package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.model.UiState
import com.example.data.repository.ProjectRepository
import com.example.firebase.configureAppCheck
import com.example.firebase.isFirebaseAvailable
import com.example.firebase.safeFirebaseAuth
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.performSignOut
import com.example.ui.components.CreateProjectDialog
import com.example.ui.components.RoadmapSheet
import com.example.ui.components.TemplatesAndSnippetsSheet
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.BuildCenterScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.PreviewScreen
import com.example.ui.theme.NGAppBuilderTheme
import com.example.ui.viewmodel.BuilderViewModel
import com.example.ui.viewmodel.StudioDestination
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // MUST run first with launch intent before Compose UI, ViewModels, or Firebase AI calls
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            NGAppBuilderTheme {
                AppRoot()
            }
        }
    }
}

@Composable
private fun AppRoot() {
    val context = LocalContext.current
    val firebaseReady = remember(context) { isFirebaseAvailable(context) }

    if (!firebaseReady) {
        // Play Store build without google-services.json: launch straight into Local Studio Mode (crash-free!)
        key("local_studio") {
            NGStudioShell(currentUserId = "local_studio", isLocalMode = true)
        }
        return
    }

    val auth = remember(context) { safeFirebaseAuth(context) }
    if (auth == null) {
        key("local_studio") {
            NGStudioShell(currentUserId = "local_studio", isLocalMode = true)
        }
        return
    }

    var currentUser by remember { mutableStateOf(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = auth.currentUser })
    } else {
        key(user.uid) {
            NGStudioShell(currentUserId = user.uid, isLocalMode = false)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NGStudioShell(currentUserId: String, isLocalMode: Boolean = false) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: BuilderViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            addInitializer(BuilderViewModel::class) {
                val appCtx = context.applicationContext
                val repo = if (isLocalMode) {
                    ProjectRepository.createLocal(appCtx)
                } else {
                    ProjectRepository(appCtx)
                }
                BuilderViewModel(
                    appContext = appCtx,
                    projectRepository = repo
                )
            }
        }
    )

    val projectsState by viewModel.projectsState.collectAsStateWithLifecycle()
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val activeProjectId by viewModel.activeProjectId.collectAsStateWithLifecycle()
    val draftProject by viewModel.draftProject.collectAsStateWithLifecycle()
    val hasUnsavedChanges by viewModel.hasUnsavedChanges.collectAsStateWithLifecycle()
    val editorFileTab by viewModel.editorFileTab.collectAsStateWithLifecycle()
    val consoleEntries by viewModel.consoleEntries.collectAsStateWithLifecycle()
    val validationReport by viewModel.validationReport.collectAsStateWithLifecycle()
    val buildLogsState by viewModel.buildLogsState.collectAsStateWithLifecycle()
    val localAssets by viewModel.localAssets.collectAsStateWithLifecycle()
    val projectFolders by viewModel.projectFolders.collectAsStateWithLifecycle()
    val brokenReferences by viewModel.brokenReferences.collectAsStateWithLifecycle()
    val openExtraPath by viewModel.openExtraPath.collectAsStateWithLifecycle()
    val extraFileContent by viewModel.extraFileContent.collectAsStateWithLifecycle()
    val autoSaveEnabled by viewModel.autoSaveEnabled.collectAsStateWithLifecycle()
    val buildStages by viewModel.buildStages.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val isGitHubBusy by viewModel.isGitHubBusy.collectAsStateWithLifecycle()
    val gitHubTokenSaved by viewModel.gitHubTokenSaved.collectAsStateWithLifecycle()
    val gitHubUserLogin by viewModel.gitHubUserLogin.collectAsStateWithLifecycle()
    val gitHubBranches by viewModel.gitHubBranches.collectAsStateWithLifecycle()
    val gitHubCommits by viewModel.gitHubCommits.collectAsStateWithLifecycle()
    val gitHubFeedback by viewModel.gitHubFeedback.collectAsStateWithLifecycle()
    val previewReloadKey by viewModel.previewReloadKey.collectAsStateWithLifecycle()
    val activeBuildJob by viewModel.activeBuildJob.collectAsStateWithLifecycle()
    val buildServerUrl by viewModel.buildServerUrl.collectAsStateWithLifecycle()
    val buildServerTokenSaved by viewModel.buildServerTokenSaved.collectAsStateWithLifecycle()
    val buildServerHealth by viewModel.buildServerHealth.collectAsStateWithLifecycle()
    val isBuildServerBusy by viewModel.isBuildServerBusy.collectAsStateWithLifecycle()
    val buildServerFeedback by viewModel.buildServerFeedback.collectAsStateWithLifecycle()
    val signingSummary by viewModel.signingSummary.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val aiStreamState by viewModel.aiStreamState.collectAsStateWithLifecycle()
    val darkOverride by viewModel.darkThemeOverride.collectAsStateWithLifecycle()

    val isDark = darkOverride ?: isSystemInDarkTheme()
    val snackbarHostState = remember { SnackbarHostState() }

    var showCreateDialog by remember { mutableStateOf(false) }
    var showTemplatesSheet by remember { mutableStateOf(false) }
    var showSnippetsInitially by remember { mutableStateOf(false) }
    var showRoadmapSheet by remember { mutableStateOf(false) }

    LaunchedEffect(projectsState) {
        if (projectsState is UiState.Success) {
            viewModel.syncDraftIfNone((projectsState as UiState.Success).data)
        }
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    // Back from secondary tabs returns to Studio dashboard
    if (currentTab != StudioDestination.STUDIO) {
        BackHandler { viewModel.selectTab(StudioDestination.STUDIO) }
    }

    val navItems = remember {
        listOf(
            NavItem(StudioDestination.STUDIO, "Studio", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
            NavItem(StudioDestination.EDITOR, "Editor", Icons.Rounded.Code, Icons.Outlined.Code),
            NavItem(StudioDestination.PREVIEW, "Preview", Icons.Rounded.PlayCircle, Icons.Outlined.PlayCircle),
            NavItem(StudioDestination.BUILD, "Build", Icons.Rounded.Build, Icons.Outlined.Build),
            NavItem(StudioDestination.ASSISTANT, "AI Help", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome)
        )
    }

    NGAppBuilderTheme(darkTheme = isDark) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_ng_appbuilder_fg),
                                    contentDescription = "Nova Builder icon",
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "Nova Builder",
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { viewModel.toggleDarkTheme(isDark) },
                                modifier = Modifier.testTag("theme_toggle_button")
                            ) {
                                Icon(
                                    if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                    contentDescription = "Toggle theme"
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (!isLocalMode) {
                                        performSignOut(
                                            credentialManager = credentialManager,
                                            scope = scope,
                                            context = context
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("sign_out_button")
                            ) {
                                Icon(Icons.Rounded.Logout, contentDescription = "Sign out")
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 3.dp
                        ) {
                            navItems.forEach { item ->
                                val selected = currentTab == item.destination
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(item.destination) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label) },
                                    modifier = Modifier.testTag("nav_${item.destination.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                            navItems.forEach { item ->
                                val selected = currentTab == item.destination
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(item.destination) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label) }
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        AnimatedContent(targetState = currentTab, label = "tab_content") { tab ->
                            when (tab) {
                                StudioDestination.STUDIO -> DashboardScreen(
                                    projectsState = projectsState,
                                    activeProjectId = activeProjectId,
                                    onCreateNew = { showCreateDialog = true },
                                    onOpenTemplates = {
                                        showSnippetsInitially = false
                                        showTemplatesSheet = true
                                    },
                                    onOpenRoadmap = { showRoadmapSheet = true },
                                    onOpenGitHub = { viewModel.selectTab(StudioDestination.BUILD) },
                                    onOpenProject = { viewModel.openProject(it, goToEditor = true) },
                                    onPreviewProject = {
                                        viewModel.openProject(it, goToEditor = false)
                                        viewModel.selectTab(StudioDestination.PREVIEW)
                                    },
                                    onDuplicateProject = { viewModel.duplicateProject(it) },
                                    onDeleteProject = { viewModel.deleteProject(it) },
                                    onUseTemplate = { viewModel.createFromTemplate(it, openAfter = true) }
                                )

                                StudioDestination.EDITOR -> EditorScreen(
                                    project = draftProject,
                                    selectedFile = editorFileTab,
                                    openExtraPath = openExtraPath,
                                    extraFileContent = extraFileContent,
                                    hasUnsavedChanges = hasUnsavedChanges,
                                    autoSaveEnabled = autoSaveEnabled,
                                    isSaving = isSaving,
                                    localAssets = localAssets,
                                    projectFolders = projectFolders,
                                    brokenReferences = brokenReferences,
                                    validationReport = validationReport,
                                    onSelectFile = viewModel::selectEditorFile,
                                    onOpenExtraFile = viewModel::openExtraFile,
                                    onCloseExtraFile = viewModel::closeExtraFile,
                                    onUpdateCode = { fileTab, code ->
                                        viewModel.updateDraft { p ->
                                            when (fileTab) {
                                                com.example.data.model.EditorFileTab.HTML -> p.copy(htmlCode = code)
                                                com.example.data.model.EditorFileTab.CSS -> p.copy(cssCode = code)
                                                com.example.data.model.EditorFileTab.JS -> p.copy(jsCode = code)
                                                com.example.data.model.EditorFileTab.ASSETS -> p
                                            }
                                        }
                                    },
                                    onUpdateExtraCode = viewModel::updateExtraFileContent,
                                    onToggleAutoSave = viewModel::toggleAutoSave,
                                    onSave = { viewModel.saveActiveProject() },
                                    onRunPreview = {
                                        viewModel.saveActiveProject()
                                        viewModel.reloadPreview()
                                        viewModel.selectTab(StudioDestination.PREVIEW)
                                    },
                                    onOpenSnippets = {
                                        showSnippetsInitially = true
                                        showTemplatesSheet = true
                                    },
                                    onCreateProject = { showCreateDialog = true },
                                    onImportCodeUri = viewModel::importCodeFile,
                                    onImportAssetUri = viewModel::importAssetUri,
                                    onRenameAsset = viewModel::renameAsset,
                                    onDuplicateAsset = viewModel::duplicateAsset,
                                    onDeleteAsset = viewModel::deleteAsset,
                                    onCreateFolder = viewModel::createProjectFolder,
                                    onCreateFile = viewModel::createProjectFile,
                                    onExportProjectJson = viewModel::exportProjectJson,
                                    onImportProjectJson = viewModel::importProjectJson,
                                    onUpdateVisualBlocks = viewModel::updateVisualBlocks,
                                    onSyncVisualToCode = viewModel::syncVisualBlocksToCode
                                )

                                StudioDestination.PREVIEW -> PreviewScreen(
                                    project = draftProject,
                                    reloadKey = previewReloadKey,
                                    consoleEntries = consoleEntries,
                                    onReload = viewModel::reloadPreview,
                                    onConsoleEntry = viewModel::recordConsoleEntry,
                                    onClearConsole = viewModel::clearConsole,
                                    onAskAiErrors = viewModel::explainCurrentErrorsWithAi,
                                    onOpenEditor = {
                                        viewModel.selectTab(
                                            if (draftProject != null) StudioDestination.EDITOR else StudioDestination.STUDIO
                                        )
                                    }
                                )

                                StudioDestination.BUILD -> BuildCenterScreen(
                                    project = draftProject,
                                    validationReport = validationReport,
                                    buildStages = buildStages,
                                    buildLogsState = buildLogsState,
                                    activeBuildJob = activeBuildJob,
                                    buildServerUrl = buildServerUrl,
                                    buildServerTokenSaved = buildServerTokenSaved,
                                    buildServerHealth = buildServerHealth,
                                    isBuildServerBusy = isBuildServerBusy,
                                    buildServerFeedback = buildServerFeedback,
                                    signingSummary = signingSummary,
                                    isGitHubBusy = isGitHubBusy,
                                    gitHubTokenSaved = gitHubTokenSaved,
                                    gitHubUserLogin = gitHubUserLogin,
                                    gitHubFeedback = gitHubFeedback,
                                    gitHubBranches = gitHubBranches,
                                    gitHubCommits = gitHubCommits,
                                    onUpdateProject = viewModel::updateDraft,
                                    onSaveProject = { viewModel.saveActiveProject() },
                                    onValidate = viewModel::runBuildValidation,
                                    onSubmitBuild = viewModel::submitRemoteBuild,
                                    onCancelActiveBuild = viewModel::cancelActiveBuild,
                                    onDismissActiveBuild = viewModel::dismissActiveBuildJob,
                                    onSaveBuildServerConfig = viewModel::saveBuildServerConfig,
                                    onClearBuildServerConfig = viewModel::clearBuildServerConfig,
                                    onTestBuildServerHealth = viewModel::testBuildServerHealth,
                                    onSaveSigningIdentity = viewModel::saveSigningIdentity,
                                    onClearSigningIdentity = viewModel::clearSigningIdentity,
                                    onTogglePermission = viewModel::togglePermission,
                                    onExportZip = viewModel::exportProjectZip,
                                    onImportZip = viewModel::importProjectZip,
                                    onImportAppIcon = viewModel::importAppIcon,
                                    onSaveGitHubToken = viewModel::saveGitHubToken,
                                    onClearGitHubToken = viewModel::clearGitHubToken,
                                    onCreateGitHubRepo = viewModel::createGitHubRepo,
                                    onLoadGitHubBranchesAndHistory = viewModel::loadGitHubBranchesAndHistory,
                                    onCreateGitHubBranch = viewModel::createGitHubBranch,
                                    onImportGitHub = viewModel::importFromGitHub,
                                    onExportGitHub = viewModel::exportToGitHub,
                                    onAskAiErrors = viewModel::explainCurrentErrorsWithAi
                                )

                                StudioDestination.ASSISTANT -> AiAssistantScreen(
                                    activeProject = draftProject,
                                    messages = chatMessages,
                                    streamState = aiStreamState,
                                    onSendMessage = viewModel::sendAiMessage,
                                    onExplainErrors = viewModel::explainCurrentErrorsWithAi,
                                    onClearChat = viewModel::clearChat
                                )
                            }
                        }
                    }
                }
            }

            if (showCreateDialog) {
                CreateProjectDialog(
                    onDismiss = { showCreateDialog = false },
                    onCreate = viewModel::createCustomProject
                )
            }
            if (showTemplatesSheet) {
                TemplatesAndSnippetsSheet(
                    showSnippetsInitially = showSnippetsInitially,
                    onDismiss = { showTemplatesSheet = false },
                    onUseTemplate = { viewModel.createFromTemplate(it, openAfter = true) },
                    onInsertSnippet = viewModel::insertSnippet
                )
            }
            if (showRoadmapSheet) {
                RoadmapSheet(onDismiss = { showRoadmapSheet = false })
            }
        }
    }
}

private data class NavItem(
    val destination: StudioDestination,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)
