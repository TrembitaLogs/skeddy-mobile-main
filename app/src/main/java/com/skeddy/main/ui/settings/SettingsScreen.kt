package com.skeddy.main.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.skeddy.main.R
import com.skeddy.main.fcm.SkeddyFirebaseService
import com.skeddy.main.ui.pairing.PairingDialog
import com.skeddy.main.util.InputValidation

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel(),
    onLogout: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshPairingStatus()
        viewModel.refreshNotificationChannelStatuses(context)
    }

    if (uiState.showPairingDialog) {
        PairingDialog(
            onDismiss = viewModel::dismissPairingDialog,
            onSuccess = viewModel::onPairingSuccess,
        )
    }

    SettingsContent(
        uiState = uiState,
        onSavePhone = viewModel::updatePhone,
        onChangePasswordClick = viewModel::showChangePasswordDialog,
        onChangePasswordConfirm = viewModel::changePassword,
        onChangePasswordDismiss = viewModel::dismissChangePasswordDialog,
        onPairDeviceClick = viewModel::showPairingDialog,
        onUnpairDeviceClick = viewModel::showUnpairDialog,
        onUnpairConfirm = viewModel::unpairDevice,
        onUnpairDismiss = viewModel::dismissUnpairDialog,
        onLanguageClick = viewModel::showLanguageDialog,
        onLanguageSelected = viewModel::setLanguage,
        onLanguageDismiss = viewModel::dismissLanguageDialog,
        onRidesChannelClick = {
            viewModel.openNotificationChannelSettings(context, SkeddyFirebaseService.CHANNEL_RIDES)
        },
        onAlertsChannelClick = {
            viewModel.openNotificationChannelSettings(context, SkeddyFirebaseService.CHANNEL_ALERTS)
        },
        onLogoutClick = { viewModel.logout(onComplete = onLogout) },
        onDeleteAccountClick = viewModel::showDeleteAccountDialog,
        onDeleteAccountConfirm = { password ->
            viewModel.deleteAccount(password, onSuccess = onLogout)
        },
        onDeleteAccountDismiss = viewModel::dismissDeleteAccountDialog,
        onDismissError = viewModel::clearError,
        onDismissSuccess = viewModel::clearSuccess,
    )
}

