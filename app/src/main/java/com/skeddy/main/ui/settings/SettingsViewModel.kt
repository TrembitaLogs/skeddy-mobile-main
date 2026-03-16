package com.skeddy.main.ui.settings

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.app.NotificationManagerCompat
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.skeddy.main.R
import com.skeddy.main.data.remote.models.ProfileResponse
import com.skeddy.main.data.repository.AuthRepository
import com.skeddy.main.fcm.SkeddyFirebaseService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

data class SettingsUiState(
    val profile: ProfileResponse? = null,
    val isLoading: Boolean = false,
    @get:StringRes val errorResId: Int? = null,
    val ridesChannelEnabled: Boolean = false,
    val alertsChannelEnabled: Boolean = false,
    val currentLanguageTag: String = DEFAULT_LANGUAGE,
    val showLanguageDialog: Boolean = false,
    val isPhoneSaving: Boolean = false,
    val showChangePasswordDialog: Boolean = false,
    val isPasswordChanging: Boolean = false,
    @get:StringRes val changePasswordErrorResId: Int? = null,
    @get:StringRes val successResId: Int? = null,
    val showDeleteAccountDialog: Boolean = false,
    val isDeleting: Boolean = false,
    @get:StringRes val deleteAccountErrorResId: Int? = null,
)

