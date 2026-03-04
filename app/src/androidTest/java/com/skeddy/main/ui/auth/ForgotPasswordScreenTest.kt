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
class ForgotPasswordScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // Default state tests

    @Test
    fun allFormElementsAreDisplayed() {
        composeTestRule.setContent { ForgotPasswordScreen() }

        composeTestRule.onNodeWithTag("screen_forgot_password").assertIsDisplayed()
        composeTestRule.onNodeWithTag("forgot_email_field").assertIsDisplayed()
        composeTestRule.onNodeWithTag("forgot_send_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("forgot_back_to_login").assertIsDisplayed()
    }

    @Test
    fun errorMessageIsNotDisplayedByDefault() {
        composeTestRule.setContent { ForgotPasswordScreen() }

        composeTestRule.onNodeWithTag("forgot_error_message").assertDoesNotExist()
    }

    @Test
    fun loadingIndicatorIsNotDisplayedByDefault() {
        composeTestRule.setContent { ForgotPasswordScreen() }

        composeTestRule.onNodeWithTag("forgot_loading_indicator").assertDoesNotExist()
    }

    @Test
    fun defaultState_sendButtonIsEnabled() {
        composeTestRule.setContent { ForgotPasswordScreen() }

        composeTestRule.onNodeWithTag("forgot_send_button").assertIsEnabled()
    }

    // Input tests

    @Test
    fun emailFieldAcceptsInput() {
        composeTestRule.setContent { ForgotPasswordScreen() }

        composeTestRule.onNodeWithTag("forgot_email_field").performTextInput("user@test.com")
        composeTestRule.onNodeWithTag("forgot_email_field").assertTextContains("user@test.com")
    }

    // Loading state tests

    @Test
    fun loadingState_showsLoadingIndicator() {
        composeTestRule.setContent { ForgotPasswordScreen(isLoading = true) }

        composeTestRule.onNodeWithTag("forgot_loading_indicator").assertIsDisplayed()
    }

    @Test
    fun loadingState_disablesSendButton() {
        composeTestRule.setContent { ForgotPasswordScreen(isLoading = true) }

        composeTestRule.onNodeWithTag("forgot_send_button").assertIsNotEnabled()
    }

    @Test
    fun loadingState_disablesEmailField() {
        composeTestRule.setContent { ForgotPasswordScreen(isLoading = true) }

        composeTestRule.onNodeWithTag("forgot_email_field").assertIsNotEnabled()
    }

    // Error state tests

    @Test
    fun errorState_showsErrorMessage() {
        val errorText = "Network error"
        composeTestRule.setContent { ForgotPasswordScreen(error = errorText) }

        composeTestRule.onNodeWithTag("forgot_error_message").assertIsDisplayed()
        composeTestRule.onNodeWithTag("forgot_error_message").assertTextContains(errorText)
    }

    // Callback tests

    @Test
    fun sendButton_callsOnSendCodeWithEnteredEmail() {
        var capturedEmail = ""

        composeTestRule.setContent {
            ForgotPasswordScreen(
                onSendCode = { email -> capturedEmail = email },
            )
        }

        composeTestRule.onNodeWithTag("forgot_email_field").performTextInput("user@test.com")
        composeTestRule.onNodeWithTag("forgot_send_button").performClick()

        assertEquals("user@test.com", capturedEmail)
    }

    @Test
    fun backToLoginButton_callsOnNavigateToLogin() {
        var called = false
        composeTestRule.setContent {
            ForgotPasswordScreen(onNavigateToLogin = { called = true })
        }

        composeTestRule.onNodeWithTag("forgot_back_to_login").performClick()

        assertTrue(called)
    }
}
