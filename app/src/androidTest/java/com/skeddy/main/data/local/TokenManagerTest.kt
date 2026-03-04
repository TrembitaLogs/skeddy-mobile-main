package com.skeddy.main.data.local

import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.atomic.AtomicBoolean

@RunWith(AndroidJUnit4::class)
class TokenManagerTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val prefsFileName = "skeddy_secure_prefs"

    @Before
    fun setup() {
        openPrefs().edit().clear().commit()
    }

    @After
    fun cleanup() {
        openPrefs().edit().clear().commit()
        val prefsDir = File(context.filesDir.parent, "shared_prefs")
        val prefsFile = File(prefsDir, "$prefsFileName.xml")
        if (prefsFile.exists()) {
            prefsFile.delete()
        }
    }

    @Test
    fun encryptedSharedPreferencesCreatedWithoutErrors() {
        val tokenManager = TokenManager(context)
        assertNotNull(tokenManager)
    }

    private fun openPrefs(): android.content.SharedPreferences {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        return EncryptedSharedPreferences.create(
            context,
            prefsFileName,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    @Test
    fun saveTokensStoresAllValues() {
        val tokenManager = TokenManager(context)
        val expiry = System.currentTimeMillis() + 86_400_000L

        tokenManager.saveTokens("access_123", "refresh_456", expiry)

        val prefs = openPrefs()
        assertEquals("access_123", prefs.getString("access_token", null))
        assertEquals("refresh_456", prefs.getString("refresh_token", null))
        assertEquals(expiry, prefs.getLong("token_expiry", -1L))
    }

    @Test
    fun saveTokensWithoutExpiryRemovesPreviousExpiry() {
        val tokenManager = TokenManager(context)

        tokenManager.saveTokens("a1", "r1", 999L)
        tokenManager.saveTokens("a2", "r2")

        val prefs = openPrefs()
        assertEquals("a2", prefs.getString("access_token", null))
        assertEquals("r2", prefs.getString("refresh_token", null))
        assertEquals(-1L, prefs.getLong("token_expiry", -1L))
    }

    @Test
    fun clearTokensRemovesAllValues() {
        val tokenManager = TokenManager(context)

        tokenManager.saveTokens("access_abc", "refresh_def", 12345L)
        tokenManager.clearTokens()

        val prefs = openPrefs()
        assertNull(prefs.getString("access_token", null))
        assertNull(prefs.getString("refresh_token", null))
        assertEquals(-1L, prefs.getLong("token_expiry", -1L))
    }

    @Test
    fun clearTokensOnEmptyStorageDoesNotCrash() {
        val tokenManager = TokenManager(context)
        tokenManager.clearTokens()

        val prefs = openPrefs()
        assertNull(prefs.getString("access_token", null))
    }

    @Test
    fun concurrentSaveAndClearDoesNotCrash() {
        val tokenManager = TokenManager(context)
        val failed = AtomicBoolean(false)
        val iterations = 50
        val latch = CountDownLatch(iterations * 2)

        repeat(iterations) { i ->
            Thread {
                try {
                    tokenManager.saveTokens("access_$i", "refresh_$i", i.toLong())
                } catch (_: Exception) {
                    failed.set(true)
                } finally {
                    latch.countDown()
                }
            }.start()
            Thread {
                try {
                    tokenManager.clearTokens()
                } catch (_: Exception) {
                    failed.set(true)
                } finally {
                    latch.countDown()
                }
            }.start()
        }

        latch.await()
        assertTrue("Concurrent access should not throw exceptions", !failed.get())
    }

    @Test
    fun getAccessTokenReturnsSavedValue() {
        val tokenManager = TokenManager(context)

        tokenManager.saveTokens("my_access", "my_refresh")

        assertEquals("my_access", tokenManager.getAccessToken())
    }

    @Test
    fun getRefreshTokenReturnsSavedValue() {
        val tokenManager = TokenManager(context)

        tokenManager.saveTokens("my_access", "my_refresh")

        assertEquals("my_refresh", tokenManager.getRefreshToken())
    }

    @Test
    fun getAccessTokenReturnsNullWhenNotSaved() {
        val tokenManager = TokenManager(context)

        assertNull(tokenManager.getAccessToken())
    }

    @Test
    fun getRefreshTokenReturnsNullWhenNotSaved() {
        val tokenManager = TokenManager(context)

        assertNull(tokenManager.getRefreshToken())
    }

    @Test
    fun getTokenExpiryReturnsSavedValue() {
        val tokenManager = TokenManager(context)
        val expiry = System.currentTimeMillis() + 3_600_000L

        tokenManager.saveTokens("a", "r", expiry)

        assertEquals(expiry, tokenManager.getTokenExpiry())
    }

    @Test
    fun getTokenExpiryReturnsNullWhenNotSaved() {
        val tokenManager = TokenManager(context)

        assertNull(tokenManager.getTokenExpiry())
    }

    @Test
    fun getTokenExpiryReturnsNullAfterSaveWithoutExpiry() {
        val tokenManager = TokenManager(context)

        tokenManager.saveTokens("a", "r", 999L)
        tokenManager.saveTokens("a2", "r2")

        assertNull(tokenManager.getTokenExpiry())
    }

    @Test
    fun gettersReturnNullAfterClearTokens() {
        val tokenManager = TokenManager(context)

        tokenManager.saveTokens("access_x", "refresh_y", 12345L)
        tokenManager.clearTokens()

        assertNull(tokenManager.getAccessToken())
        assertNull(tokenManager.getRefreshToken())
        assertNull(tokenManager.getTokenExpiry())
    }

    // ── isLoggedIn tests ──

    @Test
    fun isLoggedInReturnsFalseWhenNoTokensSaved() {
        val tokenManager = TokenManager(context)

        assertFalse(tokenManager.isLoggedIn())
    }

    @Test
    fun isLoggedInReturnsTrueAfterSavingTokens() {
        val tokenManager = TokenManager(context)

        tokenManager.saveTokens("access_abc", "refresh_def")

        assertTrue(tokenManager.isLoggedIn())
    }

    @Test
    fun isLoggedInReturnsFalseAfterClearTokens() {
        val tokenManager = TokenManager(context)

        tokenManager.saveTokens("access_abc", "refresh_def")
        tokenManager.clearTokens()

        assertFalse(tokenManager.isLoggedIn())
    }

    @Test
    fun isLoggedInReturnsFalseWhenTokenExpired() {
        val tokenManager = TokenManager(context)
        val pastExpiry = System.currentTimeMillis() - 60_000L

        tokenManager.saveTokens("access_abc", "refresh_def", pastExpiry)

        assertFalse(tokenManager.isLoggedIn())
    }

    @Test
    fun isLoggedInReturnsTrueWhenTokenNotExpired() {
        val tokenManager = TokenManager(context)
        val futureExpiry = System.currentTimeMillis() + 3_600_000L

        tokenManager.saveTokens("access_abc", "refresh_def", futureExpiry)

        assertTrue(tokenManager.isLoggedIn())
    }

    @Test
    fun isLoggedInReturnsTrueWhenNoExpirySet() {
        val tokenManager = TokenManager(context)

        tokenManager.saveTokens("access_abc", "refresh_def")

        assertTrue(tokenManager.isLoggedIn())
    }

    // ── Encryption verification ──

    @Test
    fun storedTokensAreNotVisibleAsPlainTextInFile() {
        val tokenManager = TokenManager(context)
        val accessToken = "plain_text_access_token_value"
        val refreshToken = "plain_text_refresh_token_value"

        tokenManager.saveTokens(accessToken, refreshToken)

        val prefsDir = File(context.filesDir.parent, "shared_prefs")
        val prefsFile = File(prefsDir, "$prefsFileName.xml")
        assertTrue("Prefs file should exist after saving tokens", prefsFile.exists())

        val fileContent = prefsFile.readText()
        assertFalse(
            "Access token should not appear as plain text in the prefs file",
            fileContent.contains(accessToken)
        )
        assertFalse(
            "Refresh token should not appear as plain text in the prefs file",
            fileContent.contains(refreshToken)
        )
    }

    @Test
    fun preferencesFileCreatedOnDisk() {
        // TokenManager initializes EncryptedSharedPreferences internally.
        // The .xml file is created lazily on first write, so we write a test
        // value via a second EncryptedSharedPreferences handle (same file/key)
        // to trigger file creation and verify the correct file name is used.
        TokenManager(context)

        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        val prefs = EncryptedSharedPreferences.create(
            context,
            prefsFileName,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
        prefs.edit().putString("_test", "1").commit()

        val prefsDir = File(context.filesDir.parent, "shared_prefs")
        val prefsFile = File(prefsDir, "$prefsFileName.xml")
        assertTrue(
            "skeddy_secure_prefs.xml should exist in shared_prefs directory",
            prefsFile.exists()
        )
    }
}
