package com.skeddy.main.data.local

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException
import javax.inject.Inject
import javax.inject.Singleton

// Manages secure storage of JWT access and refresh tokens
@Singleton
class TokenManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val masterKey: MasterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val sharedPreferences: SharedPreferences = createEncryptedPreferences()

    private fun createEncryptedPreferences(): SharedPreferences {
        return try {
            createPreferences()
        } catch (e: GeneralSecurityException) {
            Log.e(TAG, "Failed to create EncryptedSharedPreferences, clearing and retrying", e)
            deletePreferencesFile()
            createPreferences()
        } catch (e: IOException) {
            Log.e(TAG, "Failed to create EncryptedSharedPreferences, clearing and retrying", e)
            deletePreferencesFile()
            createPreferences()
        }
    }

    private fun createPreferences(): SharedPreferences {
        return EncryptedSharedPreferences.create(
            context,
            PREFS_FILE_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    private fun deletePreferencesFile() {
        val prefsDir = File(context.filesDir.parent, "shared_prefs")
        val prefsFile = File(prefsDir, "$PREFS_FILE_NAME.xml")
        if (prefsFile.exists()) {
            prefsFile.delete()
        }
    }

    @Synchronized
    fun saveTokens(accessToken: String, refreshToken: String, expiryTime: Long? = null) {
        sharedPreferences.edit()
            .putString(KEY_ACCESS_TOKEN, accessToken)
            .putString(KEY_REFRESH_TOKEN, refreshToken)
            .apply {
                if (expiryTime != null) {
                    putLong(KEY_TOKEN_EXPIRY, expiryTime)
                } else {
                    remove(KEY_TOKEN_EXPIRY)
                }
            }
            .apply()
    }

    @Synchronized
    fun getAccessToken(): String? {
        return sharedPreferences.getString(KEY_ACCESS_TOKEN, null)
    }

    @Synchronized
    fun getRefreshToken(): String? {
        return sharedPreferences.getString(KEY_REFRESH_TOKEN, null)
    }

    @Synchronized
    fun getTokenExpiry(): Long? {
        val expiry = sharedPreferences.getLong(KEY_TOKEN_EXPIRY, -1L)
        return if (expiry == -1L) null else expiry
    }

    @Synchronized
    fun isLoggedIn(): Boolean {
        val token = sharedPreferences.getString(KEY_ACCESS_TOKEN, null)
        if (token.isNullOrEmpty()) return false

        val expiry = sharedPreferences.getLong(KEY_TOKEN_EXPIRY, -1L)
        if (expiry != -1L && expiry < System.currentTimeMillis()) return false

        return true
    }

    @Synchronized
    fun clearTokens() {
        sharedPreferences.edit()
            .remove(KEY_ACCESS_TOKEN)
            .remove(KEY_REFRESH_TOKEN)
            .remove(KEY_TOKEN_EXPIRY)
            .apply()
    }

    companion object {
        private const val TAG = "TokenManager"
        private const val PREFS_FILE_NAME = "skeddy_secure_prefs"
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_TOKEN_EXPIRY = "token_expiry"
    }
}
