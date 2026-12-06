package com.omnichat.app.integration.telegram

import android.content.Context
import android.util.Log
import com.omnichat.app.BuildConfig
import com.omnichat.app.security.KeystoreCryptoManager

data class TelegramApiCredentials(
    val apiId: Int,
    val apiHash: String,
    val fromBuildSecrets: Boolean,
    val loadError: String? = null
) {
    val isValid: Boolean
        get() = apiId > 0 && apiHash.isNotBlank()
}

/**
 * Loads Telegram api_id / api_hash either from ignored local `secrets.properties`
 * (via BuildConfig) or from runtime user entry encrypted with Android Keystore.
 *
 * Credentials are never hardcoded or logged.
 */
class TelegramCredentialsStore(
    context: Context,
    private val crypto: KeystoreCryptoManager = KeystoreCryptoManager()
) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /**
     * Fast non-blocking check avoiding Keystore IPC on cold UI startup.
     */
    fun hasStoredCredentialsHint(): Boolean {
        if (BuildConfig.TELEGRAM_API_ID > 0 && BuildConfig.TELEGRAM_API_HASH.trim().isNotEmpty()) {
            return true
        }
        return prefs.getInt(KEY_API_ID, 0) > 0 && !prefs.getString(KEY_API_HASH_ENC, null).isNullOrBlank()
    }

    fun loadCredentials(): TelegramApiCredentials {
        val buildApiId = BuildConfig.TELEGRAM_API_ID
        val buildApiHash = BuildConfig.TELEGRAM_API_HASH.trim()
        if (buildApiId > 0 && buildApiHash.isNotEmpty()) {
            return TelegramApiCredentials(
                apiId = buildApiId,
                apiHash = buildApiHash,
                fromBuildSecrets = true
            )
        }

        val savedId = prefs.getInt(KEY_API_ID, 0)
        val encryptedHash = prefs.getString(KEY_API_HASH_ENC, null)
        var loadError: String? = null
        val decryptedHash = if (!encryptedHash.isNullOrBlank()) {
            runCatching { crypto.decrypt(encryptedHash) }
                .onFailure { err ->
                    Log.w("TelegramCredentialsStore", "Failed to decrypt stored API hash", err)
                    loadError = "Stored Telegram credentials could not be decrypted by Android Keystore. Please re-enter them."
                }
                .getOrDefault("")
        } else {
            ""
        }
        return TelegramApiCredentials(
            apiId = savedId,
            apiHash = decryptedHash,
            fromBuildSecrets = false,
            loadError = loadError
        )
    }

    fun saveRuntimeCredentials(apiId: Int, apiHash: String) {
        val cleanHash = apiHash.trim()
        require(apiId > 0) { "API ID must be a positive number." }
        require(cleanHash.isNotEmpty()) { "API Hash cannot be blank." }

        val encryptedHash = crypto.encrypt(cleanHash)
        prefs.edit()
            .putInt(KEY_API_ID, apiId)
            .putString(KEY_API_HASH_ENC, encryptedHash)
            .apply()
    }

    fun clearRuntimeCredentials(deleteKeystoreKey: Boolean = false) {
        prefs.edit()
            .remove(KEY_API_ID)
            .remove(KEY_API_HASH_ENC)
            .apply()
        if (deleteKeystoreKey) {
            crypto.deleteKey()
        }
    }

    companion object {
        private const val PREFS_NAME = "omnichat_telegram_secrets"
        private const val KEY_API_ID = "tg_api_id"
        private const val KEY_API_HASH_ENC = "tg_api_hash_enc"
    }
}
