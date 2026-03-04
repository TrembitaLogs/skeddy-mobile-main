package com.skeddy.main.ui.auth

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.skeddy.main.R
import com.skeddy.main.data.repository.AuthRepository
import com.skeddy.main.util.InputValidation
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

data class LoginUiState(
    val isLoading: Boolean = false,
    @get:StringRes val errorResId: Int? = null,
)

data class RegisterUiState(
    val isLoading: Boolean = false,
    @get:StringRes val errorResId: Int? = null,
)

data class ForgotPasswordUiState(
    val isLoading: Boolean = false,
    val emailSent: Boolean = false,
    val email: String = "",
    @get:StringRes val errorResId: Int? = null,
)

data class ResetCodeUiState(
    val isResending: Boolean = false,
    val resendCount: Int = 0,
    @get:StringRes val errorResId: Int? = null,
)

data class ResetPasswordUiState(
    val isLoading: Boolean = false,
    val passwordReset: Boolean = false,
    @get:StringRes val errorResId: Int? = null,
)

data class VerifyEmailUiState(
    val isVerifying: Boolean = false,
    val isResending: Boolean = false,
    val resendCount: Int = 0,
    @get:StringRes val errorResId: Int? = null,
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _loginState = MutableStateFlow(LoginUiState())
    val loginState: StateFlow<LoginUiState> = _loginState.asStateFlow()

    private val _loginSuccessEvent = Channel<Unit>(Channel.BUFFERED)
    val loginSuccessEvent = _loginSuccessEvent.receiveAsFlow()

    private val _registerState = MutableStateFlow(RegisterUiState())
    val registerState: StateFlow<RegisterUiState> = _registerState.asStateFlow()

    private val _registerSuccessEvent = Channel<String>(Channel.BUFFERED)
    val registerSuccessEvent = _registerSuccessEvent.receiveAsFlow()

    private val _forgotPasswordState = MutableStateFlow(ForgotPasswordUiState())
    val forgotPasswordState: StateFlow<ForgotPasswordUiState> = _forgotPasswordState.asStateFlow()

    private val _resetCodeState = MutableStateFlow(ResetCodeUiState())
    val resetCodeState: StateFlow<ResetCodeUiState> = _resetCodeState.asStateFlow()

    private val _resetPasswordState = MutableStateFlow(ResetPasswordUiState())
    val resetPasswordState: StateFlow<ResetPasswordUiState> = _resetPasswordState.asStateFlow()

    private val _verifyEmailState = MutableStateFlow(VerifyEmailUiState())
    val verifyEmailState: StateFlow<VerifyEmailUiState> = _verifyEmailState.asStateFlow()

    private val _verifyEmailSuccessEvent = Channel<Unit>(Channel.BUFFERED)
    val verifyEmailSuccessEvent = _verifyEmailSuccessEvent.receiveAsFlow()

    fun login(email: String, password: String) {
        if (_loginState.value.isLoading) return

        if (!InputValidation.isValidEmail(email)) {
            _loginState.update { it.copy(errorResId = R.string.error_invalid_email) }
            return
        }
        if (!InputValidation.isValidPassword(password)) {
            _loginState.update { it.copy(errorResId = R.string.error_password_too_short) }
            return
        }

        _loginState.update { it.copy(isLoading = true, errorResId = null) }

        viewModelScope.launch {
            val result = authRepository.login(email, password)

            result.fold(
                onSuccess = {
                    _loginState.update { it.copy(isLoading = false) }
                    _loginSuccessEvent.send(Unit)
                },
                onFailure = { throwable ->
                    _loginState.update {
                        it.copy(
                            isLoading = false,
                            errorResId = mapErrorToResId(throwable),
                        )
                    }
                },
            )
        }
    }

    fun clearError() {
        _loginState.update { it.copy(errorResId = null) }
    }

    fun clearRegisterError() {
        _registerState.update { it.copy(errorResId = null) }
    }

    fun requestPasswordReset(email: String) {
        if (_forgotPasswordState.value.isLoading) return

        if (!InputValidation.isValidEmail(email)) {
            _forgotPasswordState.update { it.copy(errorResId = R.string.error_invalid_email) }
            return
        }

        _forgotPasswordState.update { it.copy(isLoading = true, errorResId = null) }

        viewModelScope.launch {
            val result = authRepository.requestPasswordReset(email)

            result.fold(
                onSuccess = {
                    _forgotPasswordState.update {
                        it.copy(isLoading = false, emailSent = true, email = email)
                    }
                },
                onFailure = { throwable ->
                    _forgotPasswordState.update {
                        it.copy(
                            isLoading = false,
                            errorResId = mapErrorToResId(throwable),
                        )
                    }
                },
            )
        }
    }

    fun clearForgotPasswordError() {
        _forgotPasswordState.update { it.copy(errorResId = null) }
    }

    fun resetForgotPasswordState() {
        _forgotPasswordState.value = ForgotPasswordUiState()
    }

    fun resendResetCode(email: String) {
        if (_resetCodeState.value.isResending) return

        _resetCodeState.update { it.copy(isResending = true, errorResId = null) }

        viewModelScope.launch {
            val result = authRepository.requestPasswordReset(email)

            result.fold(
                onSuccess = {
                    _resetCodeState.update {
                        it.copy(isResending = false, resendCount = it.resendCount + 1)
                    }
                },
                onFailure = { throwable ->
                    _resetCodeState.update {
                        it.copy(
                            isResending = false,
                            errorResId = mapErrorToResId(throwable),
                        )
                    }
                },
            )
        }
    }

    fun clearResetCodeError() {
        _resetCodeState.update { it.copy(errorResId = null) }
    }

    fun resetPassword(email: String, code: String, newPassword: String) {
        if (_resetPasswordState.value.isLoading) return

        if (!InputValidation.isValidPassword(newPassword)) {
            _resetPasswordState.update { it.copy(errorResId = R.string.error_password_too_short) }
            return
        }

        _resetPasswordState.update { it.copy(isLoading = true, errorResId = null) }

        viewModelScope.launch {
            val result = authRepository.resetPassword(email, code, newPassword)

            result.fold(
                onSuccess = {
                    _resetPasswordState.update {
                        it.copy(isLoading = false, passwordReset = true)
                    }
                },
                onFailure = { throwable ->
                    _resetPasswordState.update {
                        it.copy(
                            isLoading = false,
                            errorResId = mapResetPasswordErrorToResId(throwable),
                        )
                    }
                },
            )
        }
    }

    fun clearResetPasswordError() {
        _resetPasswordState.update { it.copy(errorResId = null) }
    }

    fun register(email: String, password: String) {
        if (_registerState.value.isLoading) return

        if (!InputValidation.isValidEmail(email)) {
            _registerState.update { it.copy(errorResId = R.string.error_invalid_email) }
            return
        }
        if (!InputValidation.isValidPassword(password)) {
            _registerState.update { it.copy(errorResId = R.string.error_password_too_short) }
            return
        }

        _registerState.update { it.copy(isLoading = true, errorResId = null) }

        viewModelScope.launch {
            val result = authRepository.register(email, password)

            result.fold(
                onSuccess = {
                    _registerState.update { it.copy(isLoading = false) }
                    _registerSuccessEvent.send(email)
                },
                onFailure = { throwable ->
                    _registerState.update {
                        it.copy(
                            isLoading = false,
                            errorResId = mapErrorToResId(throwable),
                        )
                    }
                },
            )
        }
    }

    fun verifyEmail(code: String) {
        if (_verifyEmailState.value.isVerifying) return

        _verifyEmailState.update { it.copy(isVerifying = true, errorResId = null) }

        viewModelScope.launch {
            val result = authRepository.verifyEmail(code)

            result.fold(
                onSuccess = {
                    _verifyEmailState.update { it.copy(isVerifying = false) }
                    _verifyEmailSuccessEvent.send(Unit)
                },
                onFailure = { throwable ->
                    _verifyEmailState.update {
                        it.copy(
                            isVerifying = false,
                            errorResId = mapVerifyEmailErrorToResId(throwable),
                        )
                    }
                },
            )
        }
    }

    fun resendVerificationCode() {
        if (_verifyEmailState.value.isResending) return

        _verifyEmailState.update { it.copy(isResending = true, errorResId = null) }

        viewModelScope.launch {
            val result = authRepository.resendVerification()

            result.fold(
                onSuccess = {
                    _verifyEmailState.update {
                        it.copy(isResending = false, resendCount = it.resendCount + 1)
                    }
                },
                onFailure = { throwable ->
                    _verifyEmailState.update {
                        it.copy(
                            isResending = false,
                            errorResId = mapErrorToResId(throwable),
                        )
                    }
                },
            )
        }
    }

    fun clearVerifyEmailError() {
        _verifyEmailState.update { it.copy(errorResId = null) }
    }

    // Overrides 401 mapping for verify email: invalid/expired code instead of invalid credentials.
    private fun mapVerifyEmailErrorToResId(throwable: Throwable): Int {
        return when {
            throwable is HttpException && throwable.code() == 401 ->
                R.string.error_invalid_verification_code
            throwable is HttpException && throwable.code() == 400 ->
                R.string.error_already_verified
            else -> mapErrorToResId(throwable)
        }
    }

    // Overrides 401 mapping for reset password: invalid/expired code instead of invalid credentials.
    private fun mapResetPasswordErrorToResId(throwable: Throwable): Int {
        return when {
            throwable is HttpException && throwable.code() == 401 ->
                R.string.error_invalid_reset_code
            else -> mapErrorToResId(throwable)
        }
    }

    private fun mapErrorToResId(throwable: Throwable): Int {
        return when {
            throwable is HttpException && throwable.code() == 401 ->
                R.string.error_invalid_credentials
            throwable is HttpException && throwable.code() == 409 ->
                R.string.error_email_already_exists
            throwable is HttpException ->
                R.string.error_server
            throwable is IOException ->
                R.string.error_network
            else ->
                R.string.error_unknown
        }
    }
}
