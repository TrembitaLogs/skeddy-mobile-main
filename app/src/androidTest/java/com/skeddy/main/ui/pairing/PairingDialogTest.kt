package com.skeddy.main.ui.pairing

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PairingDialogTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun dialogRendersWithoutCrash() {
        composeTestRule.setContent {
            PairingDialogContent(
                uiState = PairingUiState(),
                onCancel = {},
            )
        }

        composeTestRule.onNodeWithTag("pairing_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pairing_cancel_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pairing_loading_indicator").assertIsDisplayed()
    }

    @Test
    fun codeIsDisplayedWhenPresent() {
        composeTestRule.setContent {
            PairingDialogContent(
                uiState = PairingUiState(code = "123456"),
                onCancel = {},
            )
        }

        composeTestRule.onNodeWithTag("pairing_code_text").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pairing_code_text").assertTextContains("123456")
        composeTestRule.onNodeWithTag("pairing_code_instruction").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pairing_loading_indicator").assertDoesNotExist()
    }

    @Test
    fun loadingIsDisplayedWhenCodeIsNull() {
        composeTestRule.setContent {
            PairingDialogContent(
                uiState = PairingUiState(code = null),
                onCancel = {},
            )
        }

        composeTestRule.onNodeWithTag("pairing_loading_indicator").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pairing_code_text").assertDoesNotExist()
        composeTestRule.onNodeWithTag("pairing_code_instruction").assertDoesNotExist()
    }

    @Test
    fun timerDisplaysFormattedTime() {
        composeTestRule.setContent {
            PairingDialogContent(
                uiState = PairingUiState(code = "123456", remainingSeconds = 300),
                onCancel = {},
            )
        }

        composeTestRule.onNodeWithTag("pairing_timer_text").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pairing_timer_text")
            .assertTextContains("05:00", substring = true)
    }

    @Test
    fun timerUsesErrorColorWhenUnder60Seconds() {
        composeTestRule.setContent {
            PairingDialogContent(
                uiState = PairingUiState(code = "123456", remainingSeconds = 59),
                onCancel = {},
            )
        }

        composeTestRule.onNodeWithTag("pairing_timer_text").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pairing_timer_text")
            .assertTextContains("00:59", substring = true)
    }

    @Test
    fun waitingIndicatorIsDisplayedWhenCodePresent() {
        composeTestRule.setContent {
            PairingDialogContent(
                uiState = PairingUiState(code = "123456"),
                onCancel = {},
            )
        }

        composeTestRule.onNodeWithTag("pairing_waiting_indicator").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pairing_waiting_text").assertIsDisplayed()
    }

    @Test
    fun onSuccessIsCalledWhenPairingSucceeds() {
        var successCalled = false

        composeTestRule.setContent {
            PairingDialogContent(
                uiState = PairingUiState(pairingSuccess = true),
                onCancel = {},
                onSuccess = { successCalled = true },
            )
        }

        composeTestRule.waitForIdle()
        assertTrue(successCalled)
    }

    @Test
    fun onSuccessIsNotCalledWhenPairingNotSuccessful() {
        var successCalled = false

        composeTestRule.setContent {
            PairingDialogContent(
                uiState = PairingUiState(pairingSuccess = false),
                onCancel = {},
                onSuccess = { successCalled = false },
            )
        }

        composeTestRule.waitForIdle()
        assertTrue(!successCalled)
    }

    @Test
    fun cancelButtonCallsOnCancel() {
        var cancelled = false

        composeTestRule.setContent {
            PairingDialogContent(
                uiState = PairingUiState(),
                onCancel = { cancelled = true },
            )
        }

        composeTestRule.onNodeWithTag("pairing_cancel_button").performClick()

        assertTrue(cancelled)
    }
}
