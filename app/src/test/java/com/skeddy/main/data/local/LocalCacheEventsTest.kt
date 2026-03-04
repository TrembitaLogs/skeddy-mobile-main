package com.skeddy.main.data.local

import android.content.Context
import android.content.SharedPreferences
import com.skeddy.main.data.remote.models.RideData
import com.skeddy.main.data.remote.models.RideEvent
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class LocalCacheEventsTest {

    private lateinit var prefs: SharedPreferences
    private lateinit var editor: SharedPreferences.Editor
    private lateinit var localCache: LocalCache

    private val store = mutableMapOf<String, String?>()

    @Before
    fun setup() {
        val context: Context = mockk()
        prefs = mockk()
        editor = mockk()

        every { context.getSharedPreferences("skeddy_cache", Context.MODE_PRIVATE) } returns prefs
        every { prefs.edit() } returns editor
        every { editor.putString(any(), any()) } answers {
            store[firstArg()] = secondArg()
            editor
        }
        every { editor.apply() } just runs
        every { prefs.getString(any(), isNull()) } answers { store[firstArg()] }

        store.clear()
        localCache = LocalCache(context)
    }

    private fun createEvent(index: Int): RideEvent {
        return RideEvent(
            id = "event_$index",
            eventType = "ACCEPTED",
            rideData = RideData(
                price = 10.0 + index,
                pickupTime = "2026-02-17T06:00:00Z",
                pickupLocation = "Pickup $index",
                dropoffLocation = "Dropoff $index",
                duration = "10 min",
                distance = "3.5 mi",
                riderName = "Rider $index",
            ),
            createdAt = "2026-02-17T06:00:00Z",
        )
    }

    @Test
    fun `cacheEvents limits to first 50 events when more than 50 provided`() {
        val events = (1..100).map { createEvent(it) }

        localCache.cacheEvents(events)
        val result = localCache.getCachedEvents()

        assertEquals(50, result.size)
        assertEquals("event_1", result.first().id)
        assertEquals("event_50", result.last().id)
    }

    @Test
    fun `getCachedEvents returns empty list when cache is empty`() {
        val result = localCache.getCachedEvents()

        assertTrue(result.isEmpty())
    }

    @Test
    fun `cacheEvents preserves order of events`() {
        val events = (1..10).map { createEvent(it) }

        localCache.cacheEvents(events)
        val result = localCache.getCachedEvents()

        assertEquals(events.size, result.size)
        events.forEachIndexed { index, event ->
            assertEquals(event.id, result[index].id)
        }
    }
}
