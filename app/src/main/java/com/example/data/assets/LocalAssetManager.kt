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
}
