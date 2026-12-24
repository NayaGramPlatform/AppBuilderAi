package com.example.data.builder

import com.example.data.remote.RemoteBuildClient
import com.example.data.remote.RemoteBuildSnapshot
import com.example.data.model.ActiveBuildJob
import com.example.data.model.AppProject
import com.example.data.model.BuildJobStatus
import com.example.data.model.BuildStage
import com.example.data.model.BuildType
import com.example.data.model.ConsoleEntry
import com.example.data.model.LocalAsset
import com.example.data.model.ValidationReport
import java.security.MessageDigest

/**
 * Core Engine orchestrating project validation, archive packaging, SHA-256 integrity
 * verification, real remote build job state transitions, and honest error reporting.
 */
object BuildEngine {

    fun computeSha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun evaluateBuildStages(report: ValidationReport): List<BuildStage> {
        val issues = report.issues
        val hasManifestErr = issues.any {
            it.source == "Manifest" && it.severity == com.example.data.model.LogSeverity.ERROR
        }
        val hasConfigErr = issues.any {
            (it.source == "Config" || it.source == "Gradle" || it.source == "Display" || it.source == "Theme") &&
                it.severity == com.example.data.model.LogSeverity.ERROR
        }
        val hasWebErr = issues.any {
            (it.source == "index.html" || it.source == "styles.css" || it.source == "app.js" || it.source == "Runtime JS") &&
                it.severity == com.example.data.model.LogSeverity.ERROR
        }
        return listOf(
            BuildStage("Project Config & Manifest", done = true, failed = hasManifestErr),
            BuildStage("HTML / CSS / JS Scan", done = true, failed = hasWebErr),
            BuildStage("Theme, Display & SDK Checks", done = true, failed = hasConfigErr),
            BuildStage("Android Gradle Package Ready", done = true, failed = report.errorCount > 0)
        )
    }

    fun prepareBuildArchive(
        project: AppProject,
        localAssets: List<LocalAsset>,
        consoleEntries: List<ConsoleEntry> = emptyList()
    ): Pair<ValidationReport, ByteArray?> {
        val report = ProjectValidator.validate(project, consoleEntries)
        if (report.errorCount > 0) {
            return report to null
        }
        val zipBytes = AndroidProjectExporter.writeZipToBytes(project, localAssets)
        return report to zipBytes
    }

    fun toActiveBuildJob(
        buildType: BuildType,
        snapshot: RemoteBuildSnapshot,
        startedAtMs: Long
    ): ActiveBuildJob {
        val canCancel = snapshot.status in setOf(
            BuildJobStatus.QUEUED,
            BuildJobStatus.PREPARING,
            BuildJobStatus.BUILDING
        )
        return ActiveBuildJob(
            jobId = snapshot.jobId,
            buildType = buildType,
            status = snapshot.status,
            progressPercent = snapshot.progressPercent,
            startedAtMs = startedAtMs,
            durationMs = snapshot.durationMs.takeIf { it > 0L }
                ?: (System.currentTimeMillis() - startedAtMs).coerceAtLeast(0L),
            message = snapshot.message,
            logTail = snapshot.logTail,
            artifactName = snapshot.artifactName,
            artifactSha256 = snapshot.artifactSha256,
            artifactDownloadUrl = snapshot.artifactDownloadUrl,
            canCancel = canCancel
        )
    }

    suspend fun submitRemoteBuild(
        client: RemoteBuildClient,
        serverUrl: String,
        bearerToken: String?,
        project: AppProject,
        localAssets: List<LocalAsset>,
        buildType: BuildType,
        consoleEntries: List<ConsoleEntry> = emptyList()
    ): Result<Pair<ActiveBuildJob, String>> {
        val startedAtMs = System.currentTimeMillis()
        val (report, zipBytes) = prepareBuildArchive(project, localAssets, consoleEntries)
        if (zipBytes == null) {
            return Result.failure(
                IllegalStateException("Build blocked: ${report.errorCount} validation error(s). Fix them before submitting.")
            )
        }
        val archiveSha256 = computeSha256Hex(zipBytes)
        return client.submitBuild(
            baseUrl = serverUrl,
            bearerToken = bearerToken,
            projectName = project.name,
            packageName = project.packageName,
            buildType = buildType,
            projectZipBytes = zipBytes
        ).map { snapshot ->
            toActiveBuildJob(buildType, snapshot, startedAtMs) to archiveSha256
        }
    }

    fun formatDuration(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val mins = totalSec / 60L
        val secs = totalSec % 60L
        return if (mins > 0) "${mins}m ${secs}s" else "${secs}s"
    }
}
