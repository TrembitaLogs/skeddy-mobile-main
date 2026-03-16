package com.skeddy.main.ui.settings

import com.skeddy.main.R
import com.skeddy.main.data.remote.models.ProfileResponse
import com.skeddy.main.data.repository.AuthRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import okhttp3.ResponseBody.Companion.toResponseBody
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private lateinit var authRepository: AuthRepository
    private val testDispatcher = StandardTestDispatcher()

    private val sampleProfile = ProfileResponse(
        userId = "user-123",
        email = "driver@example.com",
        emailVerified = true,
        phoneNumber = "+1234567890",
        createdAt = "2025-01-01T00:00:00Z",
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        authRepository = mockk()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun stubSuccess(
        profile: ProfileResponse = sampleProfile,
    ) {
        coEvery { authRepository.getProfile() } returns Result.success(profile)
    }

    private fun createViewModel(): SettingsViewModel {
        return SettingsViewModel(authRepository)
    }

    // region init - loadData

    @Test
    fun `init loads profile`() = runTest {
        stubSuccess()

        createViewModel()
        advanceUntilIdle()

        coVerify(exactly = 1) { authRepository.getProfile() }
    }

    @Test
    fun `init sets isLoading true during fetch`() = runTest {
        stubSuccess()

        val viewModel = createViewModel()

        assertTrue(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `init sets isLoading false after fetch completes`() = runTest {
        stubSuccess()

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `init maps profile to uiState correctly`() = runTest {
        stubSuccess()

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNotNull(state.profile)
        assertEquals("driver@example.com", state.profile?.email)
        assertEquals("+1234567890", state.profile?.phoneNumber)
        assertNull(state.errorResId)
    }

    @Test
    fun `init handles profile with null phone number`() = runTest {
        val profileNoPhone = sampleProfile.copy(phoneNumber = null)
        stubSuccess(profile = profileNoPhone)

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNotNull(state.profile)
        assertNull(state.profile?.phoneNumber)
    }

    // endregion

    // region init - error handling

    @Test
    fun `init sets network error when profile fetch fails with IOException`() = runTest {
        coEvery { authRepository.getProfile() } returns Result.failure(IOException("No network"))

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(R.string.error_network, state.errorResId)
    }

    @Test
    fun `init sets server error when profile fetch fails with HttpException`() = runTest {
        coEvery { authRepository.getProfile() } returns Result.failure(
            retrofit2.HttpException(
                retrofit2.Response.error<ProfileResponse>(500, "Server Error".toResponseBody(null))
            )
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(R.string.error_server, viewModel.uiState.value.errorResId)
    }

    // endregion

    // region clearError

    @Test
    fun `clearError resets errorResId to null`() = runTest {
        coEvery { authRepository.getProfile() } returns Result.failure(IOException("fail"))

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorResId)

        viewModel.clearError()

        assertNull(viewModel.uiState.value.errorResId)
    }

    // endregion

    // region updatePhone

    @Test
    fun `updatePhone calls repository with phone number`() = runTest {
        stubSuccess()
        coEvery { authRepository.updatePhone("+15551234567") } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.updatePhone("+15551234567")
        advanceUntilIdle()

        coVerify(exactly = 1) { authRepository.updatePhone("+15551234567") }
    }

    @Test
    fun `updatePhone sets isPhoneSaving true during save`() = runTest {
        stubSuccess()
        coEvery { authRepository.updatePhone(any()) } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.updatePhone("+15551234567")
        // Check state before coroutine completes
        assertTrue(viewModel.uiState.value.isPhoneSaving)

        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isPhoneSaving)
    }

    @Test
    fun `updatePhone updates profile phoneNumber on success`() = runTest {
        stubSuccess()
        coEvery { authRepository.updatePhone("+15559999999") } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.updatePhone("+15559999999")
        advanceUntilIdle()

        assertEquals("+15559999999", viewModel.uiState.value.profile?.phoneNumber)
    }

    @Test
    fun `updatePhone sets successResId phone_number_saved on success`() = runTest {
        stubSuccess()
        coEvery { authRepository.updatePhone("+15551234567") } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.updatePhone("+15551234567")
        advanceUntilIdle()

        assertEquals(R.string.phone_number_saved, viewModel.uiState.value.successResId)
    }

    @Test
    fun `updatePhone with null sets phoneNumber to null and shows removed message`() = runTest {
        stubSuccess()
        coEvery { authRepository.updatePhone(null) } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.updatePhone(null)
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.profile?.phoneNumber)
        assertEquals(R.string.phone_number_removed, viewModel.uiState.value.successResId)
    }

    @Test
    fun `updatePhone sets error on 409 conflict`() = runTest {
        stubSuccess()
        coEvery { authRepository.updatePhone(any()) } returns Result.failure(
            retrofit2.HttpException(
                retrofit2.Response.error<Unit>(409, "Conflict".toResponseBody(null))
            )
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.updatePhone("+15551234567")
        advanceUntilIdle()

        assertEquals(R.string.phone_number_already_exists, viewModel.uiState.value.errorResId)
        assertFalse(viewModel.uiState.value.isPhoneSaving)
    }

    @Test
    fun `updatePhone sets error on 422 validation error`() = runTest {
        stubSuccess()
        coEvery { authRepository.updatePhone(any()) } returns Result.failure(
            retrofit2.HttpException(
                retrofit2.Response.error<Unit>(422, "Validation".toResponseBody(null))
            )
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.updatePhone("invalid-phone")
        advanceUntilIdle()

        assertEquals(R.string.phone_number_invalid, viewModel.uiState.value.errorResId)
        assertFalse(viewModel.uiState.value.isPhoneSaving)
    }

    @Test
    fun `updatePhone sets network error on IOException`() = runTest {
        stubSuccess()
        coEvery { authRepository.updatePhone(any()) } returns Result.failure(IOException("fail"))

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.updatePhone("+15551234567")
        advanceUntilIdle()

        assertEquals(R.string.error_network, viewModel.uiState.value.errorResId)
    }

    @Test
    fun `updatePhone ignores duplicate calls while saving`() = runTest {
        stubSuccess()
        coEvery { authRepository.updatePhone(any()) } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.updatePhone("+15551234567")
        viewModel.updatePhone("+15559999999") // Should be ignored
        advanceUntilIdle()

        coVerify(exactly = 1) { authRepository.updatePhone(any()) }
    }

    // endregion

    // region changePassword

    @Test
    fun `changePassword calls repository with correct params`() = runTest {
        stubSuccess()
        coEvery { authRepository.changePassword("oldpass", "newpass123") } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.showChangePasswordDialog()
        viewModel.changePassword("oldpass", "newpass123")
        advanceUntilIdle()

        coVerify(exactly = 1) { authRepository.changePassword("oldpass", "newpass123") }
    }

    @Test
    fun `changePassword sets isPasswordChanging true during call`() = runTest {
        stubSuccess()
        coEvery { authRepository.changePassword(any(), any()) } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.showChangePasswordDialog()
        viewModel.changePassword("oldpass", "newpass123")

        assertTrue(viewModel.uiState.value.isPasswordChanging)

        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isPasswordChanging)
    }

    @Test
    fun `changePassword closes dialog and shows success on success`() = runTest {
        stubSuccess()
        coEvery { authRepository.changePassword(any(), any()) } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.showChangePasswordDialog()
        assertTrue(viewModel.uiState.value.showChangePasswordDialog)

        viewModel.changePassword("oldpass", "newpass123")
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.showChangePasswordDialog)
        assertEquals(R.string.change_password_success, viewModel.uiState.value.successResId)
    }

    @Test
    fun `changePassword sets dialog error on 401`() = runTest {
        stubSuccess()
        coEvery { authRepository.changePassword(any(), any()) } returns Result.failure(
            retrofit2.HttpException(
                retrofit2.Response.error<Unit>(401, "Unauthorized".toResponseBody(null))
            )
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.showChangePasswordDialog()
        viewModel.changePassword("wrongpass", "newpass123")
        advanceUntilIdle()

        assertEquals(R.string.error_invalid_current_password, viewModel.uiState.value.changePasswordErrorResId)
        assertTrue(viewModel.uiState.value.showChangePasswordDialog) // Dialog stays open
        assertFalse(viewModel.uiState.value.isPasswordChanging)
    }

    @Test
    fun `changePassword sets dialog error on 422`() = runTest {
        stubSuccess()
        coEvery { authRepository.changePassword(any(), any()) } returns Result.failure(
            retrofit2.HttpException(
                retrofit2.Response.error<Unit>(422, "Validation".toResponseBody(null))
            )
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.showChangePasswordDialog()
        viewModel.changePassword("oldpass", "short")
        advanceUntilIdle()

        assertEquals(R.string.error_password_too_short, viewModel.uiState.value.changePasswordErrorResId)
        assertTrue(viewModel.uiState.value.showChangePasswordDialog)
    }

    @Test
    fun `changePassword sets dialog error on network failure`() = runTest {
        stubSuccess()
        coEvery { authRepository.changePassword(any(), any()) } returns Result.failure(IOException("fail"))

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.showChangePasswordDialog()
        viewModel.changePassword("oldpass", "newpass123")
        advanceUntilIdle()

        assertEquals(R.string.error_network, viewModel.uiState.value.changePasswordErrorResId)
    }

    @Test
    fun `changePassword ignores duplicate calls while changing`() = runTest {
        stubSuccess()
        coEvery { authRepository.changePassword(any(), any()) } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.changePassword("oldpass", "newpass123")
        viewModel.changePassword("oldpass", "newpass456") // Should be ignored
        advanceUntilIdle()

        coVerify(exactly = 1) { authRepository.changePassword(any(), any()) }
    }

    // endregion

    // region showChangePasswordDialog / dismissChangePasswordDialog

    @Test
    fun `showChangePasswordDialog sets showChangePasswordDialog true`() = runTest {
        stubSuccess()

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.showChangePasswordDialog()

        assertTrue(viewModel.uiState.value.showChangePasswordDialog)
        assertNull(viewModel.uiState.value.changePasswordErrorResId)
    }

    @Test
    fun `dismissChangePasswordDialog resets dialog state`() = runTest {
        stubSuccess()

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.showChangePasswordDialog()
        viewModel.dismissChangePasswordDialog()

        assertFalse(viewModel.uiState.value.showChangePasswordDialog)
        assertNull(viewModel.uiState.value.changePasswordErrorResId)
        assertFalse(viewModel.uiState.value.isPasswordChanging)
    }

    // endregion

    // region logout

    @Test
    fun `logout calls repository logout`() = runTest {
        stubSuccess()
        coEvery { authRepository.logout() } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.logout {}
        advanceUntilIdle()

        coVerify(exactly = 1) { authRepository.logout() }
    }

    @Test
    fun `logout invokes onComplete callback`() = runTest {
        stubSuccess()
        coEvery { authRepository.logout() } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        var completed = false
        viewModel.logout { completed = true }
        advanceUntilIdle()

        assertTrue(completed)
    }

    @Test
    fun `logout with network error still invokes onComplete`() = runTest {
        stubSuccess()
        // AuthRepository.logout() always returns success (swallows errors)
        coEvery { authRepository.logout() } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        var completed = false
        viewModel.logout { completed = true }
        advanceUntilIdle()

        assertTrue(completed)
    }

    // endregion

    // region deleteAccount

    @Test
    fun `showDeleteAccountDialog sets showDeleteAccountDialog true`() = runTest {
        stubSuccess()

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.showDeleteAccountDialog()

        assertTrue(viewModel.uiState.value.showDeleteAccountDialog)
        assertNull(viewModel.uiState.value.deleteAccountErrorResId)
    }

    @Test
    fun `dismissDeleteAccountDialog resets dialog state`() = runTest {
        stubSuccess()

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.showDeleteAccountDialog()
        viewModel.dismissDeleteAccountDialog()

        assertFalse(viewModel.uiState.value.showDeleteAccountDialog)
        assertNull(viewModel.uiState.value.deleteAccountErrorResId)
        assertFalse(viewModel.uiState.value.isDeleting)
    }

    @Test
    fun `deleteAccount calls repository with password`() = runTest {
        stubSuccess()
        coEvery { authRepository.deleteAccount("mypassword") } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.deleteAccount("mypassword") {}
        advanceUntilIdle()

        coVerify(exactly = 1) { authRepository.deleteAccount("mypassword") }
    }

    @Test
    fun `deleteAccount sets isDeleting true during call`() = runTest {
        stubSuccess()
        coEvery { authRepository.deleteAccount(any()) } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.deleteAccount("mypassword") {}

        assertTrue(viewModel.uiState.value.isDeleting)

        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isDeleting)
    }

    @Test
    fun `deleteAccount invokes onSuccess and closes dialog on success`() = runTest {
        stubSuccess()
        coEvery { authRepository.deleteAccount(any()) } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.showDeleteAccountDialog()

        var successCalled = false
        viewModel.deleteAccount("mypassword") { successCalled = true }
        advanceUntilIdle()

        assertTrue(successCalled)
        assertFalse(viewModel.uiState.value.showDeleteAccountDialog)
    }

    @Test
    fun `deleteAccount sets error on 401 wrong password`() = runTest {
        stubSuccess()
        coEvery { authRepository.deleteAccount(any()) } returns Result.failure(
            retrofit2.HttpException(
                retrofit2.Response.error<Unit>(401, "Unauthorized".toResponseBody(null))
            )
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.showDeleteAccountDialog()
        viewModel.deleteAccount("wrongpassword") {}
        advanceUntilIdle()

        assertEquals(R.string.error_invalid_current_password, viewModel.uiState.value.deleteAccountErrorResId)
        assertTrue(viewModel.uiState.value.showDeleteAccountDialog) // Dialog stays open
        assertFalse(viewModel.uiState.value.isDeleting)
    }

    @Test
    fun `deleteAccount sets network error on IOException`() = runTest {
        stubSuccess()
        coEvery { authRepository.deleteAccount(any()) } returns Result.failure(IOException("fail"))

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.showDeleteAccountDialog()
        viewModel.deleteAccount("mypassword") {}
        advanceUntilIdle()

        assertEquals(R.string.error_network, viewModel.uiState.value.deleteAccountErrorResId)
        assertTrue(viewModel.uiState.value.showDeleteAccountDialog)
    }

    @Test
    fun `deleteAccount sets server error on HttpException`() = runTest {
        stubSuccess()
        coEvery { authRepository.deleteAccount(any()) } returns Result.failure(
            retrofit2.HttpException(
                retrofit2.Response.error<Unit>(500, "Server Error".toResponseBody(null))
            )
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.showDeleteAccountDialog()
        viewModel.deleteAccount("mypassword") {}
        advanceUntilIdle()

        assertEquals(R.string.error_server, viewModel.uiState.value.deleteAccountErrorResId)
    }

    @Test
    fun `deleteAccount does not invoke onSuccess on failure`() = runTest {
        stubSuccess()
        coEvery { authRepository.deleteAccount(any()) } returns Result.failure(
            retrofit2.HttpException(
                retrofit2.Response.error<Unit>(401, "Unauthorized".toResponseBody(null))
            )
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        var successCalled = false
        viewModel.deleteAccount("wrongpassword") { successCalled = true }
        advanceUntilIdle()

        assertFalse(successCalled)
    }

    @Test
    fun `deleteAccount ignores duplicate calls while deleting`() = runTest {
        stubSuccess()
        coEvery { authRepository.deleteAccount(any()) } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.deleteAccount("mypassword") {}
        viewModel.deleteAccount("mypassword") {} // Should be ignored
        advanceUntilIdle()

        coVerify(exactly = 1) { authRepository.deleteAccount(any()) }
    }

    // endregion

    // region clearSuccess

    @Test
    fun `clearSuccess resets successResId to null`() = runTest {
        stubSuccess()
        coEvery { authRepository.updatePhone(any()) } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.updatePhone("+15551234567")
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.successResId)

        viewModel.clearSuccess()

        assertNull(viewModel.uiState.value.successResId)
    }

    // endregion

    // region Language

    @Test
    fun `init sets default language tag`() = runTest {
        stubSuccess()

        val viewModel = createViewModel()
        advanceUntilIdle()

        // In unit tests, AppCompatDelegate returns empty locales -> defaults to "en"
        assertEquals(DEFAULT_LANGUAGE, viewModel.uiState.value.currentLanguageTag)
    }

    @Test
    fun `showLanguageDialog sets showLanguageDialog true`() = runTest {
        stubSuccess()

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.showLanguageDialog()

        assertTrue(viewModel.uiState.value.showLanguageDialog)
    }

    @Test
    fun `dismissLanguageDialog sets showLanguageDialog false`() = runTest {
        stubSuccess()

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.showLanguageDialog()
        viewModel.dismissLanguageDialog()

        assertFalse(viewModel.uiState.value.showLanguageDialog)
    }

    // endregion
}
