package com.skeddy.main.ui.events

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.skeddy.main.data.paging.RidesPagingSource
import com.skeddy.main.data.remote.models.RideEvent
import com.skeddy.main.data.repository.RideRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import javax.inject.Inject

@HiltViewModel
class EventsViewModel @Inject constructor(
    private val rideRepository: RideRepository,
) : ViewModel() {

    private val since: String = Instant.now()
        .minus(RETENTION_WEEKS * DAYS_PER_WEEK, ChronoUnit.DAYS)
        .atOffset(ZoneOffset.UTC)
        .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)

    val rides: Flow<PagingData<RideEvent>> = Pager(
        config = PagingConfig(
            pageSize = RidesPagingSource.PAGE_SIZE,
            enablePlaceholders = false,
        ),
        pagingSourceFactory = { rideRepository.getRidesPagingSource(since = since) },
    ).flow.cachedIn(viewModelScope)

    companion object {
        private const val RETENTION_WEEKS = 8L
        private const val DAYS_PER_WEEK = 7L
    }
}
