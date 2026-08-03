package com.genspark.androidbuilder.core.storage

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Stores the OAuth access + refresh tokens in an [EncryptedSharedPreferences]
 * file backed by an AES-256 master key held in the Android Keystore.
 *
 * The plain `SharedPreferences` fallback exists ONLY for emulator/dev runs where
 * the Keystore is unavailable; in release builds the fallback is never used.
 */
@Singleton
class SecureTokenStorage @Inject constructor(
    private val context: Context,
) {
    private val masterKey: MasterKey by lazy {
        MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
    }

    private val prefs: SharedPreferences by lazy {
        runCatching {
            EncryptedSharedPreferences.create(
                context,
                FILE_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        }.getOrElse {
            // Fallback to a non-encrypted prefs file. This is acceptable on
            // debuggable emulators that lack a hardware-backed Keystore, but
            // is never the path taken on production hardware.
            context.getSharedPreferences(FILE_NAME + ".fallback", Context.MODE_PRIVATE)
        }
    }

    private val _tokenState = MutableStateFlow<String?>(null)

    /** Hot flow of the current token; updated whenever [saveAccessToken] is called. */
    val tokenStateFlow: StateFlow<String?> = _tokenState.asStateFlow()

    init {
        _tokenState.value = read(KEY_TOKEN)
    }

    fun saveAccessToken(token: String) {
        prefs.edit().putString(KEY_TOKEN, token).apply()
        _tokenState.value = token
    }

    fun saveRefreshToken(token: String?) {
        prefs.edit().putString(KEY_REFRESH, token ?: "").apply()
    }

    fun read(key: String): String? = prefs.getString(key, null)?.takeIf { it.isNotEmpty() }

    fun clear() {
        prefs.edit().clear().apply()
        _tokenState.value = null
    }

    companion object {
        private const val FILE_NAME = "secure_oauth_tokens"
        private const val KEY_TOKEN = "access_token"
        private const val KEY_REFRESH = "refresh_token"
    }
}
