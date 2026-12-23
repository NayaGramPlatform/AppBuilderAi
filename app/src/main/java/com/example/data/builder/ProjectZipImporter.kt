package com.example.data.builder

import com.example.data.model.AppProject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipInputStream

data class ImportedZipAsset(
    val relativePath: String,
    val bytes: ByteArray
)

data class ImportedProjectBundle(
    val project: AppProject,
    val assets: List<ImportedZipAsset>,
    val entryCount: Int,
    val totalBytes: Long,
    val warnings: List<String> = emptyList()
)

/**
 * Safely imports Nova Builder / legacy NG AppBuilder / plain HTML-CSS-JS ZIP archives.
 * Enforces strict zip-slip path confinement, entry count limits, and decompression caps.
 */
object ProjectZipImporter {

    private const val MAX_ENTRIES = 250
    private const val MAX_SINGLE_ENTRY_BYTES = 5L * 1024L * 1024L
    private const val MAX_TOTAL_UNCOMPRESSED_BYTES = 25L * 1024L * 1024L
    private val IGNORED_EXTENSIONS = setOf("jks", "keystore", "p12", "pfx", "pem", "key")

    fun parseZipBytes(zipBytes: ByteArray): Result<ImportedProjectBundle> {
        if (zipBytes.isEmpty()) {
            return Result.failure(IllegalArgumentException("Selected ZIP archive is empty."))
        }
        val warnings = mutableListOf<String>()
        val extracted = linkedMapOf<String, ByteArray>()
        var entryCount = 0
        var totalBytes = 0L

        return try {
            val virtualRoot = File("/virtual_root").canonicalFile
            ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
                while (true) {
                    val entry = zis.nextEntry ?: break
                    if (entry.isDirectory) {
                        zis.closeEntry()
                        continue
                    }
                    entryCount++
                    if (entryCount > MAX_ENTRIES) {
                        return Result.failure(
                            IllegalArgumentException("ZIP contains too many files (limit: $MAX_ENTRIES).")
                        )
                    }

                    val normalized = entry.name.replace('\\', '/').trimStart('/')
                    if (normalized.isBlank() || normalized.split('/').any { it == ".." }) {
                        return Result.failure(
                            SecurityException("Rejected unsafe path inside ZIP: '${entry.name}'.")
                        )
                    }
                    val canonicalTarget = File(virtualRoot, normalized).canonicalFile
                    if (!canonicalTarget.path.startsWith(virtualRoot.path + File.separator)) {
                        return Result.failure(
                            SecurityException("ZIP path escapes project boundary: '${entry.name}'.")
                        )
                    }

                    val ext = normalized.substringAfterLast('.', "").lowercase()
                    if (ext in IGNORED_EXTENSIONS) {
                        warnings += "Skipped sensitive signing file '$normalized' (never imported automatically)."
                        zis.closeEntry()
                        continue
                    }

                    val baos = ByteArrayOutputStream()
                    val buf = ByteArray(8192)
                    var entryBytes = 0L
                    while (true) {
                        val read = zis.read(buf)
                        if (read == -1) break
                        entryBytes += read
                        totalBytes += read
                        if (entryBytes > MAX_SINGLE_ENTRY_BYTES) {
                            return Result.failure(
                                IllegalArgumentException("File '$normalized' exceeds 5 MB limit.")
                            )
                        }
                        if (totalBytes > MAX_TOTAL_UNCOMPRESSED_BYTES) {
                            return Result.failure(
                                IllegalArgumentException("ZIP exceeds 25 MB uncompressed limit.")
                            )
                        }
                        baos.write(buf, 0, read)
                    }
                    extracted[normalized] = baos.toByteArray()
                    zis.closeEntry()
                }
            }

            if (extracted.isEmpty()) {
                return Result.failure(IllegalArgumentException("No readable files were found inside the ZIP."))
            }

            // Strip a single common top-level directory if present (e.g. GitHub repo zip).
            val files = stripCommonRootPrefix(extracted)

            val manifestJson = files["nova-builder.json"]
                ?: files["ng-appbuilder.json"]
            val htmlBytes = files["app/src/main/assets/www/index.html"] ?: files["index.html"]
            val cssBytes = files["app/src/main/assets/www/styles.css"] ?: files["styles.css"]
            val jsBytes = files["app/src/main/assets/www/app.js"] ?: files["app.js"]

            val baseProject = if (manifestJson != null) {
                AndroidProjectExporter.parseProjectJson(String(manifestJson, Charsets.UTF_8))
                    .getOrElse { err ->
                        warnings += "Project metadata warning: ${err.message}; fell back to web files."
                        AppProject(name = "Imported ZIP App", packageName = "com.novabuilder.imported")
                    }
            } else {
                AppProject(name = "Imported ZIP App", packageName = "com.novabuilder.imported")
            }

            val resolvedHtml = if (baseProject.htmlCode.isBlank() && htmlBytes != null) {
                String(htmlBytes, Charsets.UTF_8).take(200_000)
            } else {
                baseProject.htmlCode
            }
            val resolvedCss = if (baseProject.cssCode.isBlank() && cssBytes != null) {
                String(cssBytes, Charsets.UTF_8).take(100_000)
            } else {
                baseProject.cssCode
            }
            val resolvedJs = if (baseProject.jsCode.isBlank() && jsBytes != null) {
                String(jsBytes, Charsets.UTF_8).take(100_000)
            } else {
                baseProject.jsCode
            }

            if (resolvedHtml.isBlank() && resolvedCss.isBlank() && resolvedJs.isBlank()) {
                return Result.failure(
                    IllegalArgumentException("Archive must include nova-builder.json, ng-appbuilder.json, or index.html.")
                )
            }

            val assets = mutableListOf<ImportedZipAsset>()
            files.forEach { (path, bytes) ->
                val webRel = when {
                    path.startsWith("app/src/main/assets/www/") ->
                        path.removePrefix("app/src/main/assets/www/")
                    path.startsWith("assets/") || path.startsWith("pages/") ||
                        path.startsWith("components/") || path.startsWith("css/") ||
                        path.startsWith("js/") -> path
                    else -> null
                }
                if (webRel != null && webRel !in setOf("index.html", "styles.css", "app.js")) {
                    assets += ImportedZipAsset(relativePath = webRel, bytes = bytes)
                }
            }

            val merged = baseProject.copy(
                htmlCode = resolvedHtml,
                cssCode = resolvedCss,
                jsCode = resolvedJs,
                packageName = if (ProjectValidator.isReservedPackage(baseProject.packageName)) {
                    warnings += "Reserved package ID replaced with com.novabuilder.imported."
                    "com.novabuilder.imported"
                } else {
                    baseProject.packageName
                },
                status = "draft",
                iconLabel = baseProject.name.filter { it.isLetterOrDigit() }.uppercase().take(2).ifBlank { "NB" }
            )

            Result.success(
                ImportedProjectBundle(
                    project = merged,
                    assets = assets,
                    entryCount = entryCount,
                    totalBytes = totalBytes,
                    warnings = warnings
                )
            )
        } catch (e: SecurityException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(Exception("Failed to read ZIP archive: ${e.message}"))
        }
    }

    private fun stripCommonRootPrefix(files: Map<String, ByteArray>): Map<String, ByteArray> {
        val paths = files.keys
        if (paths.any { '/' !in it }) return files
        val firstSegments = paths.map { it.substringBefore('/') }.toSet()
        if (firstSegments.size != 1) return files
        val prefix = firstSegments.first() + "/"
        if (prefix in setOf("app/", "assets/", "pages/", "components/", "css/", "js/")) return files
        return files.mapKeys { (k, _) -> k.removePrefix(prefix) }
    }
}
