package com.skeddy.main.ui.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.skeddy.main.data.remote.models.ProfileResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val sampleProfile = ProfileResponse(
        userId = "user-123",
        email = "driver@example.com",
        emailVerified = true,
        phoneNumber = "+1234567890",
        createdAt = "2025-01-01T00:00:00Z",
    )

    // region Helper

    private fun defaultState() = SettingsUiState()

    private fun loadedState(
        profile: ProfileResponse = sampleProfile,
        isPaired: Boolean = false,
        deviceModel: String? = null,
    ) = SettingsUiState(
        profile = profile,
        isPaired = isPaired,
        deviceModel = deviceModel,
        isLoading = false,
    )

    private fun setContent(
        uiState: SettingsUiState = loadedState(),
        onSavePhone: (String?) -> Unit = {},
        onChangePasswordClick: () -> Unit = {},
        onChangePasswordConfirm: (String, String) -> Unit = { _, _ -> },
        onChangePasswordDismiss: () -> Unit = {},
        onPairDeviceClick: () -> Unit = {},
        onUnpairDeviceClick: () -> Unit = {},
        onUnpairConfirm: () -> Unit = {},
        onUnpairDismiss: () -> Unit = {},
        onLanguageClick: () -> Unit = {},
        onLanguageSelected: (String) -> Unit = {},
        onLanguageDismiss: () -> Unit = {},
        onRidesChannelClick: () -> Unit = {},
        onAlertsChannelClick: () -> Unit = {},
        onLogoutClick: () -> Unit = {},
        onDeleteAccountClick: () -> Unit = {},
        onDeleteAccountConfirm: (String) -> Unit = {},
        onDeleteAccountDismiss: () -> Unit = {},
        onDismissError: () -> Unit = {},
        onDismissSuccess: () -> Unit = {},
    ) {
        composeTestRule.setContent {
            SettingsContent(
                uiState = uiState,
                onSavePhone = onSavePhone,
                onChangePasswordClick = onChangePasswordClick,
                onChangePasswordConfirm = onChangePasswordConfirm,
                onChangePasswordDismiss = onChangePasswordDismiss,
                onPairDeviceClick = onPairDeviceClick,
                onUnpairDeviceClick = onUnpairDeviceClick,
                onUnpairConfirm = onUnpairConfirm,
                onUnpairDismiss = onUnpairDismiss,
                onLanguageClick = onLanguageClick,
                onLanguageSelected = onLanguageSelected,
                onLanguageDismiss = onLanguageDismiss,
                onRidesChannelClick = onRidesChannelClick,
                onAlertsChannelClick = onAlertsChannelClick,
                onLogoutClick = onLogoutClick,
                onDeleteAccountClick = onDeleteAccountClick,
                onDeleteAccountConfirm = onDeleteAccountConfirm,
                onDeleteAccountDismiss = onDeleteAccountDismiss,
                onDismissError = onDismissError,
                onDismissSuccess = onDismissSuccess,
            )
        }
    }

    // endregion

    // region 1. SettingsScreen renders without crashes

    @Test
    fun screen_rendersWithoutCrash() {
        setContent()

        composeTestRule.onNodeWithTag("screen_settings").assertIsDisplayed()
    }

    @Test
    fun screen_rendersWithDefaultState() {
        setContent(uiState = defaultState())

        composeTestRule.onNodeWithTag("screen_settings").assertIsDisplayed()
    }

    // endregion

    // region 2. All 4 sections are displayed in LazyColumn

    @Test
    fun allSections_displayed() {
        setContent()

        composeTestRule.onNodeWithTag("settings_section_account").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_section_device").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_section_preferences").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_section_actions").assertIsDisplayed()
    }

    @Test
    fun lazyColumn_displayed() {
        setContent()

        composeTestRule.onNodeWithTag("settings_list").assertIsDisplayed()
    }

    // endregion

    // region 3. SettingsSection shows title and content

    @Test
    fun accountSection_showsTitle() {
        setContent()

        composeTestRule.onNodeWithText("Account").assertIsDisplayed()
    }

    @Test
    fun deviceSection_showsTitle() {
        setContent()

        composeTestRule.onNodeWithText("Device").assertIsDisplayed()
    }

    @Test
    fun preferencesSection_showsTitle() {
        setContent()

        composeTestRule.onNodeWithText("Preferences").assertIsDisplayed()
    }

    @Test
    fun accountActionsSection_showsTitle() {
        setContent()

        composeTestRule.onNodeWithText("Account Actions").assertIsDisplayed()
    }

    @Test
    fun accountSection_showsItems() {
        setContent()

        composeTestRule.onNodeWithTag("settings_item_email").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_item_phone").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_item_change_password").assertIsDisplayed()
    }

    @Test
    fun deviceSection_showsPairItem_whenNotPaired() {
        setContent(uiState = loadedState(isPaired = false))

        composeTestRule.onNodeWithTag("settings_item_pair").assertIsDisplayed()
    }

    @Test
    fun deviceSection_showsUnpairItem_whenPaired() {
        setContent(uiState = loadedState(isPaired = true))

        composeTestRule.onNodeWithTag("settings_item_unpair").assertIsDisplayed()
    }

    @Test
    fun preferencesSection_showsItems() {
        setContent()

        composeTestRule.onNodeWithTag("settings_item_language").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_item_notifications").assertIsDisplayed()
    }

    @Test
    fun actionsSection_showsItems() {
        setContent()

        composeTestRule.onNodeWithTag("settings_item_logout").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_item_delete_account").assertIsDisplayed()
    }

    // endregion

    // region 4. SettingsItem responds to clicks

    @Test
    fun changePasswordItem_callsOnClick() {
        var clicked = false
        setContent(onChangePasswordClick = { clicked = true })

        composeTestRule.onNodeWithTag("settings_item_change_password").performClick()

        assertTrue(clicked)
    }

    @Test
    fun pairDeviceItem_callsOnClick() {
        var clicked = false
        setContent(
            uiState = loadedState(isPaired = false),
            onPairDeviceClick = { clicked = true },
        )

        composeTestRule.onNodeWithTag("settings_item_pair").performClick()

        assertTrue(clicked)
    }

    @Test
    fun unpairDeviceItem_callsOnClick() {
        var clicked = false
        setContent(
            uiState = loadedState(isPaired = true),
            onUnpairDeviceClick = { clicked = true },
        )

        composeTestRule.onNodeWithTag("settings_item_unpair").performClick()

        assertTrue(clicked)
    }

    @Test
    fun languageItem_callsOnClick() {
        var clicked = false
        setContent(onLanguageClick = { clicked = true })

        composeTestRule.onNodeWithTag("settings_item_language").performClick()

        assertTrue(clicked)
    }

    @Test
    fun ridesChannelItem_callsOnClick() {
        var clicked = false
        setContent(onRidesChannelClick = { clicked = true })

        composeTestRule.onNodeWithTag("settings_item_rides_channel").performClick()

        assertTrue(clicked)
    }

    @Test
    fun alertsChannelItem_callsOnClick() {
        var clicked = false
        setContent(onAlertsChannelClick = { clicked = true })

        composeTestRule.onNodeWithTag("settings_item_alerts_channel").performClick()

        assertTrue(clicked)
    }

    @Test
    fun logoutItem_callsOnClick() {
        var clicked = false
        setContent(onLogoutClick = { clicked = true })

        composeTestRule.onNodeWithTag("settings_item_logout").performClick()

        assertTrue(clicked)
    }

    @Test
    fun deleteAccountItem_callsOnClick() {
        var clicked = false
        setContent(onDeleteAccountClick = { clicked = true })

        composeTestRule.onNodeWithTag("settings_item_delete_account").performClick()

        assertTrue(clicked)
    }

    // endregion

    // region 5. UiState correctly maps to UI

    @Test
    fun profileEmail_displayed() {
        setContent(uiState = loadedState(profile = sampleProfile))

        composeTestRule.onNodeWithText("driver@example.com").assertIsDisplayed()
    }

    @Test
    fun phoneNumberField_displayed() {
        setContent(uiState = loadedState(profile = sampleProfile))

        composeTestRule.onNodeWithTag("phone_text_field").assertIsDisplayed()
    }

    @Test
    fun phoneNumberField_showsExistingValue() {
        setContent(uiState = loadedState(profile = sampleProfile))

        composeTestRule.onNodeWithText("+1234567890").assertIsDisplayed()
    }

    @Test
    fun phoneNumberField_showsPlaceholder_whenNull() {
        val profileNoPhone = sampleProfile.copy(phoneNumber = null)
        setContent(uiState = loadedState(profile = profileNoPhone))

        composeTestRule.onNodeWithTag("phone_text_field").assertIsDisplayed()
    }

    @Test
    fun loadingIndicator_displayed_whenLoading() {
        setContent(uiState = defaultState().copy(isLoading = true))

        composeTestRule.onNodeWithTag("settings_loading").assertIsDisplayed()
    }

    @Test
    fun content_hidden_whenLoading() {
        setContent(uiState = defaultState().copy(isLoading = true))

        composeTestRule.onNodeWithTag("settings_list").assertDoesNotExist()
    }

    @Test
    fun content_displayed_whenNotLoading() {
        setContent()

        composeTestRule.onNodeWithTag("settings_list").assertIsDisplayed()
    }

    // endregion

    // region Error snackbar

    @Test
    fun errorSnackbar_displayed_whenErrorPresent() {
        setContent(
            uiState = loadedState().copy(errorResId = com.skeddy.main.R.string.error_network),
            onDismissError = {},
        )

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Network error", substring = true).assertIsDisplayed()
    }

    @Test
    fun errorSnackbar_callsDismissError() {
        var dismissed = false
        setContent(
            uiState = loadedState().copy(errorResId = com.skeddy.main.R.string.error_network),
            onDismissError = { dismissed = true },
        )

        composeTestRule.waitForIdle()
        composeTestRule.waitUntil(timeoutMillis = 5_000) { dismissed }
        assertTrue(dismissed)
    }

    // endregion

    // region 6. Phone number save callback

    @Test
    fun phoneField_saveButton_callsOnSave_withNewValue() {
        var savedValue: String? = "not-called"
        val profileNoPhone = sampleProfile.copy(phoneNumber = null)
        setContent(
            uiState = loadedState(profile = profileNoPhone),
            onSavePhone = { savedValue = it },
        )

        composeTestRule.onNodeWithTag("phone_text_field").performTextInput("+15551234567")
        composeTestRule.onNodeWithTag("phone_save_button").performClick()

        assertEquals("+15551234567", savedValue)
    }

    @Test
    fun phoneField_saveButton_callsOnSave_withNull_whenEmpty() {
        var savedValue: String? = "not-called"
        setContent(
            uiState = loadedState(profile = sampleProfile),
            onSavePhone = { savedValue = it },
        )

        // Clear existing text and save
        composeTestRule.onNodeWithTag("phone_clear_button").performClick()
        composeTestRule.onNodeWithTag("phone_save_button").performClick()

        assertEquals(null, savedValue)
    }

    // endregion

    // region 7. Change Password dialog opens and closes

    @Test
    fun changePasswordDialog_displayed_whenShowDialogTrue() {
        setContent(
            uiState = loadedState().copy(showChangePasswordDialog = true),
        )

        composeTestRule.onNodeWithTag("change_password_dialog").assertIsDisplayed()
    }

    @Test
    fun changePasswordDialog_notDisplayed_whenShowDialogFalse() {
        setContent(
            uiState = loadedState().copy(showChangePasswordDialog = false),
        )

        composeTestRule.onNodeWithTag("change_password_dialog").assertDoesNotExist()
    }

    @Test
    fun changePasswordDialog_showsAllFields() {
        setContent(
            uiState = loadedState().copy(showChangePasswordDialog = true),
        )

        composeTestRule.onNodeWithTag("change_password_current").assertIsDisplayed()
        composeTestRule.onNodeWithTag("change_password_new").assertIsDisplayed()
        composeTestRule.onNodeWithTag("change_password_confirm").assertIsDisplayed()
    }

    @Test
    fun changePasswordDialog_dismissButton_callsDismiss() {
        var dismissed = false
        setContent(
            uiState = loadedState().copy(showChangePasswordDialog = true),
            onChangePasswordDismiss = { dismissed = true },
        )

        composeTestRule.onNodeWithTag("change_password_dismiss_button").performClick()

        assertTrue(dismissed)
    }

    // endregion

    // region 8. Password validation in dialog

    @Test
    fun changePasswordDialog_confirmButton_disabled_whenFieldsEmpty() {
        setContent(
            uiState = loadedState().copy(showChangePasswordDialog = true),
        )

        composeTestRule.onNodeWithTag("change_password_confirm_button").assertIsNotEnabled()
    }

    @Test
    fun changePasswordDialog_confirmButton_disabled_whenPasswordsMismatch() {
        setContent(
            uiState = loadedState().copy(showChangePasswordDialog = true),
        )

        composeTestRule.onNodeWithTag("change_password_current").performTextInput("oldpass123")
        composeTestRule.onNodeWithTag("change_password_new").performTextInput("newpass123")
        composeTestRule.onNodeWithTag("change_password_confirm").performTextInput("differentpass")

        composeTestRule.onNodeWithTag("change_password_confirm_button").assertIsNotEnabled()
    }

    @Test
    fun changePasswordDialog_confirmButton_disabled_whenNewPasswordTooShort() {
        setContent(
            uiState = loadedState().copy(showChangePasswordDialog = true),
        )

        composeTestRule.onNodeWithTag("change_password_current").performTextInput("oldpass123")
        composeTestRule.onNodeWithTag("change_password_new").performTextInput("short")
        composeTestRule.onNodeWithTag("change_password_confirm").performTextInput("short")

        composeTestRule.onNodeWithTag("change_password_confirm_button").assertIsNotEnabled()
    }

    @Test
    fun changePasswordDialog_confirmButton_enabled_whenValid() {
        setContent(
            uiState = loadedState().copy(showChangePasswordDialog = true),
        )

        composeTestRule.onNodeWithTag("change_password_current").performTextInput("oldpass123")
        composeTestRule.onNodeWithTag("change_password_new").performTextInput("newpass123")
        composeTestRule.onNodeWithTag("change_password_confirm").performTextInput("newpass123")

        composeTestRule.onNodeWithTag("change_password_confirm_button").assertIsEnabled()
    }

    @Test
    fun changePasswordDialog_confirmButton_callsConfirm_withCorrectParams() {
        var capturedCurrent = ""
        var capturedNew = ""
        setContent(
            uiState = loadedState().copy(showChangePasswordDialog = true),
            onChangePasswordConfirm = { current, new ->
                capturedCurrent = current
                capturedNew = new
            },
        )

        composeTestRule.onNodeWithTag("change_password_current").performTextInput("oldpass123")
        composeTestRule.onNodeWithTag("change_password_new").performTextInput("newpass123")
        composeTestRule.onNodeWithTag("change_password_confirm").performTextInput("newpass123")
        composeTestRule.onNodeWithTag("change_password_confirm_button").performClick()

        assertEquals("oldpass123", capturedCurrent)
        assertEquals("newpass123", capturedNew)
    }

    @Test
    fun changePasswordDialog_showsPasswordsMismatchError() {
        setContent(
            uiState = loadedState().copy(showChangePasswordDialog = true),
        )

        composeTestRule.onNodeWithTag("change_password_new").performTextInput("newpass123")
        composeTestRule.onNodeWithTag("change_password_confirm").performTextInput("differentpass")

        composeTestRule.onNodeWithText("Passwords do not match").assertIsDisplayed()
    }

    @Test
    fun changePasswordDialog_showsPasswordTooShortError() {
        setContent(
            uiState = loadedState().copy(showChangePasswordDialog = true),
        )

        composeTestRule.onNodeWithTag("change_password_new").performTextInput("short")

        composeTestRule.onNodeWithText("Password must be at least 8 characters").assertIsDisplayed()
    }

    // endregion

    // region 9. Change password API error shown in dialog

    @Test
    fun changePasswordDialog_showsApiError() {
        setContent(
            uiState = loadedState().copy(
                showChangePasswordDialog = true,
                changePasswordErrorResId = com.skeddy.main.R.string.error_invalid_current_password,
            ),
        )

        composeTestRule.onNodeWithTag("change_password_error").assertIsDisplayed()
        composeTestRule.onNodeWithText("Current password is incorrect").assertIsDisplayed()
    }

    @Test
    fun changePasswordDialog_confirmButton_disabled_whenLoading() {
        setContent(
            uiState = loadedState().copy(
                showChangePasswordDialog = true,
                isPasswordChanging = true,
            ),
        )

        composeTestRule.onNodeWithTag("change_password_confirm_button").assertIsNotEnabled()
    }

    @Test
    fun changePasswordDialog_showsLoadingIndicator() {
        setContent(
            uiState = loadedState().copy(
                showChangePasswordDialog = true,
                isPasswordChanging = true,
            ),
        )

        composeTestRule.onNodeWithTag("change_password_loading").assertIsDisplayed()
    }

    // endregion

    // region 10. Device model display

    @Test
    fun deviceSection_showsDeviceModel_whenPairedWithModel() {
        setContent(
            uiState = loadedState(isPaired = true, deviceModel = "Samsung Galaxy A14"),
        )

        composeTestRule.onNodeWithTag("settings_item_device_model").assertIsDisplayed()
        composeTestRule.onNodeWithText("Samsung Galaxy A14").assertIsDisplayed()
        composeTestRule.onNodeWithText("Search Device").assertIsDisplayed()
    }

    @Test
    fun deviceSection_hidesDeviceModel_whenPairedWithoutModel() {
        setContent(
            uiState = loadedState(isPaired = true, deviceModel = null),
        )

        composeTestRule.onNodeWithTag("settings_item_device_model").assertDoesNotExist()
        composeTestRule.onNodeWithTag("settings_item_unpair").assertIsDisplayed()
    }

    @Test
    fun deviceSection_hidesDeviceModel_whenNotPaired() {
        setContent(
            uiState = loadedState(isPaired = false),
        )

        composeTestRule.onNodeWithTag("settings_item_device_model").assertDoesNotExist()
    }

    // endregion

    // region 11. Unpair confirmation dialog

    @Test
    fun unpairDialog_displayed_whenShowUnpairDialogTrue() {
        setContent(
            uiState = loadedState(isPaired = true).copy(showUnpairDialog = true),
        )

        composeTestRule.onNodeWithTag("unpair_dialog").assertIsDisplayed()
    }

    @Test
    fun unpairDialog_notDisplayed_whenShowUnpairDialogFalse() {
        setContent(
            uiState = loadedState(isPaired = true).copy(showUnpairDialog = false),
        )

        composeTestRule.onNodeWithTag("unpair_dialog").assertDoesNotExist()
    }

    @Test
    fun unpairDialog_showsTitleAndText() {
        setContent(
            uiState = loadedState(isPaired = true).copy(showUnpairDialog = true),
        )

        composeTestRule.onNodeWithTag("unpair_dialog_title").assertIsDisplayed()
        composeTestRule.onNodeWithTag("unpair_dialog_text").assertIsDisplayed()
        composeTestRule.onNodeWithText("Are you sure you want to unpair your search device?")
            .assertIsDisplayed()
    }

    @Test
    fun unpairDialog_confirmButton_callsOnConfirm() {
        var confirmed = false
        setContent(
            uiState = loadedState(isPaired = true).copy(showUnpairDialog = true),
            onUnpairConfirm = { confirmed = true },
        )

        composeTestRule.onNodeWithTag("unpair_confirm_button").performClick()

        assertTrue(confirmed)
    }

    @Test
    fun unpairDialog_dismissButton_callsOnDismiss() {
        var dismissed = false
        setContent(
            uiState = loadedState(isPaired = true).copy(showUnpairDialog = true),
            onUnpairDismiss = { dismissed = true },
        )

        composeTestRule.onNodeWithTag("unpair_dismiss_button").performClick()

        assertTrue(dismissed)
    }

    @Test
    fun unpairDialog_confirmButton_disabled_whenUnpairing() {
        setContent(
            uiState = loadedState(isPaired = true).copy(
                showUnpairDialog = true,
                isUnpairing = true,
            ),
        )

        composeTestRule.onNodeWithTag("unpair_confirm_button").assertIsNotEnabled()
    }

    @Test
    fun unpairDialog_showsLoadingIndicator_whenUnpairing() {
        setContent(
            uiState = loadedState(isPaired = true).copy(
                showUnpairDialog = true,
                isUnpairing = true,
            ),
        )

        composeTestRule.onNodeWithTag("unpair_loading").assertIsDisplayed()
    }

    // endregion

    // region 12. Success snackbar

    @Test
    fun successSnackbar_displayed_whenSuccessPresent() {
        setContent(
            uiState = loadedState().copy(
                successResId = com.skeddy.main.R.string.phone_number_saved,
            ),
            onDismissSuccess = {},
        )

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Phone number saved").assertIsDisplayed()
    }

    // endregion

    // region 13. Language selector

    @Test
    fun languageItem_showsCurrentLanguage_english() {
        setContent(
            uiState = loadedState().copy(currentLanguageTag = "en"),
        )

        composeTestRule.onNodeWithText("English").assertIsDisplayed()
    }

    @Test
    fun languageItem_showsCurrentLanguage_spanish() {
        setContent(
            uiState = loadedState().copy(currentLanguageTag = "es"),
        )

        composeTestRule.onNodeWithText("Español").assertIsDisplayed()
    }

    @Test
    fun languageDialog_displayed_whenShowLanguageDialogTrue() {
        setContent(
            uiState = loadedState().copy(showLanguageDialog = true),
        )

        composeTestRule.onNodeWithTag("language_dialog").assertIsDisplayed()
    }

    @Test
    fun languageDialog_notDisplayed_whenShowLanguageDialogFalse() {
        setContent(
            uiState = loadedState().copy(showLanguageDialog = false),
        )

        composeTestRule.onNodeWithTag("language_dialog").assertDoesNotExist()
    }

    @Test
    fun languageDialog_showsBothOptions() {
        setContent(
            uiState = loadedState().copy(showLanguageDialog = true),
        )

        composeTestRule.onNodeWithTag("language_option_en").assertIsDisplayed()
        composeTestRule.onNodeWithTag("language_option_es").assertIsDisplayed()
    }

    @Test
    fun languageDialog_selectingOption_callsOnLanguageSelected() {
        var selectedTag = ""
        setContent(
            uiState = loadedState().copy(showLanguageDialog = true, currentLanguageTag = "en"),
            onLanguageSelected = { selectedTag = it },
        )

        composeTestRule.onNodeWithTag("language_option_es").performClick()

        assertEquals("es", selectedTag)
    }

    @Test
    fun languageDialog_dismissButton_callsOnDismiss() {
        var dismissed = false
        setContent(
            uiState = loadedState().copy(showLanguageDialog = true),
            onLanguageDismiss = { dismissed = true },
        )

        composeTestRule.onNodeWithTag("language_dialog_dismiss").performClick()

        assertTrue(dismissed)
    }

    // endregion

    // region 15. Delete Account dialog

    @Test
    fun deleteAccountDialog_displayed_whenShowDeleteAccountDialogTrue() {
        setContent(
            uiState = loadedState().copy(showDeleteAccountDialog = true),
        )

        composeTestRule.onNodeWithTag("delete_account_dialog").assertIsDisplayed()
    }

    @Test
    fun deleteAccountDialog_notDisplayed_whenShowDeleteAccountDialogFalse() {
        setContent(
            uiState = loadedState().copy(showDeleteAccountDialog = false),
        )

        composeTestRule.onNodeWithTag("delete_account_dialog").assertDoesNotExist()
    }

    @Test
    fun deleteAccountDialog_showsWarningAndPasswordField() {
        setContent(
            uiState = loadedState().copy(showDeleteAccountDialog = true),
        )

        composeTestRule.onNodeWithTag("delete_account_warning").assertIsDisplayed()
        composeTestRule.onNodeWithTag("delete_account_password").assertIsDisplayed()
    }

    @Test
    fun deleteAccountDialog_confirmButton_disabled_whenPasswordEmpty() {
        setContent(
            uiState = loadedState().copy(showDeleteAccountDialog = true),
        )

        composeTestRule.onNodeWithTag("delete_account_confirm_button").assertIsNotEnabled()
    }

    @Test
    fun deleteAccountDialog_confirmButton_enabled_whenPasswordEntered() {
        setContent(
            uiState = loadedState().copy(showDeleteAccountDialog = true),
        )

        composeTestRule.onNodeWithTag("delete_account_password").performTextInput("mypassword")

        composeTestRule.onNodeWithTag("delete_account_confirm_button").assertIsEnabled()
    }

    @Test
    fun deleteAccountDialog_confirmButton_callsOnConfirm_withPassword() {
        var capturedPassword = ""
        setContent(
            uiState = loadedState().copy(showDeleteAccountDialog = true),
            onDeleteAccountConfirm = { capturedPassword = it },
        )

        composeTestRule.onNodeWithTag("delete_account_password").performTextInput("mypassword")
        composeTestRule.onNodeWithTag("delete_account_confirm_button").performClick()

        assertEquals("mypassword", capturedPassword)
    }

    @Test
    fun deleteAccountDialog_dismissButton_callsOnDismiss() {
        var dismissed = false
        setContent(
            uiState = loadedState().copy(showDeleteAccountDialog = true),
            onDeleteAccountDismiss = { dismissed = true },
        )

        composeTestRule.onNodeWithTag("delete_account_dismiss_button").performClick()

        assertTrue(dismissed)
    }

    @Test
    fun deleteAccountDialog_showsError_whenErrorPresent() {
        setContent(
            uiState = loadedState().copy(
                showDeleteAccountDialog = true,
                deleteAccountErrorResId = com.skeddy.main.R.string.error_invalid_current_password,
            ),
        )

        composeTestRule.onNodeWithTag("delete_account_error").assertIsDisplayed()
        composeTestRule.onNodeWithText("Current password is incorrect").assertIsDisplayed()
    }

    @Test
    fun deleteAccountDialog_confirmButton_disabled_whenLoading() {
        setContent(
            uiState = loadedState().copy(
                showDeleteAccountDialog = true,
                isDeleting = true,
            ),
        )

        composeTestRule.onNodeWithTag("delete_account_confirm_button").assertIsNotEnabled()
    }

    @Test
    fun deleteAccountDialog_showsLoadingIndicator_whenDeleting() {
        setContent(
            uiState = loadedState().copy(
                showDeleteAccountDialog = true,
                isDeleting = true,
            ),
        )

        composeTestRule.onNodeWithTag("delete_account_loading").assertIsDisplayed()
    }

    // endregion

    // region 14. Notification channel items

    @Test
    fun notificationChannelItems_displayed() {
        setContent()

        composeTestRule.onNodeWithTag("settings_item_rides_channel").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_item_alerts_channel").assertIsDisplayed()
    }

    @Test
    fun ridesChannel_showsEnabled_whenEnabled() {
        setContent(
            uiState = loadedState().copy(ridesChannelEnabled = true),
        )

        composeTestRule.onNodeWithTag("settings_item_rides_channel").assertIsDisplayed()
        composeTestRule.onNodeWithText("Enabled").assertIsDisplayed()
    }

    @Test
    fun ridesChannel_showsDisabled_whenDisabled() {
        setContent(
            uiState = loadedState().copy(
                ridesChannelEnabled = false,
                alertsChannelEnabled = true,
            ),
        )

        composeTestRule.onNodeWithTag("settings_item_rides_channel").assertIsDisplayed()
        composeTestRule.onNodeWithText("Disabled").assertIsDisplayed()
    }

    @Test
    fun notificationsHeader_displayed() {
        setContent()

        composeTestRule.onNodeWithTag("settings_item_notifications").assertIsDisplayed()
    }

    // endregion
}
