package com.skeddy.main.ui.pairing

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.skeddy.main.R
import com.skeddy.main.data.repository.PairingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

data class PairingUiState(
    val code: String? = null,
    val remainingSeconds: Int = 0,
    val isLoading: Boolean = false,
    val isPolling: Boolean = false,
    val pairingSuccess: Boolean = false,
    @get:StringRes val errorResId: Int? = null,
)

@HiltViewModel
class PairingViewModel @Inject constructor(
    private val pairingRepository: PairingRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PairingUiState())
    val uiState: StateFlow<PairingUiState> = _uiState.asStateFlow()

    private var generateJob: Job? = null
    private var countdownJob: Job? = null
    private var pollingJob: Job? = null

    fun generateCode() {
        if (_uiState.value.isLoading) return

        generateJob?.cancel()
        countdownJob?.cancel()

        _uiState.update {
            it.copy(
                isLoading = true,
                errorResId = null,
                code = null,
                remainingSeconds = 0,
                pairingSuccess = false,
            )
        }

        generateJob = viewModelScope.launch {
            val result = pairingRepository.generateCode()

            result.fold(
                onSuccess = { response ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            code = response.code,
                            remainingSeconds = COUNTDOWN_DURATION_SECONDS,
                        )
                    }
                    startCountdownTimer()
                    startPolling()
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

    fun cancelPairing() {
        generateJob?.cancel()
        countdownJob?.cancel()
        stopPolling()
        _uiState.update { PairingUiState() }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorResId = null) }
    }

    private fun startPolling() {
        stopPolling()
        _uiState.update { it.copy(isPolling = true) }
        pollingJob = viewModelScope.launch {
            while (isActive) {
                delay(POLLING_INTERVAL_MS)
                val result = pairingRepository.getStatus()
                result.fold(
                    onSuccess = { response ->
                        if (response.paired) {
                            _uiState.update {
                                it.copy(pairingSuccess = true, isPolling = false)
                            }
                            return@launch
                        }
                    },
                    onFailure = { throwable ->
                        _uiState.update {
                            it.copy(
                                isPolling = false,
                                errorResId = mapErrorToResId(throwable),
                            )
                        }
                        return@launch
                    },
                )
            }
        }
    }

    private fun stopPolling() {
        pollingJob?.cancel()
        pollingJob = null
        _uiState.update { it.copy(isPolling = false) }
    }

    private fun startCountdownTimer() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            while (isActive && _uiState.value.remainingSeconds > 0) {
                delay(TICK_INTERVAL_MS)
                _uiState.update { current ->
                    val newRemaining = (current.remainingSeconds - 1).coerceAtLeast(0)
                    if (newRemaining == 0) {
                        current.copy(
                            remainingSeconds = 0,
                            code = null,
                            errorResId = R.string.error_pairing_code_expired,
                        )
                    } else {
                        current.copy(remainingSeconds = newRemaining)
                    }
                }
            }
            // Timer expired naturally — stop polling (code is no longer valid)
            if (isActive) {
                stopPolling()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        pollingJob?.cancel()
        pollingJob = null
    }

    private fun mapErrorToResId(throwable: Throwable): Int {
        return when {
            throwable is HttpException -> R.string.error_server
            throwable is IOException -> R.string.error_network
            else -> R.string.error_unknown
        }
    }

    companion object {
        const val COUNTDOWN_DURATION_SECONDS = 300
        const val POLLING_INTERVAL_MS = 3000L
        private const val TICK_INTERVAL_MS = 1000L
    }
}
