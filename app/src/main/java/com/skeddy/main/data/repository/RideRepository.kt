package com.skeddy.main.data.repository

import androidx.paging.PagingSource
import com.skeddy.main.data.local.LocalCache
import com.skeddy.main.data.paging.RidesPagingSource
import com.skeddy.main.data.remote.SkeddyApi
import com.skeddy.main.data.remote.models.RideEvent
import com.skeddy.main.data.remote.models.RidesResponse
import com.skeddy.main.util.safeApiCall
import javax.inject.Inject
import javax.inject.Singleton

// Handles ride event operations: fetching paginated ride history,
// latest ride for dashboard, and offline cache access.
@Singleton
class RideRepository @Inject constructor(
    private val api: SkeddyApi,
    private val localCache: LocalCache,
) {

    suspend fun getEvents(limit: Int = 50, offset: Int = 0): Result<RidesResponse> = safeApiCall {
        api.getRides(limit = limit, offset = offset)
    }

    fun getRidesPagingSource(since: String? = null): PagingSource<Int, RideEvent> {
        return RidesPagingSource(
            api = api,
            since = since,
            onFirstPageLoaded = { events -> localCache.cacheEvents(events) },
            getCachedEvents = { localCache.getCachedEvents() },
        )
    }

    // Fetches latest ride from API for Dashboard Quick Info.
    // Falls back to cached events on network error.
    suspend fun getLatestRide(): Result<RideEvent?> {
        return try {
            val response = api.getRides(limit = 1, offset = 0)
            Result.success(response.events.firstOrNull())
        } catch (e: Exception) {
            val cached = localCache.getCachedEvents().firstOrNull()
            if (cached != null) {
                Result.success(cached)
            } else {
                Result.failure(e)
            }
        }
    }

    fun getCachedRides(): List<RideEvent> {
        return localCache.getCachedEvents()
    }

    fun cacheRides(rides: List<RideEvent>) {
        localCache.cacheEvents(rides)
    }
}
