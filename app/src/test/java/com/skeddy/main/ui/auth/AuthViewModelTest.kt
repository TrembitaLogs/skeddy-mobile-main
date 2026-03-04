package com.skeddy.main.ui.auth

import com.skeddy.main.R
import com.skeddy.main.data.repository.AuthRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private lateinit var authRepository: AuthRepository
    private lateinit var viewModel: AuthViewModel
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        authRepository = mockk()
        viewModel = AuthViewModel(authRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // region Validation: invalid email

    @Test
    fun `login with invalid email format shows email validation error`() = runTest {
        viewModel.login("not-an-email", "password123")

        assertEquals(R.string.error_invalid_email, viewModel.loginState.value.errorResId)
        assertFalse(viewModel.loginState.value.isLoading)
    }

    @Test
    fun `login with empty email shows email validation error`() = runTest {
        viewModel.login("", "password123")

        assertEquals(R.string.error_invalid_email, viewModel.loginState.value.errorResId)
        assertFalse(viewModel.loginState.value.isLoading)
    }

    @Test
    fun `login with blank email shows email validation error`() = runTest {
        viewModel.login("   ", "password123")

        assertEquals(R.string.error_invalid_email, viewModel.loginState.value.errorResId)
        assertFalse(viewModel.loginState.value.isLoading)
    }

    @Test
    fun `login with email missing domain shows email validation error`() = runTest {
        viewModel.login("user@", "password123")

        assertEquals(R.string.error_invalid_email, viewModel.loginState.value.errorResId)
    }

    @Test
    fun `invalid email does not call repository`() = runTest {
        viewModel.login("invalid", "password123")
        advanceUntilIdle()

        coVerify(exactly = 0) { authRepository.login(any(), any()) }
    }

    // endregion

    // region Validation: short password

    @Test
    fun `login with empty password shows password validation error`() = runTest {
        viewModel.login("user@test.com", "")

        assertEquals(R.string.error_password_too_short, viewModel.loginState.value.errorResId)
        assertFalse(viewModel.loginState.value.isLoading)
    }

    @Test
    fun `login with password shorter than 8 chars shows password validation error`() = runTest {
        viewModel.login("user@test.com", "short")

        assertEquals(R.string.error_password_too_short, viewModel.loginState.value.errorResId)
        assertFalse(viewModel.loginState.value.isLoading)
    }

    @Test
    fun `login with 7 char password shows password validation error`() = runTest {
        viewModel.login("user@test.com", "1234567")

        assertEquals(R.string.error_password_too_short, viewModel.loginState.value.errorResId)
    }

    @Test
    fun `login with exactly 8 char password passes validation`() = runTest {
        coEvery { authRepository.login(any(), any()) } returns Result.success(Unit)

        viewModel.login("user@test.com", "12345678")

        // No validation error — isLoading should be true (request started)
        assertNull(viewModel.loginState.value.errorResId)
        assertTrue(viewModel.loginState.value.isLoading)
    }

    @Test
    fun `short password does not call repository`() = runTest {
        viewModel.login("user@test.com", "short")
        advanceUntilIdle()

        coVerify(exactly = 0) { authRepository.login(any(), any()) }
    }

    // endregion

    // region Loading state

    @Test
    fun `login with valid credentials sets isLoading to true immediately`() = runTest {
        coEvery { authRepository.login(any(), any()) } returns Result.success(Unit)

        viewModel.login("user@test.com", "password123")

        assertTrue(viewModel.loginState.value.isLoading)
        assertNull(viewModel.loginState.value.errorResId)
    }

    @Test
    fun `login clears previous error when starting request`() = runTest {
        // First, trigger a validation error
        viewModel.login("invalid", "password123")
        assertNotNull(viewModel.loginState.value.errorResId)

        // Now login with valid credentials
        coEvery { authRepository.login(any(), any()) } returns Result.success(Unit)
        viewModel.login("user@test.com", "password123")

        assertNull(viewModel.loginState.value.errorResId)
        assertTrue(viewModel.loginState.value.isLoading)
    }

    @Test
    fun `isLoading becomes false after successful login`() = runTest {
        coEvery { authRepository.login(any(), any()) } returns Result.success(Unit)

        viewModel.login("user@test.com", "password123")
        advanceUntilIdle()

        assertFalse(viewModel.loginState.value.isLoading)
    }

    @Test
    fun `isLoading becomes false after failed login`() = runTest {
        coEvery { authRepository.login(any(), any()) } returns Result.failure(IOException())

        viewModel.login("user@test.com", "password123")
        advanceUntilIdle()

        assertFalse(viewModel.loginState.value.isLoading)
    }

    @Test
    fun `duplicate login call is ignored while loading`() = runTest {
        coEvery { authRepository.login(any(), any()) } returns Result.success(Unit)

        viewModel.login("user@test.com", "password123")
        viewModel.login("user@test.com", "password123")
        advanceUntilIdle()

        coVerify(exactly = 1) { authRepository.login(any(), any()) }
    }

    // endregion

    // region Successful login

    @Test
    fun `successful login emits success event`() = runTest {
        coEvery { authRepository.login(any(), any()) } returns Result.success(Unit)

        viewModel.login("user@test.com", "password123")
        advanceUntilIdle()

        // Event is buffered in the channel — first() retrieves it immediately
        val event = viewModel.loginSuccessEvent.first()
        assertEquals(Unit, event)
    }

    @Test
    fun `successful login clears error and loading`() = runTest {
        coEvery { authRepository.login(any(), any()) } returns Result.success(Unit)

        viewModel.login("user@test.com", "password123")
        advanceUntilIdle()

        assertFalse(viewModel.loginState.value.isLoading)
        assertNull(viewModel.loginState.value.errorResId)
    }

    @Test
    fun `successful login calls repository with correct credentials`() = runTest {
        coEvery { authRepository.login(any(), any()) } returns Result.success(Unit)

        viewModel.login("driver@example.com", "securePass1")
        advanceUntilIdle()

        coVerify(exactly = 1) { authRepository.login("driver@example.com", "securePass1") }
    }

    // endregion

    // region Failed login — error mapping

    @Test
    fun `login with 401 response shows invalid credentials error`() = runTest {
        val httpException = HttpException(
            Response.error<Any>(401, "".toResponseBody(null))
        )
        coEvery { authRepository.login(any(), any()) } returns Result.failure(httpException)

        viewModel.login("user@test.com", "password123")
        advanceUntilIdle()

        assertEquals(R.string.error_invalid_credentials, viewModel.loginState.value.errorResId)
        assertFalse(viewModel.loginState.value.isLoading)
    }

    @Test
    fun `login with network error shows network error`() = runTest {
        coEvery { authRepository.login(any(), any()) } returns Result.failure(IOException())

        viewModel.login("user@test.com", "password123")
        advanceUntilIdle()

        assertEquals(R.string.error_network, viewModel.loginState.value.errorResId)
        assertFalse(viewModel.loginState.value.isLoading)
    }

    @Test
    fun `login with unexpected error shows unknown error`() = runTest {
        coEvery {
            authRepository.login(any(), any())
        } returns Result.failure(RuntimeException("unexpected"))

        viewModel.login("user@test.com", "password123")
        advanceUntilIdle()

        assertEquals(R.string.error_unknown, viewModel.loginState.value.errorResId)
        assertFalse(viewModel.loginState.value.isLoading)
    }

    @Test
    fun `login with non-401 HTTP error shows server error`() = runTest {
        val httpException = HttpException(
            Response.error<Any>(500, "".toResponseBody(null))
        )
        coEvery { authRepository.login(any(), any()) } returns Result.failure(httpException)

        viewModel.login("user@test.com", "password123")
        advanceUntilIdle()

        assertEquals(R.string.error_server, viewModel.loginState.value.errorResId)
    }

    // endregion

    // region Register — validation

    @Test
    fun `register with invalid email shows email validation error`() = runTest {
        viewModel.register("not-an-email", "password123")

        assertEquals(R.string.error_invalid_email, viewModel.registerState.value.errorResId)
        assertFalse(viewModel.registerState.value.isLoading)
    }

    @Test
    fun `register with short password shows password validation error`() = runTest {
        viewModel.register("user@test.com", "short")

        assertEquals(R.string.error_password_too_short, viewModel.registerState.value.errorResId)
        assertFalse(viewModel.registerState.value.isLoading)
    }

    @Test
    fun `register invalid email does not call repository`() = runTest {
        viewModel.register("invalid", "password123")
        advanceUntilIdle()

        coVerify(exactly = 0) { authRepository.register(any(), any()) }
    }

    // endregion

    // region Register — loading state

    @Test
    fun `register sets isLoading to true immediately`() = runTest {
        coEvery { authRepository.register(any(), any()) } returns Result.success(Unit)

        viewModel.register("user@test.com", "password123")

        assertTrue(viewModel.registerState.value.isLoading)
        assertNull(viewModel.registerState.value.errorResId)
    }

    @Test
    fun `register isLoading becomes false after success`() = runTest {
        coEvery { authRepository.register(any(), any()) } returns Result.success(Unit)

        viewModel.register("user@test.com", "password123")
        advanceUntilIdle()

        assertFalse(viewModel.registerState.value.isLoading)
    }

    @Test
    fun `register isLoading becomes false after failure`() = runTest {
        coEvery { authRepository.register(any(), any()) } returns Result.failure(IOException())

        viewModel.register("user@test.com", "password123")
        advanceUntilIdle()

        assertFalse(viewModel.registerState.value.isLoading)
    }

    @Test
    fun `duplicate register call is ignored while loading`() = runTest {
        coEvery { authRepository.register(any(), any()) } returns Result.success(Unit)

        viewModel.register("user@test.com", "password123")
        viewModel.register("user@test.com", "password123")
        advanceUntilIdle()

        coVerify(exactly = 1) { authRepository.register(any(), any()) }
    }

    // endregion

    // region Register — success

    @Test
    fun `successful register emits success event with email`() = runTest {
        coEvery { authRepository.register(any(), any()) } returns Result.success(Unit)

        viewModel.register("user@test.com", "password123")
        advanceUntilIdle()

        val event = viewModel.registerSuccessEvent.first()
        assertEquals("user@test.com", event)
    }

    @Test
    fun `successful register calls repository with correct credentials`() = runTest {
        coEvery { authRepository.register(any(), any()) } returns Result.success(Unit)

        viewModel.register("driver@example.com", "securePass1")
        advanceUntilIdle()

        coVerify(exactly = 1) { authRepository.register("driver@example.com", "securePass1") }
    }

    // endregion

    // region Register — error mapping

    @Test
    fun `register with network error shows network error`() = runTest {
        coEvery { authRepository.register(any(), any()) } returns Result.failure(IOException())

        viewModel.register("user@test.com", "password123")
        advanceUntilIdle()

        assertEquals(R.string.error_network, viewModel.registerState.value.errorResId)
    }

    @Test
    fun `register with 409 error shows email already exists error`() = runTest {
        val httpException = HttpException(
            Response.error<Any>(409, "".toResponseBody(null))
        )
        coEvery { authRepository.register(any(), any()) } returns Result.failure(httpException)

        viewModel.register("user@test.com", "password123")
        advanceUntilIdle()

        assertEquals(R.string.error_email_already_exists, viewModel.registerState.value.errorResId)
        assertFalse(viewModel.registerState.value.isLoading)
    }

    @Test
    fun `register with HTTP error shows server error`() = runTest {
        val httpException = HttpException(
            Response.error<Any>(500, "".toResponseBody(null))
        )
        coEvery { authRepository.register(any(), any()) } returns Result.failure(httpException)

        viewModel.register("user@test.com", "password123")
        advanceUntilIdle()

        assertEquals(R.string.error_server, viewModel.registerState.value.errorResId)
    }

    @Test
    fun `register with unexpected error shows unknown error`() = runTest {
        coEvery {
            authRepository.register(any(), any())
        } returns Result.failure(RuntimeException("unexpected"))

        viewModel.register("user@test.com", "password123")
        advanceUntilIdle()

        assertEquals(R.string.error_unknown, viewModel.registerState.value.errorResId)
    }

    // endregion

    // region Register — state isolation

    @Test
    fun `register does not affect login state`() = runTest {
        coEvery { authRepository.register(any(), any()) } returns Result.success(Unit)

        viewModel.register("user@test.com", "password123")

        assertFalse(viewModel.loginState.value.isLoading)
        assertNull(viewModel.loginState.value.errorResId)
    }

    // endregion

    // region clearError

    @Test
    fun `clearError removes error from state`() = runTest {
        viewModel.login("invalid-email", "password123")
        assertNotNull(viewModel.loginState.value.errorResId)

        viewModel.clearError()

        assertNull(viewModel.loginState.value.errorResId)
    }

    @Test
    fun `clearError does not affect loading state`() = runTest {
        coEvery { authRepository.login(any(), any()) } returns Result.success(Unit)
        viewModel.login("user@test.com", "password123")
        assertTrue(viewModel.loginState.value.isLoading)

        viewModel.clearError()

        assertTrue(viewModel.loginState.value.isLoading)
    }

    // endregion

    // region clearRegisterError

    @Test
    fun `clearRegisterError removes error from register state`() = runTest {
        val httpException = HttpException(
            Response.error<Any>(409, "".toResponseBody(null))
        )
        coEvery { authRepository.register(any(), any()) } returns Result.failure(httpException)

        viewModel.register("user@test.com", "password123")
        advanceUntilIdle()
        assertNotNull(viewModel.registerState.value.errorResId)

        viewModel.clearRegisterError()

        assertNull(viewModel.registerState.value.errorResId)
    }

    @Test
    fun `clearRegisterError does not affect login state`() = runTest {
        viewModel.login("invalid-email", "password123")
        assertNotNull(viewModel.loginState.value.errorResId)

        viewModel.clearRegisterError()

        assertNotNull(viewModel.loginState.value.errorResId)
    }

    // endregion

    // region Forgot Password — validation

    @Test
    fun `requestPasswordReset with invalid email shows email validation error`() = runTest {
        viewModel.requestPasswordReset("not-an-email")

        assertEquals(R.string.error_invalid_email, viewModel.forgotPasswordState.value.errorResId)
        assertFalse(viewModel.forgotPasswordState.value.isLoading)
        assertFalse(viewModel.forgotPasswordState.value.emailSent)
    }

    @Test
    fun `requestPasswordReset with empty email shows email validation error`() = runTest {
        viewModel.requestPasswordReset("")

        assertEquals(R.string.error_invalid_email, viewModel.forgotPasswordState.value.errorResId)
    }

    @Test
    fun `requestPasswordReset invalid email does not call repository`() = runTest {
        viewModel.requestPasswordReset("invalid")
        advanceUntilIdle()

        coVerify(exactly = 0) { authRepository.requestPasswordReset(any()) }
    }

    // endregion

    // region Forgot Password — loading state

    @Test
    fun `requestPasswordReset sets isLoading to true immediately`() = runTest {
        coEvery { authRepository.requestPasswordReset(any()) } returns Result.success(Unit)

        viewModel.requestPasswordReset("user@test.com")

        assertTrue(viewModel.forgotPasswordState.value.isLoading)
        assertNull(viewModel.forgotPasswordState.value.errorResId)
    }

    @Test
    fun `requestPasswordReset clears previous error when starting request`() = runTest {
        viewModel.requestPasswordReset("invalid")
        assertNotNull(viewModel.forgotPasswordState.value.errorResId)

        coEvery { authRepository.requestPasswordReset(any()) } returns Result.success(Unit)
        viewModel.requestPasswordReset("user@test.com")

        assertNull(viewModel.forgotPasswordState.value.errorResId)
        assertTrue(viewModel.forgotPasswordState.value.isLoading)
    }

    @Test
    fun `requestPasswordReset isLoading becomes false after success`() = runTest {
        coEvery { authRepository.requestPasswordReset(any()) } returns Result.success(Unit)

        viewModel.requestPasswordReset("user@test.com")
        advanceUntilIdle()

        assertFalse(viewModel.forgotPasswordState.value.isLoading)
    }

    @Test
    fun `requestPasswordReset isLoading becomes false after failure`() = runTest {
        coEvery { authRepository.requestPasswordReset(any()) } returns Result.failure(IOException())

        viewModel.requestPasswordReset("user@test.com")
        advanceUntilIdle()

        assertFalse(viewModel.forgotPasswordState.value.isLoading)
    }

    @Test
    fun `duplicate requestPasswordReset call is ignored while loading`() = runTest {
        coEvery { authRepository.requestPasswordReset(any()) } returns Result.success(Unit)

        viewModel.requestPasswordReset("user@test.com")
        viewModel.requestPasswordReset("user@test.com")
        advanceUntilIdle()

        coVerify(exactly = 1) { authRepository.requestPasswordReset(any()) }
    }

    // endregion

    // region Forgot Password — success

    @Test
    fun `successful requestPasswordReset sets emailSent to true`() = runTest {
        coEvery { authRepository.requestPasswordReset(any()) } returns Result.success(Unit)

        viewModel.requestPasswordReset("user@test.com")
        advanceUntilIdle()

        assertTrue(viewModel.forgotPasswordState.value.emailSent)
        assertFalse(viewModel.forgotPasswordState.value.isLoading)
        assertNull(viewModel.forgotPasswordState.value.errorResId)
    }

    @Test
    fun `successful requestPasswordReset stores email in state`() = runTest {
        coEvery { authRepository.requestPasswordReset(any()) } returns Result.success(Unit)

        viewModel.requestPasswordReset("driver@example.com")
        advanceUntilIdle()

        assertEquals("driver@example.com", viewModel.forgotPasswordState.value.email)
    }

    @Test
    fun `successful requestPasswordReset calls repository with correct email`() = runTest {
        coEvery { authRepository.requestPasswordReset(any()) } returns Result.success(Unit)

        viewModel.requestPasswordReset("driver@example.com")
        advanceUntilIdle()

        coVerify(exactly = 1) { authRepository.requestPasswordReset("driver@example.com") }
    }

    // endregion

    // region Forgot Password — error mapping

    @Test
    fun `requestPasswordReset with network error shows network error`() = runTest {
        coEvery { authRepository.requestPasswordReset(any()) } returns Result.failure(IOException())

        viewModel.requestPasswordReset("user@test.com")
        advanceUntilIdle()

        assertEquals(R.string.error_network, viewModel.forgotPasswordState.value.errorResId)
        assertFalse(viewModel.forgotPasswordState.value.emailSent)
    }

    @Test
    fun `requestPasswordReset with server error shows server error`() = runTest {
        val httpException = HttpException(
            Response.error<Any>(503, "".toResponseBody(null))
        )
        coEvery { authRepository.requestPasswordReset(any()) } returns Result.failure(httpException)

        viewModel.requestPasswordReset("user@test.com")
        advanceUntilIdle()

        assertEquals(R.string.error_server, viewModel.forgotPasswordState.value.errorResId)
        assertFalse(viewModel.forgotPasswordState.value.emailSent)
    }

    @Test
    fun `requestPasswordReset with unexpected error shows unknown error`() = runTest {
        coEvery {
            authRepository.requestPasswordReset(any())
        } returns Result.failure(RuntimeException("unexpected"))

        viewModel.requestPasswordReset("user@test.com")
        advanceUntilIdle()

        assertEquals(R.string.error_unknown, viewModel.forgotPasswordState.value.errorResId)
    }

    // endregion

    // region Forgot Password — state isolation

    @Test
    fun `requestPasswordReset does not affect login state`() = runTest {
        coEvery { authRepository.requestPasswordReset(any()) } returns Result.success(Unit)

        viewModel.requestPasswordReset("user@test.com")

        assertFalse(viewModel.loginState.value.isLoading)
        assertNull(viewModel.loginState.value.errorResId)
    }

    @Test
    fun `requestPasswordReset does not affect register state`() = runTest {
        coEvery { authRepository.requestPasswordReset(any()) } returns Result.success(Unit)

        viewModel.requestPasswordReset("user@test.com")

        assertFalse(viewModel.registerState.value.isLoading)
        assertNull(viewModel.registerState.value.errorResId)
    }

    // endregion

    // region clearForgotPasswordError

    @Test
    fun `clearForgotPasswordError removes error from state`() = runTest {
        viewModel.requestPasswordReset("invalid-email")
        assertNotNull(viewModel.forgotPasswordState.value.errorResId)

        viewModel.clearForgotPasswordError()

        assertNull(viewModel.forgotPasswordState.value.errorResId)
    }

    @Test
    fun `clearForgotPasswordError does not affect login state`() = runTest {
        viewModel.login("invalid-email", "password123")
        assertNotNull(viewModel.loginState.value.errorResId)

        viewModel.clearForgotPasswordError()

        assertNotNull(viewModel.loginState.value.errorResId)
    }

    // endregion

    // region Reset Password — validation

    @Test
    fun `resetPassword with short password shows error`() = runTest {
        viewModel.resetPassword("user@test.com", "847291", "short")

        assertEquals(R.string.error_password_too_short, viewModel.resetPasswordState.value.errorResId)
        assertFalse(viewModel.resetPasswordState.value.isLoading)
        assertFalse(viewModel.resetPasswordState.value.passwordReset)
    }

    @Test
    fun `resetPassword with empty password shows error`() = runTest {
        viewModel.resetPassword("user@test.com", "847291", "")

        assertEquals(R.string.error_password_too_short, viewModel.resetPasswordState.value.errorResId)
    }

    @Test
    fun `resetPassword short password does not call repository`() = runTest {
        viewModel.resetPassword("user@test.com", "847291", "short")
        advanceUntilIdle()

        coVerify(exactly = 0) { authRepository.resetPassword(any(), any(), any()) }
    }

    // endregion

    // region Reset Password — loading state

    @Test
    fun `resetPassword sets isLoading to true immediately`() = runTest {
        coEvery { authRepository.resetPassword(any(), any(), any()) } returns Result.success(Unit)

        viewModel.resetPassword("user@test.com", "847291", "password123")

        assertTrue(viewModel.resetPasswordState.value.isLoading)
        assertNull(viewModel.resetPasswordState.value.errorResId)
    }

    @Test
    fun `resetPassword clears previous error when starting`() = runTest {
        viewModel.resetPassword("user@test.com", "847291", "short")
        assertNotNull(viewModel.resetPasswordState.value.errorResId)

        coEvery { authRepository.resetPassword(any(), any(), any()) } returns Result.success(Unit)
        viewModel.resetPassword("user@test.com", "847291", "password123")

        assertNull(viewModel.resetPasswordState.value.errorResId)
        assertTrue(viewModel.resetPasswordState.value.isLoading)
    }

    @Test
    fun `resetPassword isLoading becomes false after success`() = runTest {
        coEvery { authRepository.resetPassword(any(), any(), any()) } returns Result.success(Unit)

        viewModel.resetPassword("user@test.com", "847291", "password123")
        advanceUntilIdle()

        assertFalse(viewModel.resetPasswordState.value.isLoading)
    }

    @Test
    fun `resetPassword isLoading becomes false after failure`() = runTest {
        coEvery { authRepository.resetPassword(any(), any(), any()) } returns Result.failure(IOException())

        viewModel.resetPassword("user@test.com", "847291", "password123")
        advanceUntilIdle()

        assertFalse(viewModel.resetPasswordState.value.isLoading)
    }

    @Test
    fun `duplicate resetPassword call ignored while loading`() = runTest {
        coEvery { authRepository.resetPassword(any(), any(), any()) } returns Result.success(Unit)

        viewModel.resetPassword("user@test.com", "847291", "password123")
        viewModel.resetPassword("user@test.com", "847291", "password123")
        advanceUntilIdle()

        coVerify(exactly = 1) { authRepository.resetPassword(any(), any(), any()) }
    }

    // endregion

    // region Reset Password — success

    @Test
    fun `successful resetPassword sets passwordReset to true`() = runTest {
        coEvery { authRepository.resetPassword(any(), any(), any()) } returns Result.success(Unit)

        viewModel.resetPassword("user@test.com", "847291", "password123")
        advanceUntilIdle()

        assertTrue(viewModel.resetPasswordState.value.passwordReset)
        assertFalse(viewModel.resetPasswordState.value.isLoading)
        assertNull(viewModel.resetPasswordState.value.errorResId)
    }

    @Test
    fun `successful resetPassword calls repository with correct args`() = runTest {
        coEvery { authRepository.resetPassword(any(), any(), any()) } returns Result.success(Unit)

        viewModel.resetPassword("driver@example.com", "593817", "securePass1")
        advanceUntilIdle()

        coVerify(exactly = 1) {
            authRepository.resetPassword("driver@example.com", "593817", "securePass1")
        }
    }

    // endregion

    // region Reset Password — error mapping

    @Test
    fun `resetPassword with 401 shows invalid code error`() = runTest {
        val httpException = HttpException(
            Response.error<Any>(401, "".toResponseBody(null))
        )
        coEvery { authRepository.resetPassword(any(), any(), any()) } returns Result.failure(httpException)

        viewModel.resetPassword("user@test.com", "847291", "password123")
        advanceUntilIdle()

        assertEquals(R.string.error_invalid_reset_code, viewModel.resetPasswordState.value.errorResId)
        assertFalse(viewModel.resetPasswordState.value.isLoading)
    }

    @Test
    fun `resetPassword with network error shows network error`() = runTest {
        coEvery { authRepository.resetPassword(any(), any(), any()) } returns Result.failure(IOException())

        viewModel.resetPassword("user@test.com", "847291", "password123")
        advanceUntilIdle()

        assertEquals(R.string.error_network, viewModel.resetPasswordState.value.errorResId)
    }

    @Test
    fun `resetPassword with server error shows server error`() = runTest {
        val httpException = HttpException(
            Response.error<Any>(500, "".toResponseBody(null))
        )
        coEvery { authRepository.resetPassword(any(), any(), any()) } returns Result.failure(httpException)

        viewModel.resetPassword("user@test.com", "847291", "password123")
        advanceUntilIdle()

        assertEquals(R.string.error_server, viewModel.resetPasswordState.value.errorResId)
    }

    @Test
    fun `resetPassword with unexpected error shows unknown error`() = runTest {
        coEvery {
            authRepository.resetPassword(any(), any(), any())
        } returns Result.failure(RuntimeException("unexpected"))

        viewModel.resetPassword("user@test.com", "847291", "password123")
        advanceUntilIdle()

        assertEquals(R.string.error_unknown, viewModel.resetPasswordState.value.errorResId)
    }

    // endregion

    // region Reset Password — state isolation

    @Test
    fun `resetPassword does not affect login state`() = runTest {
        coEvery { authRepository.resetPassword(any(), any(), any()) } returns Result.success(Unit)

        viewModel.resetPassword("user@test.com", "847291", "password123")

        assertFalse(viewModel.loginState.value.isLoading)
        assertNull(viewModel.loginState.value.errorResId)
    }

    @Test
    fun `resetPassword does not affect register state`() = runTest {
        coEvery { authRepository.resetPassword(any(), any(), any()) } returns Result.success(Unit)

        viewModel.resetPassword("user@test.com", "847291", "password123")

        assertFalse(viewModel.registerState.value.isLoading)
        assertNull(viewModel.registerState.value.errorResId)
    }

    // endregion

    // region clearResetPasswordError

    @Test
    fun `clearResetPasswordError removes error`() = runTest {
        viewModel.resetPassword("user@test.com", "847291", "short")
        assertNotNull(viewModel.resetPasswordState.value.errorResId)

        viewModel.clearResetPasswordError()

        assertNull(viewModel.resetPasswordState.value.errorResId)
    }

    @Test
    fun `clearResetPasswordError does not affect login state`() = runTest {
        viewModel.login("invalid-email", "password123")
        assertNotNull(viewModel.loginState.value.errorResId)

        viewModel.clearResetPasswordError()

        assertNotNull(viewModel.loginState.value.errorResId)
    }

    // endregion

    // region resetForgotPasswordState

    @Test
    fun `resetForgotPasswordState clears all forgot password state`() = runTest {
        coEvery { authRepository.requestPasswordReset(any()) } returns Result.success(Unit)

        viewModel.requestPasswordReset("user@test.com")
        advanceUntilIdle()
        assertTrue(viewModel.forgotPasswordState.value.emailSent)

        viewModel.resetForgotPasswordState()

        assertFalse(viewModel.forgotPasswordState.value.emailSent)
        assertEquals("", viewModel.forgotPasswordState.value.email)
        assertFalse(viewModel.forgotPasswordState.value.isLoading)
        assertNull(viewModel.forgotPasswordState.value.errorResId)
    }

    // endregion

    // region Resend Reset Code

    @Test
    fun `resendResetCode calls requestPasswordReset on repository`() = runTest {
        coEvery { authRepository.requestPasswordReset(any()) } returns Result.success(Unit)

        viewModel.resendResetCode("user@test.com")
        advanceUntilIdle()

        coVerify(exactly = 1) { authRepository.requestPasswordReset("user@test.com") }
    }

    @Test
    fun `resendResetCode sets isResending to true immediately`() = runTest {
        coEvery { authRepository.requestPasswordReset(any()) } returns Result.success(Unit)

        viewModel.resendResetCode("user@test.com")

        assertTrue(viewModel.resetCodeState.value.isResending)
    }

    @Test
    fun `resendResetCode isResending becomes false after success`() = runTest {
        coEvery { authRepository.requestPasswordReset(any()) } returns Result.success(Unit)

        viewModel.resendResetCode("user@test.com")
        advanceUntilIdle()

        assertFalse(viewModel.resetCodeState.value.isResending)
    }

    @Test
    fun `successful resendResetCode increments resendCount`() = runTest {
        coEvery { authRepository.requestPasswordReset(any()) } returns Result.success(Unit)

        assertEquals(0, viewModel.resetCodeState.value.resendCount)

        viewModel.resendResetCode("user@test.com")
        advanceUntilIdle()

        assertEquals(1, viewModel.resetCodeState.value.resendCount)
    }

    @Test
    fun `resendResetCode with network error shows error`() = runTest {
        coEvery { authRepository.requestPasswordReset(any()) } returns Result.failure(IOException())

        viewModel.resendResetCode("user@test.com")
        advanceUntilIdle()

        assertEquals(R.string.error_network, viewModel.resetCodeState.value.errorResId)
        assertFalse(viewModel.resetCodeState.value.isResending)
    }

    @Test
    fun `duplicate resendResetCode call ignored while resending`() = runTest {
        coEvery { authRepository.requestPasswordReset(any()) } returns Result.success(Unit)

        viewModel.resendResetCode("user@test.com")
        viewModel.resendResetCode("user@test.com")
        advanceUntilIdle()

        coVerify(exactly = 1) { authRepository.requestPasswordReset(any()) }
    }

    @Test
    fun `clearResetCodeError removes error from reset code state`() = runTest {
        coEvery { authRepository.requestPasswordReset(any()) } returns Result.failure(IOException())

        viewModel.resendResetCode("user@test.com")
        advanceUntilIdle()
        assertNotNull(viewModel.resetCodeState.value.errorResId)

        viewModel.clearResetCodeError()

        assertNull(viewModel.resetCodeState.value.errorResId)
    }

    // endregion

    // region Verify Email — loading state

    @Test
    fun `verifyEmail sets isVerifying to true immediately`() = runTest {
        coEvery { authRepository.verifyEmail(any()) } returns Result.success(Unit)

        viewModel.verifyEmail("593817")

        assertTrue(viewModel.verifyEmailState.value.isVerifying)
        assertNull(viewModel.verifyEmailState.value.errorResId)
    }

    @Test
    fun `verifyEmail clears previous error when starting`() = runTest {
        val httpException = HttpException(
            Response.error<Any>(401, "".toResponseBody(null))
        )
        coEvery { authRepository.verifyEmail(any()) } returns Result.failure(httpException)

        viewModel.verifyEmail("000000")
        advanceUntilIdle()
        assertNotNull(viewModel.verifyEmailState.value.errorResId)

        coEvery { authRepository.verifyEmail(any()) } returns Result.success(Unit)
        viewModel.verifyEmail("593817")

        assertNull(viewModel.verifyEmailState.value.errorResId)
        assertTrue(viewModel.verifyEmailState.value.isVerifying)
    }

    @Test
    fun `verifyEmail isVerifying becomes false after success`() = runTest {
        coEvery { authRepository.verifyEmail(any()) } returns Result.success(Unit)

        viewModel.verifyEmail("593817")
        advanceUntilIdle()

        assertFalse(viewModel.verifyEmailState.value.isVerifying)
    }

    @Test
    fun `verifyEmail isVerifying becomes false after failure`() = runTest {
        coEvery { authRepository.verifyEmail(any()) } returns Result.failure(IOException())

        viewModel.verifyEmail("593817")
        advanceUntilIdle()

        assertFalse(viewModel.verifyEmailState.value.isVerifying)
    }

    @Test
    fun `duplicate verifyEmail call ignored while verifying`() = runTest {
        coEvery { authRepository.verifyEmail(any()) } returns Result.success(Unit)

        viewModel.verifyEmail("593817")
        viewModel.verifyEmail("593817")
        advanceUntilIdle()

        coVerify(exactly = 1) { authRepository.verifyEmail(any()) }
    }

    // endregion

    // region Verify Email — success

    @Test
    fun `successful verifyEmail emits success event`() = runTest {
        coEvery { authRepository.verifyEmail(any()) } returns Result.success(Unit)

        viewModel.verifyEmail("593817")
        advanceUntilIdle()

        val event = viewModel.verifyEmailSuccessEvent.first()
        assertEquals(Unit, event)
    }

    @Test
    fun `successful verifyEmail calls repository with correct code`() = runTest {
        coEvery { authRepository.verifyEmail(any()) } returns Result.success(Unit)

        viewModel.verifyEmail("593817")
        advanceUntilIdle()

        coVerify(exactly = 1) { authRepository.verifyEmail("593817") }
    }

    // endregion

    // region Verify Email — error mapping

    @Test
    fun `verifyEmail with 401 shows invalid verification code error`() = runTest {
        val httpException = HttpException(
            Response.error<Any>(401, "".toResponseBody(null))
        )
        coEvery { authRepository.verifyEmail(any()) } returns Result.failure(httpException)

        viewModel.verifyEmail("000000")
        advanceUntilIdle()

        assertEquals(R.string.error_invalid_verification_code, viewModel.verifyEmailState.value.errorResId)
        assertFalse(viewModel.verifyEmailState.value.isVerifying)
    }

    @Test
    fun `verifyEmail with 400 shows already verified error`() = runTest {
        val httpException = HttpException(
            Response.error<Any>(400, "".toResponseBody(null))
        )
        coEvery { authRepository.verifyEmail(any()) } returns Result.failure(httpException)

        viewModel.verifyEmail("593817")
        advanceUntilIdle()

        assertEquals(R.string.error_already_verified, viewModel.verifyEmailState.value.errorResId)
        assertFalse(viewModel.verifyEmailState.value.isVerifying)
    }

    @Test
    fun `verifyEmail with network error shows network error`() = runTest {
        coEvery { authRepository.verifyEmail(any()) } returns Result.failure(IOException())

        viewModel.verifyEmail("593817")
        advanceUntilIdle()

        assertEquals(R.string.error_network, viewModel.verifyEmailState.value.errorResId)
    }

    @Test
    fun `verifyEmail with server error shows server error`() = runTest {
        val httpException = HttpException(
            Response.error<Any>(500, "".toResponseBody(null))
        )
        coEvery { authRepository.verifyEmail(any()) } returns Result.failure(httpException)

        viewModel.verifyEmail("593817")
        advanceUntilIdle()

        assertEquals(R.string.error_server, viewModel.verifyEmailState.value.errorResId)
    }

    @Test
    fun `verifyEmail with unexpected error shows unknown error`() = runTest {
        coEvery {
            authRepository.verifyEmail(any())
        } returns Result.failure(RuntimeException("unexpected"))

        viewModel.verifyEmail("593817")
        advanceUntilIdle()

        assertEquals(R.string.error_unknown, viewModel.verifyEmailState.value.errorResId)
    }

    // endregion

    // region Verify Email — state isolation

    @Test
    fun `verifyEmail does not affect login state`() = runTest {
        coEvery { authRepository.verifyEmail(any()) } returns Result.success(Unit)

        viewModel.verifyEmail("593817")

        assertFalse(viewModel.loginState.value.isLoading)
        assertNull(viewModel.loginState.value.errorResId)
    }

    @Test
    fun `verifyEmail does not affect register state`() = runTest {
        coEvery { authRepository.verifyEmail(any()) } returns Result.success(Unit)

        viewModel.verifyEmail("593817")

        assertFalse(viewModel.registerState.value.isLoading)
        assertNull(viewModel.registerState.value.errorResId)
    }

    // endregion

    // region clearVerifyEmailError

    @Test
    fun `clearVerifyEmailError removes error`() = runTest {
        val httpException = HttpException(
            Response.error<Any>(401, "".toResponseBody(null))
        )
        coEvery { authRepository.verifyEmail(any()) } returns Result.failure(httpException)

        viewModel.verifyEmail("000000")
        advanceUntilIdle()
        assertNotNull(viewModel.verifyEmailState.value.errorResId)

        viewModel.clearVerifyEmailError()

        assertNull(viewModel.verifyEmailState.value.errorResId)
    }

    @Test
    fun `clearVerifyEmailError does not affect login state`() = runTest {
        viewModel.login("invalid-email", "password123")
        assertNotNull(viewModel.loginState.value.errorResId)

        viewModel.clearVerifyEmailError()

        assertNotNull(viewModel.loginState.value.errorResId)
    }

    // endregion

    // region Resend Verification Code

    @Test
    fun `resendVerificationCode calls resendVerification on repository`() = runTest {
        coEvery { authRepository.resendVerification() } returns Result.success(Unit)

        viewModel.resendVerificationCode()
        advanceUntilIdle()

        coVerify(exactly = 1) { authRepository.resendVerification() }
    }

    @Test
    fun `resendVerificationCode sets isResending to true immediately`() = runTest {
        coEvery { authRepository.resendVerification() } returns Result.success(Unit)

        viewModel.resendVerificationCode()

        assertTrue(viewModel.verifyEmailState.value.isResending)
    }

    @Test
    fun `resendVerificationCode isResending becomes false after success`() = runTest {
        coEvery { authRepository.resendVerification() } returns Result.success(Unit)

        viewModel.resendVerificationCode()
        advanceUntilIdle()

        assertFalse(viewModel.verifyEmailState.value.isResending)
    }

    @Test
    fun `successful resendVerificationCode increments resendCount`() = runTest {
        coEvery { authRepository.resendVerification() } returns Result.success(Unit)

        assertEquals(0, viewModel.verifyEmailState.value.resendCount)

        viewModel.resendVerificationCode()
        advanceUntilIdle()

        assertEquals(1, viewModel.verifyEmailState.value.resendCount)
    }

    @Test
    fun `resendVerificationCode with network error shows error`() = runTest {
        coEvery { authRepository.resendVerification() } returns Result.failure(IOException())

        viewModel.resendVerificationCode()
        advanceUntilIdle()

        assertEquals(R.string.error_network, viewModel.verifyEmailState.value.errorResId)
        assertFalse(viewModel.verifyEmailState.value.isResending)
    }

    @Test
    fun `duplicate resendVerificationCode call ignored while resending`() = runTest {
        coEvery { authRepository.resendVerification() } returns Result.success(Unit)

        viewModel.resendVerificationCode()
        viewModel.resendVerificationCode()
        advanceUntilIdle()

        coVerify(exactly = 1) { authRepository.resendVerification() }
    }

    // endregion
}
