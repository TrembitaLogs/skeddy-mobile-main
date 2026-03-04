package com.skeddy.main.data.repository

import com.skeddy.main.data.remote.SkeddyApi
import com.skeddy.main.data.remote.models.OkResponse
import com.skeddy.main.data.remote.models.SearchStatusResponse
import com.skeddy.main.util.ApiException
import com.skeddy.main.util.NetworkException
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

class SearchRepositoryTest {

    private lateinit var api: SkeddyApi
    private lateinit var repository: SearchRepository

    @Before
    fun setup() {
        api = mockk()
        repository = SearchRepository(api)
    }

    // region startSearch

    @Test
    fun `startSearch returns success on successful API call`() = runTest {
        coEvery { api.startSearch() } returns OkResponse(ok = true)

        val result = repository.startSearch()

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) { api.startSearch() }
    }

    @Test
    fun `startSearch returns failure with NetworkException on IO error`() = runTest {
        coEvery { api.startSearch() } throws IOException("Network unreachable")

        val result = repository.startSearch()

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is NetworkException)
    }

    @Test
    fun `startSearch returns failure with ApiException on HTTP error`() = runTest {
        val errorJson = """{"error":{"code":"NO_PAIRED_DEVICE","message":"No paired device"}}"""
        coEvery { api.startSearch() } throws retrofit2.HttpException(
            retrofit2.Response.error<OkResponse>(
                400,
                errorJson.toResponseBody("application/json".toMediaType())
            )
        )

        val result = repository.startSearch()

        assertTrue(result.isFailure)
        val exception = result.exceptionOrNull() as ApiException
        assertEquals("No paired device", exception.message)
        assertEquals(400, exception.code)
    }

    // endregion

    // region stopSearch

    @Test
    fun `stopSearch returns success on successful API call`() = runTest {
        coEvery { api.stopSearch() } returns OkResponse(ok = true)

        val result = repository.stopSearch()

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) { api.stopSearch() }
    }

    @Test
    fun `stopSearch returns failure with NetworkException on IO error`() = runTest {
        coEvery { api.stopSearch() } throws IOException("Network unreachable")

        val result = repository.stopSearch()

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is NetworkException)
    }

    // endregion

    // region getStatus

    @Test
    fun `getStatus returns SearchStatusResponse on success`() = runTest {
        val status = SearchStatusResponse(
            isActive = true,
            isOnline = true,
            lastPingAt = "2026-02-09T14:58:30Z",
        )
        coEvery { api.getSearchStatus() } returns status

        val result = repository.getStatus()

        assertTrue(result.isSuccess)
        assertEquals(status, result.getOrNull())
        coVerify(exactly = 1) { api.getSearchStatus() }
    }

    @Test
    fun `getStatus returns correct state when search is inactive and device offline`() = runTest {
        val status = SearchStatusResponse(
            isActive = false,
            isOnline = false,
            lastPingAt = null,
        )
        coEvery { api.getSearchStatus() } returns status

        val result = repository.getStatus()

        assertTrue(result.isSuccess)
        val response = result.getOrNull()!!
        assertEquals(false, response.isActive)
        assertEquals(false, response.isOnline)
        assertEquals(null, response.lastPingAt)
    }

    @Test
    fun `getStatus returns failure with NetworkException on IO error`() = runTest {
        coEvery { api.getSearchStatus() } throws IOException("Network unreachable")

        val result = repository.getStatus()

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is NetworkException)
    }

    // endregion
}
