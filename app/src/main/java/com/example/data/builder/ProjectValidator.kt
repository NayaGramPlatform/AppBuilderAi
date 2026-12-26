package com.example.data.builder

import com.example.data.model.AppProject
import com.example.data.model.ConsoleEntry
import com.example.data.model.DiagnosticIssue
import com.example.data.model.LogSeverity
import com.example.data.model.ValidationReport

object ProjectValidator {

    const val RESERVED_PLATFORM_PACKAGE = "org.nayagram.novabuilder"
    private val PACKAGE_REGEX = Regex("^[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)+$")
    private val HEX_REGEX = Regex("^#[0-9a-fA-F]{6}$")
    private val VERSION_NAME_REGEX = Regex("^[0-9]+(\\.[0-9]+){0,2}(-[a-zA-Z0-9._-]+)?$")

    fun isHexColorValid(value: String): Boolean = HEX_REGEX.matches(value.trim())

    fun isReservedPackage(packageName: String): Boolean {
        val normalized = packageName.trim().lowercase()
        return normalized == RESERVED_PLATFORM_PACKAGE ||
            normalized.startsWith("$RESERVED_PLATFORM_PACKAGE.")
    }

    fun validate(project: AppProject, consoleEntries: List<ConsoleEntry> = emptyList()): ValidationReport {
        val issues = mutableListOf<DiagnosticIssue>()

        // 1. Android config checks
        if (project.name.isBlank()) {
            issues += DiagnosticIssue(LogSeverity.ERROR, "Config", "App name cannot be empty.")
        } else if (project.name.length > 30) {
            issues += DiagnosticIssue(
                LogSeverity.WARNING,
                "Config",
                "App name is ${project.name.length} characters; Google Play recommends 30 or fewer."
            )
        } else {
            issues += DiagnosticIssue(LogSeverity.SUCCESS, "Config", "App name '${project.name}' is valid.")
        }

        val normalizedPkg = project.packageName.trim().lowercase()
        when {
            !PACKAGE_REGEX.matches(project.packageName.trim()) -> {
                issues += DiagnosticIssue(
                    LogSeverity.ERROR,
                    "Manifest",
                    "Package name '${project.packageName}' is invalid. Use lowercase reverse-DNS (e.g. com.example.myapp)."
                )
            }
            isReservedPackage(normalizedPkg) -> {
                issues += DiagnosticIssue(
                    LogSeverity.ERROR,
                    "Manifest",
                    "Package ID '$normalizedPkg' is reserved for Nova Builder itself. Choose a unique package ID for your generated app."
                )
            }
            else -> {
                issues += DiagnosticIssue(LogSeverity.SUCCESS, "Manifest", "Package ID '${project.packageName}' passed.")
            }
        }

        if (project.versionName.isBlank()) {
            issues += DiagnosticIssue(LogSeverity.ERROR, "Gradle", "versionName cannot be empty.")
        } else if (!VERSION_NAME_REGEX.matches(project.versionName.trim())) {
            issues += DiagnosticIssue(
                LogSeverity.WARNING,
                "Gradle",
                "Version name '${project.versionName}' does not match standard semver (e.g. 1.0.0)."
            )
        }

        if (project.versionCode !in 1L..999_999L) {
            issues += DiagnosticIssue(LogSeverity.ERROR, "Gradle", "versionCode must be between 1 and 999999.")
        }

        if (project.minSdk !in 24L..35L) {
            issues += DiagnosticIssue(
                LogSeverity.ERROR,
                "Gradle",
                "minSdk (${project.minSdk}) must be between API 24 (Android 7.0) and API 35 (Android 15)."
            )
        } else {
            issues += DiagnosticIssue(LogSeverity.SUCCESS, "Gradle", "minSdk API ${project.minSdk} is valid.")
        }

        if (project.displayMode !in com.example.data.model.DisplayMode.allowedIds) {
            issues += DiagnosticIssue(
                LogSeverity.ERROR,
                "Display",
                "Display mode '${project.displayMode}' is invalid. Use standard, fullscreen, immersive, or edge_to_edge."
            )
        }

        val colorChecks = listOf(
            "Theme color" to project.themeColorHex,
            "Secondary color" to project.secondaryColorHex,
            "Splash color" to project.splashColorHex,
            "Status bar color" to project.statusBarColorHex,
            "Navigation bar color" to project.navBarColorHex
        )
        colorChecks.forEach { (label, hex) ->
            if (!isHexColorValid(hex)) {
                issues += DiagnosticIssue(
                    LogSeverity.ERROR,
                    "Theme",
                    "$label '$hex' must be a 6-digit hex code like #1D4ED8."
                )
            }
        }

        // 2. HTML checks
        val html = project.htmlCode
        if (html.isBlank()) {
            issues += DiagnosticIssue(LogSeverity.ERROR, "index.html", "HTML entry file is empty.")
        } else {
            if (!html.contains("<!doctype", ignoreCase = true)) {
                issues += DiagnosticIssue(
                    LogSeverity.WARNING,
                    "index.html",
                    "Missing <!DOCTYPE html> declaration; browsers may fall back to quirks mode."
                )
            }
            if (!html.contains("viewport", ignoreCase = true)) {
                issues += DiagnosticIssue(
                    LogSeverity.WARNING,
                    "index.html",
                    "Missing <meta name=\"viewport\"> tag for mobile screen scaling."
                )
            }
            if (!html.contains("<html", ignoreCase = true) || !html.contains("</html>", ignoreCase = true)) {
                issues += DiagnosticIssue(
                    LogSeverity.WARNING,
                    "index.html",
                    "Root <html>...</html> tags are missing or unclosed."
                )
            }
            if (html.contains("<script", ignoreCase = true) && !html.contains("</script>", ignoreCase = true)) {
                issues += DiagnosticIssue(LogSeverity.ERROR, "index.html", "Unclosed <script> tag detected.")
            }
            if (html.contains("http://", ignoreCase = true)) {
                issues += DiagnosticIssue(
                    LogSeverity.WARNING,
                    "Security",
                    "Found insecure http:// resource URL. Prefer https:// for Android release builds."
                )
            }
            issues += DiagnosticIssue(
                LogSeverity.SUCCESS,
                "index.html",
                "Scanned ${html.lines().size} lines (${html.length} chars)."
            )
        }

        // 3. CSS checks
        val css = project.cssCode
        if (css.isNotBlank()) {
            val openBraces = css.count { it == '{' }
            val closeBraces = css.count { it == '}' }
            if (openBraces != closeBraces) {
                issues += DiagnosticIssue(
                    LogSeverity.ERROR,
                    "styles.css",
                    "Unbalanced CSS braces: found $openBraces '{' and $closeBraces '}'."
                )
            } else {
                issues += DiagnosticIssue(LogSeverity.SUCCESS, "styles.css", "Brace balance OK ($openBraces rules).")
            }
        }

        // 4. JavaScript checks
        val js = project.jsCode
        if (js.isNotBlank()) {
            val openCurly = js.count { it == '{' }
            val closeCurly = js.count { it == '}' }
            if (openCurly != closeCurly) {
                issues += DiagnosticIssue(
                    LogSeverity.ERROR,
                    "app.js",
                    "Unbalanced JS curly braces: $openCurly '{' vs $closeCurly '}'."
                )
            }
            val openParen = js.count { it == '(' }
            val closeParen = js.count { it == ')' }
            if (openParen != closeParen) {
                issues += DiagnosticIssue(
                    LogSeverity.ERROR,
                    "app.js",
                    "Unbalanced JS parentheses: $openParen '(' vs $closeParen ')'."
                )
            }
            if (Regex("\\beval\\s*\\(").containsMatchIn(js)) {
                issues += DiagnosticIssue(
                    LogSeverity.WARNING,
                    "Security",
                    "Avoid eval() in JavaScript due to security risks and CSP incompatibility."
                )
            }
            if (Regex("document\\.write\\s*\\(").containsMatchIn(js)) {
                issues += DiagnosticIssue(
                    LogSeverity.WARNING,
                    "app.js",
                    "document.write() can break rendering; use DOM APIs like appendChild() instead."
                )
            }
            if (!project.jsEnabled) {
                issues += DiagnosticIssue(
                    LogSeverity.WARNING,
                    "Config",
                    "JavaScript code is present, but JS execution is disabled in App Settings."
                )
            }
        }

        // 5. Surface live WebView runtime console errors
        consoleEntries.filter { it.level.equals("ERROR", ignoreCase = true) }.takeLast(5).forEach { entry ->
            issues += DiagnosticIssue(
                LogSeverity.ERROR,
                "Runtime JS",
                entry.message,
                lineHint = "L${entry.lineNumber}"
            )
        }

        val errorCount = issues.count { it.severity == LogSeverity.ERROR }
        val warningCount = issues.count { it.severity == LogSeverity.WARNING }
        val status = when {
            errorCount > 0 -> "failed"
            warningCount > 0 -> "warning"
            else -> "passed"
        }
        val summary = when (status) {
            "failed" -> "Validation failed: $errorCount error(s), $warningCount warning(s)."
            "warning" -> "Ready with $warningCount warning(s) and 0 errors."
            else -> "All checks passed! Ready to export Android Gradle project."
        }
        val logText = buildString {
            appendLine("Nova Builder Static & Manifest Audit")
            appendLine("Project: ${project.name} (${project.packageName})")
            appendLine("Version: ${project.versionName} (${project.versionCode})")
            appendLine("----------------------------------------")
            issues.forEach { issue ->
                val tag = when (issue.severity) {
                    LogSeverity.ERROR -> "[ERROR]"
                    LogSeverity.WARNING -> "[WARN] "
                    LogSeverity.SUCCESS -> "[OK]   "
                    LogSeverity.INFO -> "[INFO] "
                }
                val hint = if (issue.lineHint.isNotBlank()) " (${issue.lineHint})" else ""
                appendLine("$tag ${issue.source}$hint: ${issue.message}")
            }
            appendLine("----------------------------------------")
            appendLine(summary)
        }

        return ValidationReport(
            issues = issues,
            errorCount = errorCount,
            warningCount = warningCount,
            logText = logText,
            summary = summary,
            status = status
        )
    }

