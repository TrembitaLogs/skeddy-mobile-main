package com.skeddy.main.data.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.skeddy.main.data.remote.SkeddyApi
import com.skeddy.main.data.remote.models.RideEvent

// PagingSource for offset-based pagination of ride events (pageSize=50).
// onFirstPageLoaded is invoked when the first page (offset=0) loads successfully,
// allowing the caller to cache the events for offline access.
class RidesPagingSource(
    private val api: SkeddyApi,
    private val since: String? = null,
    private val onFirstPageLoaded: ((List<RideEvent>) -> Unit)? = null,
    private val getCachedEvents: (() -> List<RideEvent>)? = null,
) : PagingSource<Int, RideEvent>() {

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, RideEvent> {
        val offset = params.key ?: 0
        return try {
            val response = api.getRides(limit = PAGE_SIZE, offset = offset, since = since)
            if (offset == 0) {
                onFirstPageLoaded?.invoke(response.events)
            }
            LoadResult.Page(
                data = response.events,
                prevKey = if (offset == 0) null else offset - PAGE_SIZE,
                nextKey = if (response.events.size < PAGE_SIZE) null else offset + PAGE_SIZE,
            )
        } catch (e: Exception) {
            // On first page failure, fall back to cached events for offline access
            if (offset == 0) {
                val cached = getCachedEvents?.invoke().orEmpty()
                if (cached.isNotEmpty()) {
                    return LoadResult.Page(
                        data = cached,
                        prevKey = null,
                        nextKey = null,
                    )
                }
            }
            LoadResult.Error(e)
        }
    }

    override fun getRefreshKey(state: PagingState<Int, RideEvent>): Int? {
        return state.anchorPosition?.let { anchorPosition ->
            val anchorPage = state.closestPageToPosition(anchorPosition)
            anchorPage?.prevKey?.plus(PAGE_SIZE) ?: anchorPage?.nextKey?.minus(PAGE_SIZE)
        }
    }

    companion object {
        const val PAGE_SIZE = 50
    }
}