@Composable
internal fun SettingsContent(
    uiState: SettingsUiState,
    onSavePhone: (String?) -> Unit = {},
    onChangePasswordClick: () -> Unit,
    onChangePasswordConfirm: (String, String) -> Unit = { _, _ -> },
    onChangePasswordDismiss: () -> Unit = {},
    onPairDeviceClick: () -> Unit,
    onUnpairDeviceClick: () -> Unit,
    onUnpairConfirm: () -> Unit = {},
    onUnpairDismiss: () -> Unit = {},
    onLanguageClick: () -> Unit,
    onLanguageSelected: (String) -> Unit = {},
    onLanguageDismiss: () -> Unit = {},
    onRidesChannelClick: () -> Unit,
    onAlertsChannelClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onDeleteAccountClick: () -> Unit,
    onDeleteAccountConfirm: (String) -> Unit = {},
    onDeleteAccountDismiss: () -> Unit = {},
    onDismissError: () -> Unit,
    onDismissSuccess: () -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }

    val errorMessage = uiState.errorResId?.let { stringResource(it) }
    LaunchedEffect(uiState.errorResId) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(
                message = it,
                duration = SnackbarDuration.Short,
            )
            onDismissError()
        }
    }

    val successMessage = uiState.successResId?.let { stringResource(it) }
    LaunchedEffect(uiState.successResId) {
        successMessage?.let {
            snackbarHostState.showSnackbar(
                message = it,
                duration = SnackbarDuration.Short,
            )
            onDismissSuccess()
        }
    }

    // Unpair Confirmation Dialog
    if (uiState.showUnpairDialog) {
        UnpairConfirmationDialog(
            isUnpairing = uiState.isUnpairing,
            onConfirm = onUnpairConfirm,
            onDismiss = onUnpairDismiss,
        )
    }

    // Change Password Dialog
    if (uiState.showChangePasswordDialog) {
        ChangePasswordDialog(
            isLoading = uiState.isPasswordChanging,
            errorResId = uiState.changePasswordErrorResId,
            onConfirm = onChangePasswordConfirm,
            onDismiss = onChangePasswordDismiss,
        )
    }

    // Language Selector Dialog
    if (uiState.showLanguageDialog) {
        LanguageSelectorDialog(
            currentLanguageTag = uiState.currentLanguageTag,
            onLanguageSelected = onLanguageSelected,
            onDismiss = onLanguageDismiss,
        )
    }

    // Delete Account Dialog
    if (uiState.showDeleteAccountDialog) {
        DeleteAccountDialog(
            isLoading = uiState.isDeleting,
            errorResId = uiState.deleteAccountErrorResId,
            onConfirm = onDeleteAccountConfirm,
            onDismiss = onDeleteAccountDismiss,
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("screen_settings"),
    ) {
        if (uiState.isLoading) {
            CircularProgressIndicator(
                modifier = Modifier
                    .align(Alignment.Center)
                    .testTag("settings_loading"),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("settings_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Account Section
                item {
                    SettingsSection(
                        title = stringResource(R.string.settings_account),
                        modifier = Modifier.testTag("settings_section_account"),
                    ) {
                        SettingsItem(
                            title = stringResource(R.string.settings_email_label),
                            description = uiState.profile?.email,
                            modifier = Modifier.testTag("settings_item_email"),
                        )
                        PhoneNumberField(
                            savedPhoneNumber = uiState.profile?.phoneNumber,
                            isSaving = uiState.isPhoneSaving,
                            onSave = onSavePhone,
                            modifier = Modifier.testTag("settings_item_phone"),
                        )
                        SettingsItem(
                            title = stringResource(R.string.change_password),
                            onClick = onChangePasswordClick,
                            modifier = Modifier.testTag("settings_item_change_password"),
                        )
                    }
                }

                // Device Section
                item {
                    SettingsSection(
                        title = stringResource(R.string.settings_device),
                        modifier = Modifier.testTag("settings_section_device"),
                    ) {
                        if (uiState.isPaired) {
                            if (uiState.deviceModel != null) {
                                SettingsItem(
                                    title = stringResource(R.string.search_device_label),
                                    description = uiState.deviceModel,
                                    modifier = Modifier.testTag("settings_item_device_model"),
                                )
                            }
                            SettingsItem(
                                title = stringResource(R.string.unpair_device),
                                onClick = onUnpairDeviceClick,
                                modifier = Modifier.testTag("settings_item_unpair"),
                            )
                        } else {
                            SettingsItem(
                                title = stringResource(R.string.pair_device),
                                onClick = onPairDeviceClick,
                                modifier = Modifier.testTag("settings_item_pair"),
                            )
                        }
                    }
                }

                // Preferences Section
                item {
                    SettingsSection(
                        title = stringResource(R.string.settings_preferences),
                        modifier = Modifier.testTag("settings_section_preferences"),
                    ) {
                        SettingsItem(
                            title = stringResource(R.string.settings_language),
                            description = when (uiState.currentLanguageTag) {
                                "es" -> stringResource(R.string.language_spanish)
                                else -> stringResource(R.string.language_english)
                            },
                            onClick = onLanguageClick,
                            modifier = Modifier.testTag("settings_item_language"),
                        )
                        SettingsItem(
                            title = stringResource(R.string.settings_notifications),
                            modifier = Modifier.testTag("settings_item_notifications"),
                        )
                        SettingsItem(
                            title = stringResource(R.string.notif_channel_rides),
                            description = if (uiState.ridesChannelEnabled) {
                                stringResource(R.string.settings_channel_enabled)
                            } else {
                                stringResource(R.string.settings_channel_disabled)
                            },
                            onClick = onRidesChannelClick,
                            modifier = Modifier.testTag("settings_item_rides_channel"),
                        )
                        SettingsItem(
                            title = stringResource(R.string.notif_channel_alerts),
                            description = if (uiState.alertsChannelEnabled) {
                                stringResource(R.string.settings_channel_enabled)
                            } else {
                                stringResource(R.string.settings_channel_disabled)
                            },
                            onClick = onAlertsChannelClick,
                            modifier = Modifier.testTag("settings_item_alerts_channel"),
                        )
                    }
                }

                // Account Actions Section
                item {
                    SettingsSection(
                        title = stringResource(R.string.settings_account_actions),
                        modifier = Modifier.testTag("settings_section_actions"),
                    ) {
                        SettingsItem(
                            title = stringResource(R.string.settings_logout),
                            onClick = onLogoutClick,
                            modifier = Modifier.testTag("settings_item_logout"),
                        )
                        SettingsItem(
                            title = stringResource(R.string.delete_account),
                            titleColor = MaterialTheme.colorScheme.error,
                            onClick = onDeleteAccountClick,
                            modifier = Modifier.testTag("settings_item_delete_account"),
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .testTag("settings_snackbar_host"),
        )
    }
}

// region PhoneNumberField

@Composable
private fun PhoneNumberField(
    savedPhoneNumber: String?,
    isSaving: Boolean,
    onSave: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Reset internal text whenever the saved value changes (e.g. after successful save).
    var text by rememberSaveable(savedPhoneNumber) {
        mutableStateOf(savedPhoneNumber ?: "")
    }
    val isDirty = text != (savedPhoneNumber ?: "")

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(
            text = stringResource(R.string.phone_number_label),
            style = MaterialTheme.typography.bodyLarge,
        )
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            placeholder = { Text(stringResource(R.string.phone_number_hint)) },
            singleLine = true,
            enabled = !isSaving,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Phone,
                imeAction = ImeAction.Done,
            ),
            trailingIcon = if (isDirty || text.isNotEmpty()) {
                {
                    Row {
                        if (isDirty) {
                            IconButton(
                                onClick = { onSave(text.ifBlank { null }) },
                                modifier = Modifier.testTag("phone_save_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = stringResource(R.string.phone_number_saved),
                                )
                            }
                        }
                        if (text.isNotEmpty()) {
                            IconButton(
                                onClick = { text = "" },
                                modifier = Modifier.testTag("phone_clear_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = null,
                                )
                            }
                        }
                    }
                }
            } else {
                null
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("phone_text_field"),
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.phone_number_description),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// endregion

// region ChangePasswordDialog

@Composable
private fun ChangePasswordDialog(
    isLoading: Boolean,
    errorResId: Int?,
    onConfirm: (currentPassword: String, newPassword: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var currentPassword by rememberSaveable { mutableStateOf("") }
    var newPassword by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }

    val passwordsMatch = newPassword == confirmPassword
    val newPasswordValid = newPassword.length >= InputValidation.MIN_PASSWORD_LENGTH
    val canConfirm = currentPassword.isNotBlank() &&
        newPasswordValid &&
        passwordsMatch &&
        !isLoading

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        title = {
            Text(
                text = stringResource(R.string.change_password),
                modifier = Modifier.testTag("change_password_title"),
            )
        },
        text = {
            Column(modifier = Modifier.testTag("change_password_form")) {
                OutlinedTextField(
                    value = currentPassword,
                    onValueChange = { currentPassword = it },
                    label = { Text(stringResource(R.string.current_password_hint)) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    enabled = !isLoading,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("change_password_current"),
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = { Text(stringResource(R.string.new_password_hint_settings)) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    enabled = !isLoading,
                    isError = newPassword.isNotEmpty() && !newPasswordValid,
                    supportingText = if (newPassword.isNotEmpty() && !newPasswordValid) {
                        { Text(stringResource(R.string.error_password_too_short)) }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("change_password_new"),
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = { Text(stringResource(R.string.confirm_password_hint)) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    enabled = !isLoading,
                    isError = confirmPassword.isNotEmpty() && !passwordsMatch,
                    supportingText = if (confirmPassword.isNotEmpty() && !passwordsMatch) {
                        { Text(stringResource(R.string.error_passwords_mismatch)) }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("change_password_confirm"),
                )
                if (errorResId != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(errorResId),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.testTag("change_password_error"),
                    )
                }
                if (isLoading) {
                    Spacer(modifier = Modifier.height(8.dp))
                    CircularProgressIndicator(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .testTag("change_password_loading"),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(currentPassword, newPassword) },
                enabled = canConfirm,
                modifier = Modifier.testTag("change_password_confirm_button"),
            ) {
                Text(stringResource(R.string.change_password_button))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isLoading,
                modifier = Modifier.testTag("change_password_dismiss_button"),
            ) {
                Text(stringResource(R.string.cancel))
            }
        },
        modifier = Modifier.testTag("change_password_dialog"),
    )
}

// endregion

// region UnpairConfirmationDialog

@Composable
private fun UnpairConfirmationDialog(
    isUnpairing: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!isUnpairing) onDismiss() },
        title = {
            Text(
                text = stringResource(R.string.unpair_device),
                modifier = Modifier.testTag("unpair_dialog_title"),
            )
        },
        text = {
            Column(modifier = Modifier.testTag("unpair_dialog_content")) {
                Text(
                    text = stringResource(R.string.unpair_confirm),
                    modifier = Modifier.testTag("unpair_dialog_text"),
                )
                if (isUnpairing) {
                    Spacer(modifier = Modifier.height(16.dp))
                    CircularProgressIndicator(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .testTag("unpair_loading"),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = !isUnpairing,
                modifier = Modifier.testTag("unpair_confirm_button"),
            ) {
                Text(
                    text = stringResource(R.string.unpair_device),
                    color = if (!isUnpairing) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    },
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isUnpairing,
                modifier = Modifier.testTag("unpair_dismiss_button"),
            ) {
                Text(stringResource(R.string.cancel))
            }
        },
        modifier = Modifier.testTag("unpair_dialog"),
    )
}

// endregion

// region DeleteAccountDialog

@Composable
private fun DeleteAccountDialog(
    isLoading: Boolean,
    errorResId: Int?,
    onConfirm: (password: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var password by rememberSaveable { mutableStateOf("") }

    val canConfirm = password.isNotBlank() && !isLoading

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        title = {
            Text(
                text = stringResource(R.string.delete_account),
                modifier = Modifier.testTag("delete_account_title"),
            )
        },
        text = {
            Column(modifier = Modifier.testTag("delete_account_form")) {
                Text(
                    text = stringResource(R.string.delete_account_confirm),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.testTag("delete_account_warning"),
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(stringResource(R.string.login_password_hint)) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    enabled = !isLoading,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delete_account_password"),
                )
                if (errorResId != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(errorResId),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.testTag("delete_account_error"),
                    )
                }
                if (isLoading) {
                    Spacer(modifier = Modifier.height(8.dp))
                    CircularProgressIndicator(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .testTag("delete_account_loading"),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(password) },
                enabled = canConfirm,
                modifier = Modifier.testTag("delete_account_confirm_button"),
            ) {
                Text(
                    text = stringResource(R.string.delete_account),
                    color = if (canConfirm) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    },
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isLoading,
                modifier = Modifier.testTag("delete_account_dismiss_button"),
            ) {
                Text(stringResource(R.string.cancel))
            }
        },
        modifier = Modifier.testTag("delete_account_dialog"),
    )
}

// endregion

// region LanguageSelectorDialog

@Composable
private fun LanguageSelectorDialog(
    currentLanguageTag: String,
    onLanguageSelected: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val languages = listOf(
        "en" to stringResource(R.string.language_english),
        "es" to stringResource(R.string.language_spanish),
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.settings_select_language),
                modifier = Modifier.testTag("language_dialog_title"),
            )
        },
        text = {
            Column(modifier = Modifier.testTag("language_dialog_options")) {
                languages.forEach { (tag, name) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onLanguageSelected(tag) }
                            .padding(vertical = 12.dp)
                            .testTag("language_option_$tag"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        if (tag == currentLanguageTag) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("language_dialog_dismiss"),
            ) {
                Text(stringResource(R.string.cancel))
            }
        },
        modifier = Modifier.testTag("language_dialog"),
    )
}

// endregion

// region SettingsSection

@Composable
private fun SettingsSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(vertical = 4.dp),
            ) {
                content()
            }
        }
    }
}

// endregion

// region SettingsItem

@Composable
private fun SettingsItem(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    val clickModifier = if (onClick != null) {
        modifier.clickable(onClick = onClick)
    } else {
        modifier
    }

    Row(
        modifier = clickModifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = titleColor,
            )
            if (description != null) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (trailing != null) {
            trailing()
        } else if (onClick != null) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// endregion
