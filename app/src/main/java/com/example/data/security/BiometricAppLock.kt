package com.example.data.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Biometric-gated app lock. The encrypted verifier is unusable without a fresh
 * strong-biometric authentication because the AES key requires per-use auth.
 */
class BiometricAppLock(private val activity: FragmentActivity) {
    private val preferences = activity.getSharedPreferences(PREFS_NAME, 0)
    private val keyStore: KeyStore
        get() = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }

    fun canAuthenticate(): Boolean =
        BiometricManager.from(activity).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
            BiometricManager.BIOMETRIC_SUCCESS

    fun isConfigured(): Boolean =
        preferences.contains(KEY_IV) && preferences.contains(KEY_CIPHERTEXT)

    fun createSetupCipher(): Cipher {
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        val secretKey = existing ?: generateKey()
        return Cipher.getInstance(TRANSFORMATION).apply {
            init(Cipher.ENCRYPT_MODE, secretKey)
        }
    }

    fun createUnlockCipher(): Cipher {
        val iv = preferences.getString(KEY_IV, null)
            ?.let { Base64.decode(it, Base64.NO_WRAP) }
            ?: error("Biometric lock data is missing. Disable and set up the lock again.")
        val secretKey = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
            ?: error("Secure key is missing. Set up biometric lock again.")
        return Cipher.getInstance(TRANSFORMATION).apply {
            init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
        }
    }

    fun saveSetup(cipher: Cipher) {
        val encrypted = cipher.doFinal(VERIFIER)
        preferences.edit()
            .putString(KEY_IV, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .putString(KEY_CIPHERTEXT, Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .apply()
    }

    fun verifyUnlock(cipher: Cipher): Boolean {
        val encrypted = preferences.getString(KEY_CIPHERTEXT, null)
            ?.let { Base64.decode(it, Base64.NO_WRAP) }
            ?: return false
        return cipher.doFinal(encrypted).contentEquals(VERIFIER)
    }

    fun disable() {
        preferences.edit().remove(KEY_IV).remove(KEY_CIPHERTEXT).apply()
        keyStore.deleteEntry(KEY_ALIAS)
    }

    fun authenticate(
        cipher: Cipher,
        title: String,
        subtitle: String,
        onSuccess: (Cipher) -> Unit,
        onFailure: (String) -> Unit,
        onCancelled: () -> Unit = {}
    ) {
        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    val authenticatedCipher = result.cryptoObject?.cipher
                    if (authenticatedCipher == null) {
                        onFailure("Secure biometric session was not returned. Please try again.")
                    } else {
                        onSuccess(authenticatedCipher)
                    }
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                        errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                        errorCode == BiometricPrompt.ERROR_CANCELED
                    ) {
                        onCancelled()
                    } else {
                        onFailure(errString.toString())
                    }
                }
            }
        )
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setDescription("Your biometric is used to unlock a hardware-backed encrypted app key.")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .setNegativeButtonText("Cancel")
            .build()
        prompt.authenticate(promptInfo, BiometricPrompt.CryptoObject(cipher))
    }

    private fun generateKey(): SecretKey {
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
        val builder = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setUserAuthenticationRequired(true)
            .setInvalidatedByBiometricEnrollment(false)

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            builder.setUserAuthenticationParameters(
                0,
                KeyProperties.AUTH_BIOMETRIC_STRONG
            )
        } else {
            @Suppress("DEPRECATION")
            builder.setUserAuthenticationValidityDurationSeconds(-1)
        }
        generator.init(builder.build())
        return generator.generateKey()
    }

    companion object {
        private const val ANDROID_KEY_STORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "nova_builder_biometric_lock_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val PREFS_NAME = "nova_builder_biometric_lock"
        private const val KEY_IV = "encrypted_verifier_iv"
        private const val KEY_CIPHERTEXT = "encrypted_verifier"
        private val VERIFIER = "NOVA_BUILDER_APP_LOCK_V1".toByteArray(Charsets.UTF_8)
        @Volatile private var suppressLockUntilMs: Long = 0L

        fun suppressLockTemporarily(durationMs: Long = 120_000L) {
            suppressLockUntilMs = android.os.SystemClock.elapsedRealtime() + durationMs
        }

        fun isLockSuppressed(): Boolean =
            android.os.SystemClock.elapsedRealtime() < suppressLockUntilMs

        fun clearLockSuppression() {
            suppressLockUntilMs = 0L
        }
    }
}