internal const val DEFAULT_LANGUAGE = "en"

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        loadData()
        initCurrentLanguage()
    }

    // Fetches profile data.
    private fun loadData() {
        _uiState.update { it.copy(isLoading = true, errorResId = null) }

        viewModelScope.launch {
            val profileResult = authRepository.getProfile()

            _uiState.update { current ->
                current.copy(
                    isLoading = false,
                    profile = profileResult.getOrNull() ?: current.profile,
                    errorResId = profileResult.exceptionOrNull()?.let { mapErrorToResId(it) },
                )
            }
        }
    }

    fun updatePhone(phoneNumber: String?) {
        if (_uiState.value.isPhoneSaving) return

        _uiState.update { it.copy(isPhoneSaving = true, errorResId = null) }

        viewModelScope.launch {
            val result = authRepository.updatePhone(phoneNumber)

            result.fold(
                onSuccess = {
                    val isRemoval = phoneNumber.isNullOrBlank()
                    _uiState.update { current ->
                        current.copy(
                            isPhoneSaving = false,
                            profile = current.profile?.copy(
                                phoneNumber = if (isRemoval) null else phoneNumber,
                            ),
                            successResId = if (isRemoval) {
                                R.string.phone_number_removed
                            } else {
                                R.string.phone_number_saved
                            },
                        )
                    }
                },
                onFailure = { throwable ->
                    _uiState.update {
                        it.copy(
                            isPhoneSaving = false,
                            errorResId = mapPhoneErrorToResId(throwable),
                        )
                    }
                },
            )
        }
    }

    fun showChangePasswordDialog() {
        _uiState.update {
            it.copy(showChangePasswordDialog = true, changePasswordErrorResId = null)
        }
    }

    fun dismissChangePasswordDialog() {
        _uiState.update {
            it.copy(
                showChangePasswordDialog = false,
                changePasswordErrorResId = null,
                isPasswordChanging = false,
            )
        }
    }

    fun changePassword(currentPassword: String, newPassword: String) {
        if (_uiState.value.isPasswordChanging) return

        _uiState.update { it.copy(isPasswordChanging = true, changePasswordErrorResId = null) }

        viewModelScope.launch {
            val result = authRepository.changePassword(currentPassword, newPassword)

            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isPasswordChanging = false,
                            showChangePasswordDialog = false,
                            changePasswordErrorResId = null,
                            successResId = R.string.change_password_success,
                        )
                    }
                },
                onFailure = { throwable ->
                    _uiState.update {
                        it.copy(
                            isPasswordChanging = false,
                            changePasswordErrorResId = mapChangePasswordErrorToResId(throwable),
                        )
                    }
                },
            )
        }
    }

    // region Logout / Delete Account

    fun logout(onComplete: () -> Unit) {
        viewModelScope.launch {
            authRepository.logout()
            onComplete()
        }
    }

    fun showDeleteAccountDialog() {
        _uiState.update {
            it.copy(showDeleteAccountDialog = true, deleteAccountErrorResId = null)
        }
    }

    fun dismissDeleteAccountDialog() {
        _uiState.update {
            it.copy(
                showDeleteAccountDialog = false,
                deleteAccountErrorResId = null,
                isDeleting = false,
            )
        }
    }

    fun deleteAccount(password: String, onSuccess: () -> Unit) {
        if (_uiState.value.isDeleting) return

        _uiState.update { it.copy(isDeleting = true, deleteAccountErrorResId = null) }

        viewModelScope.launch {
            val result = authRepository.deleteAccount(password)

            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isDeleting = false,
                            showDeleteAccountDialog = false,
                        )
                    }
                    onSuccess()
                },
                onFailure = { throwable ->
                    _uiState.update {
                        it.copy(
                            isDeleting = false,
                            deleteAccountErrorResId = mapDeleteAccountErrorToResId(throwable),
                        )
                    }
                },
            )
        }
    }

    private fun mapDeleteAccountErrorToResId(throwable: Throwable): Int {
        return when {
            throwable is HttpException && throwable.code() == 401 ->
                R.string.error_invalid_current_password
            throwable is HttpException ->
                R.string.error_server
            throwable is IOException ->
                R.string.error_network
            else ->
                R.string.error_unknown
        }
    }

    // endregion

    // region Language

    private fun initCurrentLanguage() {
        val tag = try {
            val locales = AppCompatDelegate.getApplicationLocales()
            if (!locales.isEmpty) locales[0]?.language ?: DEFAULT_LANGUAGE
            else DEFAULT_LANGUAGE
        } catch (_: Exception) {
            DEFAULT_LANGUAGE
        }
        _uiState.update { it.copy(currentLanguageTag = tag) }
    }

    fun showLanguageDialog() {
        _uiState.update { it.copy(showLanguageDialog = true) }
    }

    fun dismissLanguageDialog() {
        _uiState.update { it.copy(showLanguageDialog = false) }
    }

    fun setLanguage(languageTag: String) {
        AppCompatDelegate.setApplicationLocales(
            LocaleListCompat.forLanguageTags(languageTag)
        )
        _uiState.update {
            it.copy(currentLanguageTag = languageTag, showLanguageDialog = false)
        }
    }

    // endregion

    // region Notification Preferences

    fun refreshNotificationChannelStatuses(context: Context) {
        val notificationManager = NotificationManagerCompat.from(context)

        val ridesChannel = notificationManager.getNotificationChannelCompat(
            SkeddyFirebaseService.CHANNEL_RIDES
        )
        val alertsChannel = notificationManager.getNotificationChannelCompat(
            SkeddyFirebaseService.CHANNEL_ALERTS
        )

        _uiState.update { current ->
            current.copy(
                ridesChannelEnabled = ridesChannel != null &&
                    ridesChannel.importance != NotificationManager.IMPORTANCE_NONE,
                alertsChannelEnabled = alertsChannel != null &&
                    alertsChannel.importance != NotificationManager.IMPORTANCE_NONE,
            )
        }
    }

    fun openNotificationChannelSettings(context: Context, channelId: String) {
        val intent = Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_CHANNEL_ID, channelId)
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }
        context.startActivity(intent)
    }

    // endregion

    fun clearError() {
        _uiState.update { it.copy(errorResId = null) }
    }

    fun clearSuccess() {
        _uiState.update { it.copy(successResId = null) }
    }

    private fun mapErrorToResId(throwable: Throwable): Int {
        return when (throwable) {
            is HttpException -> R.string.error_server
            is IOException -> R.string.error_network
            else -> R.string.error_unknown
        }
    }

    private fun mapPhoneErrorToResId(throwable: Throwable): Int {
        return when {
            throwable is HttpException && throwable.code() == 409 ->
                R.string.phone_number_already_exists
            throwable is HttpException && throwable.code() == 422 ->
                R.string.phone_number_invalid
            throwable is HttpException ->
                R.string.error_server
            throwable is IOException ->
                R.string.error_network
            else ->
                R.string.error_unknown
        }
    }

    private fun mapChangePasswordErrorToResId(throwable: Throwable): Int {
        return when {
            throwable is HttpException && throwable.code() == 401 ->
                R.string.error_invalid_current_password
            throwable is HttpException && throwable.code() == 422 ->
                R.string.error_password_too_short
            throwable is HttpException ->
                R.string.error_server
            throwable is IOException ->
                R.string.error_network
            else ->
                R.string.error_unknown
        }
    }
}
