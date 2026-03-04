package com.skeddy.main.ui.auth

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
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
class VerifyEmailScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // Default state tests

    @Test
    fun allFormElementsAreDisplayed() {
        composeTestRule.setContent {
            VerifyEmailScreen(email = "user@test.com")
        }

        composeTestRule.onNodeWithTag("screen_verify_email").assertIsDisplayed()
        composeTestRule.onNodeWithTag("verify_email_info_text").assertIsDisplayed()
        composeTestRule.onNodeWithTag("verify_email_code_field").assertIsDisplayed()
        composeTestRule.onNodeWithTag("verify_email_resend_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("verify_email_skip_button").assertIsDisplayed()
    }

    @Test
    fun infoTextShowsEmail() {
        composeTestRule.setContent {
            VerifyEmailScreen(email = "driver@example.com")
        }

        composeTestRule.onNodeWithTag("verify_email_info_text")
            .assertTextContains("driver@example.com", substring = true)
    }

    @Test
    fun errorMessageIsNotDisplayedByDefault() {
        composeTestRule.setContent {
            VerifyEmailScreen(email = "user@test.com")
        }

        composeTestRule.onNodeWithTag("verify_email_error_message").assertDoesNotExist()
    }

    @Test
    fun loadingIndicatorIsNotDisplayedByDefault() {
        composeTestRule.setContent {
            VerifyEmailScreen(email = "user@test.com")
        }

        composeTestRule.onNodeWithTag("verify_email_loading_indicator").assertDoesNotExist()
    }

    // Input tests

    @Test
    fun codeFieldAcceptsDigits() {
        composeTestRule.setContent {
            VerifyEmailScreen(email = "user@test.com")
        }

        composeTestRule.onNodeWithTag("verify_email_code_field").performTextInput("847")
        composeTestRule.onNodeWithTag("verify_email_code_field").assertTextContains("847")
    }

    @Test
    fun codeFieldFiltersNonDigits() {
        composeTestRule.setContent {
            VerifyEmailScreen(email = "user@test.com")
        }

        composeTestRule.onNodeWithTag("verify_email_code_field").performTextInput("84abc7")
        composeTestRule.onNodeWithTag("verify_email_code_field").assertTextContains("847")
    }

    @Test
    fun codeFieldLimitsTo6Digits() {
        composeTestRule.setContent {
            VerifyEmailScreen(email = "user@test.com")
        }

        composeTestRule.onNodeWithTag("verify_email_code_field").performTextInput("12345678")
        composeTestRule.onNodeWithTag("verify_email_code_field").assertTextContains("123456")
    }

    @Test
    fun entering6Digits_callsOnCodeComplete() {
        var capturedCode = ""

        composeTestRule.setContent {
            VerifyEmailScreen(
                email = "user@test.com",
                onCodeComplete = { code -> capturedCode = code },
            )
        }

        composeTestRule.onNodeWithTag("verify_email_code_field").performTextInput("593817")

        assertEquals("593817", capturedCode)
    }

    // Verifying state tests

    @Test
    fun verifyingState_showsLoadingIndicator() {
        composeTestRule.setContent {
            VerifyEmailScreen(email = "user@test.com", isVerifying = true)
        }

        composeTestRule.onNodeWithTag("verify_email_loading_indicator").assertIsDisplayed()
    }

    @Test
    fun verifyingState_disablesCodeField() {
        composeTestRule.setContent {
            VerifyEmailScreen(email = "user@test.com", isVerifying = true)
        }

        composeTestRule.onNodeWithTag("verify_email_code_field").assertIsNotEnabled()
    }

    @Test
    fun verifyingState_disablesResendButton() {
        composeTestRule.setContent {
            VerifyEmailScreen(email = "user@test.com", isVerifying = true)
        }

        composeTestRule.onNodeWithTag("verify_email_resend_button").assertIsNotEnabled()
    }

    // Resend button tests

    @Test
    fun resendButtonIsDisabledInitially() {
        composeTestRule.setContent {
            VerifyEmailScreen(email = "user@test.com")
        }

        composeTestRule.onNodeWithTag("verify_email_resend_button").assertIsNotEnabled()
    }

    @Test
    fun resendButtonIsDisabledWhileResending() {
        composeTestRule.setContent {
            VerifyEmailScreen(email = "user@test.com", isResending = true)
        }

        composeTestRule.onNodeWithTag("verify_email_resend_button").assertIsNotEnabled()
    }

    @Test
    fun resendingState_showsResendLoadingIndicator() {
        composeTestRule.setContent {
            VerifyEmailScreen(email = "user@test.com", isResending = true)
        }

        composeTestRule.onNodeWithTag("verify_email_resend_loading").assertIsDisplayed()
    }

    // Error state tests

    @Test
    fun errorState_showsErrorMessage() {
        val errorText = "Invalid or expired code. Please try again."
        composeTestRule.setContent {
            VerifyEmailScreen(email = "user@test.com", error = errorText)
        }

        composeTestRule.onNodeWithTag("verify_email_error_message").assertIsDisplayed()
        composeTestRule.onNodeWithTag("verify_email_error_message").assertTextContains(errorText)
    }

    // Callback tests

    @Test
    fun skipButton_callsOnSkip() {
        var called = false
        composeTestRule.setContent {
            VerifyEmailScreen(
                email = "user@test.com",
                onSkip = { called = true },
            )
        }

        composeTestRule.onNodeWithTag("verify_email_skip_button").performClick()

        assertTrue(called)
    }
}
