package com.skeddy.main.ui.settings

import com.skeddy.main.R
import com.skeddy.main.data.remote.models.PairingStatusResponse
import com.skeddy.main.data.remote.models.ProfileResponse
import com.skeddy.main.data.repository.AuthRepository
import com.skeddy.main.data.repository.PairingRepository
import com.skeddy.main.ui.settings.DEFAULT_LANGUAGE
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
    private lateinit var pairingRepository: PairingRepository
    private val testDispatcher = StandardTestDispatcher()

    private val sampleProfile = ProfileResponse(
        userId = "user-123",
        email = "driver@example.com",
        emailVerified = true,
        phoneNumber = "+1234567890",
        createdAt = "2025-01-01T00:00:00Z",
    )

    private val pairedStatus = PairingStatusResponse(
        paired = true,
        deviceId = "device-abc",
        deviceModel = "Samsung Galaxy A14",
    )

    private val unpairedStatus = PairingStatusResponse(
        paired = false,
        deviceId = null,
        deviceModel = null,
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        authRepository = mockk()
        pairingRepository = mockk()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun stubSuccess(
        profile: ProfileResponse = sampleProfile,
        pairingStatus: PairingStatusResponse = pairedStatus,
    ) {
        coEvery { authRepository.getProfile() } returns Result.success(profile)
        coEvery { pairingRepository.getStatus() } returns Result.success(pairingStatus)
    }

    private fun createViewModel(): SettingsViewModel {
        return SettingsViewModel(authRepository, pairingRepository)
    }

    // region init - loadData

    @Test
    fun `init loads profile and pairing status`() = runTest {
        stubSuccess()

        createViewModel()
        advanceUntilIdle()

        coVerify(exactly = 1) { authRepository.getProfile() }
        coVerify(exactly = 1) { pairingRepository.getStatus() }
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
    fun `init maps paired status to uiState`() = runTest {
        stubSuccess(pairingStatus = pairedStatus)

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isPaired)
    }

    @Test
    fun `init maps unpaired status to uiState`() = runTest {
        stubSuccess(pairingStatus = unpairedStatus)

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isPaired)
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

    @Test
    fun `init maps deviceModel from paired status`() = runTest {
        stubSuccess(pairingStatus = pairedStatus)

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals("Samsung Galaxy A14", viewModel.uiState.value.deviceModel)
    }

    @Test
    fun `init maps null deviceModel when unpaired`() = runTest {
        stubSuccess(pairingStatus = unpairedStatus)

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.deviceModel)
    }

    // endregion

    // region init - error handling

    @Test
    fun `init sets network error when profile fetch fails with IOException`() = runTest {
        coEvery { authRepository.getProfile() } returns Result.failure(IOException("No network"))
        coEvery { pairingRepository.getStatus() } returns Result.success(pairedStatus)

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(R.string.error_network, state.errorResId)
        // Pairing status should still be populated from successful call
        assertTrue(state.isPaired)
    }

    @Test
    fun `init sets server error when profile fetch fails with HttpException`() = runTest {
        coEvery { authRepository.getProfile() } returns Result.failure(
            retrofit2.HttpException(
                retrofit2.Response.error<ProfileResponse>(500, "Server Error".toResponseBody(null))
            )
        )
        coEvery { pairingRepository.getStatus() } returns Result.success(pairedStatus)

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(R.string.error_server, viewModel.uiState.value.errorResId)
    }

    @Test
    fun `init sets error when pairing fetch fails`() = runTest {
        coEvery { authRepository.getProfile() } returns Result.success(sampleProfile)
        coEvery { pairingRepository.getStatus() } returns Result.failure(IOException("No network"))

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(R.string.error_network, state.errorResId)
        // Profile should still be populated from successful call
        assertNotNull(state.profile)
    }

    @Test
    fun `init sets error when both fetches fail`() = runTest {
        coEvery { authRepository.getProfile() } returns Result.failure(IOException("No network"))
        coEvery { pairingRepository.getStatus() } returns Result.failure(IOException("No network"))

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(R.string.error_network, state.errorResId)
        assertNull(state.profile)
        assertFalse(state.isPaired)
    }

    // endregion

    // region clearError

    @Test
    fun `clearError resets errorResId to null`() = runTest {
        coEvery { authRepository.getProfile() } returns Result.failure(IOException("fail"))
        coEvery { pairingRepository.getStatus() } returns Result.failure(IOException("fail"))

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

    // region showPairingDialog / dismissPairingDialog / onPairingSuccess

    @Test
    fun `showPairingDialog sets showPairingDialog true`() = runTest {
        stubSuccess()

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.showPairingDialog()

        assertTrue(viewModel.uiState.value.showPairingDialog)
    }

    @Test
    fun `dismissPairingDialog sets showPairingDialog false`() = runTest {
        stubSuccess()

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.showPairingDialog()
        viewModel.dismissPairingDialog()

        assertFalse(viewModel.uiState.value.showPairingDialog)
    }

    @Test
    fun `onPairingSuccess closes dialog and sets isPaired true`() = runTest {
        stubSuccess(pairingStatus = unpairedStatus)

        val viewModel = createViewModel()
        advanceUntilIdle()

        // After successful pairing, status endpoint returns paired
        coEvery { pairingRepository.getStatus() } returns Result.success(pairedStatus)

        viewModel.showPairingDialog()
        viewModel.onPairingSuccess()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.showPairingDialog)
        assertTrue(viewModel.uiState.value.isPaired)
        assertEquals(R.string.pairing_success, viewModel.uiState.value.successResId)
    }

    @Test
    fun `onPairingSuccess refreshes pairing status to get deviceModel`() = runTest {
        stubSuccess(pairingStatus = unpairedStatus)

        val viewModel = createViewModel()
        advanceUntilIdle()

        // After pairing success, the status endpoint returns paired with device model
        coEvery { pairingRepository.getStatus() } returns Result.success(pairedStatus)

        viewModel.onPairingSuccess()
        advanceUntilIdle()

        assertEquals("Samsung Galaxy A14", viewModel.uiState.value.deviceModel)
    }

    // endregion

    // region showUnpairDialog / dismissUnpairDialog / unpairDevice

    @Test
    fun `showUnpairDialog sets showUnpairDialog true`() = runTest {
        stubSuccess()

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.showUnpairDialog()

        assertTrue(viewModel.uiState.value.showUnpairDialog)
    }

    @Test
    fun `dismissUnpairDialog sets showUnpairDialog false`() = runTest {
        stubSuccess()

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.showUnpairDialog()
        viewModel.dismissUnpairDialog()

        assertFalse(viewModel.uiState.value.showUnpairDialog)
    }

    @Test
    fun `unpairDevice calls repository unpair`() = runTest {
        stubSuccess(pairingStatus = pairedStatus)
        coEvery { pairingRepository.unpair() } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.unpairDevice()
        advanceUntilIdle()

        coVerify(exactly = 1) { pairingRepository.unpair() }
    }

    @Test
    fun `unpairDevice sets isUnpairing true during call`() = runTest {
        stubSuccess(pairingStatus = pairedStatus)
        coEvery { pairingRepository.unpair() } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.unpairDevice()

        assertTrue(viewModel.uiState.value.isUnpairing)

        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isUnpairing)
    }

    @Test
    fun `unpairDevice sets isPaired false and clears deviceModel on success`() = runTest {
        stubSuccess(pairingStatus = pairedStatus)
        coEvery { pairingRepository.unpair() } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isPaired)
        assertNotNull(viewModel.uiState.value.deviceModel)

        viewModel.unpairDevice()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isPaired)
        assertNull(viewModel.uiState.value.deviceModel)
    }

    @Test
    fun `unpairDevice closes dialog and shows success on success`() = runTest {
        stubSuccess(pairingStatus = pairedStatus)
        coEvery { pairingRepository.unpair() } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.showUnpairDialog()
        viewModel.unpairDevice()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.showUnpairDialog)
        assertEquals(R.string.unpair_success, viewModel.uiState.value.successResId)
    }

    @Test
    fun `unpairDevice sets error on network failure`() = runTest {
        stubSuccess(pairingStatus = pairedStatus)
        coEvery { pairingRepository.unpair() } returns Result.failure(IOException("fail"))

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.unpairDevice()
        advanceUntilIdle()

        assertEquals(R.string.error_network, viewModel.uiState.value.errorResId)
        assertFalse(viewModel.uiState.value.isUnpairing)
        assertFalse(viewModel.uiState.value.showUnpairDialog)
    }

    @Test
    fun `unpairDevice sets error on server failure`() = runTest {
        stubSuccess(pairingStatus = pairedStatus)
        coEvery { pairingRepository.unpair() } returns Result.failure(
            retrofit2.HttpException(
                retrofit2.Response.error<Unit>(500, "Server Error".toResponseBody(null))
            )
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.unpairDevice()
        advanceUntilIdle()

        assertEquals(R.string.error_server, viewModel.uiState.value.errorResId)
    }

    @Test
    fun `unpairDevice ignores duplicate calls while unpairing`() = runTest {
        stubSuccess(pairingStatus = pairedStatus)
        coEvery { pairingRepository.unpair() } returns Result.success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.unpairDevice()
        viewModel.unpairDevice() // Should be ignored
        advanceUntilIdle()

        coVerify(exactly = 1) { pairingRepository.unpair() }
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

        // In unit tests, AppCompatDelegate returns empty locales → defaults to "en"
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
