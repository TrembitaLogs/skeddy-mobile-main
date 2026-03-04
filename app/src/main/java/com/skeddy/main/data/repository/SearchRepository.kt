package com.skeddy.main.data.repository

import com.skeddy.main.data.remote.SkeddyApi
import com.skeddy.main.data.remote.models.SearchStatusResponse
import com.skeddy.main.util.safeApiCall
import javax.inject.Inject
import javax.inject.Singleton

// Handles search control operations: status polling, start, and stop.
@Singleton
class SearchRepository @Inject constructor(
    private val api: SkeddyApi,
) {

    suspend fun getStatus(): Result<SearchStatusResponse> = safeApiCall {
        api.getSearchStatus()
    }

    suspend fun startSearch(): Result<Unit> = safeApiCall {
        api.startSearch()
    }.map { }

    suspend fun stopSearch(): Result<Unit> = safeApiCall {
        api.stopSearch()
    }.map { }
}
