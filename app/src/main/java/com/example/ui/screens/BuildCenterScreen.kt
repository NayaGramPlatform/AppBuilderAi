package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.github.GitHubCommitSummary
import com.example.data.model.AppProject
import com.example.data.model.BuildLog
import com.example.data.model.BuildStage
import com.example.data.model.BuildType
import com.example.data.model.LogSeverity
import com.example.data.model.SupportedAndroidPermissions
import com.example.data.model.UiState
import com.example.data.model.ValidationReport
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
    isGitHubBusy: Boolean,
    gitHubTokenSaved: Boolean,
    gitHubUserLogin: String?,
    gitHubFeedback: String?,
    gitHubBranches: List<String>,
    gitHubCommits: List<GitHubCommitSummary>,
    onUpdateProject: ((AppProject) -> AppProject) -> Unit,
    onSaveProject: () -> Unit,
    onValidate: (BuildType) -> Unit,
    onTogglePermission: (String, Boolean) -> Unit,
    onExportZip: (Uri) -> Unit,
    onSaveGitHubToken: (String) -> Unit,
    onClearGitHubToken: () -> Unit,
    onCreateGitHubRepo: (String, Boolean) -> Unit,
    onLoadGitHubBranchesAndHistory: (String, String) -> Unit,
    onCreateGitHubBranch: (String, String, String) -> Unit,
    onImportGitHub: (String, String) -> Unit,
    onExportGitHub: (String, String, String) -> Unit,
    onAskAiErrors: () -> Unit
) {
    val zipExporter = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) onExportZip(uri)
    }

    val buildLogs = (buildLogsState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Real APK / AAB Pipeline Banner + Honest Server Disclosure
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Build, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Android APK & AAB Build Pipeline",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Text(
                        "Exports a complete Gradle Kotlin DSL project with splash screen, selected permissions, and GitHub Actions workflow (.github/workflows/build-android.yml). Binary APK/AAB compilation runs on GitHub Actions or an external isolated build server (not directly inside this phone app).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f)
                    )
                    if (project != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onValidate(BuildType.APK_CONFIG) },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("validate_project_button")
                            ) {
                                Text("Run Audit")
                            }
                            Button(
                                onClick = {
                                    val slug = project.name.lowercase().replace(Regex("[^a-z0-9]+"), "_").ifBlank { "ng_app" }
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
                }
            }
        }

        // Build Progress / Stage Stepper
        if (buildStages.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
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
                                Text(
                                    text = "${idx + 1}. ${stage.label}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // App Configuration & Splash Screen Settings
        if (project != null) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("App Settings & Splash Screen", style = MaterialTheme.typography.titleMedium)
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
                                label = { Text("Icon") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = project.packageName,
                            onValueChange = { v -> onUpdateProject { it.copy(packageName = v.take(100)) } },
                            label = { Text("Package Name (Application ID)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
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
                                androidx.compose.material3.FilterChip(
                                    selected = project.orientation == id,
                                    onClick = { onUpdateProject { it.copy(orientation = id) } },
                                    label = { Text(label) }
                                )
                            }
                        }
                        SettingSwitchRow(
                            label = "Enable JavaScript Runtime",
                            checked = project.jsEnabled,
                            onCheckedChange = { c -> onUpdateProject { it.copy(jsEnabled = c) } }
                        )
                        SettingSwitchRow(
                            label = "Allow Pinch Zoom",
                            checked = project.zoomEnabled,
                            onCheckedChange = { c -> onUpdateProject { it.copy(zoomEnabled = c) } }
                        )
                        SettingSwitchRow(
                            label = "Fullscreen Activity Mode",
                            checked = project.fullscreenEnabled,
                            onCheckedChange = { c -> onUpdateProject { it.copy(fullscreenEnabled = c) } }
                        )
                    }
                }
            }

            // Android Permissions Configuration
            item {
                val selectedSet = SupportedAndroidPermissions.parse(project.requestedPermissions)
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Android Permissions", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            "Follow least-privilege rules. Sensitive permissions require runtime prompts and Play Store disclosure.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        SupportedAndroidPermissions.all.forEach { perm ->
                            val checked = perm.id in selectedSet
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { enabled -> onTogglePermission(perm.id, enabled) },
                                    modifier = Modifier.testTag("perm_checkbox_${perm.id.lowercase()}")
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(perm.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        if (perm.sensitive) {
                                            Spacer(Modifier.width(6.dp))
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = StatusWarning.copy(alpha = 0.16f)
                                            ) {
                                                Text(
                                                    "Sensitive",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = StatusWarning,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        perm.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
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
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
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
                                Text(
                                    text = "${issue.source}: ${issue.message}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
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

        // License & Ownership Card
        item {
            LicenseOwnershipCard()
        }

        // Historical Cloud Build Logs
        if (buildLogs.isNotEmpty()) {
            item {
                Text("Build History", style = MaterialTheme.typography.titleMedium)
            }
            items(buildLogs, key = { it.id }) { log ->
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
                            "warning" -> StatusWarning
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
                            Text(
                                "${BuildType.fromRaw(log.buildType).label} · ${log.status.uppercase()}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                log.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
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
