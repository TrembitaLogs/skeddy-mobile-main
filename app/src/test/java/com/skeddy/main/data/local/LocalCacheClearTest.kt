package com.skeddy.main.data.local

import android.content.Context
import android.content.SharedPreferences
import com.skeddy.main.data.remote.models.FiltersResponse
import com.skeddy.main.data.remote.models.RideData
import com.skeddy.main.data.remote.models.RideEvent
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class LocalCacheClearTest {

    private lateinit var localCache: LocalCache

    private val store = mutableMapOf<String, String?>()

    @Before
    fun setup() {
        val context: Context = mockk()
        val prefs: SharedPreferences = mockk()
        val editor: SharedPreferences.Editor = mockk()

        every { context.getSharedPreferences("skeddy_cache", Context.MODE_PRIVATE) } returns prefs
        every { prefs.edit() } returns editor
        every { editor.putString(any(), any()) } answers {
            store[firstArg()] = secondArg()
            editor
        }
        every { editor.clear() } answers {
            store.clear()
            editor
        }
        every { editor.apply() } just runs
        every { prefs.getString(any(), isNull()) } answers { store[firstArg()] }

        store.clear()
        localCache = LocalCache(context)
    }

    @Test
    fun `clearCache removes filters and events from cache`() {
        val filters = FiltersResponse(
            minPrice = 20.0,
            startTime = "06:30",
            workingTime = 24,
            workingDays = listOf("MON", "TUE", "WED"),
        )
        val events = listOf(
            RideEvent(
                id = "event_1",
                eventType = "ACCEPTED",
                rideData = RideData(
                    price = 25.50,
                    pickupTime = "2026-02-17T06:00:00Z",
                    pickupLocation = "Pickup 1",
                    dropoffLocation = "Dropoff 1",
                    duration = "10 min",
                    distance = "3.5 mi",
                    riderName = "Rider 1",
                ),
                createdAt = "2026-02-17T06:00:00Z",
            ),
        )

        localCache.cacheFilters(filters)
        localCache.cacheEvents(events)

        localCache.clearCache()

        assertNull(localCache.getCachedFilters())
        assertTrue(localCache.getCachedEvents().isEmpty())
    }
}
