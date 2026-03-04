package com.skeddy.main.data.remote.models

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthModelsTest {

    private val json = Json { ignoreUnknownKeys = true }

    // region Serialization tests (Kotlin → JSON)

    @Test
    fun `LoginRequest serializes to correct JSON`() {
        val request = LoginRequest(email = "driver@example.com", password = "securePassword123")
        val result = json.encodeToString(request)

        val expected = """{"email":"driver@example.com","password":"securePassword123"}"""
        assertEquals(expected, result)
    }

    @Test
    fun `RegisterRequest serializes to correct JSON`() {
        val request = RegisterRequest(email = "driver@example.com", password = "securePassword123")
        val result = json.encodeToString(request)

        val expected = """{"email":"driver@example.com","password":"securePassword123"}"""
        assertEquals(expected, result)
    }

    @Test
    fun `RefreshRequest serializes refresh_token with snake_case`() {
        val request = RefreshRequest(refreshToken = "my_refresh_token")
        val result = json.encodeToString(request)

        val expected = """{"refresh_token":"my_refresh_token"}"""
        assertEquals(expected, result)
    }

    @Test
    fun `ChangePasswordRequest serializes with snake_case keys`() {
        val request = ChangePasswordRequest(
            currentPassword = "oldPass123",
            newPassword = "newPass456",
        )
        val result = json.encodeToString(request)

        val expected = """{"current_password":"oldPass123","new_password":"newPass456"}"""
        assertEquals(expected, result)
    }

    @Test
    fun `ResetPasswordRequest serializes with email code and snake_case new_password`() {
        val request = ResetPasswordRequest(
            email = "user@test.com",
            code = "847291",
            newPassword = "newPass456",
        )
        val result = json.encodeToString(request)

        val expected = """{"email":"user@test.com","code":"847291","new_password":"newPass456"}"""
        assertEquals(expected, result)
    }

    @Test
    fun `UpdatePhoneRequest serializes phone_number with snake_case`() {
        val request = UpdatePhoneRequest(phoneNumber = "+12025551234")
        val result = json.encodeToString(request)

        val expected = """{"phone_number":"+12025551234"}"""
        assertEquals(expected, result)
    }

    @Test
    fun `UpdatePhoneRequest serializes null phone_number`() {
        val request = UpdatePhoneRequest(phoneNumber = null)
        val result = json.encodeToString(request)

        val expected = """{"phone_number":null}"""
        assertEquals(expected, result)
    }

    @Test
    fun `DeleteAccountRequest serializes to correct JSON`() {
        val request = DeleteAccountRequest(password = "myPassword")
        val result = json.encodeToString(request)

        val expected = """{"password":"myPassword"}"""
        assertEquals(expected, result)
    }

    @Test
    fun `RequestResetRequest serializes to correct JSON`() {
        val request = RequestResetRequest(email = "driver@example.com")
        val result = json.encodeToString(request)

        val expected = """{"email":"driver@example.com"}"""
        assertEquals(expected, result)
    }

    // endregion

    // region Deserialization tests (JSON → Kotlin)

    @Test
    fun `AuthResponse deserializes from snake_case JSON`() {
        val jsonString = """
            {
                "user_id": "abc-123",
                "access_token": "jwt_token_value",
                "refresh_token": "refresh_token_value"
            }
        """.trimIndent()

        val response = json.decodeFromString<AuthResponse>(jsonString)

        assertEquals("abc-123", response.userId)
        assertEquals("jwt_token_value", response.accessToken)
        assertEquals("refresh_token_value", response.refreshToken)
    }

    @Test
    fun `ProfileResponse deserializes with phone_number`() {
        val jsonString = """
            {
                "user_id": "abc-123",
                "email": "driver@example.com",
                "email_verified": true,
                "phone_number": "+12025551234",
                "created_at": "2026-02-09T10:00:00Z"
            }
        """.trimIndent()

        val response = json.decodeFromString<ProfileResponse>(jsonString)

        assertEquals("abc-123", response.userId)
        assertEquals("driver@example.com", response.email)
        assertTrue(response.emailVerified)
        assertEquals("+12025551234", response.phoneNumber)
        assertEquals("2026-02-09T10:00:00Z", response.createdAt)
    }

    @Test
    fun `ProfileResponse deserializes with null phone_number`() {
        val jsonString = """
            {
                "user_id": "abc-123",
                "email": "driver@example.com",
                "email_verified": false,
                "phone_number": null,
                "created_at": "2026-02-09T10:00:00Z"
            }
        """.trimIndent()

        val response = json.decodeFromString<ProfileResponse>(jsonString)

        assertNull(response.phoneNumber)
        assertFalse(response.emailVerified)
    }

    @Test
    fun `OkResponse deserializes correctly`() {
        val jsonString = """{"ok": true}"""

        val response = json.decodeFromString<OkResponse>(jsonString)

        assertTrue(response.ok)
    }

    // endregion
}
