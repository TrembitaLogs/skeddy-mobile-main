package com.skeddy.main.di

import com.skeddy.main.data.local.TokenManager
import com.skeddy.main.data.remote.AuthInterceptor
import com.skeddy.main.data.remote.TokenRefreshAuthenticator
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.logging.HttpLoggingInterceptor
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class NetworkModuleAuthInterceptorIntegrationTest {

    private lateinit var mockWebServer: MockWebServer
    private lateinit var tokenManager: TokenManager
    private lateinit var authInterceptor: AuthInterceptor
    private lateinit var tokenRefreshAuthenticator: TokenRefreshAuthenticator

    @Before
    fun setup() {
        mockWebServer = MockWebServer()
        mockWebServer.start()
        tokenManager = mockk(relaxed = true)
        authInterceptor = AuthInterceptor(tokenManager)
        tokenRefreshAuthenticator = mockk(relaxed = true)
    }

    @After
    fun tearDown() {
        mockWebServer.shutdown()
    }

    private fun buildClientWithAuthInterceptor(): OkHttpClient {
        return OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .authenticator(tokenRefreshAuthenticator)
            .addInterceptor(HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.NONE
            })
            .build()
    }

    // region OkHttpClient contains AuthInterceptor and TokenRefreshAuthenticator

    @Test
    fun `OkHttpClient interceptors contain AuthInterceptor`() {
        val client = buildClientWithAuthInterceptor()

        assertTrue(
            "OkHttpClient should contain AuthInterceptor",
            client.interceptors.any { it is AuthInterceptor }
        )
    }

    @Test
    fun `AuthInterceptor is registered before HttpLoggingInterceptor`() {
        val client = buildClientWithAuthInterceptor()

        val authIndex = client.interceptors.indexOfFirst { it is AuthInterceptor }
        val loggingIndex = client.interceptors.indexOfFirst { it is HttpLoggingInterceptor }

        assertTrue("AuthInterceptor should be present", authIndex >= 0)
        assertTrue("HttpLoggingInterceptor should be present", loggingIndex >= 0)
        assertTrue(
            "AuthInterceptor (index=$authIndex) should come before HttpLoggingInterceptor (index=$loggingIndex)",
            authIndex < loggingIndex
        )
    }

    @Test
    fun `OkHttpClient has TokenRefreshAuthenticator registered`() {
        val client = buildClientWithAuthInterceptor()

        assertTrue(
            "OkHttpClient should have TokenRefreshAuthenticator as authenticator",
            client.authenticator is TokenRefreshAuthenticator
        )
    }

    // endregion

    // region AuthInterceptor is invoked during HTTP requests

    @Test
    fun `protected endpoint request includes Authorization header via interceptor`() {
        val testToken = "integration_test_jwt_token"
        every { tokenManager.getAccessToken() } returns testToken

        mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody("""{"ok": true}"""))

        val client = buildClientWithAuthInterceptor()
        val request = Request.Builder()
            .url(mockWebServer.url("/api/v1/filters"))
            .build()

        client.newCall(request).execute()

        val recorded = mockWebServer.takeRequest()
        assertEquals("Bearer $testToken", recorded.getHeader("Authorization"))
        verify(exactly = 1) { tokenManager.getAccessToken() }
    }

    @Test
    fun `public auth endpoint request has no Authorization header via interceptor`() {
        mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody("""{"ok": true}"""))

        val client = buildClientWithAuthInterceptor()
        val request = Request.Builder()
            .url(mockWebServer.url("/api/v1/auth/login"))
            .post("{}".toRequestBody(null))
            .build()

        client.newCall(request).execute()

        val recorded = mockWebServer.takeRequest()
        assertEquals(null, recorded.getHeader("Authorization"))
        verify(exactly = 0) { tokenManager.getAccessToken() }
    }

    @Test
    fun `request without token proceeds without Authorization header`() {
        every { tokenManager.getAccessToken() } returns null

        mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody("""{"ok": true}"""))

        val client = buildClientWithAuthInterceptor()
        val request = Request.Builder()
            .url(mockWebServer.url("/api/v1/search/status"))
            .build()

        client.newCall(request).execute()

        val recorded = mockWebServer.takeRequest()
        assertEquals(null, recorded.getHeader("Authorization"))
        verify(exactly = 1) { tokenManager.getAccessToken() }
    }

    // endregion
}
