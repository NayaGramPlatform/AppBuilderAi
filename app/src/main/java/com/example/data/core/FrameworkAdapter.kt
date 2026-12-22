package com.example.data.core

import com.example.data.builder.AndroidProjectExporter
import com.example.data.builder.ProjectValidator
import com.example.data.model.AppProject
import com.example.data.model.ConsoleEntry
import com.example.data.model.DiagnosticIssue
import com.example.data.model.LogSeverity
import com.example.data.model.ProjectFramework
import com.example.data.model.ValidationReport

/**
 * Clean, pluggable contract separating Frontend UI, Project Storage, and Build Engines.
 * Future targets (Flutter, React Native, Kotlin Multiplatform) implement this interface
 * and register inside [FrameworkRegistry] without modifying studio screens.
 */
interface FrameworkAdapter {
    val framework: ProjectFramework
    val isAvailableNow: Boolean
    val supportsLivePreview: Boolean
    val description: String

    fun validate(project: AppProject, consoleEntries: List<ConsoleEntry> = emptyList()): ValidationReport
    fun generateProjectFiles(project: AppProject): Map<String, String>
}

class HtmlWebFrameworkAdapter : FrameworkAdapter {
    override val framework: ProjectFramework = ProjectFramework.HTML_WEB
    override val isAvailableNow: Boolean = true
    override val supportsLivePreview: Boolean = true
    override val description: String =
        "Active engine: HTML5, CSS3, and JavaScript packaged inside a hardened Android WebView host with GitHub Actions APK/AAB workflow."

    override fun validate(
        project: AppProject,
        consoleEntries: List<ConsoleEntry>
    ): ValidationReport = ProjectValidator.validate(project, consoleEntries)

    override fun generateProjectFiles(project: AppProject): Map<String, String> =
        AndroidProjectExporter.buildExportFiles(project)
}

class FlutterPlannedAdapter : FrameworkAdapter {
    override val framework: ProjectFramework = ProjectFramework.FLUTTER_PLANNED
    override val isAvailableNow: Boolean = false
    override val supportsLivePreview: Boolean = false
    override val description: String =
        "Roadmap adapter: Reserved for Dart/Flutter SDK cloud build runner integration."

    override fun validate(project: AppProject, consoleEntries: List<ConsoleEntry>): ValidationReport {
        val msg = "Flutter build runner is not connected yet. Switch framework to HTML / CSS / JS for active builds."
        return ValidationReport(
            issues = listOf(DiagnosticIssue(LogSeverity.WARNING, "Flutter Adapter", msg)),
            errorCount = 0,
            warningCount = 1,
            logText = "[PLANNED] $msg",
            summary = msg,
            status = "warning"
        )
    }

    override fun generateProjectFiles(project: AppProject): Map<String, String> = mapOf(
        "README_FLUTTER_PLANNED.md" to "# Flutter Target (Planned)\n\nConnect a Flutter SDK cloud build server to enable native Dart compilation for `${project.name}`."
    )
}

class ReactNativePlannedAdapter : FrameworkAdapter {
    override val framework: ProjectFramework = ProjectFramework.REACT_NATIVE_PLANNED
    override val isAvailableNow: Boolean = false
    override val supportsLivePreview: Boolean = false
    override val description: String =
        "Roadmap adapter: Reserved for React Native / Metro / Hermes isolated build runner integration."

    override fun validate(project: AppProject, consoleEntries: List<ConsoleEntry>): ValidationReport {
        val msg = "React Native build runner is not connected yet. Switch framework to HTML / CSS / JS for active builds."
        return ValidationReport(
            issues = listOf(DiagnosticIssue(LogSeverity.WARNING, "React Native Adapter", msg)),
            errorCount = 0,
            warningCount = 1,
            logText = "[PLANNED] $msg",
            summary = msg,
            status = "warning"
        )
    }

    override fun generateProjectFiles(project: AppProject): Map<String, String> = mapOf(
        "README_RN_PLANNED.md" to "# React Native Target (Planned)\n\nConnect a Node + Android SDK isolated build runner to compile `${project.name}`."
    )
}

object FrameworkRegistry {
    private val adapters: List<FrameworkAdapter> = listOf(
        HtmlWebFrameworkAdapter(),
        FlutterPlannedAdapter(),
        ReactNativePlannedAdapter()
    )

    fun all(): List<FrameworkAdapter> = adapters

    fun resolve(frameworkRaw: String): FrameworkAdapter {
        val target = ProjectFramework.fromRaw(frameworkRaw)
        return adapters.firstOrNull { it.framework == target } ?: adapters.first()
    }
}
