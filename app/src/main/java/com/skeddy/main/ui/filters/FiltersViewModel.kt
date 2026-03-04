package com.skeddy.main.ui.filters

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.skeddy.main.R
import com.skeddy.main.data.remote.models.UpdateFiltersRequest
import com.skeddy.main.data.repository.FilterRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import java.time.DayOfWeek
import java.time.LocalTime
import javax.inject.Inject

data class FiltersUiState(
    val minPriceIndex: Int = DEFAULT_MIN_PRICE_INDEX,
    val startTime: LocalTime = DEFAULT_START_TIME,
    val workingTime: Int = DEFAULT_WORKING_TIME,
    val workingDays: Set<DayOfWeek> = ALL_WORKING_DAYS,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    @get:StringRes val errorResId: Int? = null,
)

@HiltViewModel
class FiltersViewModel @Inject constructor(
    private val filterRepository: FilterRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(FiltersUiState())
    val uiState: StateFlow<FiltersUiState> = _uiState.asStateFlow()

    private val _saveSuccessEvent = Channel<Unit>(Channel.BUFFERED)
    val saveSuccessEvent = _saveSuccessEvent.receiveAsFlow()

    init {
        loadFilters()
    }

    private fun loadFilters() {
        _uiState.update { it.copy(isLoading = true, errorResId = null) }

        viewModelScope.launch {
            val result = filterRepository.getFilters()

            result.fold(
                onSuccess = { filters ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            minPriceIndex = findPriceIndex(filters.minPrice),
                            startTime = parseStartTime(filters.startTime),
                            workingTime = filters.workingTime,
                            workingDays = filters.workingDays.mapNotNull { day ->
                                apiStringToDayOfWeek(day)
                            }.toSet(),
                            errorResId = null,
                        )
                    }
                },
                onFailure = { throwable ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorResId = mapErrorToResId(throwable),
                        )
                    }
                },
            )
        }
    }

    fun updateMinPrice(index: Int) {
        if (index in MIN_PRICE_OPTIONS.indices) {
            _uiState.update { it.copy(minPriceIndex = index) }
        }
    }

    fun updateStartTime(time: LocalTime) {
        _uiState.update { it.copy(startTime = time) }
    }

    fun updateWorkingTime(hours: Int) {
        if (hours in 1..24) {
            _uiState.update { it.copy(workingTime = hours) }
        }
    }

    fun toggleDay(day: DayOfWeek) {
        _uiState.update { state ->
            val newDays = if (day in state.workingDays) {
                state.workingDays - day
            } else {
                state.workingDays + day
            }
            state.copy(workingDays = newDays)
        }
    }

    fun saveFilters() {
        val state = _uiState.value
        if (state.workingDays.isEmpty()) return
        if (state.isSaving) return

        _uiState.update { it.copy(isSaving = true, errorResId = null) }

        viewModelScope.launch {
            val request = UpdateFiltersRequest(
                minPrice = MIN_PRICE_OPTIONS[state.minPriceIndex],
                startTime = formatStartTime(state.startTime),
                workingTime = state.workingTime,
                workingDays = state.workingDays.map { dayOfWeekToApiString(it) },
            )

            val result = filterRepository.updateFilters(request)

            result.fold(
                onSuccess = {
                    _uiState.update { it.copy(isSaving = false, errorResId = null) }
                    _saveSuccessEvent.send(Unit)
                },
                onFailure = { throwable ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorResId = mapErrorToResId(throwable),
                        )
                    }
                },
            )
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorResId = null) }
    }

    private fun mapErrorToResId(throwable: Throwable): Int {
        return when (throwable) {
            is HttpException -> R.string.error_server
            is IOException -> R.string.error_network
            else -> R.string.error_unknown
        }
    }

    companion object {
        val MIN_PRICE_OPTIONS = listOf(10.0, 15.0, 20.0, 25.0, 30.0, 35.0, 40.0, 45.0, 50.0)
    }
}

// region Defaults

const val DEFAULT_MIN_PRICE_INDEX = 2
const val DEFAULT_WORKING_TIME = 24
val DEFAULT_START_TIME: LocalTime = LocalTime.of(6, 30)
val ALL_WORKING_DAYS: Set<DayOfWeek> = setOf(
    DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
    DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY,
)

// endregion

// region DayOfWeek <-> API string conversion

private fun dayOfWeekToApiString(day: DayOfWeek): String = when (day) {
    DayOfWeek.MONDAY -> "MON"
    DayOfWeek.TUESDAY -> "TUE"
    DayOfWeek.WEDNESDAY -> "WED"
    DayOfWeek.THURSDAY -> "THU"
    DayOfWeek.FRIDAY -> "FRI"
    DayOfWeek.SATURDAY -> "SAT"
    DayOfWeek.SUNDAY -> "SUN"
}

private fun apiStringToDayOfWeek(value: String): DayOfWeek? = when (value) {
    "MON" -> DayOfWeek.MONDAY
    "TUE" -> DayOfWeek.TUESDAY
    "WED" -> DayOfWeek.WEDNESDAY
    "THU" -> DayOfWeek.THURSDAY
    "FRI" -> DayOfWeek.FRIDAY
    "SAT" -> DayOfWeek.SATURDAY
    "SUN" -> DayOfWeek.SUNDAY
    else -> null
}

// endregion

// region Time conversion

private fun parseStartTime(time: String): LocalTime {
    return try {
        val parts = time.split(":")
        LocalTime.of(parts[0].toInt(), parts[1].toInt())
    } catch (_: Exception) {
        DEFAULT_START_TIME
    }
}

private fun formatStartTime(time: LocalTime): String {
    return "%02d:%02d".format(time.hour, time.minute)
}

// endregion

// region Price index lookup

private fun findPriceIndex(price: Double): Int {
    val index = FiltersViewModel.MIN_PRICE_OPTIONS.indexOf(price)
    return if (index >= 0) index else DEFAULT_MIN_PRICE_INDEX
}

// endregion
