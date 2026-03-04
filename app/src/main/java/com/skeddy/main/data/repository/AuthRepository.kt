package com.skeddy.main.data.repository

import com.skeddy.main.data.local.LocalCache
import com.skeddy.main.data.local.TokenManager
import com.skeddy.main.data.remote.SkeddyApi
import com.skeddy.main.data.remote.models.ChangePasswordRequest
import com.skeddy.main.data.remote.models.DeleteAccountRequest
import com.skeddy.main.data.remote.models.LoginRequest
import com.skeddy.main.data.remote.models.ProfileResponse
import com.skeddy.main.data.remote.models.RegisterRequest
import com.skeddy.main.data.remote.models.RequestResetRequest
import com.skeddy.main.data.remote.models.ResetPasswordRequest
import com.skeddy.main.data.remote.models.UpdatePhoneRequest
import com.skeddy.main.data.remote.models.VerifyEmailRequest
import javax.inject.Inject
import javax.inject.Singleton

// Single source of truth for authentication operations.
// Delegates API calls to SkeddyApi and token persistence to TokenManager.
@Singleton
class AuthRepository @Inject constructor(
    private val api: SkeddyApi,
    private val tokenManager: TokenManager,
    private val fcmRepository: FcmRepository,
    private val localCache: LocalCache,
) {

    suspend fun login(email: String, password: String): Result<Unit> {
        return try {
            val response = api.login(LoginRequest(email, password))
            tokenManager.saveTokens(response.accessToken, response.refreshToken)
            fcmRepository.registerCurrentToken()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun register(email: String, password: String): Result<Unit> {
        return try {
            val response = api.register(RegisterRequest(email, password))
            tokenManager.saveTokens(response.accessToken, response.refreshToken)
            fcmRepository.registerCurrentToken()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Always clears local tokens regardless of server response.
    // Network errors are swallowed — the user is logged out locally even if
    // the server cannot be reached (refresh tokens will expire naturally).
    suspend fun logout(): Result<Unit> {
        return try {
            api.logout()
            Result.success(Unit)
        } catch (_: Exception) {
            Result.success(Unit)
        } finally {
            tokenManager.clearTokens()
            localCache.clearCache()
        }
    }

    suspend fun requestPasswordReset(email: String): Result<Unit> {
        return try {
            api.requestPasswordReset(RequestResetRequest(email))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resetPassword(email: String, code: String, newPassword: String): Result<Unit> {
        return try {
            api.resetPassword(ResetPasswordRequest(email, code, newPassword))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun verifyEmail(code: String): Result<Unit> {
        return try {
            api.verifyEmail(VerifyEmailRequest(code))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resendVerification(): Result<Unit> {
        return try {
            api.resendVerification()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun changePassword(
        currentPassword: String,
        newPassword: String,
    ): Result<Unit> {
        return try {
            api.changePassword(ChangePasswordRequest(currentPassword, newPassword))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getProfile(): Result<ProfileResponse> {
        return try {
            val profile = api.getProfile()
            Result.success(profile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updatePhone(phoneNumber: String?): Result<Unit> {
        return try {
            api.updatePhone(UpdatePhoneRequest(phoneNumber))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Clears local tokens only on successful deletion.
    // Unlike logout, a failed deleteAccount should NOT clear tokens
    // because the account still exists on the server.
    suspend fun deleteAccount(password: String): Result<Unit> {
        return try {
            api.deleteAccount(DeleteAccountRequest(password))
            tokenManager.clearTokens()
            localCache.clearCache()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun isLoggedIn(): Boolean {
        return tokenManager.isLoggedIn()
    }
}
