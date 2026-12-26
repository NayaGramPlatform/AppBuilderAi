package com.example.data.assets

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.model.LocalAsset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Manages zero-permission picked image/font/web assets safely inside app-private storage,
 * enforcing strict path confinement so user filenames can never escape the project folder.
 */
class LocalAssetManager(private val context: Context) {

    private fun projectAssetsDir(projectId: String): File {
        val safeProject = projectId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "scratch" }
        val baseDir = File(context.filesDir, "ng_assets").canonicalFile
        val dir = File(baseDir, safeProject).canonicalFile
        if (!dir.path.startsWith(baseDir.path + File.separator)) {
            throw SecurityException("Invalid project asset directory")
        }
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun projectIconDir(projectId: String): File {
        val safeProject = projectId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "scratch" }
        val baseDir = File(context.filesDir, "ng_app_icons").canonicalFile
        val dir = File(baseDir, safeProject).canonicalFile
        if (!dir.path.startsWith(baseDir.path + File.separator)) {
            throw SecurityException("Invalid project icon directory")
        }
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getProjectAppIconPath(projectId: String): String? {
        if (projectId.isBlank()) return null
        val dir = projectIconDir(projectId)
        val iconFile = dir.listFiles()
            ?.firstOrNull { it.isFile && it.name.startsWith("app_icon") && it.length() > 0L }
        return iconFile?.absolutePath
    }

