package com.skeddy.main.data.local

import android.content.Context
import android.content.SharedPreferences
import com.skeddy.main.data.remote.models.FiltersResponse
import com.skeddy.main.data.remote.models.RideEvent
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

// Local cache for offline access to filters and events.
// Uses regular SharedPreferences (not encrypted) since cached data is not sensitive.
@Singleton
class LocalCache @Inject constructor(
    @ApplicationContext context: Context
) {

    private val json = Json { ignoreUnknownKeys = true }

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_FILE_NAME, Context.MODE_PRIVATE)

    fun cacheFilters(filters: FiltersResponse) {
        prefs.edit()
            .putString(KEY_FILTERS, json.encodeToString(filters))
            .apply()
    }

    fun getCachedFilters(): FiltersResponse? {
        return prefs.getString(KEY_FILTERS, null)?.let {
            try {
                json.decodeFromString<FiltersResponse>(it)
            } catch (_: Exception) {
                null
            }
        }
    }

    fun cacheEvents(events: List<RideEvent>) {
        prefs.edit()
            .putString(KEY_EVENTS, json.encodeToString(events.take(MAX_CACHED_EVENTS)))
            .apply()
    }

    fun getCachedEvents(): List<RideEvent> {
        return prefs.getString(KEY_EVENTS, null)?.let {
            try {
                json.decodeFromString<List<RideEvent>>(it)
            } catch (_: Exception) {
                emptyList()
            }
        } ?: emptyList()
    }

    fun clearCache() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val PREFS_FILE_NAME = "skeddy_cache"
        private const val KEY_FILTERS = "filters"
        private const val KEY_EVENTS = "events"
        private const val MAX_CACHED_EVENTS = 50
    }
}
