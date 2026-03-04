package com.skeddy.main.ui.dashboard

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.skeddy.main.data.remote.models.PairingStatusResponse
import com.skeddy.main.data.remote.models.RideData
import com.skeddy.main.data.remote.models.RideEvent
import com.skeddy.main.data.remote.models.SearchStatusResponse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DashboardScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // region Helper data

    private val pairedStatus = PairingStatusResponse(paired = true, deviceId = "device-1")
    private val notPairedStatus = PairingStatusResponse(paired = false, deviceId = null)

    private val searchActiveOnline = SearchStatusResponse(
        isActive = true,
        isOnline = true,
        lastPingAt = "2026-02-12T14:00:00Z",
    )

    private val sampleRide = RideEvent(
        id = "ride-1",
        eventType = "ACCEPTED",
        rideData = RideData(
            price = 25.50,
            pickupTime = "Tomorrow \u00b7 6:05AM",
            pickupLocation = "Maida Ter & Maida Way",
            dropoffLocation = "East Rd & Leonardville Rd",
            duration = "9 min",
            distance = "3.6 mi",
            riderName = "Kathleen",
        ),
        createdAt = "2026-02-12T14:30:00Z",
    )

    // endregion

    // region Layout tests

    @Test
    fun allCoreComponentsAreDisplayed() {
        composeTestRule.setContent {
            val snackbarHostState = remember { SnackbarHostState() }
            DashboardContent(
                snackbarHostState = snackbarHostState,
                uiState = DashboardUiState(
                    pairingStatus = pairedStatus,
                    searchStatus = searchActiveOnline,
                    recentRides = listOf(sampleRide),
                ),
                onRefresh = {},
                onToggleSearch = {},
                onPairDevice = {},
                onDismissError = {},
                onNavigateToVerifyEmail = {},
                onDismissEmailNotVerifiedDialog = {},
            )
        }

        composeTestRule.onNodeWithTag("screen_dashboard").assertIsDisplayed()
        composeTestRule.onNodeWithTag("device_status_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("search_control").assertIsDisplayed()
        composeTestRule.onNodeWithTag("last_ride_card").assertIsDisplayed()
    }

    @Test
    fun lastRideCard_isHidden_whenNoRides() {
        composeTestRule.setContent {
            val snackbarHostState = remember { SnackbarHostState() }
            DashboardContent(
                snackbarHostState = snackbarHostState,
                uiState = DashboardUiState(
                    pairingStatus = pairedStatus,
                    searchStatus = searchActiveOnline,
                ),
                onRefresh = {},
                onToggleSearch = {},
                onPairDevice = {},
                onDismissError = {},
                onNavigateToVerifyEmail = {},
                onDismissEmailNotVerifiedDialog = {},
            )
        }

        composeTestRule.onNodeWithTag("last_ride_card").assertDoesNotExist()
    }

    // endregion

    // region Callback tests

    @Test
    fun pairDeviceButton_callsOnPairDevice() {
        var called = false

        composeTestRule.setContent {
            val snackbarHostState = remember { SnackbarHostState() }
            DashboardContent(
                snackbarHostState = snackbarHostState,
                uiState = DashboardUiState(
                    pairingStatus = notPairedStatus,
                    searchStatus = null,
                ),
                onRefresh = {},
                onToggleSearch = {},
                onPairDevice = { called = true },
                onDismissError = {},
                onNavigateToVerifyEmail = {},
                onDismissEmailNotVerifiedDialog = {},
            )
        }

        composeTestRule.onNodeWithTag("pair_device_button").performClick()

        assertTrue(called)
    }

    @Test
    fun searchToggleButton_callsOnToggleSearch() {
        var called = false

        composeTestRule.setContent {
            val snackbarHostState = remember { SnackbarHostState() }
            DashboardContent(
                snackbarHostState = snackbarHostState,
                uiState = DashboardUiState(
                    pairingStatus = pairedStatus,
                    searchStatus = searchActiveOnline,
                ),
                onRefresh = {},
                onToggleSearch = { called = true },
                onPairDevice = {},
                onDismissError = {},
                onNavigateToVerifyEmail = {},
                onDismissEmailNotVerifiedDialog = {},
            )
        }

        composeTestRule.onNodeWithTag("search_toggle_button").performClick()

        assertTrue(called)
    }

    // endregion

    // region Error Snackbar tests

    @Test
    fun errorState_showsSnackbar() {
        val errorMessage = "Network error occurred"

        composeTestRule.setContent {
            val snackbarHostState = remember { SnackbarHostState() }
            DashboardContent(
                snackbarHostState = snackbarHostState,
                uiState = DashboardUiState(error = errorMessage),
                onRefresh = {},
                onToggleSearch = {},
                onPairDevice = {},
                onDismissError = {},
                onNavigateToVerifyEmail = {},
                onDismissEmailNotVerifiedDialog = {},
            )
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(errorMessage).assertIsDisplayed()
    }

    @Test
    fun errorState_callsDismissError_afterSnackbarShown() {
        var dismissed = false

        composeTestRule.setContent {
            val snackbarHostState = remember { SnackbarHostState() }
            DashboardContent(
                snackbarHostState = snackbarHostState,
                uiState = DashboardUiState(error = "Some error"),
                onRefresh = {},
                onToggleSearch = {},
                onPairDevice = {},
                onDismissError = { dismissed = true },
                onNavigateToVerifyEmail = {},
                onDismissEmailNotVerifiedDialog = {},
            )
        }

        composeTestRule.waitForIdle()
        // Snackbar duration is Short, dismiss is called after showSnackbar returns
        composeTestRule.waitUntil(timeoutMillis = 5_000) { dismissed }
        assertTrue(dismissed)
    }

    @Test
    fun noError_snackbarHostIsEmpty() {
        composeTestRule.setContent {
            val snackbarHostState = remember { SnackbarHostState() }
            DashboardContent(
                snackbarHostState = snackbarHostState,
                uiState = DashboardUiState(error = null),
                onRefresh = {},
                onToggleSearch = {},
                onPairDevice = {},
                onDismissError = {},
                onNavigateToVerifyEmail = {},
                onDismissEmailNotVerifiedDialog = {},
            )
        }

        composeTestRule.onNodeWithTag("dashboard_snackbar_host")
            .assertExists()
        // No snackbar text should be visible
        composeTestRule.onNodeWithText("error", substring = true, ignoreCase = true)
            .assertDoesNotExist()
    }

    // endregion
}
