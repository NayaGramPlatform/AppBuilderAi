package com.example.data.security

import android.content.Context
import java.io.File

data class SigningIdentitySummary(
    val configured: Boolean,
    val alias: String,
    val keystoreSizeBytes: Long
)

/**
 * Stores per-project release signing identities strictly on-device:
 * - Keystore file inside noBackupFilesDir (excluded from cloud backup & Firestore).
 * - Store/key passwords encrypted with Android Keystore AES-256-GCM via SecureTokenStore.
 * Never silently replaces an existing signing identity.
 */
class SigningCredentialStore(context: Context) {

    private val appContext = context.applicationContext
    private val tokenStore = SecureTokenStore(appContext)
    private val prefs = appContext.getSharedPreferences("nova_signing_meta", Context.MODE_PRIVATE)

    private fun sanitizeId(projectId: String): String =
        projectId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "default" }

    private fun signingDir(): File {
        val dir = File(appContext.noBackupFilesDir, "nova_signing").canonicalFile
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun keystoreFile(projectId: String): File {
        val safe = sanitizeId(projectId)
        val dir = signingDir()
        val file = File(dir, "$safe.jks").canonicalFile
        if (!file.path.startsWith(dir.path + File.separator)) {
            throw SecurityException("Invalid signing keystore path.")
        }
        return file
    }

    fun getSummary(projectId: String): SigningIdentitySummary {
        val safe = sanitizeId(projectId)
        val file = keystoreFile(safe)
        val alias = prefs.getString("alias_$safe", "").orEmpty()
        val hasSecrets = !tokenStore.getSecret("ks_sp_ct_$safe", "ks_sp_iv_$safe").isNullOrBlank() &&
            !tokenStore.getSecret("ks_kp_ct_$safe", "ks_kp_iv_$safe").isNullOrBlank()
        val configured = file.exists() && alias.isNotBlank() && hasSecrets
        return SigningIdentitySummary(
            configured = configured,
            alias = alias,
            keystoreSizeBytes = if (file.exists()) file.length() else 0L
        )
    }

    fun hasIdentity(projectId: String): Boolean = getSummary(projectId).configured

    fun saveSigningIdentity(
        projectId: String,
        keystoreBytes: ByteArray,
        alias: String,
        storePassword: String,
        keyPassword: String,
        overwriteConfirmed: Boolean
    ): Result<SigningIdentitySummary> {
        val safe = sanitizeId(projectId)
        val cleanAlias = alias.trim().take(80)
        if (keystoreBytes.isEmpty()) {
            return Result.failure(IllegalArgumentException("Select a valid .jks or .keystore file."))
        }
        if (keystoreBytes.size > 1_048_576) {
            return Result.failure(IllegalArgumentException("Keystore file exceeds 1 MB limit."))
        }
        if (cleanAlias.isBlank()) {
            return Result.failure(IllegalArgumentException("Key alias is required."))
        }
        if (storePassword.length < 6 || keyPassword.length < 6) {
            return Result.failure(IllegalArgumentException("Signing passwords must be at least 6 characters."))
        }

        val existing = getSummary(safe)
        if (existing.configured && !overwriteConfirmed) {
            return Result.failure(
                IllegalStateException(
                    "A signing identity ('${existing.alias}') is already configured. Confirm replacement explicitly before overwriting."
                )
            )
        }

        return try {
            val file = keystoreFile(safe)
            file.writeBytes(keystoreBytes)
            tokenStore.saveSecret("ks_sp_ct_$safe", "ks_sp_iv_$safe", storePassword)
            tokenStore.saveSecret("ks_kp_ct_$safe", "ks_kp_iv_$safe", keyPassword)
            prefs.edit().putString("alias_$safe", cleanAlias).apply()
            Result.success(getSummary(safe))
        } catch (e: Exception) {
            Result.failure(Exception("Could not save signing identity securely: ${e.message}"))
        }
    }

    fun clearSigningIdentity(projectId: String) {
        val safe = sanitizeId(projectId)
        runCatching {
            val file = keystoreFile(safe)
            if (file.exists()) file.delete()
        }
        tokenStore.clearSecret("ks_sp_ct_$safe", "ks_sp_iv_$safe")
        tokenStore.clearSecret("ks_kp_ct_$safe", "ks_kp_iv_$safe")
        prefs.edit().remove("alias_$safe").apply()
    }
}
