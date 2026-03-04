package com.skeddy.main.data.remote.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// region Request models

@Serializable
data class RegisterRequest(
    val email: String,
    val password: String,
)

@Serializable
data class LoginRequest(
    val email: String,
    val password: String,
)

@Serializable
data class RefreshRequest(
    @SerialName("refresh_token") val refreshToken: String,
)

@Serializable
data class ChangePasswordRequest(
    @SerialName("current_password") val currentPassword: String,
    @SerialName("new_password") val newPassword: String,
)

@Serializable
data class RequestResetRequest(
    val email: String,
)

@Serializable
data class ResetPasswordRequest(
    val email: String,
    val code: String,
    @SerialName("new_password") val newPassword: String,
)

@Serializable
data class UpdatePhoneRequest(
    @SerialName("phone_number") val phoneNumber: String?,
)

@Serializable
data class DeleteAccountRequest(
    val password: String,
)

@Serializable
data class VerifyEmailRequest(
    val code: String,
)

// endregion

// region Response models

@Serializable
data class AuthResponse(
    @SerialName("user_id") val userId: String,
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String,
)

@Serializable
data class ProfileResponse(
    @SerialName("user_id") val userId: String,
    val email: String,
    @SerialName("email_verified") val emailVerified: Boolean,
    @SerialName("phone_number") val phoneNumber: String?,
    @SerialName("created_at") val createdAt: String,
)

@Serializable
data class OkResponse(
    val ok: Boolean,
)

// endregion
