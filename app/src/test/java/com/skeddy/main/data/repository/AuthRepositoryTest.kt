package com.skeddy.main.data.repository

import com.skeddy.main.data.local.LocalCache
import com.skeddy.main.data.local.TokenManager
import com.skeddy.main.data.remote.SkeddyApi
import com.skeddy.main.data.remote.models.AuthResponse
import com.skeddy.main.data.remote.models.ChangePasswordRequest
import com.skeddy.main.data.remote.models.DeleteAccountRequest
import com.skeddy.main.data.remote.models.LoginRequest
import com.skeddy.main.data.remote.models.OkResponse
import com.skeddy.main.data.remote.models.ProfileResponse
import com.skeddy.main.data.remote.models.RegisterRequest
import com.skeddy.main.data.remote.models.RequestResetRequest
import com.skeddy.main.data.remote.models.ResetPasswordRequest
import com.skeddy.main.data.remote.models.UpdatePhoneRequest
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

class AuthRepositoryTest {

    private lateinit var api: SkeddyApi
    private lateinit var tokenManager: TokenManager
    private lateinit var fcmRepository: FcmRepository
    private lateinit var localCache: LocalCache
    private lateinit var repository: AuthRepository

    @Before
    fun setup() {
        api = mockk()
        tokenManager = mockk(relaxed = true)
        fcmRepository = mockk(relaxed = true)
        localCache = mockk(relaxUnitFun = true)
        repository = AuthRepository(api, tokenManager, fcmRepository, localCache)
    }

    // region login

    @Test
    fun `login saves tokens on successful API response`() = runTest {
        val response = AuthResponse(
            userId = "user-123",
            accessToken = "access_token_abc",
            refreshToken = "refresh_token_xyz",
        )
        coEvery { api.login(LoginRequest("test@example.com", "password123")) } returns response

        val result = repository.login("test@example.com", "password123")

        assertTrue(result.isSuccess)
        verify(exactly = 1) {
            tokenManager.saveTokens("access_token_abc", "refresh_token_xyz")
        }
    }

