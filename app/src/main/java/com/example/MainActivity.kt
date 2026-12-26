package com.example

import android.os.Bundle
import android.os.SystemClock
import android.content.ContextWrapper
import com.example.ui.sound.SoundEffects
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.model.BuildJobStatus
import com.example.data.model.UiState
import com.example.data.repository.ProjectRepository
import com.example.data.security.BiometricAppLock
import com.example.firebase.configureAppCheck
import com.example.firebase.isFirebaseInitialized
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.performSignOut
import com.example.ui.components.AnimatedSplashOverlay
import com.example.ui.components.CreateProjectDialog
import com.example.ui.components.RoadmapSheet
import com.example.ui.components.TemplatesAndSnippetsSheet
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.BuildCenterScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.PreviewScreen
import com.example.ui.screens.SettingsCenterDialog
import com.example.ui.theme.CyanBright
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NGAppBuilderTheme
import com.example.ui.theme.StatusWarning
import com.example.ui.viewmodel.BuilderViewModel
import com.example.ui.viewmodel.StudioDestination
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // MUST run first with launch intent before Compose UI, ViewModels, or Firebase AI calls
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            var showSplash by remember { mutableStateOf(true) }
            NGAppBuilderTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF060E21))
                ) {
                    AppRoot(isSplashVisible = showSplash)
                    if (showSplash) {
                        AnimatedSplashOverlay(onFinished = { showSplash = false })
                    }
                }
            }
        }
    }
}

@Composable
private fun AppRoot(isSplashVisible: Boolean) {
    val context = LocalContext.current
    val firebaseReady = remember(context) { isFirebaseInitialized(context) }

    if (!firebaseReady) {
        FirebaseConfigRequiredScreen()
        return
    }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    AnimatedContent(
        targetState = user?.uid,
        transitionSpec = {
            fadeIn(animationSpec = tween(260)) togetherWith
                fadeOut(animationSpec = tween(180))
        },
        label = "auth_transition"
    ) { uid ->
        if (uid == null) {
            AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        } else {
            val activeUser = currentUser
            key(uid) {
                NGStudioShell(
                    currentUserId = uid,
                    userDisplayName = activeUser?.displayName,
                    userEmail = activeUser?.email,
                    userPhotoUrl = activeUser?.photoUrl?.toString(),
                    isSplashVisible = isSplashVisible
                )
            }
        }
    }
}

