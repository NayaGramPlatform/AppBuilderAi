package com.example.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
private const val KEY_ALIAS = "ng_appbuilder_gh_token_key"
private const val PREFS_NAME = "ng_secure_local_prefs"
private const val KEY_CIPHERTEXT = "gh_pat_ct"
private const val KEY_IV = "gh_pat_iv"
private const val TRANSFORMATION = "AES/GCM/NoPadding"

/**
 * Stores the user's optional GitHub Personal Access Token strictly on-device,
 * encrypted using an Android Keystore AES-256-GCM key. Never logged or synced to Firestore.
 */
class SecureTokenStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null)
        if (existing is SecretKey) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    fun saveGitHubToken(token: String) = saveSecret(KEY_CIPHERTEXT, KEY_IV, token)
    fun getGitHubToken(): String? = getSecret(KEY_CIPHERTEXT, KEY_IV)
    fun clearGitHubToken() = clearSecret(KEY_CIPHERTEXT, KEY_IV)
    fun hasToken(): Boolean = !getGitHubToken().isNullOrBlank()

    fun saveBuildServerUrl(url: String) = saveSecret("build_url_ct", "build_url_iv", url)
    fun getBuildServerUrl(): String? = getSecret("build_url_ct", "build_url_iv")
    fun saveBuildServerToken(token: String) = saveSecret("build_tok_ct", "build_tok_iv", token)
    fun getBuildServerToken(): String? = getSecret("build_tok_ct", "build_tok_iv")
    fun clearBuildServerConfig() {
        clearSecret("build_url_ct", "build_url_iv")
        clearSecret("build_tok_ct", "build_tok_iv")
    }

    fun saveSecret(ctKey: String, ivKey: String, value: String) {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) {
            clearSecret(ctKey, ivKey)
            return
        }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(trimmed.toByteArray(Charsets.UTF_8))
        val iv = cipher.iv
        prefs.edit()
            .putString(ctKey, Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .putString(ivKey, Base64.encodeToString(iv, Base64.NO_WRAP))
            .apply()
    }

    fun getSecret(ctKey: String, ivKey: String): String? {
        val ctEncoded = prefs.getString(ctKey, null) ?: return null
        val ivEncoded = prefs.getString(ivKey, null) ?: return null
        return try {
            val ct = Base64.decode(ctEncoded, Base64.NO_WRAP)
            val iv = Base64.decode(ivEncoded, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(ct), Charsets.UTF_8)
        } catch (_: Exception) {
            clearSecret(ctKey, ivKey)
            null
        }
    }

    fun clearSecret(ctKey: String, ivKey: String) {
        prefs.edit().remove(ctKey).remove(ivKey).apply()
    }
}
