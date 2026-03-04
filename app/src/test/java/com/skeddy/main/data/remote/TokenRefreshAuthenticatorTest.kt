package com.skeddy.main.data.remote

import android.content.Context
import com.skeddy.main.data.local.TokenManager
import io.mockk.every
import io.mockk.mockk
import io.mockk.spyk
import io.mockk.verify
import okhttp3.Authenticator
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

class TokenRefreshAuthenticatorTest {

    private lateinit var tokenManager: TokenManager
    private lateinit var logoutEventManager: LogoutEventManager
    private lateinit var context: Context
    private lateinit var authenticator: TokenRefreshAuthenticator

    @Before
    fun setup() {
        tokenManager = mockk(relaxed = true)
        logoutEventManager = mockk(relaxed = true)
        context = mockk(relaxed = true)
        authenticator = TokenRefreshAuthenticator(tokenManager, logoutEventManager, context)
    }

    private fun build401Response(request: Request): Response {
        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(401)
            .message("Unauthorized")
            .body("".toResponseBody(null))
            .build()
    }

    private fun buildRequest(path: String = "/filters"): Request {
        return Request.Builder()
            .url("https://api.skeddy.net/api/v1$path")
            .build()
    }

    private val validRefreshResponseBody =
        """{"user_id":"uid","access_token":"new_at","refresh_token":"new_rt"}"""

    // region Retry prevention

    @Test
    fun `authenticate returns null when Authorization-Retry header is present`() {
        val request = Request.Builder()
            .url("https://api.skeddy.net/api/v1/filters")
            .header(TokenRefreshAuthenticator.RETRY_HEADER, "true")
            .build()
        val response = build401Response(request)

        val result = authenticator.authenticate(null, response)

        assertNull(result)
    }

    @Test
    fun `authenticate skips token refresh when retry header is present`() {
        val request = Request.Builder()
            .url("https://api.skeddy.net/api/v1/search/status")
            .header(TokenRefreshAuthenticator.RETRY_HEADER, "true")
            .build()
        val response = build401Response(request)

        authenticator.authenticate(null, response)

        verify(exactly = 0) { tokenManager.getRefreshToken() }
    }

    // endregion

    // region Null refresh token handling

    @Test
    fun `authenticate returns null when refresh token is null`() {
        every { tokenManager.getRefreshToken() } returns null

        val result = authenticator.authenticate(null, build401Response(buildRequest()))

        assertNull(result)
    }

    @Test
    fun `authenticate calls logout when refresh token is null`() {
        every { tokenManager.getRefreshToken() } returns null

        authenticator.authenticate(null, build401Response(buildRequest()))

        verify(exactly = 1) { tokenManager.clearTokens() }
    }

    @Test
    fun `authenticate retrieves refresh token from token manager`() {
        every { tokenManager.getRefreshToken() } returns null

        authenticator.authenticate(null, build401Response(buildRequest()))

        verify(exactly = 1) { tokenManager.getRefreshToken() }
    }

    // endregion

    // region Refresh HTTP call

    @Test
    fun `refreshTokenSync sends POST request with correct refresh token in body`() {
        val mockWebServer = MockWebServer()
        mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody(validRefreshResponseBody))
        mockWebServer.start()