    suspend fun saveProjectAppIcon(projectId: String, uri: Uri): Result<File> = withContext(Dispatchers.IO) {
        try {
            val dir = projectIconDir(projectId).canonicalFile
            val rawName = queryDisplayName(uri) ?: "icon.png"
            val ext = rawName.substringAfterLast('.', "png")
                .lowercase()
                .filter { it.isLetterOrDigit() }
                .takeIf { it in setOf("png", "jpg", "jpeg", "webp") }
                ?: "png"
            dir.listFiles()?.filter { it.isFile && it.name.startsWith("app_icon") }?.forEach { it.delete() }
            val target = File(dir, "app_icon.$ext").canonicalFile
            if (!target.path.startsWith(dir.path + File.separator)) {
                return@withContext Result.failure(SecurityException("Unsafe icon path"))
            }
            val input = context.contentResolver.openInputStream(uri)
                ?: return@withContext Result.failure(Exception("Unable to open selected image"))
            input.use { src ->
                target.outputStream().use { dst ->
                    val buffer = ByteArray(8192)
                    var total = 0L
                    val maxBytes = 8L * 1024L * 1024L
                    while (true) {
                        val read = src.read(buffer)
                        if (read == -1) break
                        total += read
                        if (total > maxBytes) {
                            target.delete()
                            return@withContext Result.failure(Exception("Icon exceeds 8 MB limit."))
                        }
                        dst.write(buffer, 0, read)
                    }
                }
            }
            if (target.length() <= 0L) {
                target.delete()
                return@withContext Result.failure(Exception("Selected image appears empty."))
            }
            Result.success(target)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun clearProjectAppIcon(projectId: String) {
        if (projectId.isBlank()) return
        runCatching {
            projectIconDir(projectId).listFiles()
                ?.filter { it.isFile && it.name.startsWith("app_icon") }
                ?.forEach { it.delete() }
        }
    }

    suspend fun listAssets(projectId: String): List<LocalAsset> = withContext(Dispatchers.IO) {
        val dir = projectAssetsDir(projectId)
        dir.listFiles()
            ?.filter { it.isFile }
            ?.sortedBy { it.name.lowercase() }
            ?.map { file ->
                LocalAsset(
                    name = file.name,
                    relativePath = "assets/${file.name}",
                    mimeType = guessMime(file.name),
                    sizeBytes = file.length(),
                    absolutePath = file.absolutePath
                )
            }
            .orEmpty()
    }

    suspend fun importUri(projectId: String, uri: Uri): Result<LocalAsset> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val rawName = queryDisplayName(uri) ?: "asset_${System.currentTimeMillis()}"
            val safeName = rawName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                .trimStart('.')
                .ifBlank { "asset_${System.currentTimeMillis()}" }
            val dir = projectAssetsDir(projectId).canonicalFile
            val target = File(dir, safeName).canonicalFile
            if (!target.path.startsWith(dir.path + File.separator)) {
                return@withContext Result.failure(SecurityException("Unsafe asset file path"))
            }
            val input = resolver.openInputStream(uri)
                ?: return@withContext Result.failure(Exception("Unable to open selected file"))
            input.use { src ->
                target.outputStream().use { dst ->
                    val buffer = ByteArray(8192)
                    var total = 0L
                    val maxBytes = 10L * 1024L * 1024L // 10 MB per asset safety limit
                    while (true) {
                        val read = src.read(buffer)
                        if (read == -1) break
                        total += read
                        if (total > maxBytes) {
                            target.delete()
                            return@withContext Result.failure(Exception("Asset exceeds 10 MB limit."))
                        }
                        dst.write(buffer, 0, read)
                    }
                }
            }
            Result.success(
                LocalAsset(
                    name = target.name,
                    relativePath = "assets/${target.name}",
                    mimeType = resolver.getType(uri) ?: guessMime(target.name),
                    sizeBytes = target.length(),
                    absolutePath = target.absolutePath
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteAsset(projectId: String, fileName: String): Boolean = withContext(Dispatchers.IO) {
        val dir = projectAssetsDir(projectId).canonicalFile
        val target = File(dir, fileName).canonicalFile
        if (!target.path.startsWith(dir.path + File.separator)) return@withContext false
        target.delete()
    }

    suspend fun listProjectFolders(projectId: String): List<String> = withContext(Dispatchers.IO) {
        val dir = projectAssetsDir(projectId)
        val defaultFolders = listOf("assets", "pages", "components", "css", "js")
        defaultFolders.forEach { folder ->
            val sub = File(dir, folder).canonicalFile
            if (sub.path.startsWith(dir.path + File.separator) && !sub.exists()) {
                sub.mkdirs()
            }
        }
        dir.listFiles()
            ?.filter { it.isDirectory }
            ?.map { it.name }
            ?.sorted()
            ?: defaultFolders
    }

    suspend fun createFolder(projectId: String, rawFolderName: String): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val safeName = rawFolderName.trim()
                    .replace(Regex("[^a-zA-Z0-9_-]"), "_")
                    .trim('_')
                    .take(32)
                if (safeName.isBlank()) {
                    return@withContext Result.failure(IllegalArgumentException("Enter a valid folder name."))
                }
                val dir = projectAssetsDir(projectId).canonicalFile
                val target = File(dir, safeName).canonicalFile
                if (!target.path.startsWith(dir.path + File.separator)) {
                    return@withContext Result.failure(SecurityException("Unsafe folder path."))
                }
                target.mkdirs()
                Result.success(safeName)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun createTextFile(
        projectId: String,
        folderName: String,
        rawFileName: String,
        initialContent: String
    ): Result<LocalAsset> = withContext(Dispatchers.IO) {
        try {
            val safeFolder = folderName.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "pages" }
            val safeName = rawFileName.trim().replace(Regex("[^a-zA-Z0-9._-]"), "_")
                .trimStart('.')
                .ifBlank { "file.html" }
            val root = projectAssetsDir(projectId).canonicalFile
            val folderDir = File(root, safeFolder).canonicalFile
            if (!folderDir.path.startsWith(root.path + File.separator)) {
                return@withContext Result.failure(SecurityException("Unsafe folder path."))
            }
            if (!folderDir.exists()) folderDir.mkdirs()
            val target = File(folderDir, safeName).canonicalFile
            if (!target.path.startsWith(folderDir.path + File.separator)) {
                return@withContext Result.failure(SecurityException("Unsafe file path."))
            }
            target.writeText(initialContent.take(100_000), Charsets.UTF_8)
            Result.success(
                LocalAsset(
                    name = "$safeFolder/$safeName",
                    relativePath = "$safeFolder/$safeName",
                    mimeType = guessMime(safeName),
                    sizeBytes = target.length(),
                    absolutePath = target.absolutePath
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun listAllProjectFiles(projectId: String): List<LocalAsset> = withContext(Dispatchers.IO) {
        val root = projectAssetsDir(projectId).canonicalFile
        root.walkTopDown()
            .filter { it.isFile }
            .sortedBy { it.path.lowercase() }
            .map { file ->
                val rel = file.canonicalFile.path.removePrefix(root.path + File.separator)
                LocalAsset(
                    name = rel,
                    relativePath = rel,
                    mimeType = guessMime(file.name),
                    sizeBytes = file.length(),
                    absolutePath = file.absolutePath
                )
            }
            .toList()
    }

    suspend fun deleteRelativePath(projectId: String, relativePath: String): Boolean =
        withContext(Dispatchers.IO) {
            val root = projectAssetsDir(projectId).canonicalFile
            val target = File(root, relativePath).canonicalFile
            if (!target.path.startsWith(root.path + File.separator)) return@withContext false
            target.delete()
        }

    suspend fun renameRelativePath(
        projectId: String,
        relativePath: String,
        rawNewName: String
    ): Result<LocalAsset> = withContext(Dispatchers.IO) {
        try {
            val root = projectAssetsDir(projectId).canonicalFile
            val source = File(root, relativePath).canonicalFile
            if (!source.path.startsWith(root.path + File.separator) || !source.isFile) {
                return@withContext Result.failure(IllegalArgumentException("Source file not found."))
            }
            val safeNewName = rawNewName.trim()
                .replace(Regex("[^a-zA-Z0-9._-]"), "_")
                .trimStart('.')
                .take(64)
            if (safeNewName.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Enter a valid file name."))
            }
            val parent = source.parentFile ?: root
            val dest = File(parent, safeNewName).canonicalFile
            if (!dest.path.startsWith(root.path + File.separator)) {
                return@withContext Result.failure(SecurityException("Unsafe destination path."))
            }
            if (dest.exists()) {
                return@withContext Result.failure(IllegalStateException("A file named '$safeNewName' already exists."))
            }
            if (!source.renameTo(dest)) {
                return@withContext Result.failure(IllegalStateException("Could not rename file."))
            }
            val rel = dest.canonicalFile.path.removePrefix(root.path + File.separator)
            Result.success(
                LocalAsset(
                    name = rel,
                    relativePath = rel,
                    mimeType = guessMime(dest.name),
                    sizeBytes = dest.length(),
                    absolutePath = dest.absolutePath
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun duplicateRelativePath(
        projectId: String,
        relativePath: String
    ): Result<LocalAsset> = withContext(Dispatchers.IO) {
        try {
            val root = projectAssetsDir(projectId).canonicalFile
            val source = File(root, relativePath).canonicalFile
            if (!source.path.startsWith(root.path + File.separator) || !source.isFile) {
                return@withContext Result.failure(IllegalArgumentException("Source file not found."))
            }
            val baseName = source.name.substringBeforeLast('.')
            val ext = source.name.substringAfterLast('.', "")
            val parent = source.parentFile ?: root
            var counter = 1
            var candidate: File
            do {
                val copyName = if (ext.isNotBlank() && source.name.contains('.')) {
                    "${baseName}_copy${if (counter > 1) "_$counter" else ""}.$ext"
                } else {
                    "${baseName}_copy${if (counter > 1) "_$counter" else ""}"
                }
                candidate = File(parent, copyName).canonicalFile
                counter++
            } while (candidate.exists() && counter < 50)
            if (!candidate.path.startsWith(root.path + File.separator)) {
                return@withContext Result.failure(SecurityException("Unsafe duplicate path."))
            }
            source.copyTo(candidate, overwrite = false)
            val rel = candidate.canonicalFile.path.removePrefix(root.path + File.separator)
            Result.success(
                LocalAsset(
                    name = rel,
                    relativePath = rel,
                    mimeType = guessMime(candidate.name),
                    sizeBytes = candidate.length(),
                    absolutePath = candidate.absolutePath
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun readProjectTextFile(projectId: String, relativePath: String): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val root = projectAssetsDir(projectId).canonicalFile
                val target = File(root, relativePath).canonicalFile
                if (!target.path.startsWith(root.path + File.separator) || !target.isFile) {
                    return@withContext Result.failure(IllegalArgumentException("File not found."))
                }
                if (target.length() > 200_000L) {
                    return@withContext Result.failure(IllegalStateException("File exceeds 200 KB editor limit."))
                }
                Result.success(target.readText(Charsets.UTF_8))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun writeProjectTextFile(
        projectId: String,
        relativePath: String,
        content: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val root = projectAssetsDir(projectId).canonicalFile
            val target = File(root, relativePath).canonicalFile
            if (!target.path.startsWith(root.path + File.separator)) {
                return@withContext Result.failure(SecurityException("Unsafe file path."))
            }
            target.parentFile?.mkdirs()
            target.writeText(content.take(200_000), Charsets.UTF_8)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun readTextFromUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            val stream = context.contentResolver.openInputStream(uri)
                ?: return@withContext Result.failure(Exception("Could not read selected file."))
            val bytes = stream.use { it.readBytes() }
            if (bytes.size > 400_000) {
                return@withContext Result.failure(Exception("File is larger than 400 KB."))
            }
            Result.success(String(bytes, Charsets.UTF_8))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun writeTextToUri(uri: Uri, content: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val os = context.contentResolver.openOutputStream(uri)
                ?: return@withContext Result.failure(Exception("Could not open destination file."))
            os.use { it.write(content.toByteArray(Charsets.UTF_8)) }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun readBytesFromUri(uri: Uri, maxBytes: Long = 25L * 1024L * 1024L): Result<ByteArray> =
        withContext(Dispatchers.IO) {
            try {
                val stream = context.contentResolver.openInputStream(uri)
                    ?: return@withContext Result.failure(Exception("Could not open selected file."))
                val out = java.io.ByteArrayOutputStream()
                stream.use { src ->
                    val buf = ByteArray(8192)
                    var total = 0L
                    while (true) {
                        val read = src.read(buf)
                        if (read == -1) break
                        total += read
                        if (total > maxBytes) {
                            return@withContext Result.failure(
                                Exception("Selected file exceeds ${maxBytes / (1024 * 1024)} MB limit.")
                            )
                        }
                        out.write(buf, 0, read)
                    }
                }
                Result.success(out.toByteArray())
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun writeExtractedProjectFile(
        projectId: String,
        relativePath: String,
        bytes: ByteArray
    ): Result<LocalAsset> = withContext(Dispatchers.IO) {
        try {
            val root = projectAssetsDir(projectId).canonicalFile
            val cleanedSegments = relativePath
                .replace('\\', '/')
                .split('/')
                .filter { it.isNotBlank() && it != "." }
            if (cleanedSegments.isEmpty() || cleanedSegments.any { it == ".." }) {
                return@withContext Result.failure(SecurityException("Unsafe archive path: $relativePath"))
            }
            val safePath = cleanedSegments.joinToString("/") { seg ->
                seg.replace(Regex("[^a-zA-Z0-9._-]"), "_").trimStart('.')
                    .ifBlank { "file" }
            }
            val target = File(root, safePath).canonicalFile
            if (!target.path.startsWith(root.path + File.separator)) {
                return@withContext Result.failure(SecurityException("Archive path escaped project directory."))
            }
            target.parentFile?.mkdirs()
            target.writeBytes(bytes)
            val rel = target.canonicalFile.path.removePrefix(root.path + File.separator).replace('\\', '/')
            Result.success(
                LocalAsset(
                    name = rel,
                    relativePath = rel,
                    mimeType = guessMime(target.name),
                    sizeBytes = target.length(),
                    absolutePath = target.absolutePath
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteProjectDirectory(projectId: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val safeProject = projectId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            if (safeProject.isBlank()) return@withContext false
            val baseDir = File(context.filesDir, "ng_assets").canonicalFile
            val dir = File(baseDir, safeProject).canonicalFile
            if (!dir.path.startsWith(baseDir.path + File.separator)) return@withContext false
            if (dir.exists()) dir.deleteRecursively() else true
        } catch (_: Exception) {
            false
        }
    }

    private fun queryDisplayName(uri: Uri): String? =
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }

    private fun guessMime(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "webp" -> "image/webp"
        "svg" -> "image/svg+xml"
        "ttf" -> "font/ttf"
        "woff2" -> "font/woff2"
        "json" -> "application/json"
        "js" -> "application/javascript"
        "css" -> "text/css"
        "html", "htm" -> "text/html"
        else -> "application/octet-stream"
    }

    companion object {
        private val ATTR_REF_REGEX = Regex("""(?:src|href)\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
        private val CSS_URL_REGEX = Regex("""url\(\s*["']?([^"')]+)["']?\s*\)""", RegexOption.IGNORE_CASE)

        /**
         * Scans HTML and CSS for local file references that are missing from project files.
         */
        fun detectBrokenReferences(
            htmlCode: String,
            cssCode: String,
            assets: List<LocalAsset>
        ): List<String> {
            val available = assets.map { it.relativePath.replace('\\', '/').trimStart('/', '.') }.toMutableSet()
            available.addAll(listOf("index.html", "styles.css", "app.js"))
            val refs = buildSet {
                ATTR_REF_REGEX.findAll(htmlCode).forEach { add(it.groupValues[1].trim()) }
                CSS_URL_REGEX.findAll(cssCode).forEach { add(it.groupValues[1].trim()) }
            }
            return refs.filter { ref ->
                val lower = ref.lowercase()
                val isExternalOrSpecial = ref.isBlank() ||
                    lower.startsWith("http://") ||
                    lower.startsWith("https://") ||
                    lower.startsWith("data:") ||
                    lower.startsWith("mailto:") ||
                    lower.startsWith("tel:") ||
                    lower.startsWith("javascript:") ||
                    lower.startsWith("#") ||
                    lower.contains("${'$'}{")
                if (isExternalOrSpecial) {
                    false
                } else {
                    val normalized = ref.substringBefore('?').substringBefore('#')
                        .replace('\\', '/')
                        .removePrefix("./")
                        .trimStart('/')
                    normalized.isNotBlank() && available.none { it.equals(normalized, ignoreCase = true) }
                }
            }.sorted()
        }
    }
}
