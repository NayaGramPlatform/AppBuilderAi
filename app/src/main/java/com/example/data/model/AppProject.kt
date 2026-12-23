package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ProjectFramework(val label: String, val badge: String, val available: Boolean) {
    HTML_WEB("HTML / CSS / JS", "Active", true),
    FLUTTER_PLANNED("Flutter", "Roadmap", false),
    REACT_NATIVE_PLANNED("React Native", "Roadmap", false);

    companion object {
        fun fromRaw(raw: String): ProjectFramework =
            entries.firstOrNull { it.name == raw } ?: HTML_WEB
    }
}

enum class BuildType(val label: String) {
    VALIDATION("Validation"),
    APK_CONFIG("APK Config"),
    AAB_CONFIG("AAB Config"),
    APK_BUILD("APK Build"),
    AAB_BUILD("AAB Build"),
    EXPORT_ZIP("ZIP Export"),
    IMPORT_ZIP("ZIP Import"),
    GITHUB_SYNC("GitHub Sync");

    companion object {
        fun fromRaw(raw: String): BuildType =
            entries.firstOrNull { it.name == raw } ?: VALIDATION
    }
}

enum class DisplayMode(val id: String, val label: String) {
    STANDARD("standard", "Standard"),
    FULLSCREEN("fullscreen", "Fullscreen"),
    IMMERSIVE("immersive", "Immersive"),
    EDGE_TO_EDGE("edge_to_edge", "Edge-to-Edge");

    companion object {
        val allowedIds: Set<String> = entries.map { it.id }.toSet()
        fun fromRaw(raw: String): DisplayMode =
            entries.firstOrNull { it.id == raw } ?: STANDARD
    }
}

enum class BuildJobStatus(val id: String, val label: String) {
    QUEUED("queued", "Queued"),
    PREPARING("preparing", "Preparing"),
    BUILDING("building", "Building"),
    COMPLETED("completed", "Completed"),
    FAILED("failed", "Failed"),
    CANCELLED("cancelled", "Cancelled");

    companion object {
        fun fromRaw(raw: String): BuildJobStatus =
            entries.firstOrNull { it.id == raw.lowercase() } ?: FAILED
    }
}

enum class LogSeverity { INFO, WARNING, ERROR, SUCCESS }

@Keep
@IgnoreExtraProperties
data class AppProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val packageName: String = "com.novabuilder.myapp",
    val versionName: String = "1.0.0",
    val versionCode: Long = 1L,
    val framework: String = ProjectFramework.HTML_WEB.name,
    val htmlCode: String = "",
    val cssCode: String = "",
    val jsCode: String = "",
    val themeColorHex: String = "#1D4ED8",
    val orientation: String = "portrait",
    val jsEnabled: Boolean = true,
    val zoomEnabled: Boolean = false,
    val fullscreenEnabled: Boolean = false,
    val githubRepo: String = "",
    val githubBranch: String = "main",
    val splashColorHex: String = "#0F287A",
    val secondaryColorHex: String = "#0891B2",
    val statusBarColorHex: String = "#0F287A",
    val navBarColorHex: String = "#FFFFFF",
    val minSdk: Long = 24L,
    val displayMode: String = DisplayMode.STANDARD.id,
    val lightStatusBarIcons: Boolean = false,
    val signingAlias: String = "",
    val signingConfigured: Boolean = false,
    val visualBlocksJson: String = "[]",
    val requestedPermissions: String = "INTERNET",
    val extraFolders: String = "assets,pages,components",
    val status: String = "draft",
    val iconLabel: String = "NB",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class AndroidPermissionOption(
    val id: String,
    val label: String,
    val description: String,
    val sensitive: Boolean = false
)

object SupportedAndroidPermissions {
    val all: List<AndroidPermissionOption> = listOf(
        AndroidPermissionOption("INTERNET", "Internet Access", "Required to load online content or APIs."),
        AndroidPermissionOption("ACCESS_NETWORK_STATE", "Network State", "Detect offline vs online status."),
        AndroidPermissionOption("VIBRATE", "Haptics / Vibrate", "Allow short haptic feedback."),
        AndroidPermissionOption("CAMERA", "Camera", "Runtime permission prompt required.", sensitive = true),
        AndroidPermissionOption("RECORD_AUDIO", "Microphone", "Runtime permission prompt required.", sensitive = true),
        AndroidPermissionOption("POST_NOTIFICATIONS", "Notifications", "Android 13+ runtime prompt required.", sensitive = true)
    )
    val allowedIds: Set<String> = all.map { it.id }.toSet()

    fun parse(csv: String): Set<String> =
        csv.split(',')
            .map { it.trim().uppercase() }
            .filter { it in allowedIds }
            .ifEmpty { listOf("INTERNET") }
            .toSet()

    fun serialize(set: Set<String>): String =
        set.filter { it in allowedIds }.ifEmpty { listOf("INTERNET") }.sorted().joinToString(",")
}

data class BuildStage(
    val label: String,
    val done: Boolean,
    val failed: Boolean = false
)

data class ActiveBuildJob(
    val jobId: String = "",
    val buildType: BuildType = BuildType.APK_BUILD,
    val status: BuildJobStatus = BuildJobStatus.QUEUED,
    val progressPercent: Int = 0,
    val startedAtMs: Long = System.currentTimeMillis(),
    val durationMs: Long = 0L,
    val message: String = "",
    val logTail: String = "",
    val artifactName: String = "",
    val artifactSha256: String = "",
    val artifactDownloadUrl: String = "",
    val canCancel: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class BuildLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val buildType: String = BuildType.VALIDATION.name,
    val status: String = "passed",
    val summary: String = "",
    val logText: String = "",
    val errorCount: Long = 0L,
    val warningCount: Long = 0L,
    val buildDurationMs: Long = 0L,
    val artifactName: String = "",
    val jobId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class DiagnosticIssue(
    val severity: LogSeverity,
    val source: String,
    val message: String,
    val lineHint: String = ""
)

data class ValidationReport(
    val issues: List<DiagnosticIssue>,
    val errorCount: Int,
    val warningCount: Int,
    val logText: String,
    val summary: String,
    val status: String
)

data class ConsoleEntry(
    val level: String,
    val message: String,
    val lineNumber: Int,
    val timestampMs: Long = System.currentTimeMillis()
)

data class LocalAsset(
    val name: String,
    val relativePath: String,
    val mimeType: String,
    val sizeBytes: Long,
    val absolutePath: String
)

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isError: Boolean = false
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiStreamState {
    data object Idle : AiStreamState
    data object Thinking : AiStreamState
    data class Streaming(val partialText: String) : AiStreamState
    data class Error(val message: String) : AiStreamState
}

enum class EditorFileTab(val fileName: String, val label: String) {
    HTML("index.html", "HTML"),
    CSS("styles.css", "CSS"),
    JS("app.js", "JS"),
    ASSETS("assets/", "Assets")
}
