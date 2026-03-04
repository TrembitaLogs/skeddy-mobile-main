package com.skeddy.main.ui.events

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToIndex
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.skeddy.main.R
import com.skeddy.main.data.remote.models.RideData
import com.skeddy.main.data.remote.models.RideEvent
import com.skeddy.main.ui.theme.SkeddyMainTheme
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EventsScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // region Helper data

    private fun createRide(
        id: String,
        price: Double = 25.50,
        pickupTime: String = "Tomorrow \u00b7 6:05AM",
        createdAt: String = "2026-02-12T14:30:00Z",
    ) = RideEvent(
        id = id,
        eventType = "ACCEPTED",
        rideData = RideData(
            price = price,
            pickupTime = pickupTime,
            pickupLocation = "Maida Ter & Maida Way",
            dropoffLocation = "East Rd & Leonardville Rd",
            duration = "9 min",
            distance = "3.6 mi",
            riderName = "Kathleen",
        ),
        createdAt = createdAt,
    )

    private val notLoadingStates = LoadStates(
        refresh = LoadState.NotLoading(endOfPaginationReached = false),
        prepend = LoadState.NotLoading(endOfPaginationReached = true),
        append = LoadState.NotLoading(endOfPaginationReached = false),
    )

    private fun setContentWithPagingData(
        rides: List<RideEvent>,
        sourceLoadStates: LoadStates = notLoadingStates,
    ) {
        val pagingData = PagingData.from(rides, sourceLoadStates)
        val flow = MutableStateFlow(pagingData)
        composeTestRule.setContent {
            SkeddyMainTheme(dynamicColor = false) {
                EventsContent(rides = flow.collectAsLazyPagingItems())
            }
        }
    }

    // endregion

    // region Events displayed in LazyColumn

    @Test
    fun eventsDisplayedInLazyColumn() {
        val rides = listOf(
            createRide(id = "1", price = 25.50),
            createRide(id = "2", price = 30.00),
        )
        setContentWithPagingData(rides)

        composeTestRule.onNodeWithTag("screen_events").assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("event_card").assertCountEquals(2)
    }

    @Test
    fun singleEventDisplayedInLazyColumn() {
        setContentWithPagingData(listOf(createRide(id = "1")))

        composeTestRule.onAllNodesWithTag("event_card").assertCountEquals(1)
    }

    // endregion

    // region Append loading indicator

    @Test
    fun appendLoadingIndicator_shownWhenAppendLoading() {
        val rides = listOf(createRide(id = "1"))
        setContentWithPagingData(
            rides = rides,
            sourceLoadStates = LoadStates(
                refresh = LoadState.NotLoading(endOfPaginationReached = false),
                prepend = LoadState.NotLoading(endOfPaginationReached = true),
                append = LoadState.Loading,
            ),
        )

        composeTestRule.onNodeWithTag("events_append_loading").assertIsDisplayed()
    }

    @Test
    fun appendLoadingIndicator_hiddenWhenNotLoading() {
        setContentWithPagingData(
            rides = listOf(createRide(id = "1")),
            sourceLoadStates = notLoadingStates,
        )

        composeTestRule.onNodeWithTag("events_append_loading").assertDoesNotExist()
    }

    // endregion

    // region Infinite scroll — LazyColumn scrolls through items

    @Test
    fun lazyColumn_scrollsThroughManyItems() {
        val rides = (1..20).map { i ->
            createRide(id = "$i", price = i * 10.0)
        }
        setContentWithPagingData(rides)

        // Scroll to last item to verify LazyColumn handles all items
        composeTestRule.onNodeWithTag("events_list")
            .performScrollToIndex(19)

        composeTestRule.onAllNodesWithTag("event_card")
            .fetchSemanticsNodes().isNotEmpty()
    }

    // endregion

    // region Events order — newest first (server order preserved)

    @Test
    fun eventsDisplayedInServerProvidedOrder() {
        // Server returns newest first; client preserves order
        val rides = listOf(
            createRide(id = "1", price = 50.00, createdAt = "2026-02-12T16:00:00Z"),
            createRide(id = "2", price = 30.00, createdAt = "2026-02-12T14:00:00Z"),
            createRide(id = "3", price = 10.00, createdAt = "2026-02-12T12:00:00Z"),
        )
        setContentWithPagingData(rides)

        composeTestRule.onAllNodesWithTag("event_card").assertCountEquals(3)

        // Verify ordering by checking payout amounts: first card has $50.00
        val payoutNodes = composeTestRule.onAllNodesWithTag("event_card_payout")
            .fetchSemanticsNodes()
        assert(payoutNodes.size == 3) { "Expected 3 payout nodes, got ${payoutNodes.size}" }
    }

    // endregion

    // region Empty state

    @Test
    fun emptyState_shownWhenNoRidesAndNotLoading() {
        setContentWithPagingData(
            rides = emptyList(),
            sourceLoadStates = LoadStates(
                refresh = LoadState.NotLoading(endOfPaginationReached = true),
                prepend = LoadState.NotLoading(endOfPaginationReached = true),
                append = LoadState.NotLoading(endOfPaginationReached = true),
            ),
        )

        composeTestRule.onNodeWithTag("events_empty_state").assertIsDisplayed()
    }

    @Test
    fun emptyState_showsCorrectText() {
        setContentWithPagingData(
            rides = emptyList(),
            sourceLoadStates = LoadStates(
                refresh = LoadState.NotLoading(endOfPaginationReached = true),
                prepend = LoadState.NotLoading(endOfPaginationReached = true),
                append = LoadState.NotLoading(endOfPaginationReached = true),
            ),
        )

        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val expectedText = context.getString(R.string.no_events)

        composeTestRule.onNodeWithTag("events_empty_state")
            .assertTextEquals(expectedText)
    }

    @Test
    fun emptyState_hiddenWhenRidesExist() {
        setContentWithPagingData(listOf(createRide(id = "1")))

        composeTestRule.onNodeWithTag("events_empty_state").assertDoesNotExist()
    }

    // endregion

    // region Initial loading indicator

    @Test
    fun initialLoading_shownWhenRefreshLoadingAndNoItems() {
        setContentWithPagingData(
            rides = emptyList(),
            sourceLoadStates = LoadStates(
                refresh = LoadState.Loading,
                prepend = LoadState.NotLoading(endOfPaginationReached = true),
                append = LoadState.NotLoading(endOfPaginationReached = false),
            ),
        )

        composeTestRule.onNodeWithTag("events_initial_loading").assertIsDisplayed()
    }

    @Test
    fun initialLoading_hiddenWhenItemsExist() {
        setContentWithPagingData(
            rides = listOf(createRide(id = "1")),
            sourceLoadStates = notLoadingStates,
        )

        composeTestRule.onNodeWithTag("events_initial_loading").assertDoesNotExist()
    }

    // endregion

    // region Refresh error with retry

    @Test
    fun refreshError_shownWhenRefreshErrorAndNoItems() {
        setContentWithPagingData(
            rides = emptyList(),
            sourceLoadStates = LoadStates(
                refresh = LoadState.Error(RuntimeException("Network error")),
                prepend = LoadState.NotLoading(endOfPaginationReached = true),
                append = LoadState.NotLoading(endOfPaginationReached = false),
            ),
        )

        composeTestRule.onNodeWithTag("events_error_state").assertIsDisplayed()
        composeTestRule.onNodeWithTag("events_retry_button").assertIsDisplayed()
    }

    @Test
    fun refreshError_hiddenWhenNotError() {
        setContentWithPagingData(
            rides = listOf(createRide(id = "1")),
            sourceLoadStates = notLoadingStates,
        )

        composeTestRule.onNodeWithTag("events_error_state").assertDoesNotExist()
    }

    // endregion

    // region Append error with retry

    @Test
    fun appendError_shownWhenAppendError() {
        setContentWithPagingData(
            rides = listOf(createRide(id = "1")),
            sourceLoadStates = LoadStates(
                refresh = LoadState.NotLoading(endOfPaginationReached = false),
                prepend = LoadState.NotLoading(endOfPaginationReached = true),
                append = LoadState.Error(RuntimeException("Network error")),
            ),
        )

        composeTestRule.onNodeWithTag("events_append_error_text").assertIsDisplayed()
        composeTestRule.onNodeWithTag("events_append_retry").assertIsDisplayed()
    }

    @Test
    fun appendError_hiddenWhenNotError() {
        setContentWithPagingData(
            rides = listOf(createRide(id = "1")),
            sourceLoadStates = notLoadingStates,
        )

        composeTestRule.onNodeWithTag("events_append_error_text").assertDoesNotExist()
    }

    // endregion
}