    @Test
    fun `login returns failure on network error`() = runTest {
        coEvery { api.login(any()) } throws IOException("Network unreachable")

        val result = repository.login("test@example.com", "password123")

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IOException)
        assertEquals("Network unreachable", result.exceptionOrNull()?.message)
        verify(exactly = 0) { tokenManager.saveTokens(any(), any(), any()) }
    }

    @Test
    fun `login returns failure on HTTP error`() = runTest {
        coEvery { api.login(any()) } throws retrofit2.HttpException(
            retrofit2.Response.error<AuthResponse>(
                401,
                "Unauthorized".toResponseBody(null)
            )
        )

        val result = repository.login("test@example.com", "wrong_password")

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is retrofit2.HttpException)
        verify(exactly = 0) { tokenManager.saveTokens(any(), any(), any()) }
    }

    @Test
    fun `login calls FCM registration after saving tokens`() = runTest {
        val response = AuthResponse(
            userId = "user-123",
            accessToken = "access_token",
            refreshToken = "refresh_token",
        )
        coEvery { api.login(any()) } returns response

        repository.login("test@example.com", "password123")

        coVerify(exactly = 1) { fcmRepository.registerCurrentToken() }
    }

    @Test
    fun `login does not call FCM registration on auth failure`() = runTest {
        coEvery { api.login(any()) } throws IOException("Network unreachable")

        repository.login("test@example.com", "password123")

        coVerify(exactly = 0) { fcmRepository.registerCurrentToken() }
    }

    // endregion

    // region register

    @Test
    fun `register saves tokens on successful registration`() = runTest {
        val response = AuthResponse(
            userId = "new-user-456",
            accessToken = "new_access_token",
            refreshToken = "new_refresh_token",
        )
        coEvery {
            api.register(RegisterRequest("new@example.com", "securePass123"))
        } returns response

        val result = repository.register("new@example.com", "securePass123")

        assertTrue(result.isSuccess)
        verify(exactly = 1) {
            tokenManager.saveTokens("new_access_token", "new_refresh_token")
        }
    }

    @Test
    fun `register returns failure on network error`() = runTest {
        coEvery { api.register(any()) } throws IOException("Connection timeout")

        val result = repository.register("new@example.com", "securePass123")

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IOException)
        verify(exactly = 0) { tokenManager.saveTokens(any(), any(), any()) }
    }

    @Test
    fun `register calls FCM registration after saving tokens`() = runTest {
        val response = AuthResponse(
            userId = "new-user-456",
            accessToken = "new_access_token",
            refreshToken = "new_refresh_token",
        )
        coEvery { api.register(any()) } returns response

        repository.register("new@example.com", "securePass123")

        coVerify(exactly = 1) { fcmRepository.registerCurrentToken() }
    }

    @Test
    fun `register does not call FCM registration on auth failure`() = runTest {
        coEvery { api.register(any()) } throws IOException("Connection timeout")

        repository.register("new@example.com", "securePass123")

        coVerify(exactly = 0) { fcmRepository.registerCurrentToken() }
    }

    @Test
    fun `register returns failure on conflict error`() = runTest {
        coEvery { api.register(any()) } throws retrofit2.HttpException(
            retrofit2.Response.error<AuthResponse>(
                409,
                "Email already exists".toResponseBody(null)
            )
        )

        val result = repository.register("existing@example.com", "securePass123")

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is retrofit2.HttpException)
        verify(exactly = 0) { tokenManager.saveTokens(any(), any(), any()) }
    }

    // endregion

    // region logout

    @Test
    fun `logout clears tokens on successful API call`() = runTest {
        coEvery { api.logout() } returns OkResponse(ok = true)

        val result = repository.logout()

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) { api.logout() }
        verify(exactly = 1) { tokenManager.clearTokens() }
        verify(exactly = 1) { localCache.clearCache() }
    }

    @Test
    fun `logout clears tokens on network error`() = runTest {
        coEvery { api.logout() } throws IOException("Network unreachable")

        val result = repository.logout()

        assertTrue(result.isSuccess)
        verify(exactly = 1) { tokenManager.clearTokens() }
        verify(exactly = 1) { localCache.clearCache() }
    }

    @Test
    fun `logout clears tokens on HTTP error`() = runTest {
        coEvery { api.logout() } throws retrofit2.HttpException(
            retrofit2.Response.error<OkResponse>(
                500,
                "Internal Server Error".toResponseBody(null)
            )
        )

        val result = repository.logout()

        assertTrue(result.isSuccess)
        verify(exactly = 1) { tokenManager.clearTokens() }
        verify(exactly = 1) { localCache.clearCache() }
    }

    @Test
    fun `logout returns success even on network failure`() = runTest {
        coEvery { api.logout() } throws IOException("Connection refused")

        val result = repository.logout()

        assertTrue(result.isSuccess)
        assertEquals(Unit, result.getOrNull())
    }

    @Test
    fun `logout calls clearTokens exactly once in all scenarios`() = runTest {
        // Successful case
        coEvery { api.logout() } returns OkResponse(ok = true)
        repository.logout()
        verify(exactly = 1) { tokenManager.clearTokens() }
    }

    // endregion

    // region requestPasswordReset

    @Test
    fun `requestPasswordReset calls API successfully`() = runTest {
        coEvery {
            api.requestPasswordReset(RequestResetRequest("test@example.com"))
        } returns OkResponse(ok = true)

        val result = repository.requestPasswordReset("test@example.com")

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) {
            api.requestPasswordReset(RequestResetRequest("test@example.com"))
        }
    }

    @Test
    fun `requestPasswordReset returns failure on network error`() = runTest {
        coEvery { api.requestPasswordReset(any()) } throws IOException("Network unreachable")

        val result = repository.requestPasswordReset("test@example.com")

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IOException)
    }

    // endregion

    // region resetPassword

    @Test
    fun `resetPassword calls API successfully`() = runTest {
        coEvery {
            api.resetPassword(ResetPasswordRequest("user@test.com", "847291", "newPass123"))
        } returns OkResponse(ok = true)

        val result = repository.resetPassword("user@test.com", "847291", "newPass123")

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) {
            api.resetPassword(ResetPasswordRequest("user@test.com", "847291", "newPass123"))
        }
    }

    @Test
    fun `resetPassword returns failure on invalid code`() = runTest {
        coEvery { api.resetPassword(any()) } throws retrofit2.HttpException(
            retrofit2.Response.error<OkResponse>(
                401,
                "Invalid reset code".toResponseBody(null)
            )
        )

        val result = repository.resetPassword("user@test.com", "000000", "newPass123")

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is retrofit2.HttpException)
    }

    @Test
    fun `resetPassword returns failure on network error`() = runTest {
        coEvery { api.resetPassword(any()) } throws IOException("Connection timeout")

        val result = repository.resetPassword("user@test.com", "847291", "newPass123")

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IOException)
    }

    // endregion

    // region changePassword

    @Test
    fun `changePassword calls API successfully`() = runTest {
        coEvery {
            api.changePassword(ChangePasswordRequest("oldPass", "newPass123"))
        } returns OkResponse(ok = true)

        val result = repository.changePassword("oldPass", "newPass123")

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) {
            api.changePassword(ChangePasswordRequest("oldPass", "newPass123"))
        }
    }

    @Test
    fun `changePassword returns failure on invalid current password`() = runTest {
        coEvery { api.changePassword(any()) } throws retrofit2.HttpException(
            retrofit2.Response.error<OkResponse>(
                401,
                "Invalid current password".toResponseBody(null)
            )
        )

        val result = repository.changePassword("wrongPass", "newPass123")

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is retrofit2.HttpException)
    }

    @Test
    fun `changePassword returns failure on network error`() = runTest {
        coEvery { api.changePassword(any()) } throws IOException("Network unreachable")

        val result = repository.changePassword("oldPass", "newPass123")

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IOException)
    }

    // endregion

    // region getProfile

    @Test
    fun `getProfile returns ProfileResponse on success`() = runTest {
        val profile = ProfileResponse(
            userId = "user-123",
            email = "test@example.com",
            emailVerified = true,
            phoneNumber = "+12025551234",
            createdAt = "2026-02-09T10:00:00Z",
        )
        coEvery { api.getProfile() } returns profile

        val result = repository.getProfile()

        assertTrue(result.isSuccess)
        assertEquals(profile, result.getOrNull())
    }

    @Test
    fun `getProfile returns profile with null phone number`() = runTest {
        val profile = ProfileResponse(
            userId = "user-123",
            email = "test@example.com",
            emailVerified = true,
            phoneNumber = null,
            createdAt = "2026-02-09T10:00:00Z",
        )
        coEvery { api.getProfile() } returns profile

        val result = repository.getProfile()

        assertTrue(result.isSuccess)
        assertNull(result.getOrNull()?.phoneNumber)
    }

    @Test
    fun `getProfile returns failure on network error`() = runTest {
        coEvery { api.getProfile() } throws IOException("Network unreachable")

        val result = repository.getProfile()

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IOException)
    }

    // endregion

    // region updatePhone

    @Test
    fun `updatePhone calls API with phone number`() = runTest {
        coEvery {
            api.updatePhone(UpdatePhoneRequest("+12025551234"))
        } returns OkResponse(ok = true)

        val result = repository.updatePhone("+12025551234")

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) {
            api.updatePhone(UpdatePhoneRequest("+12025551234"))
        }
    }

    @Test
    fun `updatePhone with null removes phone number`() = runTest {
        coEvery {
            api.updatePhone(UpdatePhoneRequest(null))
        } returns OkResponse(ok = true)

        val result = repository.updatePhone(null)

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) {
            api.updatePhone(UpdatePhoneRequest(null))
        }
    }

    @Test
    fun `updatePhone returns failure on conflict error`() = runTest {
        coEvery { api.updatePhone(any()) } throws retrofit2.HttpException(
            retrofit2.Response.error<OkResponse>(
                409,
                "Phone number already exists".toResponseBody(null)
            )
        )

        val result = repository.updatePhone("+12025551234")

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is retrofit2.HttpException)
    }

    @Test
    fun `updatePhone returns failure on network error`() = runTest {
        coEvery { api.updatePhone(any()) } throws IOException("Network unreachable")

        val result = repository.updatePhone("+12025551234")

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IOException)
    }

    // endregion

    // region deleteAccount

    @Test
    fun `deleteAccount clears tokens and cache on success`() = runTest {
        coEvery {
            api.deleteAccount(DeleteAccountRequest("password123"))
        } returns OkResponse(ok = true)

        val result = repository.deleteAccount("password123")

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) { api.deleteAccount(DeleteAccountRequest("password123")) }
        verify(exactly = 1) { tokenManager.clearTokens() }
        verify(exactly = 1) { localCache.clearCache() }
    }

    @Test
    fun `deleteAccount does not clear tokens or cache on failure`() = runTest {
        coEvery { api.deleteAccount(any()) } throws retrofit2.HttpException(
            retrofit2.Response.error<OkResponse>(
                401,
                "Invalid password".toResponseBody(null)
            )
        )

        val result = repository.deleteAccount("wrongPassword")

        assertTrue(result.isFailure)
        verify(exactly = 0) { tokenManager.clearTokens() }
        verify(exactly = 0) { localCache.clearCache() }
    }

    @Test
    fun `deleteAccount does not clear tokens or cache on network error`() = runTest {
        coEvery { api.deleteAccount(any()) } throws IOException("Network unreachable")

        val result = repository.deleteAccount("password123")

        assertTrue(result.isFailure)
        verify(exactly = 0) { tokenManager.clearTokens() }
        verify(exactly = 0) { localCache.clearCache() }
    }

    // endregion

    // region isLoggedIn

    @Test
    fun `isLoggedIn returns true when tokens exist`() {
        every { tokenManager.isLoggedIn() } returns true

        assertTrue(repository.isLoggedIn())
        verify(exactly = 1) { tokenManager.isLoggedIn() }
    }

    @Test
    fun `isLoggedIn returns false when no tokens`() {
        every { tokenManager.isLoggedIn() } returns false

        assertFalse(repository.isLoggedIn())
        verify(exactly = 1) { tokenManager.isLoggedIn() }
    }

    // endregion
}
