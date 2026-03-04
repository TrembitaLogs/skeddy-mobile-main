package com.skeddy.main.util

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class NetworkUtilsTest {

    // --- ApiException ---

    @Test
    fun `ApiException stores message and code`() {
        val exception = ApiException("Not found", 404)
        assertEquals("Not found", exception.message)
        assertEquals(404, exception.code)
    }

    @Test
    fun `ApiException code defaults to null`() {
        val exception = ApiException("Unknown error")
        assertEquals("Unknown error", exception.message)
        assertNull(exception.code)
        assertNull(exception.errorCode)
    }

    @Test
    fun `ApiException stores errorCode`() {
        val exception = ApiException("Not verified", 403, "EMAIL_NOT_VERIFIED")
        assertEquals("Not verified", exception.message)
        assertEquals(403, exception.code)
        assertEquals("EMAIL_NOT_VERIFIED", exception.errorCode)
    }

    @Test
    fun `ApiException is an Exception`() {
        val exception: Exception = ApiException("err", 500)
        assertTrue(exception is ApiException)
    }

    // --- NetworkException ---

    @Test
    fun `NetworkException stores message`() {
        val exception = NetworkException("No internet")
        assertEquals("No internet", exception.message)
    }

    @Test
    fun `NetworkException is an Exception`() {
        val exception: Exception = NetworkException("timeout")
        assertTrue(exception is NetworkException)
    }

    // --- parseErrorMessage ---

    @Test
    fun `parseErrorMessage extracts message from valid error JSON`() {
        val body = """{"error":{"code":"INVALID_CREDENTIALS","message":"Invalid email or password"}}"""
        assertEquals("Invalid email or password", parseErrorMessage(body))
    }

    @Test
    fun `parseErrorMessage extracts message when code is absent`() {
        val body = """{"error":{"message":"Something went wrong"}}"""
        assertEquals("Something went wrong", parseErrorMessage(body))
    }

    @Test
    fun `parseErrorMessage returns null for null input`() {
        assertNull(parseErrorMessage(null))
    }

    @Test
    fun `parseErrorMessage returns null for empty string`() {
        assertNull(parseErrorMessage(""))
    }

    @Test
    fun `parseErrorMessage returns null for blank string`() {
        assertNull(parseErrorMessage("   "))
    }

    @Test
    fun `parseErrorMessage returns null for invalid JSON`() {
        assertNull(parseErrorMessage("not json at all"))
    }

    @Test
    fun `parseErrorMessage returns null for JSON without error field`() {
        assertNull(parseErrorMessage("""{"message":"no wrapper"}"""))
    }

    // --- safeApiCall ---

    @Test
    fun `safeApiCall returns success for successful call`() = runTest {
        val result = safeApiCall { "hello" }

        assertTrue(result.isSuccess)
        assertEquals("hello", result.getOrNull())
    }

    @Test
    fun `safeApiCall wraps HttpException as ApiException with parsed message and errorCode`() = runTest {
        val errorJson = """{"error":{"code":"INVALID_CREDENTIALS","message":"Invalid email or password"}}"""
        val responseBody = errorJson.toResponseBody("application/json".toMediaType())

        val result = safeApiCall<Unit> {
            throw HttpException(Response.error<Unit>(401, responseBody))
        }

        assertTrue(result.isFailure)
        val exception = result.exceptionOrNull()
        assertTrue(exception is ApiException)
        assertEquals("Invalid email or password", exception?.message)
        assertEquals(401, (exception as ApiException).code)
        assertEquals("INVALID_CREDENTIALS", (exception as ApiException).errorCode)
    }

    @Test
    fun `safeApiCall parses EMAIL_NOT_VERIFIED errorCode from 403 response`() = runTest {
        val errorJson = """{"error":{"code":"EMAIL_NOT_VERIFIED","message":"Please verify your email to start searching"}}"""
        val responseBody = errorJson.toResponseBody("application/json".toMediaType())

        val result = safeApiCall<Unit> {
            throw HttpException(Response.error<Unit>(403, responseBody))
        }

        assertTrue(result.isFailure)
        val exception = result.exceptionOrNull() as ApiException
        assertEquals("Please verify your email to start searching", exception.message)
        assertEquals(403, exception.code)
        assertEquals("EMAIL_NOT_VERIFIED", exception.errorCode)
    }

    @Test
    fun `safeApiCall uses fallback message when error body is not parseable`() = runTest {
        val responseBody = "not json".toResponseBody(null)

        val result = safeApiCall<Unit> {
            throw HttpException(Response.error<Unit>(500, responseBody))
        }

        assertTrue(result.isFailure)
        val exception = result.exceptionOrNull()
        assertTrue(exception is ApiException)
        assertEquals("Unknown error", exception?.message)
        assertEquals(500, (exception as ApiException).code)
        assertNull((exception as ApiException).errorCode)
    }

    @Test
    fun `safeApiCall wraps IOException as NetworkException`() = runTest {
        val result = safeApiCall<Unit> {
            throw IOException("Connection refused")
        }

        assertTrue(result.isFailure)
        val exception = result.exceptionOrNull()
        assertTrue(exception is NetworkException)
        assertEquals("Network error. Please check your connection.", exception?.message)
    }

    @Test
    fun `safeApiCall passes through generic exception unchanged`() = runTest {
        val original = IllegalStateException("unexpected")

        val result = safeApiCall<Unit> { throw original }

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalStateException)
        assertEquals("unexpected", result.exceptionOrNull()?.message)
    }

    // --- retryWithBackoff ---

    @Test
    fun `retryWithBackoff returns result on first successful call`() = runTest {
        val result = retryWithBackoff { "ok" }

        assertEquals("ok", result)
        assertEquals(0L, testScheduler.currentTime)
    }

    @Test
    fun `retryWithBackoff retries on IOException and returns on subsequent success`() = runTest {
        var callCount = 0

        val result = retryWithBackoff(times = 3, initialDelay = 1000, factor = 2.0) {
            callCount++
            if (callCount < 3) throw IOException("transient")
            "recovered"
        }

        assertEquals("recovered", result)
        assertEquals(3, callCount)
        // delay after attempt 1: 1000ms, delay after attempt 2: 2000ms
        assertEquals(3000L, testScheduler.currentTime)
    }

    @Test
    fun `retryWithBackoff throws IOException after all attempts exhausted`() = runTest {
        var callCount = 0

        try {
            retryWithBackoff<Unit>(times = 3, initialDelay = 1000, factor = 2.0) {
                callCount++
                throw IOException("persistent")
            }
            @Suppress("UNREACHABLE_CODE")
            assertTrue("Should have thrown", false)
        } catch (e: IOException) {
            assertEquals("persistent", e.message)
        }

        assertEquals(3, callCount)
        // delay after attempt 1: 1000ms, delay after attempt 2: 2000ms (no delay after last)
        assertEquals(3000L, testScheduler.currentTime)
    }

    @Test
    fun `retryWithBackoff does not retry on non-IOException`() = runTest {
        var callCount = 0

        try {
            retryWithBackoff<Unit>(times = 3) {
                callCount++
                throw IllegalStateException("not retryable")
            }
            @Suppress("UNREACHABLE_CODE")
            assertTrue("Should have thrown", false)
        } catch (e: IllegalStateException) {
            assertEquals("not retryable", e.message)
        }

        assertEquals(1, callCount)
        assertEquals(0L, testScheduler.currentTime)
    }

    @Test
    fun `retryWithBackoff applies exponential backoff delays`() = runTest {
        var callCount = 0

        try {
            retryWithBackoff<Unit>(times = 4, initialDelay = 100, factor = 3.0) {
                callCount++
                throw IOException("fail")
            }
        } catch (_: IOException) {
            // expected
        }

        assertEquals(4, callCount)
        // delays: 100 + 300 + 900 = 1300ms
        assertEquals(1300L, testScheduler.currentTime)
    }
}
