package com.skeddy.main.ui.dashboard

import com.skeddy.main.data.remote.models.PairingStatusResponse
import com.skeddy.main.data.remote.models.ProfileResponse
import com.skeddy.main.data.remote.models.RideData
import com.skeddy.main.data.remote.models.RideEvent
import com.skeddy.main.data.remote.models.RidesResponse
import com.skeddy.main.data.remote.models.SearchStatusResponse
import com.skeddy.main.data.repository.AuthRepository
import com.skeddy.main.data.repository.PairingRepository
import com.skeddy.main.data.repository.RideRepository
import com.skeddy.main.data.repository.SearchRepository
import com.skeddy.main.util.ApiException
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    private lateinit var searchRepository: SearchRepository
    private lateinit var pairingRepository: PairingRepository
    private lateinit var rideRepository: RideRepository
    private lateinit var authRepository: AuthRepository
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        searchRepository = mockk()
        pairingRepository = mockk()
        rideRepository = mockk()
        authRepository = mockk()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): DashboardViewModel {
        return DashboardViewModel(searchRepository, pairingRepository, rideRepository, authRepository)
    }

    // region Helper data

    private val pairingStatus = PairingStatusResponse(
        paired = true,
        deviceId = "device-123",
    )

    private val searchStatus = SearchStatusResponse(
        isActive = true,
        isOnline = true,
        lastPingAt = "2026-02-09T14:58:30Z",
    )

    private val rideEvent = RideEvent(
        id = "ride-1",
        eventType = "ACCEPTED",
        rideData = RideData(
            price = 25.50,
            pickupTime = "Tomorrow · 6:05AM",
            pickupLocation = "Maida Ter & Maida Way",
            dropoffLocation = "East Rd & Leonardville Rd",
            duration = "9 min",
            distance = "3.6 mi",
            riderName = "Kathleen",
        ),
        createdAt = "2026-02-09T14:30:00Z",
    )

    private val ridesResponse = RidesResponse(
        events = listOf(rideEvent),
        total = 1,
        limit = 3,
        offset = 0,
    )

    private val searchStatusInactive = SearchStatusResponse(
        isActive = false,
        isOnline = false,
        lastPingAt = "2026-02-09T14:58:30Z",
    )

    private val profileVerified = ProfileResponse(
        userId = "user-1",
        email = "driver@example.com",
        emailVerified = true,
        phoneNumber = "+12025551234",
        createdAt = "2026-02-09T10:00:00Z",
    )

    private val profileUnverified = ProfileResponse(
        userId = "user-1",
        email = "driver@example.com",
        emailVerified = false,
        phoneNumber = null,
        createdAt = "2026-02-09T10:00:00Z",
    )

    // endregion

    // region Initial state

    @Test
    fun `uiState initializes with default values before data loads`() = runTest {
        stubAllRepositoriesSuccess()

        val viewModel = createViewModel()

        // Before coroutines execute, state should be default
        val state = viewModel.uiState.value
        assertNull(state.pairingStatus)
        assertNull(state.searchStatus)
        assertTrue(state.recentRides.isEmpty())
        assertFalse(state.isRefreshing)
        assertNull(state.error)
        assertFalse(state.isSearchPending)
        assertNull(state.pendingSearchAction)
        assertFalse(state.showEmailNotVerifiedDialog)
    }

    @Test
    fun `init block loads data from all repositories`() = runTest {
        stubAllRepositoriesSuccess()

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(pairingStatus, state.pairingStatus)
        assertEquals(searchStatus, state.searchStatus)
        assertEquals(listOf(rideEvent), state.recentRides)
        assertNull(state.error)
    }

    @Test
    fun `init block calls each repository exactly once`() = runTest {
        stubAllRepositoriesSuccess()

        createViewModel()
        advanceUntilIdle()

        coVerify(exactly = 1) { pairingRepository.getStatus() }
        coVerify(exactly = 1) { searchRepository.getStatus() }
        coVerify(exactly = 1) { rideRepository.getEvents(limit = 3, offset = 0) }
        coVerify(exactly = 1) { authRepository.getProfile() }
    }

    // endregion

    // region refresh() updates data

    @Test
    fun `refresh updates pairingStatus searchStatus and recentRides`() = runTest {
        stubAllRepositoriesSuccess()

        val viewModel = createViewModel()
        advanceUntilIdle()

        // Update stubs with new data
        val newPairing = PairingStatusResponse(paired = false, deviceId = null)
        val newSearch = SearchStatusResponse(isActive = false, isOnline = false, lastPingAt = null)
        val newRide = rideEvent.copy(id = "ride-2")
        coEvery { pairingRepository.getStatus() } returns Result.success(newPairing)
        coEvery { searchRepository.getStatus() } returns Result.success(newSearch)
        coEvery { rideRepository.getEvents(limit = 3, offset = 0) } returns Result.success(
            ridesResponse.copy(events = listOf(newRide))
        )

        viewModel.refresh()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(newPairing, state.pairingStatus)
        assertEquals(newSearch, state.searchStatus)
        assertEquals(listOf(newRide), state.recentRides)
        assertFalse(state.isRefreshing)
        assertNull(state.error)
    }

    @Test
    fun `refresh sets isRefreshing to true during execution`() = runTest {
        stubAllRepositoriesSuccess()

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.refresh()

        assertTrue(viewModel.uiState.value.isRefreshing)
    }

    @Test
    fun `refresh sets isRefreshing to false after completion`() = runTest {
        stubAllRepositoriesSuccess()

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.refresh()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isRefreshing)
    }

    @Test
    fun `refresh clears previous error`() = runTest {
        // Init with failure
        coEvery { pairingRepository.getStatus() } returns Result.failure(IOException("fail"))
        coEvery { searchRepository.getStatus() } returns Result.success(searchStatus)
        coEvery { rideRepository.getEvents(limit = 3, offset = 0) } returns Result.success(ridesResponse)
        coEvery { authRepository.getProfile() } returns Result.success(profileVerified)

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals("fail", viewModel.uiState.value.error)

        // Refresh with success
        coEvery { pairingRepository.getStatus() } returns Result.success(pairingStatus)

        viewModel.refresh()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun `duplicate refresh call is ignored while refreshing`() = runTest {
        stubAllRepositoriesSuccess()

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.refresh()
        viewModel.refresh()
        advanceUntilIdle()

        // init (1) + single refresh (1) = 2 calls each
        coVerify(exactly = 2) { pairingRepository.getStatus() }
        coVerify(exactly = 2) { searchRepository.getStatus() }
        coVerify(exactly = 2) { rideRepository.getEvents(limit = 3, offset = 0) }
    }

    @Test
    fun `refresh with empty ride events keeps recentRides empty`() = runTest {
        coEvery { pairingRepository.getStatus() } returns Result.success(pairingStatus)
        coEvery { searchRepository.getStatus() } returns Result.success(searchStatus)
        coEvery { rideRepository.getEvents(limit = 3, offset = 0) } returns Result.success(
            RidesResponse(events = emptyList(), total = 0, limit = 3, offset = 0)
        )
        coEvery { authRepository.getProfile() } returns Result.success(profileVerified)

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.recentRides.isEmpty())
    }

    // endregion

    // region Error handling

    @Test
    fun `pairing repository failure records error in state`() = runTest {
        coEvery { pairingRepository.getStatus() } returns Result.failure(IOException("Network unreachable"))
        coEvery { searchRepository.getStatus() } returns Result.success(searchStatus)
        coEvery { rideRepository.getEvents(limit = 3, offset = 0) } returns Result.success(ridesResponse)
        coEvery { authRepository.getProfile() } returns Result.success(profileVerified)

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Network unreachable", state.error)
        // Successful results still applied
        assertEquals(searchStatus, state.searchStatus)
        assertEquals(listOf(rideEvent), state.recentRides)
    }

    @Test
    fun `search repository failure records error in state`() = runTest {
        coEvery { pairingRepository.getStatus() } returns Result.success(pairingStatus)
        coEvery { searchRepository.getStatus() } returns Result.failure(IOException("Timeout"))
        coEvery { rideRepository.getEvents(limit = 3, offset = 0) } returns Result.success(ridesResponse)
        coEvery { authRepository.getProfile() } returns Result.success(profileVerified)

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Timeout", state.error)
        assertEquals(pairingStatus, state.pairingStatus)
        assertEquals(listOf(rideEvent), state.recentRides)
    }

    @Test
    fun `ride repository failure records error in state`() = runTest {
        coEvery { pairingRepository.getStatus() } returns Result.success(pairingStatus)
        coEvery { searchRepository.getStatus() } returns Result.success(searchStatus)
        coEvery { rideRepository.getEvents(limit = 3, offset = 0) } returns Result.failure(IOException("Server error"))
        coEvery { authRepository.getProfile() } returns Result.success(profileVerified)

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Server error", state.error)
        assertEquals(pairingStatus, state.pairingStatus)
        assertEquals(searchStatus, state.searchStatus)
    }

    @Test
    fun `multiple repository failures record first error`() = runTest {
        coEvery { pairingRepository.getStatus() } returns Result.failure(IOException("Pairing failed"))
        coEvery { searchRepository.getStatus() } returns Result.failure(IOException("Search failed"))
        coEvery { rideRepository.getEvents(limit = 3, offset = 0) } returns Result.failure(IOException("Ride failed"))
        coEvery { authRepository.getProfile() } returns Result.success(profileVerified)

        val viewModel = createViewModel()
        advanceUntilIdle()

        // First failure in order: pairing
        assertEquals("Pairing failed", viewModel.uiState.value.error)
    }

    @Test
    fun `failed repository preserves previous data on refresh`() = runTest {
        stubAllRepositoriesSuccess()

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(pairingStatus, viewModel.uiState.value.pairingStatus)

        // Refresh with pairing failure
        coEvery { pairingRepository.getStatus() } returns Result.failure(IOException("fail"))

        viewModel.refresh()
        advanceUntilIdle()

        // Previous pairing data preserved
        assertEquals(pairingStatus, viewModel.uiState.value.pairingStatus)
        assertEquals("fail", viewModel.uiState.value.error)
    }

    // endregion

    // region toggleSearch()

    @Test
    fun `toggleSearch sets pending START when search is not active`() = runTest {
        stubAllRepositoriesSuccess(searchActive = false)
        coEvery { searchRepository.startSearch() } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.toggleSearch()

        val state = viewModel.uiState.value
        assertTrue(state.isSearchPending)
        assertEquals(SearchAction.START, state.pendingSearchAction)
    }

    @Test
    fun `toggleSearch sets pending STOP when search is active`() = runTest {
        stubAllRepositoriesSuccess()
        coEvery { searchRepository.stopSearch() } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.toggleSearch()

        val state = viewModel.uiState.value
        assertTrue(state.isSearchPending)
        assertEquals(SearchAction.STOP, state.pendingSearchAction)
    }

    @Test
    fun `toggleSearch calls startSearch when search is not active`() = runTest {
        stubAllRepositoriesSuccess(searchActive = false)
        coEvery { searchRepository.startSearch() } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.toggleSearch()
        advanceUntilIdle()

        coVerify(exactly = 1) { searchRepository.startSearch() }
        coVerify(exactly = 0) { searchRepository.stopSearch() }
    }

    @Test
    fun `toggleSearch calls stopSearch when search is active`() = runTest {
        stubAllRepositoriesSuccess()
        coEvery { searchRepository.stopSearch() } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.toggleSearch()
        advanceUntilIdle()

        coVerify(exactly = 1) { searchRepository.stopSearch() }
        coVerify(exactly = 0) { searchRepository.startSearch() }
    }

    @Test
    fun `toggleSearch does nothing when already pending`() = runTest {
        stubAllRepositoriesSuccess(searchActive = false)
        coEvery { searchRepository.startSearch() } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.toggleSearch()
        viewModel.toggleSearch()
        advanceUntilIdle()

        coVerify(exactly = 1) { searchRepository.startSearch() }
    }

    @Test
    fun `toggleSearch does nothing when not paired`() = runTest {
        val notPaired = PairingStatusResponse(paired = false, deviceId = null)
        coEvery { pairingRepository.getStatus() } returns Result.success(notPaired)
        coEvery { searchRepository.getStatus() } returns Result.success(searchStatusInactive)
        coEvery { rideRepository.getEvents(limit = 3, offset = 0) } returns Result.success(ridesResponse)
        coEvery { authRepository.getProfile() } returns Result.success(profileVerified)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.toggleSearch()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isSearchPending)
        coVerify(exactly = 0) { searchRepository.startSearch() }
        coVerify(exactly = 0) { searchRepository.stopSearch() }
    }

    @Test
    fun `toggleSearch failure clears pending state and sets error`() = runTest {
        stubAllRepositoriesSuccess(searchActive = false)
        coEvery { searchRepository.startSearch() } returns Result.failure(IOException("Network error"))

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.toggleSearch()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isSearchPending)
        assertNull(state.pendingSearchAction)
        assertEquals("Network error", state.error)
    }

    @Test
    fun `toggleSearch shows email not verified dialog on 403 EMAIL_NOT_VERIFIED`() = runTest {
        stubAllRepositoriesSuccess(searchActive = false)
        coEvery { searchRepository.startSearch() } returns Result.failure(
            ApiException("Please verify your email to start searching", 403, "EMAIL_NOT_VERIFIED")
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.toggleSearch()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.showEmailNotVerifiedDialog)
        assertFalse(state.isSearchPending)
        assertNull(state.pendingSearchAction)
        assertNull(state.error)
    }

    @Test
    fun `toggleSearch shows generic error for non-EMAIL_NOT_VERIFIED failure`() = runTest {
        stubAllRepositoriesSuccess(searchActive = false)
        coEvery { searchRepository.startSearch() } returns Result.failure(
            ApiException("No paired device", 400, "NO_PAIRED_DEVICE")
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.toggleSearch()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.showEmailNotVerifiedDialog)
        assertEquals("No paired device", state.error)
    }

    @Test
    fun `dismissEmailNotVerifiedDialog clears dialog state`() = runTest {
        stubAllRepositoriesSuccess(searchActive = false)
        coEvery { searchRepository.startSearch() } returns Result.failure(
            ApiException("Please verify your email to start searching", 403, "EMAIL_NOT_VERIFIED")
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.toggleSearch()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.showEmailNotVerifiedDialog)

        viewModel.dismissEmailNotVerifiedDialog()

        assertFalse(viewModel.uiState.value.showEmailNotVerifiedDialog)
    }

    // endregion

    // region Pending state clearing on refresh

    @Test
    fun `pending state clears when refresh confirms search started`() = runTest {
        stubAllRepositoriesSuccess(searchActive = false)
        coEvery { searchRepository.startSearch() } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.toggleSearch()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isSearchPending)

        // Server now confirms search is active
        coEvery { searchRepository.getStatus() } returns Result.success(searchStatus)

        viewModel.refresh()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isSearchPending)
        assertNull(state.pendingSearchAction)
        assertTrue(state.searchStatus!!.isActive)
    }

    @Test
    fun `pending state clears when refresh confirms search stopped`() = runTest {
        stubAllRepositoriesSuccess()
        coEvery { searchRepository.stopSearch() } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.toggleSearch()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isSearchPending)

        // Server now confirms search is stopped
        coEvery { searchRepository.getStatus() } returns Result.success(searchStatusInactive)

        viewModel.refresh()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isSearchPending)
        assertNull(state.pendingSearchAction)
        assertFalse(state.searchStatus!!.isActive)
    }

    @Test
    fun `pending state persists when refresh does not confirm change`() = runTest {
        stubAllRepositoriesSuccess(searchActive = false)
        coEvery { searchRepository.startSearch() } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.toggleSearch()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isSearchPending)

        // Server still reports search as inactive (not confirmed yet)
        viewModel.refresh()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isSearchPending)
        assertEquals(SearchAction.START, state.pendingSearchAction)
    }

    // endregion

    // region Email verification state

    @Test
    fun `unverified user has emailVerified false and userEmail set`() = runTest {
        stubAllRepositoriesSuccess(profile = profileUnverified)

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(false, state.emailVerified)
        assertEquals("driver@example.com", state.userEmail)
    }

    @Test
    fun `verified user has emailVerified true`() = runTest {
        stubAllRepositoriesSuccess(profile = profileVerified)

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(true, state.emailVerified)
        assertEquals("driver@example.com", state.userEmail)
    }

    @Test
    fun `emailVerified updates to true after refresh`() = runTest {
        stubAllRepositoriesSuccess(profile = profileUnverified)

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(false, viewModel.uiState.value.emailVerified)

        // User verified email; refresh returns verified profile
        coEvery { authRepository.getProfile() } returns Result.success(profileVerified)

        viewModel.refresh()
        advanceUntilIdle()

        assertEquals(true, viewModel.uiState.value.emailVerified)
    }

    @Test
    fun `profile failure preserves previous emailVerified state`() = runTest {
        stubAllRepositoriesSuccess(profile = profileUnverified)

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(false, viewModel.uiState.value.emailVerified)

        // Profile call fails on refresh
        coEvery { authRepository.getProfile() } returns Result.failure(IOException("Network error"))

        viewModel.refresh()
        advanceUntilIdle()

        // Previous state preserved
        assertEquals(false, viewModel.uiState.value.emailVerified)
        assertEquals("driver@example.com", viewModel.uiState.value.userEmail)
    }

    @Test
    fun `emailVerified defaults to null before data loads`() = runTest {
        stubAllRepositoriesSuccess()

        val viewModel = createViewModel()

        // Before coroutines execute
        assertNull(viewModel.uiState.value.emailVerified)
        assertNull(viewModel.uiState.value.userEmail)
    }

    // endregion

    // region Dismiss error

    @Test
    fun dismissError_clearsErrorState() = runTest {
        stubAllRepositoriesSuccess()
        coEvery { searchRepository.getStatus() } returns Result.failure(IOException("Fail"))

        val viewModel = createViewModel()
        advanceUntilIdle()

        // Error should be set after fetch failure
        assertEquals("Fail", viewModel.uiState.value.error)

        viewModel.dismissError()

        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun dismissError_preservesOtherState() = runTest {
        stubAllRepositoriesSuccess()
        coEvery { searchRepository.getStatus() } returns Result.failure(IOException("Fail"))

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.dismissError()

        val state = viewModel.uiState.value
        assertNull(state.error)
        // Other state fields should remain
        assertEquals(pairingStatus, state.pairingStatus)
        assertEquals(listOf(rideEvent), state.recentRides)
    }

    // endregion

    // region Helper

    private fun stubAllRepositoriesSuccess(
        searchActive: Boolean = true,
        profile: ProfileResponse = profileVerified,
    ) {
        val search = if (searchActive) searchStatus else searchStatusInactive
        coEvery { pairingRepository.getStatus() } returns Result.success(pairingStatus)
        coEvery { searchRepository.getStatus() } returns Result.success(search)
        coEvery { rideRepository.getEvents(limit = 3, offset = 0) } returns Result.success(ridesResponse)
        coEvery { authRepository.getProfile() } returns Result.success(profile)
    }

    // endregion
}
