package com.skeddy.main.ui.auth

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RegisterScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // Default state tests

    @Test
    fun allElementsAreDisplayed() {
        composeTestRule.setContent { RegisterScreen() }

        composeTestRule.onNodeWithTag("screen_register").assertIsDisplayed()
        composeTestRule.onNodeWithTag("register_email_field").assertIsDisplayed()
        composeTestRule.onNodeWithTag("register_password_field").assertIsDisplayed()
        composeTestRule.onNodeWithTag("register_confirm_password_field").assertIsDisplayed()
        composeTestRule.onNodeWithTag("register_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("register_login_link").assertIsDisplayed()
    }

    @Test
    fun errorMessageIsNotDisplayedByDefault() {
        composeTestRule.setContent { RegisterScreen() }

        composeTestRule.onNodeWithTag("register_error_message").assertDoesNotExist()
    }

    @Test
    fun loadingIndicatorIsNotDisplayedByDefault() {
        composeTestRule.setContent { RegisterScreen() }

        composeTestRule.onNodeWithTag("register_loading_indicator").assertDoesNotExist()
    }

    @Test
    fun defaultState_registerButtonIsDisabled() {
        composeTestRule.setContent { RegisterScreen() }

        composeTestRule.onNodeWithTag("register_button").assertIsNotEnabled()
    }

    // Input tests

    @Test
    fun emailFieldAcceptsInput() {
        composeTestRule.setContent { RegisterScreen() }

        composeTestRule.onNodeWithTag("register_email_field").performTextInput("user@test.com")
        composeTestRule.onNodeWithTag("register_email_field").assertTextContains("user@test.com")
    }

    @Test
    fun passwordFieldMasksInput() {
        composeTestRule.setContent { RegisterScreen() }

        composeTestRule.onNodeWithTag("register_password_field").performTextInput("secret123")
        composeTestRule.onNodeWithTag("register_password_field")
            .assertTextContains("\u2022\u2022\u2022\u2022\u2022\u2022\u2022\u2022\u2022")
    }

    @Test
    fun confirmPasswordFieldMasksInput() {
        composeTestRule.setContent { RegisterScreen() }

        composeTestRule.onNodeWithTag("register_confirm_password_field")
            .performTextInput("secret123")
        composeTestRule.onNodeWithTag("register_confirm_password_field")
            .assertTextContains("\u2022\u2022\u2022\u2022\u2022\u2022\u2022\u2022\u2022")
    }

    // Loading state tests

    @Test
    fun loadingState_showsLoadingIndicator() {
        composeTestRule.setContent { RegisterScreen(isLoading = true) }

        composeTestRule.onNodeWithTag("register_loading_indicator").assertIsDisplayed()
    }

    @Test
    fun loadingState_disablesRegisterButton() {
        composeTestRule.setContent { RegisterScreen(isLoading = true) }

        composeTestRule.onNodeWithTag("register_button").assertIsNotEnabled()
    }

    @Test
    fun loadingState_disablesEmailField() {
        composeTestRule.setContent { RegisterScreen(isLoading = true) }

        composeTestRule.onNodeWithTag("register_email_field").assertIsNotEnabled()
    }

    @Test
    fun loadingState_disablesPasswordField() {
        composeTestRule.setContent { RegisterScreen(isLoading = true) }

        composeTestRule.onNodeWithTag("register_password_field").assertIsNotEnabled()
    }

    @Test
    fun loadingState_disablesConfirmPasswordField() {
        composeTestRule.setContent { RegisterScreen(isLoading = true) }

        composeTestRule.onNodeWithTag("register_confirm_password_field").assertIsNotEnabled()
    }

    // Error state tests

    @Test
    fun errorState_showsErrorMessage() {
        val errorText = "Email already registered"
        composeTestRule.setContent { RegisterScreen(error = errorText) }

        composeTestRule.onNodeWithTag("register_error_message").assertIsDisplayed()
        composeTestRule.onNodeWithTag("register_error_message").assertTextContains(errorText)
    }

    // Validation tests

    @Test
    fun invalidEmail_disablesRegisterButton() {
        composeTestRule.setContent { RegisterScreen() }

        composeTestRule.onNodeWithTag("register_email_field").performTextInput("not-an-email")
        composeTestRule.onNodeWithTag("register_password_field").performTextInput("password123")
        composeTestRule.onNodeWithTag("register_confirm_password_field").performTextInput("password123")

        composeTestRule.onNodeWithTag("register_button").assertIsNotEnabled()
    }

    @Test
    fun invalidEmail_showsErrorMessage() {
        composeTestRule.setContent { RegisterScreen() }

        composeTestRule.onNodeWithTag("register_email_field").performTextInput("not-an-email")

        composeTestRule.onNodeWithText("Please enter a valid email address").assertIsDisplayed()
    }

    @Test
    fun shortPassword_disablesRegisterButton() {
        composeTestRule.setContent { RegisterScreen() }

        composeTestRule.onNodeWithTag("register_email_field").performTextInput("user@test.com")
        composeTestRule.onNodeWithTag("register_password_field").performTextInput("short")
        composeTestRule.onNodeWithTag("register_confirm_password_field").performTextInput("short")

        composeTestRule.onNodeWithTag("register_button").assertIsNotEnabled()
    }

    @Test
    fun shortPassword_showsErrorMessage() {
        composeTestRule.setContent { RegisterScreen() }

        composeTestRule.onNodeWithTag("register_password_field").performTextInput("short")

        composeTestRule.onNodeWithText("Password must be at least 8 characters").assertIsDisplayed()
    }

    @Test
    fun passwordsMismatch_disablesRegisterButton() {
        composeTestRule.setContent { RegisterScreen() }

        composeTestRule.onNodeWithTag("register_email_field").performTextInput("user@test.com")
        composeTestRule.onNodeWithTag("register_password_field").performTextInput("password123")
        composeTestRule.onNodeWithTag("register_confirm_password_field").performTextInput("different1")

        composeTestRule.onNodeWithTag("register_button").assertIsNotEnabled()
    }

    @Test
    fun passwordsMismatch_showsErrorMessage() {
        composeTestRule.setContent { RegisterScreen() }

        composeTestRule.onNodeWithTag("register_password_field").performTextInput("password123")
        composeTestRule.onNodeWithTag("register_confirm_password_field").performTextInput("different1")

        composeTestRule.onNodeWithText("Passwords do not match").assertIsDisplayed()
    }

    @Test
    fun allFieldsValid_enablesRegisterButton() {
        composeTestRule.setContent { RegisterScreen() }

        composeTestRule.onNodeWithTag("register_email_field").performTextInput("user@test.com")
        composeTestRule.onNodeWithTag("register_password_field").performTextInput("password123")
        composeTestRule.onNodeWithTag("register_confirm_password_field").performTextInput("password123")

        composeTestRule.onNodeWithTag("register_button").assertIsEnabled()
    }

    // Error clearing tests

    @Test
    fun editingEmailField_callsOnErrorClear() {
        var clearCalled = false
        composeTestRule.setContent {
            RegisterScreen(
                error = "Some error",
                onErrorClear = { clearCalled = true },
            )
        }

        composeTestRule.onNodeWithTag("register_email_field").performTextInput("a")

        assertTrue(clearCalled)
    }

    @Test
    fun editingPasswordField_callsOnErrorClear() {
        var clearCalled = false
        composeTestRule.setContent {
            RegisterScreen(
                error = "Some error",
                onErrorClear = { clearCalled = true },
            )
        }

        composeTestRule.onNodeWithTag("register_password_field").performTextInput("a")

        assertTrue(clearCalled)
    }

    @Test
    fun editingConfirmPasswordField_callsOnErrorClear() {
        var clearCalled = false
        composeTestRule.setContent {
            RegisterScreen(
                error = "Some error",
                onErrorClear = { clearCalled = true },
            )
        }

        composeTestRule.onNodeWithTag("register_confirm_password_field").performTextInput("a")

        assertTrue(clearCalled)
    }

    // Callback tests

    @Test
    fun registerButton_callsOnRegisterWithEnteredCredentials() {
        var capturedEmail = ""
        var capturedPassword = ""

        composeTestRule.setContent {
            RegisterScreen(
                onRegister = { email, password ->
                    capturedEmail = email
                    capturedPassword = password
                },
            )
        }

        composeTestRule.onNodeWithTag("register_email_field").performTextInput("user@test.com")
        composeTestRule.onNodeWithTag("register_password_field").performTextInput("pass12345")
        composeTestRule.onNodeWithTag("register_confirm_password_field").performTextInput("pass12345")
        composeTestRule.onNodeWithTag("register_button").performClick()

        assertEquals("user@test.com", capturedEmail)
        assertEquals("pass12345", capturedPassword)
    }

    @Test
    fun loginLink_callsOnNavigateToLogin() {
        var called = false
        composeTestRule.setContent {
            RegisterScreen(onNavigateToLogin = { called = true })
        }

        composeTestRule.onNodeWithTag("register_login_link").performClick()

        assertTrue(called)
    }
}
