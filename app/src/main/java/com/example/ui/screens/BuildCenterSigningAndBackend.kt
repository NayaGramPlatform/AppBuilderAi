package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.BuildServerHealth
import com.example.data.builder.BuildEngine
import com.example.data.model.ActiveBuildJob
import com.example.data.model.BuildJobStatus
import com.example.data.security.SigningIdentitySummary
import com.example.ui.theme.CodeEditorBgDark
import com.example.ui.theme.CyanBright
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusWarning

@Composable
internal fun ActiveBuildJobCard(
    job: ActiveBuildJob,
    onCancel: () -> Unit,
    onDismiss: () -> Unit
) {
    val accent = when (job.status) {
        BuildJobStatus.COMPLETED -> EmeraldBright
        BuildJobStatus.FAILED -> StatusError
        BuildJobStatus.CANCELLED -> StatusWarning
        BuildJobStatus.BUILDING, BuildJobStatus.PREPARING -> CyanBright
        BuildJobStatus.QUEUED -> MaterialTheme.colorScheme.primary
    }
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth().testTag("active_build_job_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accent.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = job.status.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "${job.buildType.label} · ${BuildEngine.formatDuration(job.durationMs)}",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                if (job.canCancel) {
                    TextButton(
                        onClick = onCancel,
                        modifier = Modifier.height(48.dp).testTag("cancel_build_button")
                    ) {
                        Icon(Icons.Rounded.Cancel, contentDescription = "Cancel build", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Cancel")
                    }
                } else {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss build status")
                    }
                }
            }

            LinearProgressIndicator(
                progress = { (job.progressPercent.coerceIn(0, 100)) / 100f },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)),
                color = accent
            )

            if (job.message.isNotBlank()) {
                Text(job.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (job.artifactName.isNotBlank()) {
                Text(
                    text = "Artifact: ${job.artifactName}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = EmeraldBright
                )
            }
            if (job.artifactSha256.isNotBlank()) {
                Text(
                    text = "SHA-256: ${job.artifactSha256.take(24)}…",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (job.logTail.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(CodeEditorBgDark)
                        .padding(10.dp)
                ) {
                    Text(
                        text = job.logTail,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = Color(0xFFE2E8F0),
                        maxLines = 8,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
internal fun RemoteBuildServerCard(
    savedUrl: String,
    tokenSaved: Boolean,
    health: BuildServerHealth?,
    isBusy: Boolean,
    feedback: String?,
    onSaveConfig: (url: String, token: String) -> Unit,
    onClearConfig: () -> Unit,
    onTestConnection: () -> Unit
) {
    var urlInput by remember(savedUrl) { mutableStateOf(savedUrl) }
    var tokenInput by remember { mutableStateOf("") }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (health?.reachable == true) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = when {
                            health?.reachable == true && health.androidSdkAvailable && health.gradleAvailable -> EmeraldBright
                            health?.reachable == true -> StatusWarning
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Remote Build Server", style = MaterialTheme.typography.titleMedium)
                }
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                }
            }

            Text(
                "Connect an HTTPS instance of backend-build-service to compile APK/AAB binaries remotely. Credentials stay encrypted on-device.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it.take(200) },
                label = { Text("Server HTTPS URL") },
                placeholder = { Text("https://build.example.com") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("build_server_url_input")
            )
            OutlinedTextField(
                value = tokenInput,
                onValueChange = { tokenInput = it.take(200) },
                label = { Text(if (tokenSaved) "API Token (saved — enter to replace)" else "API Bearer Token") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("build_server_token_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        onSaveConfig(urlInput, tokenInput)
                        tokenInput = ""
                    },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("save_build_server_button")
                ) {
                    Text("Save")
                }
                OutlinedButton(
                    onClick = onTestConnection,
                    enabled = !isBusy && savedUrl.isNotBlank(),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("test_build_server_button")
                ) {
                    Text("Test Health")
                }
                if (savedUrl.isNotBlank() || tokenSaved) {
                    IconButton(onClick = onClearConfig, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Clear build server config")
                    }
                }
            }

            if (health != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Status: ${health.status} · Queue: ${health.queuedJobs}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Android SDK: ${if (health.androidSdkAvailable) "Ready" else "Missing"} · Gradle: ${if (health.gradleAvailable) "Ready" else "Missing"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (health.androidSdkAvailable && health.gradleAvailable) EmeraldBright else StatusWarning
                        )
                    }
                }
            }

            if (!feedback.isNullOrBlank()) {
                Text(
                    text = feedback,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
internal fun SecureSigningCard(
    projectId: String?,
    summary: SigningIdentitySummary,
    onSaveIdentity: (keystoreUri: Uri, alias: String, storePass: String, keyPass: String, overwriteConfirmed: Boolean) -> Unit,
    onClearIdentity: () -> Unit
) {
    var selectedUri by remember(projectId) { mutableStateOf<Uri?>(null) }
    var alias by remember(projectId, summary.alias) { mutableStateOf(summary.alias.ifBlank { "upload" }) }
    var storePassword by remember(projectId) { mutableStateOf("") }
    var keyPassword by remember(projectId) { mutableStateOf("") }
    var showOverwriteDialog by remember { mutableStateOf(false) }

    val keystorePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) selectedUri = uri
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Secure Release Signing", style = MaterialTheme.typography.titleMedium)
                }
                if (summary.configured) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Signing configured", tint = EmeraldBright, modifier = Modifier.size(20.dp))
                }
            }

            Text(
                "Keystores stay strictly in private on-device backup-excluded storage and passwords are encrypted with Android Keystore AES-256-GCM. Signing secrets are never uploaded to Firestore or committed to GitHub.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (summary.configured) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldBright.copy(alpha = 0.12f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Active Identity: ${summary.alias}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldBright
                            )
                            Text(
                                "Keystore saved locally (${summary.keystoreSizeBytes / 1024} KB). Passwords masked.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = onClearIdentity, modifier = Modifier.height(48.dp)) {
                            Text("Remove", color = StatusError)
                        }
                    }
                }
            }

            if (projectId != null) {
                OutlinedButton(
                    onClick = { keystorePicker.launch(arrayOf("*/*")) },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pick_keystore_button")
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (selectedUri != null) "Keystore File Selected" else "Select .jks / .keystore File")
                }

                OutlinedTextField(
                    value = alias,
                    onValueChange = { alias = it.take(80) },
                    label = { Text("Key Alias") },
                    leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("signing_alias_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = storePassword,
                        onValueChange = { storePassword = it.take(128) },
                        label = { Text("Store Password") },
                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("signing_store_password_input")
                    )
                    OutlinedTextField(
                        value = keyPassword,
                        onValueChange = { keyPassword = it.take(128) },
                        label = { Text("Key Password") },
                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("signing_key_password_input")
                    )
                }

                Button(
                    onClick = {
                        val uri = selectedUri ?: return@Button
                        if (summary.configured) {
                            showOverwriteDialog = true
                        } else {
                            onSaveIdentity(uri, alias, storePassword, keyPassword, false)
                            storePassword = ""
                            keyPassword = ""
                            selectedUri = null
                        }
                    },
                    enabled = selectedUri != null && alias.isNotBlank() && storePassword.length >= 6 && keyPassword.length >= 6,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_signing_identity_button")
                ) {
                    Text(if (summary.configured) "Replace Signing Identity…" else "Save Signing Identity Securely")
                }
            }
        }
    }

    if (showOverwriteDialog) {
        AlertDialog(
            onDismissRequest = { showOverwriteDialog = false },
            title = { Text("Replace Signing Identity?") },
            text = {
                Text("This project already has signing identity '${summary.alias}'. Replacing an upload key can prevent updates on Google Play unless you use Play App Signing key reset.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        val uri = selectedUri
                        if (uri != null) {
                            onSaveIdentity(uri, alias, storePassword, keyPassword, true)
                        }
                        storePassword = ""
                        keyPassword = ""
                        selectedUri = null
                        showOverwriteDialog = false
                    }
                ) {
                    Text("Replace")
                }
            },
            dismissButton = {
                TextButton(onClick = { showOverwriteDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
internal fun NovaReleaseInfoCard() {
    val activePkg = com.example.BuildConfig.APPLICATION_ID
    val targetPlayPkg = com.example.data.builder.ProjectValidator.RESERVED_PLATFORM_PACKAGE
    val versionName = com.example.BuildConfig.VERSION_NAME
    val versionCode = com.example.BuildConfig.VERSION_CODE
    val isPlayIdActive = activePkg == targetPlayPkg

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth().testTag("nova_release_info_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Nova Builder Release Readiness", style = MaterialTheme.typography.titleMedium)
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "v$versionName ($versionCode)",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            ReleaseCheckRow("Target Play Package", targetPlayPkg, true)
            ReleaseCheckRow("Active Build Package", activePkg, isPlayIdActive)
            ReleaseCheckRow("HTTPS-Only Network Policy", "Enabled", true)
            ReleaseCheckRow("Cloud Backup Exclusion", "Enabled", true)
            ReleaseCheckRow("Permissions", "Minimal (Internet + Network)", true)

            if (!isPlayIdActive) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StatusWarning.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "Active preview keeps '$activePkg' to match the provisioned Firebase config. Use the GitHub Release workflow with -PNOVA_APPLICATION_ID=$targetPlayPkg, your Firebase JSON secret, and release keystore secrets to produce a signed Play-ready AAB.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ReleaseCheckRow(label: String, value: String, ready: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
            color = if (ready) EmeraldBright else StatusWarning,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

