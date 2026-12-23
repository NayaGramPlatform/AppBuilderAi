package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.R
import com.example.data.model.AppProject
import com.example.data.model.BuildLog
import com.example.data.model.BuildType
import com.example.data.model.ProjectFramework
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.firebase.isFirebaseAvailable
import com.example.firebase.safeFirebaseAuth
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.util.Date
import java.util.UUID

private val HEX_COLOR_REGEX = Regex("^#[0-9a-fA-F]{6}$")
private val ALLOWED_ORIENTATIONS = setOf("portrait", "landscape", "sensor")
private val ALLOWED_DISPLAY_MODES = setOf("standard", "fullscreen", "immersive", "edge_to_edge")
private val ALLOWED_STATUSES = setOf("draft", "validated", "exported")
private val ALLOWED_LOG_STATUSES = setOf("passed", "warning", "failed", "queued", "preparing", "building", "completed", "cancelled")

private const val LOCAL_PREFS_NAME = "nova_local_studio_prefs"
private const val LOCAL_PROJECTS_KEY = "projects_json"
private const val LOCAL_LOGS_PREFIX = "logs_json_"

class ProjectRepository(
    private val db: FirebaseFirestore?,
    private val authOverride: FirebaseAuth? = null,
    private val localPrefs: SharedPreferences? = null
) {
    constructor(db: FirebaseFirestore) : this(db = db, authOverride = null, localPrefs = null)

    constructor(context: Context) : this(
        db = resolveFirestoreOrNull(context.applicationContext),
        authOverride = safeFirebaseAuth(context.applicationContext),
        localPrefs = context.applicationContext.getSharedPreferences(LOCAL_PREFS_NAME, Context.MODE_PRIVATE)
    )

    companion object {
        fun createLocal(context: Context): ProjectRepository = ProjectRepository(
            db = null,
            authOverride = null,
            localPrefs = context.applicationContext.getSharedPreferences(LOCAL_PREFS_NAME, Context.MODE_PRIVATE)
        )

        private fun resolveFirestoreOrNull(appCtx: Context): FirebaseFirestore? {
            if (!isFirebaseAvailable(appCtx)) return null
            return try {
                FirebaseFirestore.getInstance(appCtx.getString(R.string.firestore_database_id))
            } catch (_: Throwable) {
                null
            }
        }
    }

    private val isLocalMode: Boolean get() = db == null

    private val localProjectsFlow = MutableStateFlow(loadLocalProjects())
    private val localLogsFlows = mutableMapOf<String, MutableStateFlow<List<BuildLog>>>()

    private fun authOrNull(): FirebaseAuth? = authOverride ?: try {
        if (db != null) FirebaseAuth.getInstance() else null
    } catch (_: Throwable) {
        null
    }

    private fun requireUserId(): String {
        if (isLocalMode) return "local_studio"
        val uid = authOrNull()?.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Please sign in with Google to access your projects.")
        }
        return uid
    }

    private fun projectsCollection(uid: String) =
        requireNotNull(db).collection("users").document(uid).collection("projects")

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

    private fun projectToJson(p: AppProject): JSONObject = JSONObject().apply {
        put("id", p.id)
        put("userId", p.userId.ifBlank { "local_studio" })
        put("name", p.name)
        put("packageName", p.packageName)
        put("versionName", p.versionName)
        put("versionCode", p.versionCode)
        put("framework", p.framework)
        put("htmlCode", p.htmlCode)
        put("cssCode", p.cssCode)
        put("jsCode", p.jsCode)
        put("themeColorHex", p.themeColorHex)
        put("orientation", p.orientation)
        put("jsEnabled", p.jsEnabled)
        put("zoomEnabled", p.zoomEnabled)
        put("fullscreenEnabled", p.fullscreenEnabled)
        put("githubRepo", p.githubRepo)
        put("githubBranch", p.githubBranch)
        put("splashColorHex", p.splashColorHex)
        put("secondaryColorHex", p.secondaryColorHex)
        put("statusBarColorHex", p.statusBarColorHex)
        put("navBarColorHex", p.navBarColorHex)
        put("minSdk", p.minSdk)
        put("displayMode", p.displayMode)
        put("lightStatusBarIcons", p.lightStatusBarIcons)
        put("signingAlias", p.signingAlias)
        put("signingConfigured", p.signingConfigured)
        put("visualBlocksJson", p.visualBlocksJson)
        put("requestedPermissions", p.requestedPermissions)
        put("extraFolders", p.extraFolders)
        put("status", p.status)
        put("iconLabel", p.iconLabel)
        put("createdAtMs", p.createdAt?.toDate()?.time ?: System.currentTimeMillis())
        put("updatedAtMs", p.updatedAt?.toDate()?.time ?: System.currentTimeMillis())
    }

    private fun jsonToProject(o: JSONObject): AppProject = AppProject(
        id = o.optString("id", UUID.randomUUID().toString()),
        userId = o.optString("userId", "local_studio"),
        name = o.optString("name", "Untitled App"),
        packageName = o.optString("packageName", "com.novabuilder.app"),
        versionName = o.optString("versionName", "1.0.0"),
        versionCode = o.optLong("versionCode", 1L),
        framework = o.optString("framework", ProjectFramework.HTML_WEB.name),
        htmlCode = o.optString("htmlCode", ""),
        cssCode = o.optString("cssCode", ""),
        jsCode = o.optString("jsCode", ""),
        themeColorHex = o.optString("themeColorHex", "#1D4ED8"),
        orientation = o.optString("orientation", "portrait"),
        jsEnabled = o.optBoolean("jsEnabled", true),
        zoomEnabled = o.optBoolean("zoomEnabled", false),
        fullscreenEnabled = o.optBoolean("fullscreenEnabled", false),
        githubRepo = o.optString("githubRepo", ""),
        githubBranch = o.optString("githubBranch", "main"),
        splashColorHex = o.optString("splashColorHex", "#0F287A"),
        secondaryColorHex = o.optString("secondaryColorHex", "#0891B2"),
        statusBarColorHex = o.optString("statusBarColorHex", "#0F287A"),
        navBarColorHex = o.optString("navBarColorHex", "#FFFFFF"),
        minSdk = o.optLong("minSdk", 24L),
        displayMode = o.optString("displayMode", "standard"),
        lightStatusBarIcons = o.optBoolean("lightStatusBarIcons", false),
        signingAlias = o.optString("signingAlias", ""),
        signingConfigured = o.optBoolean("signingConfigured", false),
        visualBlocksJson = o.optString("visualBlocksJson", "[]"),
        requestedPermissions = o.optString("requestedPermissions", "INTERNET"),
        extraFolders = o.optString("extraFolders", "assets,pages,components"),
        status = o.optString("status", "draft"),
        iconLabel = o.optString("iconLabel", "NB"),
        createdAt = Timestamp(Date(o.optLong("createdAtMs", System.currentTimeMillis()))),
        updatedAt = Timestamp(Date(o.optLong("updatedAtMs", System.currentTimeMillis())))
    )

    private fun loadLocalProjects(): List<AppProject> {
        val raw = localPrefs?.getString(LOCAL_PROJECTS_KEY, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                arr.optJSONObject(idx)?.let { jsonToProject(it) }
            }.sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun saveLocalProjects(list: List<AppProject>) {
        val arr = JSONArray()
        list.forEach { arr.put(projectToJson(it)) }
        localPrefs?.edit()?.putString(LOCAL_PROJECTS_KEY, arr.toString())?.apply()
        localProjectsFlow.value = list.sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
    }

    private fun loadLocalLogs(projectId: String): List<BuildLog> {
        val raw = localPrefs?.getString(LOCAL_LOGS_PREFIX + projectId, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                arr.optJSONObject(idx)?.let { o ->
                    BuildLog(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        userId = "local_studio",
                        projectId = projectId,
                        buildType = o.optString("buildType", BuildType.VALIDATION.name),
                        status = o.optString("status", "passed"),
                        summary = o.optString("summary", "Operation completed"),
                        logText = o.optString("logText", ""),
                        errorCount = o.optLong("errorCount", 0L),
                        warningCount = o.optLong("warningCount", 0L),
                        buildDurationMs = o.optLong("buildDurationMs", 0L),
                        artifactName = o.optString("artifactName", ""),
                        jobId = o.optString("jobId", ""),
                        createdAt = Timestamp(Date(o.optLong("createdAtMs", System.currentTimeMillis())))
                    )
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun localLogsFlowFor(projectId: String): MutableStateFlow<List<BuildLog>> =
        localLogsFlows.getOrPut(projectId) { MutableStateFlow(loadLocalLogs(projectId)) }

    private fun saveLocalLogs(projectId: String, list: List<BuildLog>) {
        val trimmed = list.take(40)
        val arr = JSONArray()
        trimmed.forEach { l ->
            arr.put(JSONObject().apply {
                put("id", l.id)
                put("buildType", l.buildType)
                put("status", l.status)
                put("summary", l.summary)
                put("logText", l.logText)
                put("errorCount", l.errorCount)
                put("warningCount", l.warningCount)
                put("buildDurationMs", l.buildDurationMs)
                put("artifactName", l.artifactName)
                put("jobId", l.jobId)
                put("createdAtMs", l.createdAt?.toDate()?.time ?: System.currentTimeMillis())
            })
        }
        localPrefs?.edit()?.putString(LOCAL_LOGS_PREFIX + projectId, arr.toString())?.apply()
        localLogsFlowFor(projectId).value = trimmed
    }

    fun observeProjects(): Flow<List<AppProject>> {
        if (isLocalMode) return localProjectsFlow
        return flow {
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
                        if (exceptionToLog != null && authOrNull()?.currentUser?.uid == uid) {
                            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                        }
                        throw error
                    }
            )
        }
    }

    fun observeBuildLogs(projectId: String): Flow<List<BuildLog>> {
        if (isLocalMode) return localLogsFlowFor(projectId)
        return flow {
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
                        if (exceptionToLog != null && authOrNull()?.currentUser?.uid == uid) {
                            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                        }
                        throw error
                    }
            )
        }
    }

    suspend fun createProject(project: AppProject): Result<String> {
        val safeName = project.name.trim().take(60).ifBlank { "Untitled App" }
        val safePackage = project.packageName.trim().take(100).ifBlank { "com.novabuilder.app" }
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

        if (isLocalMode) {
            return try {
                val id = "local_${UUID.randomUUID().toString().replace("-", "").take(16)}"
                val now = Timestamp.now()
                val created = project.copy(
                    id = id,
                    userId = "local_studio",
                    name = safeName,
                    packageName = safePackage,
                    versionName = safeVersionName,
                    versionCode = safeVersionCode,
                    framework = safeFramework,
                    htmlCode = project.htmlCode.take(200000),
                    cssCode = project.cssCode.take(100000),
                    jsCode = project.jsCode.take(100000),
                    themeColorHex = sanitizeHex(project.themeColorHex),
                    orientation = safeOrientation,
                    githubRepo = project.githubRepo.trim().take(120),
                    githubBranch = safeBranch,
                    splashColorHex = sanitizeHex(project.splashColorHex, "#0F287A"),
                    secondaryColorHex = sanitizeHex(project.secondaryColorHex, "#0891B2"),
                    statusBarColorHex = sanitizeHex(project.statusBarColorHex, "#0F287A"),
                    navBarColorHex = sanitizeHex(project.navBarColorHex, "#FFFFFF"),
                    minSdk = safeMinSdk,
                    displayMode = safeDisplayMode,
                    signingAlias = safeSigningAlias,
                    visualBlocksJson = project.visualBlocksJson.take(60000).ifBlank { "[]" },
                    requestedPermissions = safePermissions,
                    extraFolders = safeFolders,
                    status = safeStatus,
                    iconLabel = sanitizeIconLabel(safeName, project.iconLabel),
                    createdAt = now,
                    updatedAt = now
                )
                saveLocalProjects(listOf(created) + localProjectsFlow.value)
                Result.success(id)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

        var docPath = "users/${authOrNull()?.currentUser?.uid ?: "unauthenticated"}/projects"
        return try {
            val uid = requireUserId()
            val docRef = projectsCollection(uid).document()
            docPath = docRef.path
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
        val safeName = project.name.trim().take(60).ifBlank { "Untitled App" }
        val safePackage = project.packageName.trim().take(100).ifBlank { "com.novabuilder.app" }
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

        if (isLocalMode) {
            return try {
                require(project.id.isNotBlank()) { "Project ID cannot be blank" }
                val updated = project.copy(
                    userId = "local_studio",
                    name = safeName,
                    packageName = safePackage,
                    versionName = safeVersionName,
                    versionCode = safeVersionCode,
                    framework = safeFramework,
                    htmlCode = project.htmlCode.take(200000),
                    cssCode = project.cssCode.take(100000),
                    jsCode = project.jsCode.take(100000),
                    themeColorHex = sanitizeHex(project.themeColorHex),
                    orientation = safeOrientation,
                    githubRepo = project.githubRepo.trim().take(120),
                    githubBranch = safeBranch,
                    splashColorHex = sanitizeHex(project.splashColorHex, "#0F287A"),
                    secondaryColorHex = sanitizeHex(project.secondaryColorHex, "#0891B2"),
                    statusBarColorHex = sanitizeHex(project.statusBarColorHex, "#0F287A"),
                    navBarColorHex = sanitizeHex(project.navBarColorHex, "#FFFFFF"),
                    minSdk = safeMinSdk,
                    displayMode = safeDisplayMode,
                    signingAlias = safeSigningAlias,
                    visualBlocksJson = project.visualBlocksJson.take(60000).ifBlank { "[]" },
                    requestedPermissions = safePermissions,
                    extraFolders = safeFolders,
                    status = safeStatus,
                    iconLabel = sanitizeIconLabel(safeName, project.iconLabel),
                    updatedAt = Timestamp.now()
                )
                val next = localProjectsFlow.value.map { if (it.id == project.id) updated else it }
                saveLocalProjects(if (next.any { it.id == project.id }) next else listOf(updated) + next)
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

        var docPath = "users/${authOrNull()?.currentUser?.uid ?: "unauthenticated"}/projects/${project.id}"
        return try {
            val uid = requireUserId()
            require(project.id.isNotBlank()) { "Project ID cannot be blank" }
            val docRef = projectsCollection(uid).document(project.id)
            docPath = docRef.path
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
        if (isLocalMode) {
            return try {
                require(projectId.isNotBlank()) { "Project ID cannot be blank" }
                saveLocalProjects(localProjectsFlow.value.filterNot { it.id == projectId })
                localPrefs?.edit()?.remove(LOCAL_LOGS_PREFIX + projectId)?.apply()
                localLogsFlows.remove(projectId)
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
        var docPath = "users/${authOrNull()?.currentUser?.uid ?: "unauthenticated"}/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID cannot be blank" }
            val docRef = projectsCollection(uid).document(projectId)
            docPath = docRef.path
            val logs = docRef.collection("buildLogs").limit(100).get().await()
            if (!logs.isEmpty) {
                val batch = requireNotNull(db).batch()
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
        val safeStatus = status.takeIf { it in ALLOWED_LOG_STATUSES } ?: "passed"
        if (isLocalMode) {
            return try {
                require(projectId.isNotBlank()) { "Project ID cannot be blank" }
                val entry = BuildLog(
                    id = UUID.randomUUID().toString(),
                    userId = "local_studio",
                    projectId = projectId,
                    buildType = buildType.name,
                    status = safeStatus,
                    summary = summary.trim().take(300).ifBlank { "Operation completed" },
                    logText = logText.take(25000),
                    errorCount = errorCount.coerceIn(0, 1000).toLong(),
                    warningCount = warningCount.coerceIn(0, 1000).toLong(),
                    buildDurationMs = buildDurationMs.coerceIn(0L, 3_600_000L),
                    artifactName = artifactName.trim().take(120),
                    jobId = jobId.trim().take(80),
                    createdAt = Timestamp.now()
                )
                saveLocalLogs(projectId, listOf(entry) + localLogsFlowFor(projectId).value)
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
        var docPath = "users/${authOrNull()?.currentUser?.uid ?: "unauthenticated"}/projects/$projectId/buildLogs"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID cannot be blank" }
            val docRef = projectsCollection(uid).document(projectId).collection("buildLogs").document()
            docPath = docRef.path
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
