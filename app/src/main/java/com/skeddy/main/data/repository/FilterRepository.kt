package com.skeddy.main.data.repository

import com.skeddy.main.data.local.LocalCache
import com.skeddy.main.data.remote.SkeddyApi
import com.skeddy.main.data.remote.models.FiltersResponse
import com.skeddy.main.data.remote.models.UpdateFiltersRequest
import com.skeddy.main.util.safeApiCall
import javax.inject.Inject
import javax.inject.Singleton

// Handles filter operations with offline cache fallback.
// On successful API fetch, filters are cached locally.
// On network error, cached filters are returned if available.
@Singleton
class FilterRepository @Inject constructor(
    private val api: SkeddyApi,
    private val localCache: LocalCache,
) {

    suspend fun getFilters(): Result<FiltersResponse> {
        return try {
            val filters = api.getFilters()
            localCache.cacheFilters(filters)
            Result.success(filters)
        } catch (e: Exception) {
            val cached = localCache.getCachedFilters()
            if (cached != null) {
                Result.success(cached)
            } else {
                Result.failure(e)
            }
        }
    }

    suspend fun updateFilters(request: UpdateFiltersRequest): Result<Unit> = safeApiCall {
        api.updateFilters(request)
    }.map { }
}
