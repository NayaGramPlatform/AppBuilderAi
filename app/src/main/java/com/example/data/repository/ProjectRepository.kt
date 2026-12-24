package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.AppProject
import com.example.data.model.BuildLog
import com.example.data.model.BuildType
import com.example.data.model.ProjectFramework
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private val HEX_COLOR_REGEX = Regex("^#[0-9a-fA-F]{6}$")
private val ALLOWED_ORIENTATIONS = setOf("portrait", "landscape", "sensor")
private val ALLOWED_DISPLAY_MODES = setOf("standard", "fullscreen", "immersive", "edge_to_edge")
private val ALLOWED_STATUSES = setOf("draft", "validated", "exported")
private val ALLOWED_LOG_STATUSES = setOf("passed", "warning", "failed", "queued", "preparing", "building", "completed", "cancelled")

class ProjectRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Please sign in with Google to access your projects.")
        }
        return uid
    }

    private fun projectsCollection(uid: String) =
        db.collection("users").document(uid).collection("projects")

    private fun sanitizeIconLabel(name: String, explicit: String? = null): String {
        val source = (explicit?.takeIf { it.isNotBlank() } ?: name.trim())
            .filter { it.isLetterOrDigit() }
            .uppercase()
        return when {
            source.length >= 2 -> source.take(2)
            source.length == 1 -> source
            else -> "NG"
        }
    }

    private fun sanitizeHex(hex: String, fallback: String = "#1D4ED8"): String =
        if (HEX_COLOR_REGEX.matches(hex.trim())) hex.trim().uppercase() else fallback

    fun observeProjects(): Flow<List<AppProject>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/projects"
        emitAll(
            projectsCollection(uid)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AppProject::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeBuildLogs(projectId: String): Flow<List<BuildLog>> = flow {
        val uid = requireUserId()
        if (projectId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/projects/$projectId/buildLogs"
        emitAll(
            projectsCollection(uid).document(projectId).collection("buildLogs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BuildLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createProject(project: AppProject): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects"
        return try {
            val uid = requireUserId()
            val docRef = projectsCollection(uid).document()
            docPath = docRef.path

            val safeName = project.name.trim().take(60).ifBlank { "Untitled App" }
            val safePackage = project.packageName.trim().take(100)
                .ifBlank { "com.novabuilder.app" }
            val safeVersionName = project.versionName.trim().take(30).ifBlank { "1.0.0" }
            val safeVersionCode = project.versionCode.coerceIn(1L, 999999L)
            val safeMinSdk = project.minSdk.coerceIn(24L, 35L)
            val safeDisplayMode = project.displayMode.takeIf { it in ALLOWED_DISPLAY_MODES } ?: "standard"
            val safeSigningAlias = project.signingAlias.trim().take(80)
            val safeFramework = ProjectFramework.fromRaw(project.framework).name
            val safeOrientation = project.orientation.takeIf { it in ALLOWED_ORIENTATIONS } ?: "portrait"
            val safeStatus = project.status.takeIf { it in ALLOWED_STATUSES } ?: "draft"

            val safeBranch = project.githubBranch.trim()
                .replace(Regex("[^a-zA-Z0-9._/-]"), "")
                .take(80)
                .ifBlank { "main" }
            val safePermissions = project.requestedPermissions.trim().take(300).ifBlank { "INTERNET" }
            val safeFolders = project.extraFolders.trim().take(300).ifBlank { "assets,pages,components" }

            val payload = mapOf(
                "userId" to uid,
                "name" to safeName,
                "packageName" to safePackage,
                "versionName" to safeVersionName,
                "versionCode" to safeVersionCode,
                "framework" to safeFramework,
                "htmlCode" to project.htmlCode.take(200000),
                "cssCode" to project.cssCode.take(100000),
                "jsCode" to project.jsCode.take(100000),
                "themeColorHex" to sanitizeHex(project.themeColorHex),
                "orientation" to safeOrientation,
                "jsEnabled" to project.jsEnabled,
                "zoomEnabled" to project.zoomEnabled,
                "fullscreenEnabled" to project.fullscreenEnabled,
                "githubRepo" to project.githubRepo.trim().take(120),
                "githubBranch" to safeBranch,
                "splashColorHex" to sanitizeHex(project.splashColorHex, "#0F287A"),
                "secondaryColorHex" to sanitizeHex(project.secondaryColorHex, "#0891B2"),
                "statusBarColorHex" to sanitizeHex(project.statusBarColorHex, "#0F287A"),
                "navBarColorHex" to sanitizeHex(project.navBarColorHex, "#FFFFFF"),
                "minSdk" to safeMinSdk,
                "displayMode" to safeDisplayMode,
                "lightStatusBarIcons" to project.lightStatusBarIcons,
                "signingAlias" to safeSigningAlias,
                "signingConfigured" to project.signingConfigured,
                "visualBlocksJson" to project.visualBlocksJson.take(60000).ifBlank { "[]" },
                "requestedPermissions" to safePermissions,
                "extraFolders" to safeFolders,
                "status" to safeStatus,
                "iconLabel" to sanitizeIconLabel(safeName, project.iconLabel),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProject(project: AppProject): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/${project.id}"
        return try {
            val uid = requireUserId()
            require(project.id.isNotBlank()) { "Project ID cannot be blank" }
            val docRef = projectsCollection(uid).document(project.id)
            docPath = docRef.path

            val safeName = project.name.trim().take(60).ifBlank { "Untitled App" }
            val safePackage = project.packageName.trim().take(100)
                .ifBlank { "com.novabuilder.app" }
            val safeVersionName = project.versionName.trim().take(30).ifBlank { "1.0.0" }
            val safeVersionCode = project.versionCode.coerceIn(1L, 999999L)
            val safeMinSdk = project.minSdk.coerceIn(24L, 35L)
            val safeDisplayMode = project.displayMode.takeIf { it in ALLOWED_DISPLAY_MODES } ?: "standard"
            val safeSigningAlias = project.signingAlias.trim().take(80)
            val safeFramework = ProjectFramework.fromRaw(project.framework).name
            val safeOrientation = project.orientation.takeIf { it in ALLOWED_ORIENTATIONS } ?: "portrait"
            val safeStatus = project.status.takeIf { it in ALLOWED_STATUSES } ?: "draft"
            val safeBranch = project.githubBranch.trim()
                .replace(Regex("[^a-zA-Z0-9._/-]"), "")
                .take(80)
                .ifBlank { "main" }
            val safePermissions = project.requestedPermissions.trim().take(300).ifBlank { "INTERNET" }
            val safeFolders = project.extraFolders.trim().take(300).ifBlank { "assets,pages,components" }

            val updates = mapOf(
                "name" to safeName,
                "packageName" to safePackage,
                "versionName" to safeVersionName,
                "versionCode" to safeVersionCode,
                "framework" to safeFramework,
                "htmlCode" to project.htmlCode.take(200000),
                "cssCode" to project.cssCode.take(100000),
                "jsCode" to project.jsCode.take(100000),
                "themeColorHex" to sanitizeHex(project.themeColorHex),
                "orientation" to safeOrientation,
                "jsEnabled" to project.jsEnabled,
                "zoomEnabled" to project.zoomEnabled,
                "fullscreenEnabled" to project.fullscreenEnabled,
                "githubRepo" to project.githubRepo.trim().take(120),
                "githubBranch" to safeBranch,
                "splashColorHex" to sanitizeHex(project.splashColorHex, "#0F287A"),
                "secondaryColorHex" to sanitizeHex(project.secondaryColorHex, "#0891B2"),
                "statusBarColorHex" to sanitizeHex(project.statusBarColorHex, "#0F287A"),
                "navBarColorHex" to sanitizeHex(project.navBarColorHex, "#FFFFFF"),
                "minSdk" to safeMinSdk,
                "displayMode" to safeDisplayMode,
                "lightStatusBarIcons" to project.lightStatusBarIcons,
                "signingAlias" to safeSigningAlias,
                "signingConfigured" to project.signingConfigured,
                "visualBlocksJson" to project.visualBlocksJson.take(60000).ifBlank { "[]" },
                "requestedPermissions" to safePermissions,
                "extraFolders" to safeFolders,
                "status" to safeStatus,
                "iconLabel" to sanitizeIconLabel(safeName, project.iconLabel),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun duplicateProject(source: AppProject): Result<String> {
        val copyName = "${source.name} Copy".take(60)
        return createProject(
            source.copy(
                id = "",
                name = copyName,
                status = "draft",
                iconLabel = sanitizeIconLabel(copyName),
                createdAt = null,
                updatedAt = null
            )
        )
    }

    suspend fun deleteProject(projectId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID cannot be blank" }
            val docRef = projectsCollection(uid).document(projectId)
            docPath = docRef.path
            // Delete child buildLogs first so no orphaned records remain
            val logs = docRef.collection("buildLogs").limit(100).get().await()
            if (!logs.isEmpty) {
                val batch = db.batch()
                logs.documents.forEach { batch.delete(it.reference) }
                batch.delete(docRef)
                batch.commit().await()
            } else {
                docRef.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addBuildLog(
        projectId: String,
        buildType: BuildType,
        status: String,
        summary: String,
        logText: String,
        errorCount: Int,
        warningCount: Int,
        buildDurationMs: Long = 0L,
        artifactName: String = "",
        jobId: String = ""
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId/buildLogs"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID cannot be blank" }
            val docRef = projectsCollection(uid).document(projectId).collection("buildLogs").document()
            docPath = docRef.path

            val safeStatus = status.takeIf { it in ALLOWED_LOG_STATUSES } ?: "passed"
            val payload = mapOf(
                "userId" to uid,
                "projectId" to projectId,
                "buildType" to buildType.name,
                "status" to safeStatus,
                "summary" to summary.trim().take(300).ifBlank { "Operation completed" },
                "logText" to logText.take(25000),
                "errorCount" to errorCount.coerceIn(0, 1000).toLong(),
                "warningCount" to warningCount.coerceIn(0, 1000).toLong(),
                "buildDurationMs" to buildDurationMs.coerceIn(0L, 3_600_000L),
                "artifactName" to artifactName.trim().take(120),
                "jobId" to jobId.trim().take(80),
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