        try {
            authenticator.refreshBaseUrl = mockWebServer.url("/").toString()

            val response = authenticator.refreshTokenSync("test_refresh_token_123")
            response.close()

            val recordedRequest = mockWebServer.takeRequest()
            assertEquals("POST", recordedRequest.method)
            assertTrue(recordedRequest.body.readUtf8().contains("\"refresh_token\":\"test_refresh_token_123\""))
        } finally {
            mockWebServer.shutdown()
        }
    }

    @Test
    fun `refreshTokenSync sends request to auth refresh endpoint`() {
        val mockWebServer = MockWebServer()
        mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody(validRefreshResponseBody))
        mockWebServer.start()

        try {
            authenticator.refreshBaseUrl = mockWebServer.url("/").toString()

            val response = authenticator.refreshTokenSync("token")
            response.close()

            val recordedRequest = mockWebServer.takeRequest()
            assertEquals("/auth/refresh", recordedRequest.path)
        } finally {
            mockWebServer.shutdown()
        }
    }

    @Test
    fun `refreshTokenSync sends application json content type`() {
        val mockWebServer = MockWebServer()
        mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody(validRefreshResponseBody))
        mockWebServer.start()

        try {
            authenticator.refreshBaseUrl = mockWebServer.url("/").toString()

            val response = authenticator.refreshTokenSync("token")
            response.close()

            val recordedRequest = mockWebServer.takeRequest()
            assertTrue(recordedRequest.getHeader("Content-Type")!!.contains("application/json"))
        } finally {
            mockWebServer.shutdown()
        }
    }

    @Test
    fun `authenticate makes refresh HTTP call when refresh token is available`() {
        val mockWebServer = MockWebServer()
        mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody(validRefreshResponseBody))
        mockWebServer.start()

        try {
            every { tokenManager.getRefreshToken() } returns "my_refresh_token"
            authenticator.refreshBaseUrl = mockWebServer.url("/").toString()

            val result = authenticator.authenticate(null, build401Response(buildRequest()))

            assertNotNull(result)
            val recordedRequest = mockWebServer.takeRequest()
            assertEquals("POST", recordedRequest.method)
            assertTrue(recordedRequest.body.readUtf8().contains("\"refresh_token\":\"my_refresh_token\""))
        } finally {
            mockWebServer.shutdown()
        }
    }

    // endregion

    // region Successful refresh handling

    @Test
    fun `authenticate saves new tokens on successful refresh`() {
        val mockWebServer = MockWebServer()
        mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody(validRefreshResponseBody))
        mockWebServer.start()

        try {
            every { tokenManager.getRefreshToken() } returns "old_rt"
            authenticator.refreshBaseUrl = mockWebServer.url("/").toString()

            authenticator.authenticate(null, build401Response(buildRequest()))

            verify(exactly = 1) { tokenManager.saveTokens("new_at", "new_rt") }
        } finally {
            mockWebServer.shutdown()
        }
    }

    @Test
    fun `authenticate returns request with updated Authorization header on successful refresh`() {
        val mockWebServer = MockWebServer()
        mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody(validRefreshResponseBody))
        mockWebServer.start()

        try {
            every { tokenManager.getRefreshToken() } returns "old_rt"
            authenticator.refreshBaseUrl = mockWebServer.url("/").toString()

            val result = authenticator.authenticate(null, build401Response(buildRequest()))

            assertNotNull(result)
            assertEquals("Bearer new_at", result!!.header("Authorization"))
        } finally {
            mockWebServer.shutdown()
        }
    }

    @Test
    fun `authenticate returns request with retry header on successful refresh`() {
        val mockWebServer = MockWebServer()
        mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody(validRefreshResponseBody))
        mockWebServer.start()

        try {
            every { tokenManager.getRefreshToken() } returns "old_rt"
            authenticator.refreshBaseUrl = mockWebServer.url("/").toString()

            val result = authenticator.authenticate(null, build401Response(buildRequest()))

            assertNotNull(result)
            assertEquals("true", result!!.header(TokenRefreshAuthenticator.RETRY_HEADER))
        } finally {
            mockWebServer.shutdown()
        }
    }

    @Test
    fun `authenticate retries original request URL on successful refresh`() {
        val mockWebServer = MockWebServer()
        mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody(validRefreshResponseBody))
        mockWebServer.start()

        try {
            every { tokenManager.getRefreshToken() } returns "old_rt"
            authenticator.refreshBaseUrl = mockWebServer.url("/").toString()
            val originalRequest = buildRequest("/search/status")

            val result = authenticator.authenticate(null, build401Response(originalRequest))

            assertNotNull(result)
            assertEquals(originalRequest.url, result!!.url)
        } finally {
            mockWebServer.shutdown()
        }
    }

    @Test
    fun `authenticate returns null on failed refresh response`() {
        val mockWebServer = MockWebServer()
        mockWebServer.enqueue(MockResponse().setResponseCode(401).setBody("""{"error":"invalid_token"}"""))
        mockWebServer.start()

        try {
            every { tokenManager.getRefreshToken() } returns "expired_rt"
            authenticator.refreshBaseUrl = mockWebServer.url("/").toString()

            val result = authenticator.authenticate(null, build401Response(buildRequest()))

            assertNull(result)
        } finally {
            mockWebServer.shutdown()
        }
    }

    @Test
    fun `authenticate does not save tokens on failed refresh response`() {
        val mockWebServer = MockWebServer()
        mockWebServer.enqueue(MockResponse().setResponseCode(401).setBody("""{"error":"invalid_token"}"""))
        mockWebServer.start()

        try {
            every { tokenManager.getRefreshToken() } returns "expired_rt"
            authenticator.refreshBaseUrl = mockWebServer.url("/").toString()

            authenticator.authenticate(null, build401Response(buildRequest()))

            verify(exactly = 0) { tokenManager.saveTokens(any(), any()) }
        } finally {
            mockWebServer.shutdown()
        }
    }

    // endregion

    // region Failed refresh handling

    @Test
    fun `authenticate clears tokens on failed refresh response`() {
        val mockWebServer = MockWebServer()
        mockWebServer.enqueue(MockResponse().setResponseCode(401).setBody("""{"error":"invalid_token"}"""))
        mockWebServer.start()

        try {
            every { tokenManager.getRefreshToken() } returns "expired_rt"
            authenticator.refreshBaseUrl = mockWebServer.url("/").toString()

            authenticator.authenticate(null, build401Response(buildRequest()))

            verify(exactly = 1) { tokenManager.clearTokens() }
        } finally {
            mockWebServer.shutdown()
        }
    }

    @Test
    fun `authenticate emits logout event on failed refresh response`() {
        val mockWebServer = MockWebServer()
        mockWebServer.enqueue(MockResponse().setResponseCode(401).setBody("""{"error":"invalid_token"}"""))
        mockWebServer.start()

        try {
            every { tokenManager.getRefreshToken() } returns "expired_rt"
            authenticator.refreshBaseUrl = mockWebServer.url("/").toString()

            authenticator.authenticate(null, build401Response(buildRequest()))

            verify(exactly = 1) { logoutEventManager.requestLogout() }
        } finally {
            mockWebServer.shutdown()
        }
    }

    @Test
    fun `authenticate emits logout event when refresh token is null`() {
        every { tokenManager.getRefreshToken() } returns null

        authenticator.authenticate(null, build401Response(buildRequest()))

        verify(exactly = 1) { logoutEventManager.requestLogout() }
    }

    // endregion

    // region Exception handling during refresh

    @Test
    fun `authenticate returns null when refresh throws exception`() {
        every { tokenManager.getRefreshToken() } returns "some_token"
        val spyAuthenticator = spyk(authenticator)
        every { spyAuthenticator.refreshTokenSync(any()) } throws IOException("Network error")

        val result = spyAuthenticator.authenticate(null, build401Response(buildRequest()))

        assertNull(result)
    }

    @Test
    fun `authenticate clears tokens when refresh throws exception`() {
        every { tokenManager.getRefreshToken() } returns "some_token"
        val spyAuthenticator = spyk(authenticator)
        every { spyAuthenticator.refreshTokenSync(any()) } throws IOException("Network error")

        spyAuthenticator.authenticate(null, build401Response(buildRequest()))

        verify(exactly = 1) { tokenManager.clearTokens() }
    }

    @Test
    fun `authenticate emits logout event when refresh throws exception`() {
        every { tokenManager.getRefreshToken() } returns "some_token"
        val spyAuthenticator = spyk(authenticator)
        every { spyAuthenticator.refreshTokenSync(any()) } throws IOException("Network error")

        spyAuthenticator.authenticate(null, build401Response(buildRequest()))

        verify(exactly = 1) { logoutEventManager.requestLogout() }
    }

    @Test
    fun `authenticate does not save tokens when refresh throws exception`() {
        every { tokenManager.getRefreshToken() } returns "some_token"
        val spyAuthenticator = spyk(authenticator)
        every { spyAuthenticator.refreshTokenSync(any()) } throws IOException("Network error")

        spyAuthenticator.authenticate(null, build401Response(buildRequest()))

        verify(exactly = 0) { tokenManager.saveTokens(any(), any()) }
    }

    // endregion

    // region Successful refresh does not trigger logout

    @Test
    fun `authenticate does not emit logout event on successful refresh`() {
        val mockWebServer = MockWebServer()
        mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody(validRefreshResponseBody))
        mockWebServer.start()

        try {
            every { tokenManager.getRefreshToken() } returns "old_rt"
            authenticator.refreshBaseUrl = mockWebServer.url("/").toString()

            authenticator.authenticate(null, build401Response(buildRequest()))

            verify(exactly = 0) { logoutEventManager.requestLogout() }
        } finally {
            mockWebServer.shutdown()
        }
    }

    @Test
    fun `authenticate does not clear tokens on successful refresh`() {
        val mockWebServer = MockWebServer()
        mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody(validRefreshResponseBody))
        mockWebServer.start()

        try {
            every { tokenManager.getRefreshToken() } returns "old_rt"
            authenticator.refreshBaseUrl = mockWebServer.url("/").toString()

            authenticator.authenticate(null, build401Response(buildRequest()))

            verify(exactly = 0) { tokenManager.clearTokens() }
        } finally {
            mockWebServer.shutdown()
        }
    }

    // endregion

    // region Refresh client integration

    @Test
    fun `refresh client does not have an authenticator to prevent infinite loops`() {
        val refreshClient = authenticator.refreshClient
        assertEquals(Authenticator.NONE, refreshClient.authenticator)
    }

    // endregion
}
