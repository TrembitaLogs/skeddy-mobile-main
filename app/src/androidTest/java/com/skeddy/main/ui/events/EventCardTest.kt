package com.skeddy.main.ui.events

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.skeddy.main.data.remote.models.RideData
import com.skeddy.main.data.remote.models.RideEvent
import com.skeddy.main.ui.theme.SkeddyMainTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EventCardTest {

    @get:Rule
    val composeTestRule = createComposeRule()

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

    // region Base structure tests (19.1)

    @Test
    fun eventCard_rendersWithoutErrors() {
        composeTestRule.setContent {
            SkeddyMainTheme(dynamicColor = false) {
                EventCard(ride = sampleRide)
            }
        }

        composeTestRule.onNodeWithTag("event_card").assertIsDisplayed()
    }

    @Test
    fun eventCard_rendersWithCustomModifier() {
        composeTestRule.setContent {
            SkeddyMainTheme(dynamicColor = false) {
                EventCard(
                    ride = sampleRide,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }

        composeTestRule.onNodeWithTag("event_card").assertIsDisplayed()
    }

    // endregion

    // region Status row tests (19.2)

    @Test
    fun statusRow_isDisplayed() {
        composeTestRule.setContent {
            SkeddyMainTheme(dynamicColor = false) {
                EventCard(ride = sampleRide)
            }
        }

        composeTestRule.onNodeWithTag("event_card_status_row").assertIsDisplayed()
    }

    @Test
    fun statusBadge_showsAcceptedText() {
        composeTestRule.setContent {
            SkeddyMainTheme(dynamicColor = false) {
                EventCard(ride = sampleRide)
            }
        }

        composeTestRule.onNodeWithTag("event_card_status_badge").assertIsDisplayed()
        // Text is uppercased: "ACCEPTED"
        composeTestRule.onNodeWithText("ACCEPTED", substring = true).assertIsDisplayed()
    }

    @Test
    fun relativeTime_isDisplayed() {
        composeTestRule.setContent {
            SkeddyMainTheme(dynamicColor = false) {
                EventCard(ride = sampleRide)
            }
        }

        // DateFormatter.relativeTime produces a short duration; the string resource wraps it with "ago"
        composeTestRule.onNodeWithTag("event_card_relative_time").assertIsDisplayed()
        composeTestRule.onNodeWithTag("event_card_relative_time")
            .assertTextContains("ago", substring = true)
    }

    // endregion

    // region Price and ride details tests (19.3)

    @Test
    fun payout_showsDollarSign() {
        composeTestRule.setContent {
            SkeddyMainTheme(dynamicColor = false) {
                EventCard(ride = sampleRide)
            }
        }

        composeTestRule.onNodeWithTag("event_card_payout").assertIsDisplayed()
        composeTestRule.onNodeWithTag("event_card_payout")
            .assertTextContains("$", substring = true)
        composeTestRule.onNodeWithTag("event_card_payout")
            .assertTextContains("25.50", substring = true)
    }

    @Test
    fun pickupTime_isDisplayed() {
        composeTestRule.setContent {
            SkeddyMainTheme(dynamicColor = false) {
                EventCard(ride = sampleRide)
            }
        }

        composeTestRule.onNodeWithText("Tomorrow \u00b7 6:05AM").assertIsDisplayed()
    }

    @Test
    fun pickupLocation_isDisplayed() {
        composeTestRule.setContent {
            SkeddyMainTheme(dynamicColor = false) {
                EventCard(ride = sampleRide)
            }
        }

        composeTestRule.onNodeWithText("Maida Ter & Maida Way").assertIsDisplayed()
    }

    @Test
    fun dropoffLocation_isDisplayed() {
        composeTestRule.setContent {
            SkeddyMainTheme(dynamicColor = false) {
                EventCard(ride = sampleRide)
            }
        }

        composeTestRule.onNodeWithText("East Rd & Leonardville Rd").assertIsDisplayed()
    }

    @Test
    fun durationAndDistance_areDisplayed() {
        composeTestRule.setContent {
            SkeddyMainTheme(dynamicColor = false) {
                EventCard(ride = sampleRide)
            }
        }

        composeTestRule.onNodeWithTag("event_card_duration_distance").assertIsDisplayed()
        // Formatted via string resource: "%1$s · %2$s" → "9 min · 3.6 mi"
        composeTestRule.onNodeWithTag("event_card_duration_distance")
            .assertTextContains("min", substring = true)
        composeTestRule.onNodeWithTag("event_card_duration_distance")
            .assertTextContains("mi", substring = true)
    }

    // endregion
}
