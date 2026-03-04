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
class ResetPasswordScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // Default state tests

    @Test
    fun allFormElementsAreDisplayed() {
        composeTestRule.setContent {
            ResetPasswordScreen(email = "user@test.com", code = "847291")
        }

        composeTestRule.onNodeWithTag("screen_reset_password").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reset_new_password_field").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reset_confirm_password_field").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reset_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reset_back_to_login").assertIsDisplayed()
    }

    @Test
    fun errorMessageIsNotDisplayedByDefault() {
        composeTestRule.setContent {
            ResetPasswordScreen(email = "user@test.com", code = "847291")
        }

        composeTestRule.onNodeWithTag("reset_error_message").assertDoesNotExist()
    }

    @Test
    fun loadingIndicatorIsNotDisplayedByDefault() {
        composeTestRule.setContent {
            ResetPasswordScreen(email = "user@test.com", code = "847291")
        }

        composeTestRule.onNodeWithTag("reset_loading_indicator").assertDoesNotExist()
    }

    @Test
    fun defaultState_resetButtonIsDisabled() {
        composeTestRule.setContent {
            ResetPasswordScreen(email = "user@test.com", code = "847291")
        }

        composeTestRule.onNodeWithTag("reset_button").assertIsNotEnabled()
    }

    // Input tests

    @Test
    fun passwordFieldMasksInput() {
        composeTestRule.setContent {
            ResetPasswordScreen(email = "user@test.com", code = "847291")
        }

        composeTestRule.onNodeWithTag("reset_new_password_field").performTextInput("secret123")
        composeTestRule.onNodeWithTag("reset_new_password_field")
            .assertTextContains("\u2022\u2022\u2022\u2022\u2022\u2022\u2022\u2022\u2022")
    }

    @Test
    fun confirmPasswordFieldMasksInput() {
        composeTestRule.setContent {
            ResetPasswordScreen(email = "user@test.com", code = "847291")
        }

        composeTestRule.onNodeWithTag("reset_confirm_password_field").performTextInput("secret123")
        composeTestRule.onNodeWithTag("reset_confirm_password_field")
            .assertTextContains("\u2022\u2022\u2022\u2022\u2022\u2022\u2022\u2022\u2022")
    }

    // Loading state tests

    @Test
    fun loadingState_showsLoadingIndicator() {
        composeTestRule.setContent {
            ResetPasswordScreen(email = "user@test.com", code = "847291", isLoading = true)
        }

        composeTestRule.onNodeWithTag("reset_loading_indicator").assertIsDisplayed()
    }

    @Test
    fun loadingState_disablesResetButton() {
        composeTestRule.setContent {
            ResetPasswordScreen(email = "user@test.com", code = "847291", isLoading = true)
        }

        composeTestRule.onNodeWithTag("reset_button").assertIsNotEnabled()
    }

    @Test
    fun loadingState_disablesNewPasswordField() {
        composeTestRule.setContent {
            ResetPasswordScreen(email = "user@test.com", code = "847291", isLoading = true)
        }

        composeTestRule.onNodeWithTag("reset_new_password_field").assertIsNotEnabled()
    }

    @Test
    fun loadingState_disablesConfirmPasswordField() {
        composeTestRule.setContent {
            ResetPasswordScreen(email = "user@test.com", code = "847291", isLoading = true)
        }

        composeTestRule.onNodeWithTag("reset_confirm_password_field").assertIsNotEnabled()
    }

    // Error state tests

    @Test
    fun errorState_showsErrorMessage() {
        val errorText = "Invalid or expired code"
        composeTestRule.setContent {
            ResetPasswordScreen(email = "user@test.com", code = "847291", error = errorText)
        }

        composeTestRule.onNodeWithTag("reset_error_message").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reset_error_message").assertTextContains(errorText)
    }

    // Success state tests

    @Test
    fun successState_showsSuccessMessage() {
        composeTestRule.setContent {
            ResetPasswordScreen(
                email = "user@test.com",
                code = "847291",
                passwordReset = true,
            )
        }

        composeTestRule.onNodeWithTag("reset_success_message").assertIsDisplayed()
    }

    @Test
    fun successState_hidesFormFields() {
        composeTestRule.setContent {
            ResetPasswordScreen(
                email = "user@test.com",
                code = "847291",
                passwordReset = true,
            )
        }

        composeTestRule.onNodeWithTag("reset_new_password_field").assertDoesNotExist()
        composeTestRule.onNodeWithTag("reset_confirm_password_field").assertDoesNotExist()
    }

    @Test
    fun successState_hidesResetButton() {
        composeTestRule.setContent {
            ResetPasswordScreen(
                email = "user@test.com",
                code = "847291",
                passwordReset = true,
            )
        }

        composeTestRule.onNodeWithTag("reset_button").assertDoesNotExist()
    }

    @Test
    fun successState_showsBackToLoginButton() {
        composeTestRule.setContent {
            ResetPasswordScreen(
                email = "user@test.com",
                code = "847291",
                passwordReset = true,
            )
        }

        composeTestRule.onNodeWithTag("reset_back_to_login").assertIsDisplayed()
    }

    // Validation tests

    @Test
    fun shortPassword_showsErrorMessage() {
        composeTestRule.setContent {
            ResetPasswordScreen(email = "user@test.com", code = "847291")
        }

        composeTestRule.onNodeWithTag("reset_new_password_field").performTextInput("short")

        composeTestRule.onNodeWithText("Password must be at least 8 characters").assertIsDisplayed()
    }

    @Test
    fun passwordsMismatch_showsErrorMessage() {
        composeTestRule.setContent {
            ResetPasswordScreen(email = "user@test.com", code = "847291")
        }

        composeTestRule.onNodeWithTag("reset_new_password_field").performTextInput("password123")
        composeTestRule.onNodeWithTag("reset_confirm_password_field").performTextInput("different1")

        composeTestRule.onNodeWithText("Passwords do not match").assertIsDisplayed()
    }

    @Test
    fun allFieldsValid_enablesResetButton() {
        composeTestRule.setContent {
            ResetPasswordScreen(email = "user@test.com", code = "847291")
        }

        composeTestRule.onNodeWithTag("reset_new_password_field").performTextInput("password123")
        composeTestRule.onNodeWithTag("reset_confirm_password_field").performTextInput("password123")

        composeTestRule.onNodeWithTag("reset_button").assertIsEnabled()
    }

    @Test
    fun shortPassword_disablesResetButton() {
        composeTestRule.setContent {
            ResetPasswordScreen(email = "user@test.com", code = "847291")
        }

        composeTestRule.onNodeWithTag("reset_new_password_field").performTextInput("short")
        composeTestRule.onNodeWithTag("reset_confirm_password_field").performTextInput("short")

        composeTestRule.onNodeWithTag("reset_button").assertIsNotEnabled()
    }

    // Error clearing tests

    @Test
    fun editingNewPasswordField_callsOnErrorClear() {
        var clearCalled = false
        composeTestRule.setContent {
            ResetPasswordScreen(
                email = "user@test.com",
                code = "847291",
                error = "Some error",
                onErrorClear = { clearCalled = true },
            )
        }

        composeTestRule.onNodeWithTag("reset_new_password_field").performTextInput("a")

        assertTrue(clearCalled)
    }

    @Test
    fun editingConfirmPasswordField_callsOnErrorClear() {
        var clearCalled = false
        composeTestRule.setContent {
            ResetPasswordScreen(
                email = "user@test.com",
                code = "847291",
                error = "Some error",
                onErrorClear = { clearCalled = true },
            )
        }

        composeTestRule.onNodeWithTag("reset_confirm_password_field").performTextInput("a")

        assertTrue(clearCalled)
    }

    // Callback tests

    @Test
    fun resetButton_callsOnResetPasswordWithEmailCodeAndPassword() {
        var capturedEmail = ""
        var capturedCode = ""
        var capturedPassword = ""

        composeTestRule.setContent {
            ResetPasswordScreen(
                email = "driver@example.com",
                code = "593817",
                onResetPassword = { email, code, password ->
                    capturedEmail = email
                    capturedCode = code
                    capturedPassword = password
                },
            )
        }

        composeTestRule.onNodeWithTag("reset_new_password_field").performTextInput("newPass123")
        composeTestRule.onNodeWithTag("reset_confirm_password_field").performTextInput("newPass123")
        composeTestRule.onNodeWithTag("reset_button").performClick()

        assertEquals("driver@example.com", capturedEmail)
        assertEquals("593817", capturedCode)
        assertEquals("newPass123", capturedPassword)
    }

    @Test
    fun backToLoginButton_callsOnNavigateToLogin() {
        var called = false
        composeTestRule.setContent {
            ResetPasswordScreen(
                email = "user@test.com",
                code = "847291",
                onNavigateToLogin = { called = true },
            )
        }

        composeTestRule.onNodeWithTag("reset_back_to_login").performClick()

        assertTrue(called)
    }
}
