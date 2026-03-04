package com.skeddy.main.data.remote

import com.skeddy.main.data.local.TokenManager
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class AuthInterceptorTest {

    private lateinit var tokenManager: TokenManager
    private lateinit var interceptor: AuthInterceptor
    private lateinit var chain: Interceptor.Chain

    @Before
    fun setup() {
        tokenManager = mockk(relaxed = true)
        interceptor = AuthInterceptor(tokenManager)
        chain = mockk()
    }

    private fun executeInterceptor(request: Request): Request {
        val requestSlot = slot<Request>()
        val response = Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body("".toResponseBody(null))
            .build()

        every { chain.request() } returns request
        every { chain.proceed(capture(requestSlot)) } returns response

        interceptor.intercept(chain)

        return requestSlot.captured
    }

    private fun buildPostRequest(path: String): Request {
        return Request.Builder()
            .url("https://api.skeddy.net/api/v1$path")
            .post("{}".toRequestBody(null))
            .build()
    }

    // region Public auth endpoints — should pass through without modification

    @Test
    fun `auth login request passes through without Authorization header`() {
        val request = buildPostRequest("/auth/login")
        val captured = executeInterceptor(request)

        assertNull(captured.header("Authorization"))
        assertEquals(request.url, captured.url)
        verify(exactly = 0) { tokenManager.getAccessToken() }
    }

    @Test
    fun `auth register request passes through without Authorization header`() {
        val request = buildPostRequest("/auth/register")
        val captured = executeInterceptor(request)

        assertNull(captured.header("Authorization"))
        assertEquals(request.url, captured.url)
        verify(exactly = 0) { tokenManager.getAccessToken() }
    }

    @Test
    fun `auth refresh request passes through without Authorization header`() {
        val request = buildPostRequest("/auth/refresh")
        val captured = executeInterceptor(request)

        assertNull(captured.header("Authorization"))
        assertEquals(request.url, captured.url)
        verify(exactly = 0) { tokenManager.getAccessToken() }
    }

    @Test
    fun `auth request-reset passes through without Authorization header`() {
        val request = buildPostRequest("/auth/request-reset")
        val captured = executeInterceptor(request)

        assertNull(captured.header("Authorization"))
        assertEquals(request.url, captured.url)
        verify(exactly = 0) { tokenManager.getAccessToken() }
    }

    @Test
    fun `auth reset-password passes through without Authorization header`() {
        val request = buildPostRequest("/auth/reset-password")
        val captured = executeInterceptor(request)

        assertNull(captured.header("Authorization"))
        assertEquals(request.url, captured.url)
        verify(exactly = 0) { tokenManager.getAccessToken() }
    }

    // endregion

    // region Authorization header attachment

    @Test
    fun `protected request with token includes Bearer Authorization header`() {
        val testToken = "test_access_token_123"
        every { tokenManager.getAccessToken() } returns testToken

        val request = Request.Builder()
            .url("https://api.skeddy.net/api/v1/filters")
            .build()
        val captured = executeInterceptor(request)

        assertEquals("Bearer $testToken", captured.header("Authorization"))
        verify(exactly = 1) { tokenManager.getAccessToken() }
    }

    @Test
    fun `protected request without token has no Authorization header`() {
        every { tokenManager.getAccessToken() } returns null

        val request = Request.Builder()
            .url("https://api.skeddy.net/api/v1/search/status")
            .build()
        val captured = executeInterceptor(request)

        assertNull(captured.header("Authorization"))
        verify(exactly = 1) { tokenManager.getAccessToken() }
    }

    // endregion
}
