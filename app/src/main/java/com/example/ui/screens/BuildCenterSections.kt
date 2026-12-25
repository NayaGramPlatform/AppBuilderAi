package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.github.GitHubCommitSummary
import com.example.data.model.AppProject
import com.example.ui.theme.CyanBright
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.StatusWarning

@Composable
internal fun GitHubIntegrationCard(
    project: AppProject?,
    isGitHubBusy: Boolean,
    gitHubTokenSaved: Boolean,
    gitHubUserLogin: String?,
    gitHubFeedback: String?,
    gitHubBranches: List<String>,
    gitHubCommits: List<GitHubCommitSummary>,
    onSaveGitHubToken: (String) -> Unit,
    onClearGitHubToken: () -> Unit,
    onCreateGitHubRepo: (String, Boolean) -> Unit,
    onLoadBranchesAndHistory: (String, String) -> Unit,
    onCreateBranch: (repo: String, baseBranch: String, newBranch: String) -> Unit,
    onImportGitHub: (repo: String, branch: String) -> Unit,
    onExportGitHub: (repo: String, branch: String, commitMessage: String) -> Unit
) {
    var repoInput by remember(project?.id, project?.githubRepo) {
        mutableStateOf(project?.githubRepo?.ifBlank { "NayaGramPlatform/NovaBuilder" } ?: "NayaGramPlatform/NovaBuilder")
    }
    var branchInput by remember(project?.id, project?.githubBranch) {
        mutableStateOf(project?.githubBranch?.ifBlank { "NBMasterT" } ?: "NBMasterT")
    }
    var commitMessage by remember { mutableStateOf("Sync Nova Builder project files") }
    var tokenInput by remember { mutableStateOf("") }
    var showCreateRepoDialog by remember { mutableStateOf(false) }
    var showCreateBranchDialog by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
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
                Text("GitHub Sync & Branches", style = MaterialTheme.typography.titleMedium)
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (gitHubTokenSaved) EmeraldBright.copy(alpha = 0.16f)
                    else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = when {
                            gitHubUserLogin != null -> "@$gitHubUserLogin"
                            gitHubTokenSaved -> "Token saved"
                            else -> "Public mode"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (gitHubTokenSaved) EmeraldBright else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            OutlinedTextField(
                value = repoInput,
                onValueChange = { repoInput = it },
                label = { Text("Repository (owner/repo or URL)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("github_repo_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = branchInput,
                    onValueChange = { branchInput = it.take(80) },
                    label = { Text("Branch") },
                    leadingIcon = { Icon(Icons.Rounded.AccountTree, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("github_branch_input")
                )
                FilledTonalButton(
                    onClick = { onLoadBranchesAndHistory(repoInput, branchInput) },
                    enabled = !isGitHubBusy && repoInput.isNotBlank(),
                    modifier = Modifier.height(52.dp).testTag("github_load_branches_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Load branches and history", modifier = Modifier.size(18.dp))
                }
            }

            if (gitHubBranches.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(gitHubBranches) { branch ->
                        FilterChip(
                            selected = branch == branchInput,
                            onClick = {
                                branchInput = branch
                                onLoadBranchesAndHistory(repoInput, branch)
                            },
                            label = { Text(branch) }
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { showCreateRepoDialog = true },
                    enabled = !isGitHubBusy && gitHubTokenSaved,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("github_new_repo_button")
                ) {
                    Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New Repo")
                }
                OutlinedButton(
                    onClick = { showCreateBranchDialog = true },
                    enabled = !isGitHubBusy && gitHubTokenSaved,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("github_new_branch_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New Branch")
                }
            }

            OutlinedTextField(
                value = commitMessage,
                onValueChange = { commitMessage = it.take(120) },
                label = { Text("Commit message") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("github_commit_message_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FilledTonalButton(
                    onClick = { onImportGitHub(repoInput, branchInput) },
                    enabled = !isGitHubBusy,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("github_import_button")
                ) {
                    Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pull")
                }
                Button(
                    onClick = { onExportGitHub(repoInput, branchInput, commitMessage) },
                    enabled = !isGitHubBusy && project != null,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("github_export_button")
                ) {
                    Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Commit & Push")
                }
            }

            // Encrypted local token setup (OAuth/GitHub App recommended for production)
            OutlinedTextField(
                value = tokenInput,
                onValueChange = { tokenInput = it },
                label = { Text("GitHub Token (stored in Keystore vault)") },
                placeholder = { Text("Fine-grained PAT; never hardcoded") },
                visualTransformation = PasswordVisualTransformation(),
                leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "Security tip: Use AI Studio's GitHub panel for OAuth repo sync, or a fine-grained least-privilege token stored only in Android Keystore.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = {
                        onSaveGitHubToken(tokenInput)
                        tokenInput = ""
                    },
                    enabled = tokenInput.isNotBlank() && !isGitHubBusy,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Save Token")
                }
                if (gitHubTokenSaved) {
                    TextButton(onClick = onClearGitHubToken, modifier = Modifier.height(48.dp)) {
                        Text("Clear Token", color = MaterialTheme.colorScheme.error)
                    }
                }
                if (isGitHubBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                }
            }

            if (!gitHubFeedback.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = gitHubFeedback,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (gitHubCommits.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp), tint = CyanBright)
                    Spacer(Modifier.width(6.dp))
                    Text("Recent Commits ($branchInput)", style = MaterialTheme.typography.labelLarge)
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    gitHubCommits.take(5).forEach { commit ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        commit.shortSha,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        commit.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${commit.author} · ${commit.date.take(10)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateRepoDialog) {
        var newRepoName by remember { mutableStateOf("ng-app-project") }
        var isPrivate by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { showCreateRepoDialog = false },
            title = { Text("Create GitHub Repository") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newRepoName,
                        onValueChange = { newRepoName = it.take(60) },
                        label = { Text("Repository name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Private repository", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = isPrivate, onCheckedChange = { isPrivate = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (newRepoName.isNotBlank()) onCreateGitHubRepo(newRepoName.trim(), isPrivate)
                    showCreateRepoDialog = false
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateRepoDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showCreateBranchDialog) {
        var newBranch by remember { mutableStateOf("feature/update") }
        AlertDialog(
            onDismissRequest = { showCreateBranchDialog = false },
            title = { Text("Create Branch from '$branchInput'") },
            text = {
                OutlinedTextField(
                    value = newBranch,
                    onValueChange = { newBranch = it.take(60) },
                    label = { Text("New branch name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (newBranch.isNotBlank()) {
                        onCreateBranch(repoInput, branchInput, newBranch.trim())
                        branchInput = newBranch.trim()
                    }
                    showCreateBranchDialog = false
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateBranchDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
internal fun LicenseOwnershipCard() {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Gavel, contentDescription = null, tint = StatusWarning, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("License & Ownership Notice", style = MaterialTheme.typography.titleMedium)
            }
            Text(
                "Source-Available Custom License (Draft v1.0) — NOT an OSI-approved open-source license. Personal study and inspection are permitted; commercial use, Play Store/ad-monetized distribution, or rebranding requires prior written permission or a Dual Commercial License.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "See LICENSE, TRADEMARK_AND_COPYRIGHT.md, and README.md in the repository. Draft text requires formal review by a qualified lawyer before commercial enforcement.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
