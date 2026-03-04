package com.skeddy.main.ui.auth

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotDisplayed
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
class LoginScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // Default state tests

    @Test
    fun allElementsAreDisplayed() {
        composeTestRule.setContent { LoginScreen() }

        composeTestRule.onNodeWithTag("screen_login").assertIsDisplayed()
        composeTestRule.onNodeWithTag("login_email_field").assertIsDisplayed()
        composeTestRule.onNodeWithTag("login_password_field").assertIsDisplayed()
        composeTestRule.onNodeWithTag("login_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("login_forgot_password").assertIsDisplayed()
        composeTestRule.onNodeWithTag("login_register_link").assertIsDisplayed()
    }

    @Test
    fun errorMessageIsNotDisplayedByDefault() {
        composeTestRule.setContent { LoginScreen() }

        composeTestRule.onNodeWithTag("login_error_message").assertDoesNotExist()
    }

    @Test
    fun loadingIndicatorIsNotDisplayedByDefault() {
        composeTestRule.setContent { LoginScreen() }

        composeTestRule.onNodeWithTag("login_loading_indicator").assertDoesNotExist()
    }

    @Test
    fun defaultState_loginButtonIsEnabled() {
        composeTestRule.setContent { LoginScreen() }

        composeTestRule.onNodeWithTag("login_button").assertIsEnabled()
    }

    // Input tests

    @Test
    fun emailFieldAcceptsInput() {
        composeTestRule.setContent { LoginScreen() }

        composeTestRule.onNodeWithTag("login_email_field").performTextInput("user@test.com")
        composeTestRule.onNodeWithTag("login_email_field").assertTextContains("user@test.com")
    }

    @Test
    fun passwordFieldMasksInput() {
        composeTestRule.setContent { LoginScreen() }

        composeTestRule.onNodeWithTag("login_password_field").performTextInput("secret123")
        // Password field should contain the text in its semantics but display masked
        composeTestRule.onNodeWithTag("login_password_field").assertTextContains("\u2022\u2022\u2022\u2022\u2022\u2022\u2022\u2022\u2022")
    }

    // Loading state tests

    @Test
    fun loadingState_showsLoadingIndicator() {
        composeTestRule.setContent { LoginScreen(isLoading = true) }

        composeTestRule.onNodeWithTag("login_loading_indicator").assertIsDisplayed()
    }

    @Test
    fun loadingState_disablesLoginButton() {
        composeTestRule.setContent { LoginScreen(isLoading = true) }

        composeTestRule.onNodeWithTag("login_button").assertIsNotEnabled()
    }

    @Test
    fun loadingState_disablesEmailField() {
        composeTestRule.setContent { LoginScreen(isLoading = true) }

        composeTestRule.onNodeWithTag("login_email_field").assertIsNotEnabled()
    }

    @Test
    fun loadingState_disablesPasswordField() {
        composeTestRule.setContent { LoginScreen(isLoading = true) }

        composeTestRule.onNodeWithTag("login_password_field").assertIsNotEnabled()
    }

    // Error state tests

    @Test
    fun errorState_showsErrorMessage() {
        val errorText = "Invalid credentials"
        composeTestRule.setContent { LoginScreen(error = errorText) }

        composeTestRule.onNodeWithTag("login_error_message").assertIsDisplayed()
        composeTestRule.onNodeWithTag("login_error_message").assertTextContains(errorText)
    }

    // Callback tests

    @Test
    fun loginButton_callsOnLoginWithEnteredCredentials() {
        var capturedEmail = ""
        var capturedPassword = ""

        composeTestRule.setContent {
            LoginScreen(
                onLogin = { email, password ->
                    capturedEmail = email
                    capturedPassword = password
                },
            )
        }

        composeTestRule.onNodeWithTag("login_email_field").performTextInput("user@test.com")
        composeTestRule.onNodeWithTag("login_password_field").performTextInput("pass123")
        composeTestRule.onNodeWithTag("login_button").performClick()

        assertEquals("user@test.com", capturedEmail)
        assertEquals("pass123", capturedPassword)
    }

    @Test
    fun forgotPasswordButton_callsOnNavigateToForgotPassword() {
        var called = false
        composeTestRule.setContent {
            LoginScreen(onNavigateToForgotPassword = { called = true })
        }

        composeTestRule.onNodeWithTag("login_forgot_password").performClick()

        assertTrue(called)
    }

    @Test
    fun registerLink_callsOnNavigateToRegister() {
        var called = false
        composeTestRule.setContent {
            LoginScreen(onNavigateToRegister = { called = true })
        }

        composeTestRule.onNodeWithTag("login_register_link").performClick()

        assertTrue(called)
    }
}
