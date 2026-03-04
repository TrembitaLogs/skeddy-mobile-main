package com.skeddy.main.data.paging

import androidx.paging.PagingSource
import com.skeddy.main.data.remote.SkeddyApi
import com.skeddy.main.data.remote.models.RideData
import com.skeddy.main.data.remote.models.RideEvent
import com.skeddy.main.data.remote.models.RidesResponse
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

class RidesPagingSourceTest {

    private lateinit var api: SkeddyApi
    private lateinit var pagingSource: RidesPagingSource

    @Before
    fun setup() {
        api = mockk()
        pagingSource = RidesPagingSource(api)
    }

    private fun createRideEvents(count: Int): List<RideEvent> {
        return (1..count).map { i ->
            RideEvent(
                id = "ride-$i",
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
    }

    // region First page

    @Test
    fun `first page loads with offset 0 and prevKey null`() = runTest {
        val events = createRideEvents(50)
        coEvery { api.getRides(limit = 50, offset = 0) } returns RidesResponse(
            events = events,
            total = 127,
            limit = 50,
            offset = 0,
        )

        val result = pagingSource.load(
            PagingSource.LoadParams.Refresh(
                key = null,
                loadSize = 50,
                placeholdersEnabled = false,
            )
        )

        assertTrue(result is PagingSource.LoadResult.Page)
        val page = result as PagingSource.LoadResult.Page
        assertEquals(events, page.data)
        assertNull(page.prevKey)
        assertEquals(50, page.nextKey)
    }

    // endregion

    // region Next page

    @Test
    fun `next page loads with correct offset and keys`() = runTest {
        val events = createRideEvents(50)
        coEvery { api.getRides(limit = 50, offset = 50) } returns RidesResponse(
            events = events,
            total = 127,
            limit = 50,
            offset = 50,
        )

        val result = pagingSource.load(
            PagingSource.LoadParams.Append(
                key = 50,
                loadSize = 50,
                placeholdersEnabled = false,
            )
        )

        assertTrue(result is PagingSource.LoadResult.Page)
        val page = result as PagingSource.LoadResult.Page
        assertEquals(events, page.data)
        assertEquals(0, page.prevKey)
        assertEquals(100, page.nextKey)
    }

    // endregion

    // region Last page

    @Test
    fun `last page has null nextKey when events size less than page size`() = runTest {
        val events = createRideEvents(27)
        coEvery { api.getRides(limit = 50, offset = 100) } returns RidesResponse(
            events = events,
            total = 127,
            limit = 50,
            offset = 100,
        )

        val result = pagingSource.load(
            PagingSource.LoadParams.Append(
                key = 100,
                loadSize = 50,
                placeholdersEnabled = false,
            )
        )

        assertTrue(result is PagingSource.LoadResult.Page)
        val page = result as PagingSource.LoadResult.Page
        assertEquals(events, page.data)
        assertEquals(50, page.prevKey)
        assertNull(page.nextKey)
    }

    // endregion

    // region Network error

    @Test
    fun `network error returns LoadResult Error`() = runTest {
        coEvery { api.getRides(any(), any()) } throws IOException("Network unreachable")

        val result = pagingSource.load(
            PagingSource.LoadParams.Refresh(
                key = null,
                loadSize = 50,
                placeholdersEnabled = false,
            )
        )

        assertTrue(result is PagingSource.LoadResult.Error)
        val error = result as PagingSource.LoadResult.Error
        assertTrue(error.throwable is IOException)
        assertEquals("Network unreachable", error.throwable.message)
    }

    // endregion

    // region onFirstPageLoaded callback

    @Test
    fun `onFirstPageLoaded is invoked on first page load`() = runTest {
        val events = createRideEvents(50)
        coEvery { api.getRides(limit = 50, offset = 0) } returns RidesResponse(
            events = events,
            total = 127,
            limit = 50,
            offset = 0,
        )

        var callbackEvents: List<RideEvent>? = null
        val source = RidesPagingSource(api, onFirstPageLoaded = { callbackEvents = it })

        source.load(
            PagingSource.LoadParams.Refresh(
                key = null,
                loadSize = 50,
                placeholdersEnabled = false,
            )
        )

        assertEquals(events, callbackEvents)
    }

    @Test
    fun `onFirstPageLoaded is not invoked on subsequent pages`() = runTest {
        val events = createRideEvents(50)
        coEvery { api.getRides(limit = 50, offset = 50) } returns RidesResponse(
            events = events,
            total = 127,
            limit = 50,
            offset = 50,
        )

        var callbackInvoked = false
        val source = RidesPagingSource(api, onFirstPageLoaded = { callbackInvoked = true })

        source.load(
            PagingSource.LoadParams.Append(
                key = 50,
                loadSize = 50,
                placeholdersEnabled = false,
            )
        )

        assertFalse(callbackInvoked)
    }

    @Test
    fun `onFirstPageLoaded is not invoked on error`() = runTest {
        coEvery { api.getRides(any(), any()) } throws IOException("Network unreachable")

        var callbackInvoked = false
        val source = RidesPagingSource(api, onFirstPageLoaded = { callbackInvoked = true })

        source.load(
            PagingSource.LoadParams.Refresh(
                key = null,
                loadSize = 50,
                placeholdersEnabled = false,
            )
        )

        assertFalse(callbackInvoked)
    }

    // endregion

    // region Empty list

    @Test
    fun `empty list returns page with no data and null nextKey`() = runTest {
        coEvery { api.getRides(limit = 50, offset = 0) } returns RidesResponse(
            events = emptyList(),
            total = 0,
            limit = 50,
            offset = 0,
        )

        val result = pagingSource.load(
            PagingSource.LoadParams.Refresh(
                key = null,
                loadSize = 50,
                placeholdersEnabled = false,
            )
        )

        assertTrue(result is PagingSource.LoadResult.Page)
        val page = result as PagingSource.LoadResult.Page
        assertTrue(page.data.isEmpty())
        assertNull(page.prevKey)
        assertNull(page.nextKey)
    }

    // endregion

    // region Cache fallback on network error

    @Test
    fun `network error on first page falls back to cached events`() = runTest {
        val cached = createRideEvents(3)
        coEvery { api.getRides(any(), any(), any()) } throws IOException("Offline")

        val source = RidesPagingSource(
            api,
            getCachedEvents = { cached },
        )

        val result = source.load(
            PagingSource.LoadParams.Refresh(
                key = null,
                loadSize = 50,
                placeholdersEnabled = false,
            )
        )

        assertTrue(result is PagingSource.LoadResult.Page)
        val page = result as PagingSource.LoadResult.Page
        assertEquals(cached, page.data)
        assertNull(page.prevKey)
        assertNull(page.nextKey)
    }

    @Test
    fun `network error on first page with empty cache returns error`() = runTest {
        coEvery { api.getRides(any(), any(), any()) } throws IOException("Offline")

        val source = RidesPagingSource(
            api,
            getCachedEvents = { emptyList() },
        )

        val result = source.load(
            PagingSource.LoadParams.Refresh(
                key = null,
                loadSize = 50,
                placeholdersEnabled = false,
            )
        )

        assertTrue(result is PagingSource.LoadResult.Error)
    }

    @Test
    fun `network error on subsequent page does not fall back to cache`() = runTest {
        val cached = createRideEvents(3)
        coEvery { api.getRides(any(), any(), any()) } throws IOException("Offline")

        val source = RidesPagingSource(
            api,
            getCachedEvents = { cached },
        )

        val result = source.load(
            PagingSource.LoadParams.Append(
                key = 50,
                loadSize = 50,
                placeholdersEnabled = false,
            )
        )

        assertTrue(result is PagingSource.LoadResult.Error)
    }

    // endregion
}
