package com.skeddy.main.ui.events

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.skeddy.main.data.paging.RidesPagingSource
import com.skeddy.main.data.remote.models.RideEvent
import com.skeddy.main.data.repository.RideRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EventsViewModelTest {

    private lateinit var rideRepository: RideRepository
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        rideRepository = mockk()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun stubRepository() {
        every { rideRepository.getRidesPagingSource(since = any()) } returns FakePagingSource()
    }

    private fun createViewModel(): EventsViewModel {
        return EventsViewModel(rideRepository)
    }

    // region Hilt injection — ViewModel constructs with RideRepository

    @Test
    fun `ViewModel constructs successfully with RideRepository`() {
        stubRepository()
        val viewModel = createViewModel()
        assertNotNull(viewModel)
    }

    @Test
    fun `rides flow is accessible after construction`() {
        stubRepository()
        val viewModel = createViewModel()
        assertNotNull(viewModel.rides)
    }

    // endregion

    // region rides Flow emits PagingData on subscription

    @Test
    fun `collecting rides flow invokes getRidesPagingSource`() = runTest {
        stubRepository()
        val viewModel = createViewModel()

        val job = launch { viewModel.rides.collect {} }
        advanceUntilIdle()
        job.cancel()

        verify(atLeast = 1) { rideRepository.getRidesPagingSource(since = any()) }
    }

    // endregion

    // region cachedIn preserves data across configuration changes

    @Test
    fun `rides property returns same Flow instance on multiple accesses`() {
        stubRepository()
        val viewModel = createViewModel()
        val flow1 = viewModel.rides
        val flow2 = viewModel.rides
        assertSame(flow1, flow2)
    }

    @Test
    fun `cachedIn shares PagingSource across concurrent collectors`() = runTest {
        var factoryCallCount = 0
        every { rideRepository.getRidesPagingSource(since = any()) } answers {
            factoryCallCount++
            FakePagingSource()
        }

        val viewModel = createViewModel()

        val job1 = launch { viewModel.rides.collect {} }
        val job2 = launch { viewModel.rides.collect {} }
        advanceUntilIdle()
        job1.cancel()
        job2.cancel()

        assertEquals(1, factoryCallCount)
    }

    // endregion

    // region PagingConfig has correct pageSize=50

    @Test
    fun `PagingConfig uses PAGE_SIZE constant equal to 50`() {
        // ViewModel uses RidesPagingSource.PAGE_SIZE in PagingConfig.
        // Verify the constant matches the required page size.
        assertEquals(50, RidesPagingSource.PAGE_SIZE)
    }

    // endregion

    // region Test helpers

    private class FakePagingSource : PagingSource<Int, RideEvent>() {
        override suspend fun load(params: LoadParams<Int>): LoadResult<Int, RideEvent> {
            return LoadResult.Page(
                data = emptyList(),
                prevKey = null,
                nextKey = null,
            )
        }

        override fun getRefreshKey(state: PagingState<Int, RideEvent>): Int? = null
    }

    // endregion
}
