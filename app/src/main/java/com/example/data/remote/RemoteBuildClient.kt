package com.example.data.remote

import android.util.Base64
import com.example.data.model.BuildJobStatus
import com.example.data.model.BuildType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URI
import java.util.concurrent.TimeUnit

data class BuildServerHealth(
    val reachable: Boolean,
    val status: String,
    val androidSdkAvailable: Boolean,
    val gradleAvailable: Boolean,
    val queuedJobs: Int,
    val message: String
)

data class RemoteBuildSnapshot(
    val jobId: String,
    val status: BuildJobStatus,
    val progressPercent: Int,
    val durationMs: Long,
    val message: String,
    val logTail: String,
    val artifactName: String,
    val artifactSha256: String,
    val artifactDownloadUrl: String
)

/**
 * HTTPS-enforced HTTP client communicating with a self-hosted backend-build-service
 * instance to submit isolated Android Gradle APK/AAB builds and poll real progress.
 *
 * Lives under `data/remote` (not `data/build`) so sync/ignore filters targeting `build/`
 * directories never exclude this source file.
 */
class RemoteBuildClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .build()
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    fun validateServerUrl(rawUrl: String): Result<String> {
        val trimmed = rawUrl.trim().trimEnd('/')
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Server URL cannot be empty."))
        }
        return runCatching {
            val uri = URI(trimmed)
            val scheme = uri.scheme?.lowercase().orEmpty()
            val host = uri.host?.lowercase().orEmpty().trim('[', ']')
            val isLoopback = host == "localhost" || host == "127.0.0.1" || host == "::1" || host == "10.0.2.2"
            if (host.isBlank()) {
                throw IllegalArgumentException("Invalid server URL host.")
            }
            if (scheme != "https" && !(scheme == "http" && isLoopback)) {
                throw IllegalArgumentException("Only HTTPS remote build server URLs are allowed (HTTP is permitted only for loopback hosts).")
            }
            trimmed
        }
    }

    suspend fun checkHealth(baseUrl: String, bearerToken: String?): Result<BuildServerHealth> =
        withContext(Dispatchers.IO) {
            val cleanUrl = validateServerUrl(baseUrl).getOrElse { return@withContext Result.failure(it) }
            runCatching {
                val requestBuilder = Request.Builder()
                    .url("$cleanUrl/health")
                    .get()
                if (!bearerToken.isNullOrBlank()) {
                    requestBuilder.addHeader("Authorization", "Bearer ${bearerToken.trim()}")
                }
                httpClient.newCall(requestBuilder.build()).execute().use { response ->
                    val bodyStr = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw IllegalStateException("Health check failed (HTTP ${response.code}).")
                    }
                    val json = if (bodyStr.isNotBlank()) JSONObject(bodyStr) else JSONObject()
                    val status = json.optString("status", "ok")
                    val sdkOk = json.optBoolean("androidSdkAvailable", false)
                    val gradleOk = json.optBoolean("gradleAvailable", false)
                    val queued = json.optInt("queuedJobs", 0)
                    val msg = json.optString(
                        "message",
                        if (sdkOk && gradleOk) "Build server is ready."
                        else "Server reachable, but Android SDK or Gradle is missing."
                    )
                    BuildServerHealth(
                        reachable = true,
                        status = status,
                        androidSdkAvailable = sdkOk,
                        gradleAvailable = gradleOk,
                        queuedJobs = queued,
                        message = msg
                    )
                }
            }
        }

    suspend fun submitBuild(
        baseUrl: String,
        bearerToken: String?,
        projectName: String,
        packageName: String,
        buildType: BuildType,
        projectZipBytes: ByteArray
    ): Result<RemoteBuildSnapshot> = withContext(Dispatchers.IO) {
        val cleanUrl = validateServerUrl(baseUrl).getOrElse { return@withContext Result.failure(it) }
        runCatching {
            val target = when (buildType) {
                BuildType.AAB_BUILD, BuildType.AAB_CONFIG -> "aab"
                else -> "apk"
            }
            val payload = JSONObject().apply {
                put("projectName", projectName)
                put("packageName", packageName)
                put("target", target)
                put("archiveBase64", Base64.encodeToString(projectZipBytes, Base64.NO_WRAP))
            }
            val requestBuilder = Request.Builder()
                .url("$cleanUrl/api/builds")
                .post(payload.toString().toRequestBody(jsonMediaType))
            if (!bearerToken.isNullOrBlank()) {
                requestBuilder.addHeader("Authorization", "Bearer ${bearerToken.trim()}")
            }
            httpClient.newCall(requestBuilder.build()).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val serverMsg = runCatching { JSONObject(bodyStr).optString("error") }.getOrNull()
                    throw IllegalStateException(
                        serverMsg?.takeIf { it.isNotBlank() }
                            ?: "Build submission failed (HTTP ${response.code})."
                    )
                }
                parseSnapshot(JSONObject(bodyStr))
            }
        }
    }

    suspend fun fetchBuildStatus(
        baseUrl: String,
        bearerToken: String?,
        jobId: String
    ): Result<RemoteBuildSnapshot> = withContext(Dispatchers.IO) {
        val cleanUrl = validateServerUrl(baseUrl).getOrElse { return@withContext Result.failure(it) }
        if (jobId.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Build job ID is blank."))
        }
        runCatching {
            val requestBuilder = Request.Builder()
                .url("$cleanUrl/api/builds/$jobId")
                .get()
            if (!bearerToken.isNullOrBlank()) {
                requestBuilder.addHeader("Authorization", "Bearer ${bearerToken.trim()}")
            }
            httpClient.newCall(requestBuilder.build()).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException("Status check failed (HTTP ${response.code}).")
                }
                parseSnapshot(JSONObject(bodyStr))
            }
        }
    }

    suspend fun cancelBuild(
        baseUrl: String,
        bearerToken: String?,
        jobId: String
    ): Result<RemoteBuildSnapshot> = withContext(Dispatchers.IO) {
        val cleanUrl = validateServerUrl(baseUrl).getOrElse { return@withContext Result.failure(it) }
        if (jobId.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Build job ID is blank."))
        }
        runCatching {
            val requestBuilder = Request.Builder()
                .url("$cleanUrl/api/builds/$jobId/cancel")
                .post("{}".toRequestBody(jsonMediaType))
            if (!bearerToken.isNullOrBlank()) {
                requestBuilder.addHeader("Authorization", "Bearer ${bearerToken.trim()}")
            }
            httpClient.newCall(requestBuilder.build()).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException("Cancel request failed (HTTP ${response.code}).")
                }
                parseSnapshot(JSONObject(bodyStr))
            }
        }
    }

    private fun parseSnapshot(json: JSONObject): RemoteBuildSnapshot {
        val rawStatus = json.optString("status", "queued")
        val artifact = json.optJSONObject("artifact")
        return RemoteBuildSnapshot(
            jobId = json.optString("jobId", json.optString("id", "")),
            status = BuildJobStatus.fromRaw(rawStatus),
            progressPercent = json.optInt("progressPercent", json.optInt("progress", 0)).coerceIn(0, 100),
            durationMs = json.optLong("durationMs", 0L).coerceAtLeast(0L),
            message = json.optString("message", ""),
            logTail = json.optString("logTail", ""),
            artifactName = artifact?.optString("name", "").orEmpty().ifBlank { json.optString("artifactName", "") },
            artifactSha256 = artifact?.optString("sha256", "").orEmpty().ifBlank { json.optString("artifactSha256", "") },
            artifactDownloadUrl = artifact?.optString("downloadUrl", "").orEmpty().ifBlank { json.optString("artifactDownloadUrl", "") }
        )
    }
}
