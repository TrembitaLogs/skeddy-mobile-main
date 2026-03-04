package com.skeddy.main.ui.auth

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ResetCodeScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // Default state tests

    @Test
    fun allFormElementsAreDisplayed() {
        composeTestRule.setContent {
            ResetCodeScreen(email = "user@test.com")
        }

        composeTestRule.onNodeWithTag("screen_reset_code").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reset_code_info_text").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reset_code_field").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reset_code_timer").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reset_code_resend_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reset_code_back_button").assertIsDisplayed()
    }

    @Test
    fun infoTextShowsEmail() {
        composeTestRule.setContent {
            ResetCodeScreen(email = "driver@example.com")
        }

        composeTestRule.onNodeWithTag("reset_code_info_text")
            .assertTextContains("driver@example.com", substring = true)
    }

    @Test
    fun errorMessageIsNotDisplayedByDefault() {
        composeTestRule.setContent {
            ResetCodeScreen(email = "user@test.com")
        }

        composeTestRule.onNodeWithTag("reset_code_error_message").assertDoesNotExist()
    }

    @Test
    fun loadingIndicatorIsNotDisplayedByDefault() {
        composeTestRule.setContent {
            ResetCodeScreen(email = "user@test.com")
        }

        composeTestRule.onNodeWithTag("reset_code_loading_indicator").assertDoesNotExist()
    }

    // Input tests

    @Test
    fun codeFieldAcceptsDigits() {
        composeTestRule.setContent {
            ResetCodeScreen(email = "user@test.com")
        }

        composeTestRule.onNodeWithTag("reset_code_field").performTextInput("847")
        composeTestRule.onNodeWithTag("reset_code_field").assertTextContains("847")
    }

    @Test
    fun codeFieldFiltersNonDigits() {
        composeTestRule.setContent {
            ResetCodeScreen(email = "user@test.com")
        }

        composeTestRule.onNodeWithTag("reset_code_field").performTextInput("84abc7")
        composeTestRule.onNodeWithTag("reset_code_field").assertTextContains("847")
    }

    @Test
    fun codeFieldLimitsTo6Digits() {
        composeTestRule.setContent {
            ResetCodeScreen(email = "user@test.com")
        }

        composeTestRule.onNodeWithTag("reset_code_field").performTextInput("12345678")
        composeTestRule.onNodeWithTag("reset_code_field").assertTextContains("123456")
    }

    @Test
    fun entering6Digits_callsOnCodeComplete() {
        var capturedCode = ""

        composeTestRule.setContent {
            ResetCodeScreen(
                email = "user@test.com",
                onCodeComplete = { code -> capturedCode = code },
            )
        }

        composeTestRule.onNodeWithTag("reset_code_field").performTextInput("847291")

        assertEquals("847291", capturedCode)
    }

    // Resend button tests

    @Test
    fun resendButtonIsDisabledInitially() {
        composeTestRule.setContent {
            ResetCodeScreen(email = "user@test.com")
        }

        composeTestRule.onNodeWithTag("reset_code_resend_button").assertIsNotEnabled()
    }

    @Test
    fun resendButtonIsDisabledWhileResending() {
        composeTestRule.setContent {
            ResetCodeScreen(email = "user@test.com", isResending = true)
        }

        composeTestRule.onNodeWithTag("reset_code_resend_button").assertIsNotEnabled()
    }

    @Test
    fun resendingState_showsLoadingIndicator() {
        composeTestRule.setContent {
            ResetCodeScreen(email = "user@test.com", isResending = true)
        }

        composeTestRule.onNodeWithTag("reset_code_loading_indicator").assertIsDisplayed()
    }

    // Timer tests

    @Test
    fun timerIsDisplayed() {
        composeTestRule.setContent {
            ResetCodeScreen(email = "user@test.com")
        }

        composeTestRule.onNodeWithTag("reset_code_timer").assertIsDisplayed()
        // Timer should start at 15:00 or close to it
        composeTestRule.onNodeWithTag("reset_code_timer")
            .assertTextContains("15:00", substring = true)
    }

    // Error state tests

    @Test
    fun errorState_showsErrorMessage() {
        val errorText = "Network error"
        composeTestRule.setContent {
            ResetCodeScreen(email = "user@test.com", error = errorText)
        }

        composeTestRule.onNodeWithTag("reset_code_error_message").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reset_code_error_message").assertTextContains(errorText)
    }

    // Callback tests

    @Test
    fun backButton_callsOnBack() {
        var called = false
        composeTestRule.setContent {
            ResetCodeScreen(
                email = "user@test.com",
                onBack = { called = true },
            )
        }

        composeTestRule.onNodeWithTag("reset_code_back_button").performClick()

        assertTrue(called)
    }
}
