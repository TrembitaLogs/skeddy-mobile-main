package com.skeddy.main.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.skeddy.main.data.remote.models.PairingStatusResponse
import com.skeddy.main.data.remote.models.RideEvent
import com.skeddy.main.data.remote.models.SearchStatusResponse
import com.skeddy.main.data.repository.AuthRepository
import com.skeddy.main.data.repository.PairingRepository
import com.skeddy.main.data.repository.RideRepository
import com.skeddy.main.data.repository.SearchRepository
import com.skeddy.main.util.ApiException
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// Pending search action used to track optimistic UI state
// while waiting for the next GET /search/status confirmation.
enum class SearchAction { START, STOP }

data class DashboardUiState(
    val pairingStatus: PairingStatusResponse? = null,
    val searchStatus: SearchStatusResponse? = null,
    val recentRides: List<RideEvent> = emptyList(),
    val isRefreshing: Boolean = false,
    val error: String? = null,
    val isSearchPending: Boolean = false,
    val pendingSearchAction: SearchAction? = null,
    val emailVerified: Boolean? = null,
    val userEmail: String? = null,
    val showEmailNotVerifiedDialog: Boolean = false,
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val searchRepository: SearchRepository,
    private val pairingRepository: PairingRepository,
    private val rideRepository: RideRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private companion object {
        const val MAX_DASHBOARD_RIDES = 3
    }

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            fetchAll()
        }
    }

    fun refresh() {
        if (_uiState.value.isRefreshing) return

        _uiState.update { it.copy(isRefreshing = true, error = null) }

        viewModelScope.launch {
            fetchAll()
            _uiState.update { it.copy(isRefreshing = false) }
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(error = null) }
    }

    fun dismissEmailNotVerifiedDialog() {
        _uiState.update { it.copy(showEmailNotVerifiedDialog = false) }
    }

    fun toggleSearch() {
        val current = _uiState.value
        if (current.isSearchPending) return
        if (current.pairingStatus?.paired != true) return

        val isCurrentlyActive = current.searchStatus?.isActive == true
        val action = if (isCurrentlyActive) SearchAction.STOP else SearchAction.START

        _uiState.update { it.copy(isSearchPending = true, pendingSearchAction = action) }

        viewModelScope.launch {
            val result = when (action) {
                SearchAction.START -> searchRepository.startSearch()
                SearchAction.STOP -> searchRepository.stopSearch()
            }

            if (result.isFailure) {
                val exception = result.exceptionOrNull()
                val isEmailNotVerified = exception is ApiException
                    && exception.errorCode == "EMAIL_NOT_VERIFIED"

                _uiState.update {
                    it.copy(
                        isSearchPending = false,
                        pendingSearchAction = null,
                        error = if (isEmailNotVerified) null else exception?.message,
                        showEmailNotVerifiedDialog = isEmailNotVerified,
                    )
                }
            }
        }
    }

    // Fetches pairing status, search status, latest ride, and profile in parallel.
    // Each call is independent — a single failure does not cancel the others.
    private suspend fun fetchAll() {
        coroutineScope {
            val pairingDeferred = async { pairingRepository.getStatus() }
            val searchDeferred = async { searchRepository.getStatus() }
            val rideDeferred = async { rideRepository.getEvents(limit = MAX_DASHBOARD_RIDES, offset = 0) }
            val profileDeferred = async { authRepository.getProfile() }

            val pairingResult = pairingDeferred.await()
            val searchResult = searchDeferred.await()
            val rideResult = rideDeferred.await()
            val profileResult = profileDeferred.await()

            val firstError = listOf(pairingResult, searchResult, rideResult, profileResult)
                .firstOrNull { it.isFailure }
                ?.exceptionOrNull()

            _uiState.update { current ->
                val newSearchStatus = searchResult.getOrNull()
                val shouldClearPending = current.isSearchPending
                    && newSearchStatus != null
                    && when (current.pendingSearchAction) {
                        SearchAction.START -> newSearchStatus.isActive
                        SearchAction.STOP -> !newSearchStatus.isActive
                        null -> false
                    }

                val profile = profileResult.getOrNull()

                current.copy(
                    pairingStatus = pairingResult.getOrNull() ?: current.pairingStatus,
                    searchStatus = newSearchStatus ?: current.searchStatus,
                    recentRides = rideResult.getOrNull()?.events ?: current.recentRides,
                    error = firstError?.message,
                    isSearchPending = if (shouldClearPending) false else current.isSearchPending,
                    pendingSearchAction = if (shouldClearPending) null else current.pendingSearchAction,
                    emailVerified = profile?.emailVerified ?: current.emailVerified,
                    userEmail = profile?.email ?: current.userEmail,
                )
            }
        }
    }
}
