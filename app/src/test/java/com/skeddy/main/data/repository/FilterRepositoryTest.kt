package com.skeddy.main.data.repository

import com.skeddy.main.data.local.LocalCache
import com.skeddy.main.data.remote.SkeddyApi
import com.skeddy.main.data.remote.models.FiltersResponse
import com.skeddy.main.data.remote.models.OkResponse
import com.skeddy.main.data.remote.models.UpdateFiltersRequest
import com.skeddy.main.util.ApiException
import com.skeddy.main.util.NetworkException
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

class FilterRepositoryTest {

    private lateinit var api: SkeddyApi
    private lateinit var localCache: LocalCache
    private lateinit var repository: FilterRepository

    private val sampleFilters = FiltersResponse(
        minPrice = 20.0,
        startTime = "06:30",
        workingTime = 24,
        workingDays = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN"),
    )

    @Before
    fun setup() {
        api = mockk()
        localCache = mockk(relaxUnitFun = true)
        repository = FilterRepository(api, localCache)
    }

    // region getFilters

    @Test
    fun `getFilters returns data from API on success`() = runTest {
        coEvery { api.getFilters() } returns sampleFilters

        val result = repository.getFilters()

        assertTrue(result.isSuccess)
        assertEquals(sampleFilters, result.getOrNull())
        coVerify(exactly = 1) { api.getFilters() }
    }

    @Test
    fun `getFilters caches result on successful API call`() = runTest {
        coEvery { api.getFilters() } returns sampleFilters

        repository.getFilters()

        verify(exactly = 1) { localCache.cacheFilters(sampleFilters) }
    }

    @Test
    fun `getFilters returns cached data on network error`() = runTest {
        coEvery { api.getFilters() } throws IOException("Network unreachable")
        every { localCache.getCachedFilters() } returns sampleFilters

        val result = repository.getFilters()

        assertTrue(result.isSuccess)
        assertEquals(sampleFilters, result.getOrNull())
        verify(exactly = 1) { localCache.getCachedFilters() }
    }

    @Test
    fun `getFilters returns failure when API fails and cache is empty`() = runTest {
        coEvery { api.getFilters() } throws IOException("Network unreachable")
        every { localCache.getCachedFilters() } returns null

        val result = repository.getFilters()

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IOException)
        assertEquals("Network unreachable", result.exceptionOrNull()?.message)
    }

    // endregion

    // region updateFilters

    @Test
    fun `updateFilters returns success on 200 OK`() = runTest {
        val request = UpdateFiltersRequest(
            minPrice = 30.0,
            startTime = "07:00",
            workingTime = 12,
            workingDays = listOf("MON", "TUE", "WED", "THU", "FRI"),
        )
        coEvery { api.updateFilters(request) } returns OkResponse(ok = true)

        val result = repository.updateFilters(request)

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) { api.updateFilters(request) }
    }

    @Test
    fun `updateFilters returns failure with ApiException on 422 validation error`() = runTest {
        val request = UpdateFiltersRequest(
            minPrice = 5.0,
            startTime = "07:00",
            workingTime = 12,
            workingDays = emptyList(),
        )
        val errorJson = """{"error":{"code":"VALIDATION_ERROR","message":"At least one working day required"}}"""
        coEvery { api.updateFilters(request) } throws retrofit2.HttpException(
            retrofit2.Response.error<OkResponse>(
                422,
                errorJson.toResponseBody("application/json".toMediaType())
            )
        )

        val result = repository.updateFilters(request)

        assertTrue(result.isFailure)
        val exception = result.exceptionOrNull() as ApiException
        assertEquals("At least one working day required", exception.message)
        assertEquals(422, exception.code)
    }

    @Test
    fun `updateFilters returns failure with NetworkException on IO error`() = runTest {
        val request = UpdateFiltersRequest(
            minPrice = 30.0,
            startTime = "07:00",
            workingTime = 12,
            workingDays = listOf("MON"),
        )
        coEvery { api.updateFilters(request) } throws IOException("Network unreachable")

        val result = repository.updateFilters(request)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is NetworkException)
    }

    // endregion
}
