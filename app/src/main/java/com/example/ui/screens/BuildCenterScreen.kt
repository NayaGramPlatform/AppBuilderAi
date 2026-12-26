package com.example.ui.screens

import android.net.Uri
import com.example.data.security.BiometricAppLock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import java.io.File
import com.example.data.remote.BuildServerHealth
import com.example.data.builder.BuildEngine
import com.example.data.builder.ProjectValidator
import com.example.data.github.GitHubCommitSummary
import com.example.data.model.ActiveBuildJob
import com.example.data.model.AppProject
import com.example.data.model.BuildLog
import com.example.data.model.BuildStage
import com.example.data.model.BuildType
import com.example.data.model.DisplayMode
import com.example.data.model.LogSeverity
import com.example.data.model.SupportedAndroidPermissions
import com.example.data.model.UiState
import com.example.data.model.ValidationReport
import com.example.data.security.SigningIdentitySummary
import com.example.ui.theme.CodeEditorBgDark
import com.example.ui.theme.CyanBright
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusWarning

@Composable
fun BuildCenterScreen(
    project: AppProject?,
    validationReport: ValidationReport?,
    buildStages: List<BuildStage>,
    buildLogsState: UiState<List<BuildLog>>,
    activeBuildJob: ActiveBuildJob?,
    buildServerUrl: String,
    buildServerTokenSaved: Boolean,
    buildServerHealth: BuildServerHealth?,
    isBuildServerBusy: Boolean,
    buildServerFeedback: String?,
    signingSummary: SigningIdentitySummary,
    isGitHubBusy: Boolean,
    gitHubTokenSaved: Boolean,
    gitHubUserLogin: String?,
    gitHubFeedback: String?,
    gitHubBranches: List<String>,
    gitHubCommits: List<GitHubCommitSummary>,
    onUpdateProject: ((AppProject) -> AppProject) -> Unit,
    onSaveProject: () -> Unit,
    onValidate: (BuildType) -> Unit,
    onSubmitBuild: (BuildType) -> Unit,
    onCancelActiveBuild: () -> Unit,
    onDismissActiveBuild: () -> Unit,
    onSaveBuildServerConfig: (String, String) -> Unit,
    onClearBuildServerConfig: () -> Unit,
    onTestBuildServerHealth: () -> Unit,
    onSaveSigningIdentity: (Uri, String, String, String, Boolean) -> Unit,
    onClearSigningIdentity: () -> Unit,
    onTogglePermission: (String, Boolean) -> Unit,
    onExportZip: (Uri) -> Unit,
    onImportZip: (Uri) -> Unit,
    onImportAppIcon: (Uri) -> Unit,
    appIconPath: String? = null,
    onClearAppIcon: () -> Unit = {},
    onSaveGitHubToken: (String) -> Unit,
    onClearGitHubToken: () -> Unit,
    onCreateGitHubRepo: (String, Boolean) -> Unit,
    onLoadGitHubBranchesAndHistory: (String, String) -> Unit,
    onCreateGitHubBranch: (String, String, String) -> Unit,
    onImportGitHub: (String, String) -> Unit,
    onExportGitHub: (String, String, String) -> Unit,
    onAskAiErrors: () -> Unit
) {
    var selectedTarget by remember { mutableStateOf(BuildType.APK_BUILD) }

    val zipExporter = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri -> if (uri != null) onExportZip(uri) }

    val zipImporter = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onImportZip(uri) }

    val iconPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onImportAppIcon(uri) }

    val buildLogs = (buildLogsState as? UiState.Success)?.data.orEmpty()
    var buildHistoryQuery by remember { mutableStateOf("") }
    var buildHistoryFilter by remember { mutableStateOf("all") }
    val filteredBuildLogs = buildLogs.filter { log ->
        val queryMatches = buildHistoryQuery.isBlank() ||
            listOf(log.summary, log.status, log.buildType, log.artifactName, log.jobId)
                .any { it.contains(buildHistoryQuery.trim(), ignoreCase = true) }
        val statusMatches = when (buildHistoryFilter) {
            "success" -> log.status.lowercase() in setOf("success", "passed", "completed")
            "failed" -> log.status.equals("failed", ignoreCase = true)
            "warning" -> log.status.lowercase() in setOf("warning", "cancelled")
            "running" -> log.status.lowercase() in setOf("queued", "preparing", "building")
            else -> true
        }
        queryMatches && statusMatches
    }
    val pkgReservedError = project != null && ProjectValidator.isReservedPackage(project.packageName)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Core Build Dashboard Banner
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Build, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Build Engine · v${com.example.BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        if (buildServerUrl.isBlank()) {
                            "Run validation & export a complete Gradle ZIP for GitHub Actions, or connect an HTTPS build server below."
                        } else {
                            "Remote build server connected. Choose APK or AAB target to start a real build."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (project != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = selectedTarget == BuildType.APK_BUILD,
                                onClick = { selectedTarget = BuildType.APK_BUILD },
                                label = { Text("APK (Debug)") },
                                modifier = Modifier.testTag("target_apk_chip")
                            )
                            FilterChip(
                                selected = selectedTarget == BuildType.AAB_BUILD,
                                onClick = { selectedTarget = BuildType.AAB_BUILD },
                                label = { Text("AAB (Release)") },
                                modifier = Modifier.testTag("target_aab_chip")
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onSubmitBuild(selectedTarget) },
                                enabled = !isBuildServerBusy && !pkgReservedError,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("submit_build_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (buildServerUrl.isBlank()) "Run Audit" else "Start Build")
                            }
                            Button(
                                onClick = {
                                    val slug = project.name.lowercase().replace(Regex("[^a-z0-9]+"), "_").ifBlank { "nova_app" }
                                    BiometricAppLock.suppressLockTemporarily()
                                    zipExporter.launch("${slug}_android.zip")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldBright),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("export_zip_button")
                            ) {
                                Icon(Icons.Rounded.FolderZip, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Export ZIP")
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (project != null) {
                            OutlinedButton(
                                onClick = { onValidate(BuildType.VALIDATION) },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("validate_project_button")
                            ) {
                                Text("Validate Only")
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                BiometricAppLock.suppressLockTemporarily()
                                zipImporter.launch(arrayOf("application/zip", "application/octet-stream"))
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("import_zip_button")
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import ZIP")
                        }
                    }
                }
            }
        }

        // Active Remote Build Job Status Card
        if (activeBuildJob != null) {
            item {
                ActiveBuildJobCard(
                    job = activeBuildJob,
                    onCancel = onCancelActiveBuild,
                    onDismiss = onDismissActiveBuild
                )
            }
        }

        // Validation Stages Stepper
        if (buildStages.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Build Pipeline Stages", style = MaterialTheme.typography.titleMedium)
                        buildStages.forEachIndexed { idx, stage ->
                            val (icon, tint) = when {
                                stage.failed -> Icons.Rounded.Cancel to StatusError
                                stage.done -> Icons.Rounded.CheckCircle to EmeraldBright
                                else -> Icons.Rounded.Info to CyanBright
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Text("${idx + 1}. ${stage.label}", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }

        // App Configuration Studio
        if (project != null) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("App Configuration Studio", style = MaterialTheme.typography.titleMedium)
                            TextButton(onClick = onSaveProject, modifier = Modifier.height(48.dp)) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Save")
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = project.name,
                                onValueChange = { v -> onUpdateProject { it.copy(name = v.take(60)) } },
                                label = { Text("App Name") },
                                singleLine = true,
                                modifier = Modifier.weight(2f)
                            )
                            OutlinedTextField(
                                value = project.iconLabel,
                                onValueChange = { v -> onUpdateProject { it.copy(iconLabel = v.filter { c -> c.isLetterOrDigit() }.uppercase().take(2)) } },
                                label = { Text("Badge") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        val iconFile = remember(appIconPath) {
                            appIconPath?.let(::File)?.takeIf { it.exists() && it.length() > 0L }
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(
                                1.dp,
                                if (iconFile != null) EmeraldBright.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (iconFile != null) {
                                        AsyncImage(
                                            model = iconFile,
                                            contentDescription = "Saved app icon preview",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(14.dp))
                                        )
                                    } else {
                                        Text(
                                            text = project.iconLabel.ifBlank { "NB" },
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = if (iconFile != null) "App Icon Saved" else "No Custom Icon",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (iconFile != null) {
                                            Icon(
                                                Icons.Rounded.CheckCircle,
                                                contentDescription = "Icon saved",
                                                tint = EmeraldBright,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (iconFile != null) iconFile.name else "Pick a square PNG/JPG logo",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                                if (iconFile != null) {
                                    TextButton(
                                        onClick = onClearAppIcon,
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove icon", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                BiometricAppLock.suppressLockTemporarily()
                                iconPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pick_app_icon_button")
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (iconFile != null) "Change App Icon" else "Upload App Icon", maxLines = 1)
                        }

                        OutlinedTextField(
                            value = project.packageName,
                            onValueChange = { v -> onUpdateProject { it.copy(packageName = v.take(100)) } },
                            label = { Text("Generated App Package ID") },
                            isError = pkgReservedError,
                            supportingText = {
                                Text(
                                    if (pkgReservedError) {
                                        "Reserved for Nova Builder itself. Choose a unique ID for your app."
                                    } else {
                                        "Independent from Nova Builder (${ProjectValidator.RESERVED_PLATFORM_PACKAGE})."
                                    }
                                )
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("package_name_input")
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = project.versionName,
                                onValueChange = { v -> onUpdateProject { it.copy(versionName = v.take(30)) } },
                                label = { Text("Version Name") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = project.versionCode.toString(),
                                onValueChange = { v ->
                                    val code = v.filter { it.isDigit() }.toLongOrNull()?.coerceIn(1L, 999999L) ?: 1L
                                    onUpdateProject { it.copy(versionCode = code) }
                                },
                                label = { Text("Version Code") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Text("Minimum Android SDK", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf(24L, 26L, 28L, 30L, 33L, 35L)) { api ->
                                FilterChip(
                                    selected = project.minSdk == api,
                                    onClick = { onUpdateProject { it.copy(minSdk = api) } },
                                    label = { Text("API $api") },
                                    modifier = Modifier.testTag("minsdk_chip_$api")
                                )
                            }
                        }

                        Text("Display Mode", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(DisplayMode.entries) { mode ->
                                FilterChip(
                                    selected = project.displayMode == mode.id,
                                    onClick = {
                                        onUpdateProject {
                                            it.copy(
                                                displayMode = mode.id,
                                                fullscreenEnabled = mode == DisplayMode.FULLSCREEN || mode == DisplayMode.IMMERSIVE
                                            )
                                        }
                                    },
                                    label = { Text(mode.label) },
                                    modifier = Modifier.testTag("display_mode_${mode.id}")
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = project.themeColorHex,
                                onValueChange = { v -> onUpdateProject { it.copy(themeColorHex = v.take(7)) } },
                                label = { Text("Primary (#HEX)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = project.secondaryColorHex,
                                onValueChange = { v -> onUpdateProject { it.copy(secondaryColorHex = v.take(7)) } },
                                label = { Text("Secondary (#HEX)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("secondary_color_input")
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = project.splashColorHex,
                                onValueChange = { v -> onUpdateProject { it.copy(splashColorHex = v.take(7)) } },
                                label = { Text("Splash (#HEX)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("splash_color_input")
                            )
                            OutlinedTextField(
                                value = project.statusBarColorHex,
                                onValueChange = { v -> onUpdateProject { it.copy(statusBarColorHex = v.take(7)) } },
                                label = { Text("Status Bar") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("statusbar_color_input")
                            )
                        }
                        OutlinedTextField(
                            value = project.navBarColorHex,
                            onValueChange = { v -> onUpdateProject { it.copy(navBarColorHex = v.take(7)) } },
                            label = { Text("Navigation Bar Color (#RRGGBB)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("navbar_color_input")
                        )

                        Text("Screen Orientation", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("portrait" to "Portrait", "landscape" to "Landscape", "sensor" to "Auto").forEach { (id, label) ->
                                FilterChip(
                                    selected = project.orientation == id,
                                    onClick = { onUpdateProject { it.copy(orientation = id) } },
                                    label = { Text(label) }
                                )
                            }
                        }

                        SettingSwitchRow("Light Status Bar Icons", project.lightStatusBarIcons) { c ->
                            onUpdateProject { it.copy(lightStatusBarIcons = c) }
                        }
                        SettingSwitchRow("Enable JavaScript Runtime", project.jsEnabled) { c ->
                            onUpdateProject { it.copy(jsEnabled = c) }
                        }
                        SettingSwitchRow("Allow Pinch Zoom", project.zoomEnabled) { c ->
                            onUpdateProject { it.copy(zoomEnabled = c) }
                        }
                    }
                }
            }

            // Permissions
            item {
                val selectedSet = SupportedAndroidPermissions.parse(project.requestedPermissions)
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Android Permissions", style = MaterialTheme.typography.titleMedium)
                        }
                        SupportedAndroidPermissions.all.forEach { perm ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = perm.id in selectedSet,
                                    onCheckedChange = { enabled -> onTogglePermission(perm.id, enabled) },
                                    modifier = Modifier.testTag("perm_checkbox_${perm.id.lowercase()}")
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(perm.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        if (perm.sensitive) {
                                            Spacer(Modifier.width(6.dp))
                                            Surface(shape = RoundedCornerShape(6.dp), color = StatusWarning.copy(alpha = 0.16f)) {
                                                Text(
                                                    "Sensitive",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = StatusWarning,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(perm.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Secure Release Signing Studio
        item {
            SecureSigningCard(
                projectId = project?.id,
                summary = signingSummary,
                onSaveIdentity = onSaveSigningIdentity,
                onClearIdentity = onClearSigningIdentity
            )
        }

        // Remote Build Server Configuration
        item {
            RemoteBuildServerCard(
                savedUrl = buildServerUrl,
                tokenSaved = buildServerTokenSaved,
                health = buildServerHealth,
                isBusy = isBuildServerBusy,
                feedback = buildServerFeedback,
                onSaveConfig = onSaveBuildServerConfig,
                onClearConfig = onClearBuildServerConfig,
                onTestConnection = onTestBuildServerHealth
            )
        }

        // GitHub Integration Card
        item {
            GitHubIntegrationCard(
                project = project,
                isGitHubBusy = isGitHubBusy,
                gitHubTokenSaved = gitHubTokenSaved,
                gitHubUserLogin = gitHubUserLogin,
                gitHubFeedback = gitHubFeedback,
                gitHubBranches = gitHubBranches,
                gitHubCommits = gitHubCommits,
                onSaveGitHubToken = onSaveGitHubToken,
                onClearGitHubToken = onClearGitHubToken,
                onCreateGitHubRepo = onCreateGitHubRepo,
                onLoadBranchesAndHistory = onLoadGitHubBranchesAndHistory,
                onCreateBranch = onCreateGitHubBranch,
                onImportGitHub = onImportGitHub,
                onExportGitHub = onExportGitHub
            )
        }

        // Validation Diagnostics
        if (validationReport != null) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Diagnostics & Build Log", style = MaterialTheme.typography.titleMedium)
                            TextButton(onClick = onAskAiErrors, modifier = Modifier.height(48.dp)) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Explain with AI")
                            }
                        }
                        validationReport.issues.forEach { issue ->
                            val (icon, tint) = when (issue.severity) {
                                LogSeverity.ERROR -> Icons.Rounded.Error to StatusError
                                LogSeverity.WARNING -> Icons.Rounded.Warning to StatusWarning
                                LogSeverity.SUCCESS -> Icons.Rounded.CheckCircle to EmeraldBright
                                LogSeverity.INFO -> Icons.Rounded.Build to CyanBright
                            }
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp).padding(top = 2.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("${issue.source}: ${issue.message}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(CodeEditorBgDark)
                                .padding(12.dp)
                        ) {
                            Text(
                                text = validationReport.logText,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = Color(0xFFE2E8F0)
                            )
                        }
                    }
                }
            }
        }

        item { NovaReleaseInfoCard() }
        item { LicenseOwnershipCard() }

        // Searchable and filterable build history
        if (buildLogs.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Build History", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${filteredBuildLogs.size} / ${buildLogs.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedTextField(
                        value = buildHistoryQuery,
                        onValueChange = { buildHistoryQuery = it },
                        modifier = Modifier.fillMaxWidth().testTag("build_history_search"),
                        singleLine = true,
                        label = { Text("Search build logs") },
                        placeholder = { Text("Summary, status, artifact or job ID") }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "all" to "All",
                            "success" to "Success",
                            "failed" to "Failed",
                            "warning" to "Warnings",
                            "running" to "Active"
                        ).forEach { (filter, label) ->
                            FilterChip(
                                selected = buildHistoryFilter == filter,
                                onClick = { buildHistoryFilter = filter },
                                label = { Text(label) },
                                modifier = Modifier.testTag("build_history_filter_$filter")
                            )
                        }
                    }
                }
            }
            if (filteredBuildLogs.isEmpty()) {
                item {
                    Text(
                        "No build records match this search or filter.",
                        modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            items(filteredBuildLogs, key = { it.id }) { log ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val badgeColor = when (log.status) {
                            "failed" -> StatusError
                            "warning", "cancelled" -> StatusWarning
                            "queued", "preparing", "building" -> CyanBright
                            else -> EmeraldBright
                        }
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(badgeColor)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            val dur = if (log.buildDurationMs > 0L) " · ${BuildEngine.formatDuration(log.buildDurationMs)}" else ""
                            Text(
                                "${BuildType.fromRaw(log.buildType).label} · ${log.status.uppercase()}$dur",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                log.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (log.artifactName.isNotBlank()) {
                                Text(
                                    "Artifact: ${log.artifactName}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = EmeraldBright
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
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
