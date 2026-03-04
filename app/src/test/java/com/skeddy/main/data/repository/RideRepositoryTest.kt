package com.skeddy.main.data.repository

import androidx.paging.PagingSource
import com.skeddy.main.data.local.LocalCache
import com.skeddy.main.data.paging.RidesPagingSource
import com.skeddy.main.data.remote.SkeddyApi
import com.skeddy.main.data.remote.models.RideData
import com.skeddy.main.data.remote.models.RideEvent
import com.skeddy.main.data.remote.models.RidesResponse
import com.skeddy.main.util.NetworkException
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

class RideRepositoryTest {

    private lateinit var api: SkeddyApi
    private lateinit var localCache: LocalCache
    private lateinit var repository: RideRepository

    @Before
    fun setup() {
        api = mockk()
        localCache = mockk(relaxed = true)
        repository = RideRepository(api, localCache)
    }

    private fun createRideEvent(id: String = "ride-1"): RideEvent {
        return RideEvent(
            id = id,
            eventType = "ACCEPTED",
            rideData = RideData(
                price = 25.50,
                pickupTime = "Tomorrow · 6:05AM",
                pickupLocation = "Maida Ter & Maida Way",
                dropoffLocation = "East Rd & Leonardville Rd",
                duration = "9 min",
                distance = "3.6 mi",
                riderName = "Kathleen",
            ),
            createdAt = "2026-02-09T14:30:00Z",
        )
    }

    // region getRidesPagingSource

    @Test
    fun `getRidesPagingSource returns RidesPagingSource instance`() {
        val pagingSource = repository.getRidesPagingSource()

        assertTrue(pagingSource is RidesPagingSource)
    }

    @Test
    fun `getRidesPagingSource returns new instance each call`() {
        val first = repository.getRidesPagingSource()
        val second = repository.getRidesPagingSource()

        assertTrue(first !== second)
    }

    // endregion

    // region getLatestRide

    @Test
    fun `getLatestRide returns latest ride from API`() = runTest {
        val event = createRideEvent()
        coEvery { api.getRides(limit = 1, offset = 0) } returns RidesResponse(
            events = listOf(event),
            total = 1,
            limit = 1,
            offset = 0,
        )

        val result = repository.getLatestRide()

        assertTrue(result.isSuccess)
        assertEquals(event, result.getOrNull())
    }

    @Test
    fun `getLatestRide returns null when no rides`() = runTest {
        coEvery { api.getRides(limit = 1, offset = 0) } returns RidesResponse(
            events = emptyList(),
            total = 0,
            limit = 1,
            offset = 0,
        )

        val result = repository.getLatestRide()

        assertTrue(result.isSuccess)
        assertNull(result.getOrNull())
    }

    @Test
    fun `getLatestRide fallback on cache when network error`() = runTest {
        val cachedEvent = createRideEvent("cached-ride")
        coEvery { api.getRides(any(), any()) } throws IOException("Network unreachable")
        every { localCache.getCachedEvents() } returns listOf(cachedEvent)

        val result = repository.getLatestRide()

        assertTrue(result.isSuccess)
        assertEquals(cachedEvent, result.getOrNull())
    }

    @Test
    fun `getLatestRide returns failure when API fails and cache empty`() = runTest {
        coEvery { api.getRides(any(), any()) } throws IOException("Network unreachable")
        every { localCache.getCachedEvents() } returns emptyList()

        val result = repository.getLatestRide()

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IOException)
        assertEquals("Network unreachable", result.exceptionOrNull()?.message)
    }

    // endregion

    // region getCachedRides

    @Test
    fun `getCachedRides delegates to localCache`() {
        val events = listOf(createRideEvent("ride-1"), createRideEvent("ride-2"))
        every { localCache.getCachedEvents() } returns events

        val result = repository.getCachedRides()

        assertEquals(events, result)
        verify(exactly = 1) { localCache.getCachedEvents() }
    }

    @Test
    fun `getCachedRides returns empty list when no cache`() {
        every { localCache.getCachedEvents() } returns emptyList()

        val result = repository.getCachedRides()

        assertTrue(result.isEmpty())
    }

    // endregion

    // region cacheRides

    @Test
    fun `cacheRides delegates to localCache`() {
        val events = listOf(createRideEvent("ride-1"), createRideEvent("ride-2"))

        repository.cacheRides(events)

        verify(exactly = 1) { localCache.cacheEvents(events) }
    }

    @Test
    fun `cacheRides overwrites previous cache`() {
        val firstBatch = listOf(createRideEvent("ride-1"))
        val secondBatch = listOf(createRideEvent("ride-2"), createRideEvent("ride-3"))

        repository.cacheRides(firstBatch)
        repository.cacheRides(secondBatch)

        verify(exactly = 1) { localCache.cacheEvents(firstBatch) }
        verify(exactly = 1) { localCache.cacheEvents(secondBatch) }
    }

    // endregion

    // region PagingSource caches first page

    @Test
    fun `getRidesPagingSource caches first page on load`() = runTest {
        val events = (1..50).map { createRideEvent("ride-$it") }
        coEvery { api.getRides(limit = 50, offset = 0) } returns RidesResponse(
            events = events,
            total = 127,
            limit = 50,
            offset = 0,
        )

        val pagingSource = repository.getRidesPagingSource()
        pagingSource.load(
            PagingSource.LoadParams.Refresh(
                key = null,
                loadSize = 50,
                placeholdersEnabled = false,
            )
        )

        verify(exactly = 1) { localCache.cacheEvents(events) }
    }

    @Test
    fun `getRidesPagingSource does not cache subsequent pages`() = runTest {
        val events = (1..50).map { createRideEvent("ride-$it") }
        coEvery { api.getRides(limit = 50, offset = 50) } returns RidesResponse(
            events = events,
            total = 127,
            limit = 50,
            offset = 50,
        )

        val pagingSource = repository.getRidesPagingSource()
        pagingSource.load(
            PagingSource.LoadParams.Append(
                key = 50,
                loadSize = 50,
                placeholdersEnabled = false,
            )
        )

        verify(exactly = 0) { localCache.cacheEvents(any()) }
    }

    // endregion

    // region getEvents (existing method)

    @Test
    fun `getEvents returns RidesResponse on success`() = runTest {
        val response = RidesResponse(
            events = listOf(createRideEvent()),
            total = 1,
            limit = 50,
            offset = 0,
        )
        coEvery { api.getRides(limit = 50, offset = 0) } returns response

        val result = repository.getEvents()

        assertTrue(result.isSuccess)
        assertEquals(response, result.getOrNull())
    }

    @Test
    fun `getEvents returns failure with NetworkException on IO error`() = runTest {
        coEvery { api.getRides(any(), any()) } throws IOException("Network unreachable")

        val result = repository.getEvents()

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is NetworkException)
    }

    // endregion
}
