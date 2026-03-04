package com.skeddy.main.data.local

import android.content.Context
import android.content.SharedPreferences
import com.skeddy.main.data.remote.models.FiltersResponse
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class LocalCacheFiltersTest {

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

    @Test
    fun `cacheFilters and getCachedFilters round-trip preserves data`() {
        val filters = FiltersResponse(
            minPrice = 20.0,
            startTime = "06:30",
            workingTime = 24,
            workingDays = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN"),
        )

        localCache.cacheFilters(filters)
        val result = localCache.getCachedFilters()

        assertEquals(filters, result)
    }

    @Test
    fun `getCachedFilters returns null when cache is empty`() {
        val result = localCache.getCachedFilters()

        assertNull(result)
    }

    @Test
    fun `getCachedFilters returns null on corrupted JSON`() {
        store["filters"] = "not a valid json {{{}"

        val result = localCache.getCachedFilters()

        assertNull(result)
    }
}
