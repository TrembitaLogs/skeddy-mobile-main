package com.skeddy.main.ui.filters

import com.skeddy.main.R
import com.skeddy.main.data.remote.models.FiltersResponse
import com.skeddy.main.data.remote.models.OkResponse
import com.skeddy.main.data.remote.models.UpdateFiltersRequest
import com.skeddy.main.data.repository.FilterRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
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
import java.io.IOException
import java.time.DayOfWeek
import java.time.LocalTime

@OptIn(ExperimentalCoroutinesApi::class)
class FiltersViewModelTest {

    private lateinit var filterRepository: FilterRepository
    private val testDispatcher = StandardTestDispatcher()

    private val sampleFiltersResponse = FiltersResponse(
        minPrice = 30.0,
        startTime = "07:00",
        workingTime = 12,
        workingDays = listOf("MON", "TUE", "WED", "THU", "FRI"),
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        filterRepository = mockk()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun stubLoadSuccess(filters: FiltersResponse = sampleFiltersResponse) {
        coEvery { filterRepository.getFilters() } returns Result.success(filters)
    }

    private fun stubLoadFailure(exception: Exception = IOException("Network unreachable")) {
        coEvery { filterRepository.getFilters() } returns Result.failure(exception)
    }

    private fun createViewModel(): FiltersViewModel {
        return FiltersViewModel(filterRepository)
    }

    // region init - load filters

    @Test
    fun `init loads filters from repository`() = runTest {
        stubLoadSuccess()

        val viewModel = createViewModel()
        advanceUntilIdle()

        coVerify(exactly = 1) { filterRepository.getFilters() }
    }

    @Test
    fun `init maps API response to uiState correctly`() = runTest {
        stubLoadSuccess()

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(4, state.minPriceIndex) // $30 is index 4
        assertEquals(LocalTime.of(7, 0), state.startTime)
        assertEquals(12, state.workingTime)
        assertEquals(
            setOf(
                DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY,
            ),
            state.workingDays,
        )
        assertFalse(state.isLoading)
        assertNull(state.errorResId)
    }

    @Test
    fun `init sets isLoading true during fetch`() = runTest {
        stubLoadSuccess()

        val viewModel = createViewModel()

        assertTrue(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `init sets isLoading false after fetch completes`() = runTest {
        stubLoadSuccess()

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `init sets error on load failure`() = runTest {
        stubLoadFailure()

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertNotNull(state.errorResId)
        assertEquals(R.string.error_network, state.errorResId)
    }

    @Test
    fun `init uses default values for unknown min_price`() = runTest {
        val filters = sampleFiltersResponse.copy(minPrice = 999.0)
        stubLoadSuccess(filters)

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(DEFAULT_MIN_PRICE_INDEX, viewModel.uiState.value.minPriceIndex)
    }

    @Test
    fun `init uses default start time for malformed time string`() = runTest {
        val filters = sampleFiltersResponse.copy(startTime = "invalid")
        stubLoadSuccess(filters)

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(DEFAULT_START_TIME, viewModel.uiState.value.startTime)
    }

    // endregion

    // region updateMinPrice

    @Test
    fun `updateMinPrice changes minPriceIndex in uiState`() = runTest {
        stubLoadSuccess()

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.updateMinPrice(5) // $100

        assertEquals(5, viewModel.uiState.value.minPriceIndex)
    }

    @Test
    fun `updateMinPrice ignores invalid index`() = runTest {
        stubLoadSuccess()

        val viewModel = createViewModel()
        advanceUntilIdle()

        val indexBefore = viewModel.uiState.value.minPriceIndex

        viewModel.updateMinPrice(-1)
        assertEquals(indexBefore, viewModel.uiState.value.minPriceIndex)

        viewModel.updateMinPrice(FiltersViewModel.MIN_PRICE_OPTIONS.size)
        assertEquals(indexBefore, viewModel.uiState.value.minPriceIndex)
    }

    // endregion

    // region updateStartTime

    @Test
    fun `updateStartTime changes startTime in uiState`() = runTest {
        stubLoadSuccess()

        val viewModel = createViewModel()
        advanceUntilIdle()

        val newTime = LocalTime.of(14, 30)
        viewModel.updateStartTime(newTime)

        assertEquals(newTime, viewModel.uiState.value.startTime)
    }

    // endregion

    // region updateWorkingTime

    @Test
    fun `updateWorkingTime changes workingTime in uiState`() = runTest {
        stubLoadSuccess()

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.updateWorkingTime(8)

        assertEquals(8, viewModel.uiState.value.workingTime)
    }

    @Test
    fun `updateWorkingTime ignores out of range values`() = runTest {
        stubLoadSuccess()

        val viewModel = createViewModel()
        advanceUntilIdle()

        val timeBefore = viewModel.uiState.value.workingTime

        viewModel.updateWorkingTime(0)
        assertEquals(timeBefore, viewModel.uiState.value.workingTime)

        viewModel.updateWorkingTime(25)
        assertEquals(timeBefore, viewModel.uiState.value.workingTime)
    }

    // endregion

    // region toggleDay

    @Test
    fun `toggleDay removes day when already selected`() = runTest {
        stubLoadSuccess()

        val viewModel = createViewModel()
        advanceUntilIdle()

        // sampleFiltersResponse has MON-FRI
        assertTrue(viewModel.uiState.value.workingDays.contains(DayOfWeek.MONDAY))

        viewModel.toggleDay(DayOfWeek.MONDAY)

        assertFalse(viewModel.uiState.value.workingDays.contains(DayOfWeek.MONDAY))
    }

    @Test
    fun `toggleDay adds day when not selected`() = runTest {
        stubLoadSuccess()

        val viewModel = createViewModel()
        advanceUntilIdle()

        // sampleFiltersResponse has MON-FRI, no SAT
        assertFalse(viewModel.uiState.value.workingDays.contains(DayOfWeek.SATURDAY))

        viewModel.toggleDay(DayOfWeek.SATURDAY)

        assertTrue(viewModel.uiState.value.workingDays.contains(DayOfWeek.SATURDAY))
    }

    // endregion

    // region saveFilters - validation

    @Test
    fun `saveFilters does not call repository when workingDays is empty`() = runTest {
        stubLoadSuccess()

        val viewModel = createViewModel()
        advanceUntilIdle()

        // Remove all days
        for (day in DayOfWeek.entries) {
            if (day in viewModel.uiState.value.workingDays) {
                viewModel.toggleDay(day)
            }
        }
        assertTrue(viewModel.uiState.value.workingDays.isEmpty())

        viewModel.saveFilters()
        advanceUntilIdle()

        coVerify(exactly = 0) { filterRepository.updateFilters(any()) }
    }

    @Test
    fun `saveFilters does not call repository when already saving`() = runTest {
        stubLoadSuccess()
        coEvery { filterRepository.updateFilters(any()) } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.saveFilters()
        viewModel.saveFilters()
        advanceUntilIdle()

        coVerify(exactly = 1) { filterRepository.updateFilters(any()) }
    }

    // endregion

    // region saveFilters - isSaving state

    @Test
    fun `saveFilters sets isSaving true during request`() = runTest {
        stubLoadSuccess()
        coEvery { filterRepository.updateFilters(any()) } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.saveFilters()

        assertTrue(viewModel.uiState.value.isSaving)
    }

    @Test
    fun `saveFilters sets isSaving false after successful save`() = runTest {
        stubLoadSuccess()
        coEvery { filterRepository.updateFilters(any()) } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.saveFilters()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isSaving)
        assertNull(viewModel.uiState.value.errorResId)
    }

    // endregion

    // region saveFilters - success

    @Test
    fun `saveFilters emits success event on successful save`() = runTest {
        stubLoadSuccess()
        coEvery { filterRepository.updateFilters(any()) } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.saveFilters()
        advanceUntilIdle()

        val event = viewModel.saveSuccessEvent.first()
        assertEquals(Unit, event)
    }

    @Test
    fun `saveFilters sends correct request to repository`() = runTest {
        stubLoadSuccess()
        coEvery { filterRepository.updateFilters(any()) } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        // State after load: minPriceIndex=2 ($30), startTime=07:00, workingTime=12, days=MON-FRI
        viewModel.saveFilters()
        advanceUntilIdle()

        coVerify(exactly = 1) {
            filterRepository.updateFilters(
                match { request ->
                    request.minPrice == 30.0
                        && request.startTime == "07:00"
                        && request.workingTime == 12
                        && request.workingDays.toSet() == setOf("MON", "TUE", "WED", "THU", "FRI")
                }
            )
        }
    }

    // endregion

    // region saveFilters - error

    @Test
    fun `saveFilters sets error on API failure`() = runTest {
        stubLoadSuccess()
        coEvery { filterRepository.updateFilters(any()) } returns Result.failure(
            IOException("Network error")
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.saveFilters()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isSaving)
        assertEquals(R.string.error_network, state.errorResId)
    }

    @Test
    fun `saveFilters sets server error on HttpException`() = runTest {
        stubLoadSuccess()
        coEvery { filterRepository.updateFilters(any()) } returns Result.failure(
            retrofit2.HttpException(
                retrofit2.Response.error<OkResponse>(422, "Validation error".toResponseBody(null))
            )
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.saveFilters()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isSaving)
        assertEquals(R.string.error_server, state.errorResId)
    }

    // endregion

    // region clearError

    @Test
    fun `clearError resets errorResId to null`() = runTest {
        stubLoadFailure()

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorResId)

        viewModel.clearError()

        assertNull(viewModel.uiState.value.errorResId)
    }

    // endregion
}