    /**
     * Combines HTML, CSS, and JS cleanly for sandboxed WebView preview.
     */
    fun buildPreviewHtml(project: AppProject): String {
        val rawHtml = project.htmlCode.trim().ifEmpty {
            "<!DOCTYPE html><html lang=\"en\"><head><meta charset=\"UTF-8\" /><meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\" /><title>Preview</title></head><body><h2>Start editing index.html</h2></body></html>"
        }
        val viewportMeta = if (!rawHtml.contains("name=\"viewport\"", ignoreCase = true) && !rawHtml.contains("name='viewport'", ignoreCase = true)) {
            "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no\" />"
        } else ""
        val baseReset = "<style>html, body { min-height: 100%; margin: 0; padding: 0; -webkit-tap-highlight-color: transparent; }</style>"
        val cssBlock = if (project.cssCode.isNotBlank()) {
            "$viewportMeta\n$baseReset\n<style>\n${project.cssCode}\n</style>"
        } else {
            "$viewportMeta\n$baseReset"
        }
        val jsBlock = if (project.jsEnabled && project.jsCode.isNotBlank()) {
            "<script>\ntry {\n${project.jsCode}\n} catch (err) { console.error(err.message || err); }\n</script>"
        } else ""

        val hasInlineStyle = rawHtml.contains("<style", ignoreCase = true)
        val withCss = if (hasInlineStyle && rawHtml.contains("<head", ignoreCase = true)) {
            val headCloseIdx = Regex("<head[^>]*>", RegexOption.IGNORE_CASE).find(rawHtml)?.range?.last
            if (headCloseIdx != null) {
                rawHtml.substring(0, headCloseIdx + 1) + "\n$cssBlock\n" + rawHtml.substring(headCloseIdx + 1)
            } else {
                replaceTagLiteral(rawHtml, "</head>", "$cssBlock\n</head>", "<!DOCTYPE html><html><head>$cssBlock</head><body>$rawHtml</body></html>")
            }
        } else {
            replaceTagLiteral(rawHtml, "</head>", "$cssBlock\n</head>", "<!DOCTYPE html><html><head>$cssBlock</head><body>$rawHtml</body></html>")
        }
        return replaceTagLiteral(withCss, "</body>", "$jsBlock\n</body>", "$withCss\n$jsBlock")
    }

    private fun replaceTagLiteral(
        source: String,
        targetTag: String,
        replacement: String,
        fallback: String
    ): String {
        val idx = source.indexOf(targetTag, ignoreCase = true)
        return if (idx >= 0) {
            source.substring(0, idx) + replacement + source.substring(idx + targetTag.length)
        } else {
            fallback
        }
    }
}
