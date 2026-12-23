package com.example.data.build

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
 * Real HTTP client for the Nova Builder backend build service (/backend-build-service).
 * Never fakes APK/AAB builds when no server is configured or reachable.
 */
class RemoteBuildClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()
) {

    fun validateServerUrl(rawUrl: String): Result<String> {
        val trimmed = rawUrl.trim().trimEnd('/')
        if (trimmed.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter a build server HTTPS URL."))
        }
        return try {
            val uri = URI(trimmed)
            val scheme = uri.scheme?.lowercase().orEmpty()
            val host = uri.host?.lowercase().orEmpty()
            val isLoopback = host == "127.0.0.1" || host == "localhost" || host == "10.0.2.2"
            when {
                host.isBlank() -> Result.failure(IllegalArgumentException("Invalid server URL."))
                scheme == "https" -> Result.success(trimmed)
                scheme == "http" && isLoopback -> Result.success(trimmed)
                else -> Result.failure(
                    IllegalArgumentException("Build server URL must use HTTPS (http:// is allowed only for loopback testing).")
                )
            }
        } catch (_: Exception) {
            Result.failure(IllegalArgumentException("Invalid server URL format."))
        }
    }

    suspend fun checkHealth(baseUrl: String, bearerToken: String?): Result<BuildServerHealth> =
        withContext(Dispatchers.IO) {
            val cleanUrl = validateServerUrl(baseUrl).getOrElse { return@withContext Result.failure(it) }
            try {
                val reqBuilder = Request.Builder().url("$cleanUrl/health").get()
                if (!bearerToken.isNullOrBlank()) {
                    reqBuilder.header("Authorization", "Bearer ${bearerToken.trim()}")
                }
                httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        return@withContext Result.failure(
                            Exception("Build server returned HTTP ${resp.code}.")
                        )
                    }
                    val obj = JSONObject(body)
                    Result.success(
                        BuildServerHealth(
                            reachable = true,
                            status = obj.optString("status", "ok"),
                            androidSdkAvailable = obj.optBoolean("androidSdkAvailable", false),
                            gradleAvailable = obj.optBoolean("gradleAvailable", false),
                            queuedJobs = obj.optInt("queuedJobs", 0),
                            message = obj.optString("message", "Server connected.")
                        )
                    )
                }
            } catch (e: Exception) {
                Result.failure(Exception("Cannot reach build server: ${e.message}"))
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
        val target = if (buildType == BuildType.AAB_BUILD) "aab" else "apk"
        try {
            val payload = JSONObject().apply {
                put("projectName", projectName)
                put("packageName", packageName)
                put("target", target)
                put("archiveBase64", Base64.encodeToString(projectZipBytes, Base64.NO_WRAP))
            }.toString()

            val reqBuilder = Request.Builder()
                .url("$cleanUrl/v1/builds")
                .post(payload.toRequestBody(JSON_MEDIA_TYPE))
            if (!bearerToken.isNullOrBlank()) {
                reqBuilder.header("Authorization", "Bearer ${bearerToken.trim()}")
            }
            httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val errMsg = runCatching { JSONObject(body).optString("error") }
                        .getOrNull().takeUnless { it.isNullOrBlank() }
                        ?: "Build submission failed (HTTP ${resp.code})."
                    return@withContext Result.failure(Exception(errMsg))
                }
                Result.success(parseSnapshot(cleanUrl, JSONObject(body)))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Failed to submit remote build: ${e.message}"))
        }
    }

    suspend fun fetchBuildStatus(
        baseUrl: String,
        bearerToken: String?,
        jobId: String
    ): Result<RemoteBuildSnapshot> = withContext(Dispatchers.IO) {
        val cleanUrl = validateServerUrl(baseUrl).getOrElse { return@withContext Result.failure(it) }
        try {
            val reqBuilder = Request.Builder().url("$cleanUrl/v1/builds/$jobId").get()
            if (!bearerToken.isNullOrBlank()) {
                reqBuilder.header("Authorization", "Bearer ${bearerToken.trim()}")
            }
            httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(Exception("Status check failed (HTTP ${resp.code})."))
                }
                Result.success(parseSnapshot(cleanUrl, JSONObject(body)))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Failed to poll build status: ${e.message}"))
        }
    }

    suspend fun cancelBuild(
        baseUrl: String,
        bearerToken: String?,
        jobId: String
    ): Result<RemoteBuildSnapshot> = withContext(Dispatchers.IO) {
        val cleanUrl = validateServerUrl(baseUrl).getOrElse { return@withContext Result.failure(it) }
        try {
            val reqBuilder = Request.Builder()
                .url("$cleanUrl/v1/builds/$jobId/cancel")
                .post("{}".toRequestBody(JSON_MEDIA_TYPE))
            if (!bearerToken.isNullOrBlank()) {
                reqBuilder.header("Authorization", "Bearer ${bearerToken.trim()}")
            }
            httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(Exception("Cancel failed (HTTP ${resp.code})."))
                }
                Result.success(parseSnapshot(cleanUrl, JSONObject(body)))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Failed to cancel remote build: ${e.message}"))
        }
    }

    private fun parseSnapshot(cleanUrl: String, obj: JSONObject): RemoteBuildSnapshot {
        val id = obj.optString("id", obj.optString("jobId", ""))
        val artifactUrl = obj.optString("artifactPath", "").takeIf { it.startsWith("/") }
            ?.let { "$cleanUrl$it" }
            ?: obj.optString("artifactDownloadUrl", "")
        return RemoteBuildSnapshot(
            jobId = id,
            status = BuildJobStatus.fromRaw(obj.optString("status", "failed")),
            progressPercent = obj.optInt("progress", 0).coerceIn(0, 100),
            durationMs = obj.optLong("durationMs", 0L).coerceAtLeast(0L),
            message = obj.optString("message", obj.optString("error", "")),
            logTail = obj.optString("logTail", ""),
            artifactName = obj.optString("artifactName", ""),
            artifactSha256 = obj.optString("artifactSha256", ""),
            artifactDownloadUrl = artifactUrl
        )
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
