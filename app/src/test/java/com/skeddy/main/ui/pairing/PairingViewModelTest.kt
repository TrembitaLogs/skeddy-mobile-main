package com.skeddy.main.ui.pairing

import com.skeddy.main.R
import com.skeddy.main.data.remote.models.PairingCodeResponse
import com.skeddy.main.data.remote.models.PairingStatusResponse
import com.skeddy.main.data.repository.PairingRepository
import com.skeddy.main.ui.pairing.PairingViewModel.Companion.COUNTDOWN_DURATION_SECONDS
import com.skeddy.main.ui.pairing.PairingViewModel.Companion.POLLING_INTERVAL_MS
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class PairingViewModelTest {

    private lateinit var pairingRepository: PairingRepository
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        pairingRepository = mockk()
        // Default mock for polling — prevents MockKException in tests that trigger generateCode success
        coEvery { pairingRepository.getStatus() } returns Result.success(notPairedResponse)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): PairingViewModel {
        return PairingViewModel(pairingRepository)
    }

    // region Helper data

    private val codeResponse = PairingCodeResponse(
        code = "482917",
        expiresAt = "2026-02-09T15:05:00Z",
    )

    private val notPairedResponse = PairingStatusResponse(
        paired = false,
        deviceId = null,
    )

    private val pairedResponse = PairingStatusResponse(
        paired = true,
        deviceId = "android_device_unique_id",
    )

    // endregion

    // region Initial state

    @Test
    fun `uiState initializes with default values`() = runTest {
        val viewModel = createViewModel()

        val state = viewModel.uiState.value
        assertNull(state.code)
        assertEquals(0, state.remainingSeconds)
        assertFalse(state.isLoading)
        assertFalse(state.isPolling)
        assertFalse(state.pairingSuccess)
        assertNull(state.errorResId)
    }

    // endregion

    // region generateCode — success

    @Test
    fun `generateCode updates code on successful API response`() = runTest {
        coEvery { pairingRepository.generateCode() } returns Result.success(codeResponse)

        val viewModel = createViewModel()
        viewModel.generateCode()
        runCurrent()

        assertEquals("482917", viewModel.uiState.value.code)
        assertFalse(viewModel.uiState.value.isLoading)
        assertNull(viewModel.uiState.value.errorResId)
    }

    @Test
    fun `generateCode sets remainingSeconds to countdown duration`() = runTest {
        coEvery { pairingRepository.generateCode() } returns Result.success(codeResponse)

        val viewModel = createViewModel()
        viewModel.generateCode()
        runCurrent()

        assertEquals(COUNTDOWN_DURATION_SECONDS, viewModel.uiState.value.remainingSeconds)
    }

    @Test
    fun `generateCode calls repository exactly once`() = runTest {
        coEvery { pairingRepository.generateCode() } returns Result.success(codeResponse)

        val viewModel = createViewModel()
        viewModel.generateCode()
        advanceUntilIdle()

        coVerify(exactly = 1) { pairingRepository.generateCode() }
    }

    // endregion

    // region generateCode — loading state

    @Test
    fun `generateCode sets isLoading to true immediately`() = runTest {
        coEvery { pairingRepository.generateCode() } returns Result.success(codeResponse)

        val viewModel = createViewModel()
        viewModel.generateCode()

        assertTrue(viewModel.uiState.value.isLoading)
        assertNull(viewModel.uiState.value.errorResId)
        assertNull(viewModel.uiState.value.code)
    }

    @Test
    fun `generateCode clears previous error when starting`() = runTest {
        coEvery { pairingRepository.generateCode() } returns Result.failure(IOException())

        val viewModel = createViewModel()
        viewModel.generateCode()
        runCurrent()

        assertNotNull(viewModel.uiState.value.errorResId)

        // Retry with success
        coEvery { pairingRepository.generateCode() } returns Result.success(codeResponse)
        viewModel.generateCode()

        assertNull(viewModel.uiState.value.errorResId)
        assertTrue(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `isLoading becomes false after successful generateCode`() = runTest {
        coEvery { pairingRepository.generateCode() } returns Result.success(codeResponse)

        val viewModel = createViewModel()
        viewModel.generateCode()
        runCurrent()

        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `isLoading becomes false after failed generateCode`() = runTest {
        coEvery { pairingRepository.generateCode() } returns Result.failure(IOException())

        val viewModel = createViewModel()
        viewModel.generateCode()
        runCurrent()

        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `duplicate generateCode call is ignored while loading`() = runTest {
        coEvery { pairingRepository.generateCode() } returns Result.success(codeResponse)

        val viewModel = createViewModel()
        viewModel.generateCode()
        viewModel.generateCode()
        advanceUntilIdle()

        coVerify(exactly = 1) { pairingRepository.generateCode() }
    }

    // endregion

    // region generateCode — error mapping

    @Test
    fun `generateCode with network error shows network error`() = runTest {
        coEvery { pairingRepository.generateCode() } returns Result.failure(IOException())

        val viewModel = createViewModel()
        viewModel.generateCode()
        runCurrent()

        assertEquals(R.string.error_network, viewModel.uiState.value.errorResId)
        assertFalse(viewModel.uiState.value.isLoading)
        assertNull(viewModel.uiState.value.code)
    }

    @Test
    fun `generateCode with HTTP error shows server error`() = runTest {
        val httpException = HttpException(
            Response.error<Any>(503, "".toResponseBody(null))
        )
        coEvery { pairingRepository.generateCode() } returns Result.failure(httpException)

        val viewModel = createViewModel()
        viewModel.generateCode()
        runCurrent()

        assertEquals(R.string.error_server, viewModel.uiState.value.errorResId)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `generateCode with unexpected error shows unknown error`() = runTest {
        coEvery {
            pairingRepository.generateCode()
        } returns Result.failure(RuntimeException("unexpected"))

        val viewModel = createViewModel()
        viewModel.generateCode()
        runCurrent()

        assertEquals(R.string.error_unknown, viewModel.uiState.value.errorResId)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    // endregion

    // region Countdown timer

    @Test
    fun `countdown timer decrements remainingSeconds every second`() = runTest {
        coEvery { pairingRepository.generateCode() } returns Result.success(codeResponse)

        val viewModel = createViewModel()
        viewModel.generateCode()
        runCurrent()

        assertEquals(COUNTDOWN_DURATION_SECONDS, viewModel.uiState.value.remainingSeconds)

        advanceTimeBy(1_000)
        runCurrent()
        assertEquals(COUNTDOWN_DURATION_SECONDS - 1, viewModel.uiState.value.remainingSeconds)

        advanceTimeBy(1_000)
        runCurrent()
        assertEquals(COUNTDOWN_DURATION_SECONDS - 2, viewModel.uiState.value.remainingSeconds)
    }

    @Test
    fun `timer stops at zero and clears code`() = runTest {
        coEvery { pairingRepository.generateCode() } returns Result.success(codeResponse)

        val viewModel = createViewModel()
        viewModel.generateCode()
        runCurrent()

        advanceTimeBy(COUNTDOWN_DURATION_SECONDS * 1_000L)
        runCurrent()

        assertEquals(0, viewModel.uiState.value.remainingSeconds)
        assertNull(viewModel.uiState.value.code)
    }

    @Test
    fun `timer shows expired error when reaching zero`() = runTest {
        coEvery { pairingRepository.generateCode() } returns Result.success(codeResponse)

        val viewModel = createViewModel()
        viewModel.generateCode()
        runCurrent()

        advanceTimeBy(COUNTDOWN_DURATION_SECONDS * 1_000L)
        runCurrent()

        assertEquals(R.string.error_pairing_code_expired, viewModel.uiState.value.errorResId)
    }

    @Test
    fun `timer does not decrement below zero`() = runTest {
        coEvery { pairingRepository.generateCode() } returns Result.success(codeResponse)

        val viewModel = createViewModel()
        viewModel.generateCode()
        runCurrent()

        // Advance well past the countdown
        advanceTimeBy((COUNTDOWN_DURATION_SECONDS + 60) * 1_000L)
        runCurrent()

        assertEquals(0, viewModel.uiState.value.remainingSeconds)
    }

    @Test
    fun `code remains set during countdown`() = runTest {
        coEvery { pairingRepository.generateCode() } returns Result.success(codeResponse)

        val viewModel = createViewModel()
        viewModel.generateCode()
        runCurrent()

        // Advance 10 seconds — code should still be set
        advanceTimeBy(10_000)
        runCurrent()

        assertEquals("482917", viewModel.uiState.value.code)
        assertEquals(COUNTDOWN_DURATION_SECONDS - 10, viewModel.uiState.value.remainingSeconds)
    }

    // endregion

    // region cancelPairing

    @Test
    fun `cancelPairing resets state to default`() = runTest {
        coEvery { pairingRepository.generateCode() } returns Result.success(codeResponse)

        val viewModel = createViewModel()
        viewModel.generateCode()
        runCurrent()

        assertEquals("482917", viewModel.uiState.value.code)

        viewModel.cancelPairing()

        val state = viewModel.uiState.value
        assertNull(state.code)
        assertEquals(0, state.remainingSeconds)
        assertFalse(state.isLoading)
        assertFalse(state.isPolling)
        assertFalse(state.pairingSuccess)
        assertNull(state.errorResId)
    }

    @Test
    fun `cancelPairing stops countdown timer`() = runTest {
        coEvery { pairingRepository.generateCode() } returns Result.success(codeResponse)

        val viewModel = createViewModel()
        viewModel.generateCode()
        runCurrent()

        viewModel.cancelPairing()

        // Advance time — timer should not update state
        advanceTimeBy(5_000)
        runCurrent()

        assertEquals(0, viewModel.uiState.value.remainingSeconds)
        assertNull(viewModel.uiState.value.errorResId)
    }

    @Test
    fun `cancelPairing during loading resets state`() = runTest {
        coEvery { pairingRepository.generateCode() } returns Result.success(codeResponse)

        val viewModel = createViewModel()
        viewModel.generateCode()

        assertTrue(viewModel.uiState.value.isLoading)

        viewModel.cancelPairing()

        assertFalse(viewModel.uiState.value.isLoading)
        assertNull(viewModel.uiState.value.code)

        // The cancelled API call should not update state
        runCurrent()

        assertFalse(viewModel.uiState.value.isLoading)
        assertNull(viewModel.uiState.value.code)
    }

    @Test
    fun `generateCode works after cancelPairing`() = runTest {
        coEvery { pairingRepository.generateCode() } returns Result.success(codeResponse)

        val viewModel = createViewModel()
        viewModel.generateCode()
        runCurrent()

        viewModel.cancelPairing()

        // Generate again
        val newResponse = PairingCodeResponse(code = "999999", expiresAt = "2026-02-09T15:10:00Z")
        coEvery { pairingRepository.generateCode() } returns Result.success(newResponse)

        viewModel.generateCode()
        runCurrent()

        assertEquals("999999", viewModel.uiState.value.code)
        assertEquals(COUNTDOWN_DURATION_SECONDS, viewModel.uiState.value.remainingSeconds)
    }

    // endregion

    // region Polling

    @Test
    fun `polling starts after successful code generation`() = runTest {
        coEvery { pairingRepository.generateCode() } returns Result.success(codeResponse)

        val viewModel = createViewModel()
        viewModel.generateCode()
        runCurrent()

        assertTrue(viewModel.uiState.value.isPolling)
    }

    @Test
    fun `polling calls getStatus every 3 seconds`() = runTest {
        coEvery { pairingRepository.generateCode() } returns Result.success(codeResponse)

        val viewModel = createViewModel()
        viewModel.generateCode()
        runCurrent()

        // No calls yet (first poll is after 3s delay)
        coVerify(exactly = 0) { pairingRepository.getStatus() }

        // After 3s: 1st poll
        advanceTimeBy(POLLING_INTERVAL_MS)
        runCurrent()
        coVerify(exactly = 1) { pairingRepository.getStatus() }

        // After 6s: 2nd poll
        advanceTimeBy(POLLING_INTERVAL_MS)
        runCurrent()
        coVerify(exactly = 2) { pairingRepository.getStatus() }

        // After 9s: 3rd poll
        advanceTimeBy(POLLING_INTERVAL_MS)
        runCurrent()
        coVerify(exactly = 3) { pairingRepository.getStatus() }
    }

    @Test
    fun `polling stops and sets pairingSuccess when paired is true`() = runTest {
        coEvery { pairingRepository.generateCode() } returns Result.success(codeResponse)
        coEvery { pairingRepository.getStatus() } returns Result.success(pairedResponse)

        val viewModel = createViewModel()
        viewModel.generateCode()
        runCurrent()

        // First poll at 3s detects pairing
        advanceTimeBy(POLLING_INTERVAL_MS)
        runCurrent()

        assertTrue(viewModel.uiState.value.pairingSuccess)
        assertFalse(viewModel.uiState.value.isPolling)

        // No more API calls after success
        advanceTimeBy(POLLING_INTERVAL_MS * 2)
        runCurrent()
        coVerify(exactly = 1) { pairingRepository.getStatus() }
    }

    @Test
    fun `polling stops when cancelPairing is called`() = runTest {
        coEvery { pairingRepository.generateCode() } returns Result.success(codeResponse)

        val viewModel = createViewModel()
        viewModel.generateCode()
        runCurrent()

        assertTrue(viewModel.uiState.value.isPolling)

        viewModel.cancelPairing()

        assertFalse(viewModel.uiState.value.isPolling)

        // No polls should have happened and no future polls should occur
        advanceTimeBy(POLLING_INTERVAL_MS * 2)
        runCurrent()
        coVerify(exactly = 0) { pairingRepository.getStatus() }
    }

    @Test
    fun `polling stops when timer expires`() = runTest {
        coEvery { pairingRepository.generateCode() } returns Result.success(codeResponse)

        val viewModel = createViewModel()
        viewModel.generateCode()
        runCurrent()

        assertTrue(viewModel.uiState.value.isPolling)

        // Advance past the full countdown
        advanceTimeBy(COUNTDOWN_DURATION_SECONDS * 1_000L + 1_000L)
        runCurrent()

        assertFalse(viewModel.uiState.value.isPolling)
        assertEquals(0, viewModel.uiState.value.remainingSeconds)
    }

    @Test
    fun `onCleared cancels pollingJob`() = runTest {
        coEvery { pairingRepository.generateCode() } returns Result.success(codeResponse)

        val viewModel = createViewModel()
        viewModel.generateCode()
        runCurrent()

        assertTrue(viewModel.uiState.value.isPolling)

        // First poll at 3s
        advanceTimeBy(POLLING_INTERVAL_MS)
        runCurrent()
        coVerify(exactly = 1) { pairingRepository.getStatus() }

        // Invoke onCleared via reflection to simulate ViewModel destruction
        val method = viewModel.javaClass.getDeclaredMethod("onCleared")
        method.isAccessible = true
        method.invoke(viewModel)

        // No more polls should happen after cleanup
        advanceTimeBy(POLLING_INTERVAL_MS * 3)
        runCurrent()
        coVerify(exactly = 1) { pairingRepository.getStatus() }
    }

    // endregion

    // region dismissError

    @Test
    fun `dismissError removes error from state`() = runTest {
        coEvery { pairingRepository.generateCode() } returns Result.failure(IOException())

        val viewModel = createViewModel()
        viewModel.generateCode()
        runCurrent()

        assertEquals(R.string.error_network, viewModel.uiState.value.errorResId)

        viewModel.dismissError()

        assertNull(viewModel.uiState.value.errorResId)
    }

    @Test
    fun `dismissError does not affect loading state`() = runTest {
        coEvery { pairingRepository.generateCode() } returns Result.success(codeResponse)

        val viewModel = createViewModel()
        viewModel.generateCode()
        assertTrue(viewModel.uiState.value.isLoading)

        viewModel.dismissError()

        assertTrue(viewModel.uiState.value.isLoading)
    }

    // endregion
}
