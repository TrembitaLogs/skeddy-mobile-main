package com.skeddy.main.data.remote

import android.content.Context
import androidx.annotation.VisibleForTesting
import com.skeddy.main.BuildConfig
import com.skeddy.main.data.local.TokenManager
import com.skeddy.main.data.remote.models.AuthResponse
import com.skeddy.main.data.remote.models.RefreshRequest
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import okhttp3.Authenticator
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.Route
import javax.inject.Inject
import javax.inject.Singleton

// Automatically refreshes access token when server responds with 401
@Singleton
class TokenRefreshAuthenticator @Inject constructor(
    private val tokenManager: TokenManager,
    private val logoutEventManager: LogoutEventManager,
    @ApplicationContext private val context: Context
) : Authenticator {

    private val mutex = Mutex()
    private val json = Json { ignoreUnknownKeys = true }

    @VisibleForTesting
    internal var refreshBaseUrl: String = BuildConfig.API_BASE_URL

    @VisibleForTesting
    internal val refreshClient by lazy { createRefreshClient() }

    override fun authenticate(route: Route?, response: Response): Request? {
        // Prevent infinite retry loops
        if (response.request.header(RETRY_HEADER) != null) {
            return null
        }

        // Don't refresh token for endpoints that use 401 for password validation
        val path = response.request.url.encodedPath
        if (SKIP_REFRESH_PATHS.any { path.endsWith(it) }) {
            return null
        }

        return runBlocking {
            mutex.withLock {
                val refreshToken = tokenManager.getRefreshToken()
                if (refreshToken == null) {
                    logout()
                    return@runBlocking null
                }

                try {
                    val refreshResponse = refreshTokenSync(refreshToken)
                    refreshResponse.use { resp ->
                        if (resp.isSuccessful) {
                            val body = resp.body?.string()
                                ?: return@runBlocking null
                            val authResponse = json.decodeFromString(
                                AuthResponse.serializer(), body
                            )
                            tokenManager.saveTokens(
                                authResponse.accessToken,
                                authResponse.refreshToken
                            )
                            response.request.newBuilder()
                                .header("Authorization", "Bearer ${authResponse.accessToken}")
                                .header(RETRY_HEADER, "true")
                                .build()
                        } else {
                            logout()
                            null
                        }
                    }
                } catch (_: Exception) {
                    logout()
                    null
                }
            }
        }
    }

    @VisibleForTesting
    internal fun refreshTokenSync(refreshToken: String): Response {
        val requestBody = json.encodeToString(RefreshRequest.serializer(), RefreshRequest(refreshToken))
            .toRequestBody(JSON_MEDIA_TYPE)

        val request = Request.Builder()
            .url("$refreshBaseUrl$REFRESH_ENDPOINT")
            .post(requestBody)
            .build()

        return refreshClient.newCall(request).execute()
    }

    private fun createRefreshClient(): OkHttpClient {
        return OkHttpClient.Builder().build()
    }

    private fun logout() {
        tokenManager.clearTokens()
        logoutEventManager.requestLogout()
    }

    companion object {
        internal const val RETRY_HEADER = "Authorization-Retry"
        internal const val REFRESH_ENDPOINT = "auth/refresh"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private val SKIP_REFRESH_PATHS = listOf(
            "auth/login",
            "auth/reset-password",
            "auth/change-password",
            "auth/account",
        )
    }
}
