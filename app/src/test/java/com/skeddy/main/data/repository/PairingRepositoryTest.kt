package com.skeddy.main.data.repository

import com.skeddy.main.data.remote.SkeddyApi
import com.skeddy.main.data.remote.models.OkResponse
import com.skeddy.main.data.remote.models.PairingCodeResponse
import com.skeddy.main.data.remote.models.PairingStatusResponse
import com.skeddy.main.util.ApiException
import com.skeddy.main.util.NetworkException
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

class PairingRepositoryTest {

    private lateinit var api: SkeddyApi
    private lateinit var repository: PairingRepository

    @Before
    fun setup() {
        api = mockk()
        repository = PairingRepository(api)
    }

    // region generateCode

    @Test
    fun `generateCode returns Result success with code on successful API response`() = runTest {
        val response = PairingCodeResponse(
            code = "482917",
            expiresAt = "2026-02-09T15:05:00Z",
        )
        coEvery { api.generatePairingCode() } returns response

        val result = repository.generateCode()

        assertTrue(result.isSuccess)
        assertEquals("482917", result.getOrNull()?.code)
        assertEquals("2026-02-09T15:05:00Z", result.getOrNull()?.expiresAt)
        coVerify(exactly = 1) { api.generatePairingCode() }
    }

    @Test
    fun `generateCode returns failure with NetworkException on IO error`() = runTest {
        coEvery { api.generatePairingCode() } throws IOException("Network unreachable")

        val result = repository.generateCode()

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is NetworkException)
    }

    @Test
    fun `generateCode returns failure with ApiException on HTTP error`() = runTest {
        val errorJson = """{"error":{"code":"SERVICE_UNAVAILABLE","message":"Service temporarily unavailable"}}"""
        coEvery { api.generatePairingCode() } throws retrofit2.HttpException(
            retrofit2.Response.error<PairingCodeResponse>(
                503,
                errorJson.toResponseBody("application/json".toMediaType())
            )
        )

        val result = repository.generateCode()

        assertTrue(result.isFailure)
        val exception = result.exceptionOrNull() as ApiException
        assertEquals("Service temporarily unavailable", exception.message)
        assertEquals(503, exception.code)
    }

    // endregion

    // region getStatus

    @Test
    fun `getStatus returns paired status with device id`() = runTest {
        val response = PairingStatusResponse(
            paired = true,
            deviceId = "android_device_unique_id",
        )
        coEvery { api.getPairingStatus() } returns response

        val result = repository.getStatus()

        assertTrue(result.isSuccess)
        assertEquals(true, result.getOrNull()?.paired)
        assertEquals("android_device_unique_id", result.getOrNull()?.deviceId)
        coVerify(exactly = 1) { api.getPairingStatus() }
    }

    @Test
    fun `getStatus returns not paired status with null device id`() = runTest {
        val response = PairingStatusResponse(
            paired = false,
            deviceId = null,
        )
        coEvery { api.getPairingStatus() } returns response

        val result = repository.getStatus()

        assertTrue(result.isSuccess)
        assertEquals(false, result.getOrNull()?.paired)
        assertNull(result.getOrNull()?.deviceId)
    }

    @Test
    fun `getStatus returns failure with NetworkException on IO error`() = runTest {
        coEvery { api.getPairingStatus() } throws IOException("Connection timeout")

        val result = repository.getStatus()

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is NetworkException)
    }

    @Test
    fun `getStatus returns failure with ApiException on HTTP error`() = runTest {
        val errorJson = """{"error":{"code":"UNAUTHORIZED","message":"Invalid token"}}"""
        coEvery { api.getPairingStatus() } throws retrofit2.HttpException(
            retrofit2.Response.error<PairingStatusResponse>(
                401,
                errorJson.toResponseBody("application/json".toMediaType())
            )
        )

        val result = repository.getStatus()

        assertTrue(result.isFailure)
        val exception = result.exceptionOrNull() as ApiException
        assertEquals("Invalid token", exception.message)
        assertEquals(401, exception.code)
    }

    // endregion

    // region unpair

    @Test
    fun `unpair returns Result success on successful deletion`() = runTest {
        coEvery { api.unpair() } returns OkResponse(ok = true)

        val result = repository.unpair()

        assertTrue(result.isSuccess)
        assertEquals(Unit, result.getOrNull())
        coVerify(exactly = 1) { api.unpair() }
    }

    @Test
    fun `unpair returns failure with NetworkException on IO error`() = runTest {
        coEvery { api.unpair() } throws IOException("Network unreachable")

        val result = repository.unpair()

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is NetworkException)
    }

    @Test
    fun `unpair returns failure with ApiException on HTTP error`() = runTest {
        val errorJson = """{"error":{"code":"BAD_REQUEST","message":"No device paired"}}"""
        coEvery { api.unpair() } throws retrofit2.HttpException(
            retrofit2.Response.error<OkResponse>(
                400,
                errorJson.toResponseBody("application/json".toMediaType())
            )
        )

        val result = repository.unpair()

        assertTrue(result.isFailure)
        val exception = result.exceptionOrNull() as ApiException
        assertEquals("No device paired", exception.message)
        assertEquals(400, exception.code)
    }

    // endregion
}