@Composable
private fun FirebaseConfigRequiredScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF060E21))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF0D1830),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFF1F335A), RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.nova_builder_logo),
                    contentDescription = "Nova Builder Logo",
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                )
                Icon(
                    Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = StatusWarning,
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    text = "Firebase Setup Required",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "এই বিল্ডের প্যাকেজ নাম '${BuildConfig.APPLICATION_ID}' এর জন্য google-services.json কনফিগার করা হয়নি। Firebase Console থেকে নতুন google-services.json যুক্ত করে পুনরায় বিল্ড করুন।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFB8C7E0),
                    textAlign = TextAlign.Center
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF162544)
                ) {
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} · ${BuildConfig.APPLICATION_ID}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = CyanBright,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NGStudioShell(
    currentUserId: String,
    userDisplayName: String? = null,
    userEmail: String? = null,
    userPhotoUrl: String? = null,
    isSplashVisible: Boolean = false
) {
    val context = LocalContext.current
    val fragmentActivity = remember(context) {
        generateSequence(context) { (it as? ContextWrapper)?.baseContext }
            .filterIsInstance<FragmentActivity>()
            .firstOrNull()
    }
    val biometricLock = remember(fragmentActivity) { fragmentActivity?.let(::BiometricAppLock) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val soundPreferences = remember(context) {
        context.getSharedPreferences("nova_builder_preferences", android.content.Context.MODE_PRIVATE)
    }
    var soundEnabled by remember(context) {
        mutableStateOf(soundPreferences.getBoolean("sound_effects_enabled", true))
    }
    var hapticsEnabled by remember(context) {
        mutableStateOf(soundPreferences.getBoolean("haptic_feedback_enabled", true))
    }
    var biometricLockEnabled by remember(context) {
        mutableStateOf(soundPreferences.getBoolean("biometric_app_lock_enabled", false))
    }
    var isAppLocked by remember(context) { mutableStateOf(biometricLockEnabled) }
    var lastBackgroundAtMs by remember { mutableStateOf(0L) }
    var biometricLockMessage by remember { mutableStateOf<String?>(null) }
    var unlockRetry by remember { mutableStateOf(0) }
    val hapticFeedback = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: BuilderViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            addInitializer(BuilderViewModel::class) {
                val appCtx = context.applicationContext
                val db = FirebaseFirestore.getInstance(
                    appCtx.getString(R.string.firestore_database_id)
                )
                BuilderViewModel(
                    appContext = appCtx,
                    projectRepository = ProjectRepository(db)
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
    val activeAppIconPath by viewModel.activeAppIconPath.collectAsStateWithLifecycle()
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
    var showSettingsDialog by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.toggleAutoSave(soundPreferences.getBoolean("auto_save_enabled", true))
    }

    LaunchedEffect(projectsState) {
        if (projectsState is UiState.Success) {
            viewModel.syncDraftIfNone((projectsState as UiState.Success).data)
        }
    }

    if (showSettingsDialog) {
        SettingsCenterDialog(
            soundEnabled = soundEnabled,
            hapticsEnabled = hapticsEnabled,
            autoSaveEnabled = autoSaveEnabled,
            biometricLockEnabled = biometricLockEnabled,
            biometricLockMessage = biometricLockMessage,
            isDarkTheme = isDark,
            versionName = BuildConfig.VERSION_NAME,
            onSoundChange = { enabled ->
                soundEnabled = enabled
                soundPreferences.edit().putBoolean("sound_effects_enabled", enabled).apply()
                if (enabled) SoundEffects.success(context)
            },
            onHapticsChange = { enabled ->
                hapticsEnabled = enabled
                soundPreferences.edit().putBoolean("haptic_feedback_enabled", enabled).apply()
                if (enabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
            },
            onAutoSaveChange = { enabled ->
                viewModel.toggleAutoSave(enabled)
                soundPreferences.edit().putBoolean("auto_save_enabled", enabled).apply()
            },
            onBiometricLockChange = { enabled ->
                val manager = biometricLock
                if (!enabled) {
                    manager?.disable()
                    biometricLockEnabled = false
                    isAppLocked = false
                    biometricLockMessage = null
                    soundPreferences.edit().putBoolean("biometric_app_lock_enabled", false).apply()
                } else if (manager == null || !manager.canAuthenticate()) {
                    biometricLockMessage = "এই ডিভাইসে Strong biometric সেটআপ নেই। Android Settings থেকে fingerprint/face lock সেট করে আবার চেষ্টা করুন।"
                } else {
                    try {
                        val setupCipher = manager.createSetupCipher()
                        manager.authenticate(
                            cipher = setupCipher,
                            title = "Enable Nova Builder protection",
                            subtitle = "Confirm your biometric to secure this app",
                            onSuccess = { authenticatedCipher ->
                                runCatching { manager.saveSetup(authenticatedCipher) }
                                    .onSuccess {
                                        biometricLockEnabled = true
                                        isAppLocked = false
                                        biometricLockMessage = null
                                        soundPreferences.edit().putBoolean("biometric_app_lock_enabled", true).apply()
                                    }
                                    .onFailure { error -> biometricLockMessage = error.localizedMessage ?: "Could not save secure biometric key." }
                            },
                            onFailure = { message -> biometricLockMessage = message },
                            onCancelled = { biometricLockMessage = "Biometric setup cancelled." }
                        )
                    } catch (error: Exception) {
                        biometricLockMessage = error.localizedMessage ?: "Could not initialize Android Keystore."
                    }
                }
            },
            onThemeChange = { viewModel.toggleDarkTheme(isDark) },
            onDismiss = { showSettingsDialog = false }
        )
    }

    LaunchedEffect(isAppLocked, biometricLockEnabled, unlockRetry, isSplashVisible) {
        if (isAppLocked && biometricLockEnabled && !isSplashVisible) {
            val manager = biometricLock
            if (manager == null || !manager.isConfigured()) {
                biometricLockMessage = "Secure lock data is unavailable. Disable and set up biometric protection again."
            } else {
                runCatching { manager.createUnlockCipher() }
                    .onSuccess { cipher ->
                        manager.authenticate(
                            cipher = cipher,
                            title = "Unlock Nova Builder",
                            subtitle = "Authenticate to continue",
                            onSuccess = { authenticatedCipher ->
                                val verified = runCatching { manager.verifyUnlock(authenticatedCipher) }.getOrDefault(false)
                                if (verified) {
                                    isAppLocked = false
                                    biometricLockMessage = null
                                } else {
                                    biometricLockMessage = "Biometric verification failed. Please try again."
                                }
                            },
                            onFailure = { message -> biometricLockMessage = message },
                            onCancelled = { biometricLockMessage = "Authentication is required to open Nova Builder." }
                        )
                    }
                    .onFailure { error -> biometricLockMessage = error.localizedMessage ?: "Secure biometric key is unavailable." }
            }
        }
    }

    DisposableEffect(lifecycleOwner, biometricLockEnabled) {
        val observer = LifecycleEventObserver { _, event ->
            if (!biometricLockEnabled) {
                lastBackgroundAtMs = 0L
                return@LifecycleEventObserver
            }
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    lastBackgroundAtMs = SystemClock.elapsedRealtime()
                }
                Lifecycle.Event.ON_START -> {
                    val suppressed = BiometricAppLock.isLockSuppressed()
                    BiometricAppLock.clearLockSuppression()
                    val elapsedMs = if (lastBackgroundAtMs > 0L) {
                        SystemClock.elapsedRealtime() - lastBackgroundAtMs
                    } else {
                        0L
                    }
                    lastBackgroundAtMs = 0L
                    if (!suppressed && elapsedMs >= 15_000L) {
                        isAppLocked = true
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    // Play one feedback tone only when a running build transitions to a terminal state.
    var previousBuildState by remember { mutableStateOf<Pair<String, BuildJobStatus>?>(null) }
    LaunchedEffect(activeBuildJob?.jobId, activeBuildJob?.status, soundEnabled) {
        val job = activeBuildJob
        val current = job?.let { it.jobId to it.status }
        val previous = previousBuildState
        if (job != null && soundEnabled && previous != null &&
            previous.first == job.jobId && previous.second != job.status
        ) {
            when (job.status) {
                BuildJobStatus.COMPLETED -> SoundEffects.success(context)
                BuildJobStatus.FAILED, BuildJobStatus.CANCELLED -> SoundEffects.warning(context)
                else -> Unit
            }
        }
        previousBuildState = current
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
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(bottom = 52.dp, start = 8.dp, end = 8.dp)
                    ) { data ->
                        Snackbar(
                            snackbarData = data,
                            shape = RoundedCornerShape(14.dp),
                            containerColor = Color(0xFF0F1B33),
                            contentColor = Color.White,
                            actionColor = CyanBright
                        )
                    }
                },
                topBar = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(Color.White)
                                            .border(
                                                1.dp,
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                                CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Image(
                                            painter = painterResource(id = R.drawable.nova_builder_logo),
                                            contentDescription = "Nova Builder official logo",
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "Nova Builder",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = (-0.2).sp
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "v${BuildConfig.VERSION_NAME}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 11.5.sp
                                            ),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = {
                                        if (hapticsEnabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                        showSettingsDialog = true
                                    },
                                    modifier = Modifier.testTag("settings_center_button")
                                ) {
                                    Icon(Icons.Rounded.Settings, contentDescription = "Open settings", tint = MaterialTheme.colorScheme.onSurface)
                                }
                                IconButton(
                                    onClick = {
                                        performSignOut(credentialManager = credentialManager, scope = scope)
                                    },
                                    modifier = Modifier.testTag("sign_out_button")
                                ) {
                                    Icon(Icons.Rounded.Logout, contentDescription = "Sign out", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        )
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 0.dp
                            ) {
                                navItems.forEach { item ->
                                    val selected = currentTab == item.destination
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            if (hapticsEnabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                            if (soundEnabled) SoundEffects.click(context)
                                            viewModel.selectTab(item.destination)
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = item.label
                                            )
                                        },
                                        label = {
                                            Text(
                                                item.label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                maxLines = 1
                                            )
                                        },
                                        modifier = Modifier.testTag("nav_${item.destination.name.lowercase()}")
                                    )
                                }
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
                        AnimatedContent(
                            targetState = currentTab,
                            transitionSpec = {
                                fadeIn(animationSpec = tween(180)) togetherWith
                                    fadeOut(animationSpec = tween(120))
                            },
                            label = "tab_content"
                        ) { tab ->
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
                                    onUseTemplate = { viewModel.createFromTemplate(it, openAfter = true) },
                                    userDisplayName = userDisplayName,
                                    userEmail = userEmail,
                                    userPhotoUrl = userPhotoUrl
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
                                    appIconPath = activeAppIconPath,
                                    onClearAppIcon = viewModel::clearAppIcon,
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
                                    onClearChat = viewModel::clearChat,
                                    onApplyCodeBlock = viewModel::applyAiCodeBlock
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
            if (isAppLocked && biometricLockEnabled) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF0E2A6E),
                                    Color(0xFF071535),
                                    Color(0xFF040A18)
                                ),
                                radius = 1200f
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            Box(
                                modifier = Modifier
                                    .size(104.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .border(2.5.dp, CyanBright.copy(alpha = 0.78f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.nova_builder_logo),
                                    contentDescription = "Nova Builder logo",
                                    modifier = Modifier
                                        .size(100.dp)
                                        .clip(CircleShape)
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF0062FF),
                                modifier = Modifier
                                    .size(34.dp)
                                    .border(2.dp, Color(0xFF071535), CircleShape)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.Lock,
                                        contentDescription = "Locked",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(22.dp))
                        Text(
                            text = "Nova Builder is Locked",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Verify your fingerprint or face to unlock your workspace.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.80f),
                            textAlign = TextAlign.Center
                        )
                        if (!biometricLockMessage.isNullOrBlank()) {
                            Spacer(Modifier.height(16.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFF4C1414).copy(alpha = 0.85f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                            ) {
                                Text(
                                    text = biometricLockMessage!!,
                                    color = Color(0xFFFFD1D1),
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(26.dp))
                        androidx.compose.material3.Button(
                            onClick = { unlockRetry++ },
                            shape = RoundedCornerShape(16.dp),
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF0062FF),
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("biometric_unlock_button")
                        ) {
                            Icon(
                                Icons.Rounded.Fingerprint,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Unlock Nova Builder",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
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
