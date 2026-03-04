package com.skeddy.main.data.remote.models

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Integration tests verifying that all API models work correctly
 * with the exact Json configuration used in NetworkModule.
 *
 * NetworkModule uses:
 *   Json {
 *       ignoreUnknownKeys = true
 *       coerceInputValues = true
 *       encodeDefaults = true
 *   }
 */
class NetworkModuleJsonIntegrationTest {

    // Must match NetworkModule.provideJson() exactly
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        encodeDefaults = true
    }

    // region Forward compatibility - ignoreUnknownKeys

    @Test
    fun `AuthResponse ignores unknown fields from server`() {
        val jsonString = """
            {
                "user_id": "abc-123",
                "access_token": "jwt_token",
                "refresh_token": "refresh_token",
                "some_new_field": "unexpected_value",
                "another_field": 42
            }
        """.trimIndent()

        val response = json.decodeFromString<AuthResponse>(jsonString)

        assertEquals("abc-123", response.userId)
        assertEquals("jwt_token", response.accessToken)
        assertEquals("refresh_token", response.refreshToken)
    }

    @Test
    fun `ProfileResponse ignores unknown fields from server`() {
        val jsonString = """
            {
                "user_id": "abc-123",
                "email": "driver@example.com",
                "email_verified": true,
                "phone_number": "+12025551234",
                "created_at": "2026-02-09T10:00:00Z",
                "is_verified": true,
                "subscription_tier": "premium"
            }
        """.trimIndent()

        val response = json.decodeFromString<ProfileResponse>(jsonString)

        assertEquals("abc-123", response.userId)
        assertEquals("driver@example.com", response.email)
        assertTrue(response.emailVerified)
    }

    @Test
    fun `SearchStatusResponse ignores unknown fields from server`() {
        val jsonString = """
            {
                "is_active": true,
                "is_online": true,
                "last_ping_at": "2026-02-09T14:58:30Z",
                "device_health": {"battery": 85}
            }
        """.trimIndent()

        val response = json.decodeFromString<SearchStatusResponse>(jsonString)

        assertTrue(response.isActive)
        assertTrue(response.isOnline)
    }

    @Test
    fun `FiltersResponse ignores unknown fields from server`() {
        val jsonString = """
            {
                "min_price": 20.0,
                "start_time": "06:30",
                "working_time": 24,
                "working_days": ["MON", "TUE"],
                "max_distance": 50
            }
        """.trimIndent()

        val response = json.decodeFromString<FiltersResponse>(jsonString)

        assertEquals(20.0, response.minPrice, 0.001)
        assertEquals(2, response.workingDays.size)
    }

    @Test
    fun `RidesResponse ignores unknown fields in nested objects`() {
        val jsonString = """
            {
                "events": [
                    {
                        "id": "ride-1",
                        "event_type": "ACCEPTED",
                        "ride_data": {
                            "price": 25.50,
                            "pickup_time": "Tomorrow 6:05AM",
                            "pickup_location": "Maida Ter",
                            "dropoff_location": "East Rd",
                            "duration": "9 min",
                            "distance": "3.6 mi",
                            "rider_name": "Kathleen",
                            "surge_multiplier": 1.5
                        },
                        "created_at": "2026-02-09T14:30:00Z",
                        "processed": true
                    }
                ],
                "total": 1,
                "limit": 50,
                "offset": 0,
                "has_more": false
            }
        """.trimIndent()

        val response = json.decodeFromString<RidesResponse>(jsonString)

        assertEquals(1, response.events.size)
        assertEquals(25.50, response.events[0].rideData.price, 0.001)
    }

    @Test
    fun `PairingCodeResponse ignores unknown fields from server`() {
        val jsonString = """
            {
                "code": "482917",
                "expires_at": "2026-02-09T15:05:00Z",
                "ttl_seconds": 300
            }
        """.trimIndent()

        val response = json.decodeFromString<PairingCodeResponse>(jsonString)

        assertEquals("482917", response.code)
        assertEquals("2026-02-09T15:05:00Z", response.expiresAt)
    }

    @Test
    fun `PairingStatusResponse ignores unknown fields from server`() {
        val jsonString = """
            {
                "paired": true,
                "device_id": "android_device_123",
                "paired_at": "2026-02-09T10:00:00Z"
            }
        """.trimIndent()

        val response = json.decodeFromString<PairingStatusResponse>(jsonString)

        assertTrue(response.paired)
        assertEquals("android_device_123", response.deviceId)
    }

    @Test
    fun `OkResponse ignores unknown fields from server`() {
        val jsonString = """{"ok": true, "request_id": "req-abc-123"}"""

        val response = json.decodeFromString<OkResponse>(jsonString)

        assertTrue(response.ok)
    }

    // endregion

    // region Round-trip serialization (serialize -> deserialize -> equals)

    @Test
    fun `LoginRequest round-trips through serialization`() {
        val original = LoginRequest(email = "test@example.com", password = "pass123")
        val jsonString = json.encodeToString(original)
        val restored = json.decodeFromString<LoginRequest>(jsonString)

        assertEquals(original, restored)
    }

    @Test
    fun `RegisterRequest round-trips through serialization`() {
        val original = RegisterRequest(email = "test@example.com", password = "pass123")
        val jsonString = json.encodeToString(original)
        val restored = json.decodeFromString<RegisterRequest>(jsonString)

        assertEquals(original, restored)
    }

    @Test
    fun `RefreshRequest round-trips through serialization`() {
        val original = RefreshRequest(refreshToken = "my_refresh_token")
        val jsonString = json.encodeToString(original)
        val restored = json.decodeFromString<RefreshRequest>(jsonString)

        assertEquals(original, restored)
    }

    @Test
    fun `ChangePasswordRequest round-trips through serialization`() {
        val original = ChangePasswordRequest(
            currentPassword = "oldPass",
            newPassword = "newPass",
        )
        val jsonString = json.encodeToString(original)
        val restored = json.decodeFromString<ChangePasswordRequest>(jsonString)

        assertEquals(original, restored)
    }

    @Test
    fun `ResetPasswordRequest round-trips through serialization`() {
        val original = ResetPasswordRequest(email = "user@test.com", code = "847291", newPassword = "newPass")
        val jsonString = json.encodeToString(original)
        val restored = json.decodeFromString<ResetPasswordRequest>(jsonString)

        assertEquals(original, restored)
    }

    @Test
    fun `RequestResetRequest round-trips through serialization`() {
        val original = RequestResetRequest(email = "test@example.com")
        val jsonString = json.encodeToString(original)
        val restored = json.decodeFromString<RequestResetRequest>(jsonString)

        assertEquals(original, restored)
    }

    @Test
    fun `DeleteAccountRequest round-trips through serialization`() {
        val original = DeleteAccountRequest(password = "myPassword")
        val jsonString = json.encodeToString(original)
        val restored = json.decodeFromString<DeleteAccountRequest>(jsonString)

        assertEquals(original, restored)
    }

    @Test
    fun `UpdatePhoneRequest with value round-trips through serialization`() {
        val original = UpdatePhoneRequest(phoneNumber = "+12025551234")
        val jsonString = json.encodeToString(original)
        val restored = json.decodeFromString<UpdatePhoneRequest>(jsonString)

        assertEquals(original, restored)
    }

    @Test
    fun `UpdatePhoneRequest with null round-trips through serialization`() {
        val original = UpdatePhoneRequest(phoneNumber = null)
        val jsonString = json.encodeToString(original)
        val restored = json.decodeFromString<UpdatePhoneRequest>(jsonString)

        assertEquals(original, restored)
        assertNull(restored.phoneNumber)
    }

    @Test
    fun `UpdateFiltersRequest round-trips through serialization`() {
        val original = UpdateFiltersRequest(
            minPrice = 25.0,
            startTime = "07:00",
            workingTime = 12,
            workingDays = listOf("MON", "TUE", "WED", "THU", "FRI"),
        )
        val jsonString = json.encodeToString(original)
        val restored = json.decodeFromString<UpdateFiltersRequest>(jsonString)

        assertEquals(original, restored)
    }

    @Test
    fun `FcmRegisterRequest round-trips through serialization`() {
        val original = FcmRegisterRequest(fcmToken = "firebase_token_abc")
        val jsonString = json.encodeToString(original)
        val restored = json.decodeFromString<FcmRegisterRequest>(jsonString)

        assertEquals(original, restored)
    }

    // endregion

    // region API Contract JSON format compliance

    @Test
    fun `AuthResponse deserializes exact API contract format`() {
        // Exact JSON from API contract: POST /auth/register, POST /auth/login
        val jsonString = """
            {
                "user_id": "uuid",
                "access_token": "jwt_token",
                "refresh_token": "refresh_token"
            }
        """.trimIndent()

        val response = json.decodeFromString<AuthResponse>(jsonString)

        assertEquals("uuid", response.userId)
        assertEquals("jwt_token", response.accessToken)
        assertEquals("refresh_token", response.refreshToken)
    }

    @Test
    fun `OkResponse deserializes exact API contract format`() {
        // Exact JSON from API contract: POST /auth/logout, etc.
        val jsonString = """{"ok": true}"""

        val response = json.decodeFromString<OkResponse>(jsonString)

        assertTrue(response.ok)
    }

    @Test
    fun `ProfileResponse deserializes exact API contract format`() {
        // Exact JSON from API contract: GET /auth/me
        val jsonString = """
            {
                "user_id": "uuid",
                "email": "driver@example.com",
                "email_verified": true,
                "phone_number": "+12025551234",
                "created_at": "2026-02-09T10:00:00Z"
            }
        """.trimIndent()

        val response = json.decodeFromString<ProfileResponse>(jsonString)

        assertEquals("uuid", response.userId)
        assertEquals("driver@example.com", response.email)
        assertTrue(response.emailVerified)
        assertEquals("+12025551234", response.phoneNumber)
        assertEquals("2026-02-09T10:00:00Z", response.createdAt)
    }

    @Test
    fun `PairingCodeResponse deserializes exact API contract format`() {
        // Exact JSON from API contract: POST /pairing/generate
        val jsonString = """
            {
                "code": "482917",
                "expires_at": "2026-02-09T15:05:00Z"
            }
        """.trimIndent()

        val response = json.decodeFromString<PairingCodeResponse>(jsonString)

        assertEquals("482917", response.code)
        assertEquals("2026-02-09T15:05:00Z", response.expiresAt)
    }

    @Test
    fun `PairingStatusResponse deserializes exact API contract format - paired`() {
        // Exact JSON from API contract: GET /pairing/status (paired)
        val jsonString = """
            {
                "paired": true,
                "device_id": "android_device_unique_id"
            }
        """.trimIndent()

        val response = json.decodeFromString<PairingStatusResponse>(jsonString)

        assertTrue(response.paired)
        assertEquals("android_device_unique_id", response.deviceId)
    }

    @Test
    fun `PairingStatusResponse deserializes exact API contract format - not paired`() {
        // Exact JSON from API contract: GET /pairing/status (not paired)
        val jsonString = """
            {
                "paired": false,
                "device_id": null
            }
        """.trimIndent()

        val response = json.decodeFromString<PairingStatusResponse>(jsonString)

        assertEquals(false, response.paired)
        assertNull(response.deviceId)
    }

    @Test
    fun `FiltersResponse deserializes exact API contract format`() {
        // Exact JSON from API contract: GET /filters
        val jsonString = """
            {
                "min_price": 20.0,
                "start_time": "06:30",
                "working_time": 24,
                "working_days": ["MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN"]
            }
        """.trimIndent()

        val response = json.decodeFromString<FiltersResponse>(jsonString)

        assertEquals(20.0, response.minPrice, 0.001)
        assertEquals("06:30", response.startTime)
        assertEquals(24, response.workingTime)
        assertEquals(7, response.workingDays.size)
    }

    @Test
    fun `SearchStatusResponse deserializes exact API contract format`() {
        // Exact JSON from API contract: GET /search/status
        val jsonString = """
            {
                "is_active": true,
                "is_online": true,
                "last_ping_at": "2026-02-09T14:58:30Z"
            }
        """.trimIndent()

        val response = json.decodeFromString<SearchStatusResponse>(jsonString)

        assertTrue(response.isActive)
        assertTrue(response.isOnline)
        assertEquals("2026-02-09T14:58:30Z", response.lastPingAt)
    }

    @Test
    fun `RidesResponse deserializes exact API contract format`() {
        // Exact JSON from API contract: GET /rides/events
        val jsonString = """
            {
                "events": [
                    {
                        "id": "uuid",
                        "event_type": "ACCEPTED",
                        "ride_data": {
                            "price": 25.50,
                            "pickup_time": "Tomorrow · 6:05AM",
                            "pickup_location": "Maida Ter & Maida Way",
                            "dropoff_location": "East Rd & Leonardville Rd",
                            "duration": "9 min",
                            "distance": "3.6 mi",
                            "rider_name": "Kathleen"
                        },
                        "created_at": "2026-02-09T14:30:00Z"
                    }
                ],
                "total": 127,
                "limit": 50,
                "offset": 0
            }
        """.trimIndent()

        val response = json.decodeFromString<RidesResponse>(jsonString)

        assertEquals(1, response.events.size)
        val event = response.events[0]
        assertEquals("uuid", event.id)
        assertEquals("ACCEPTED", event.eventType)
        assertEquals(25.50, event.rideData.price, 0.001)
        assertEquals("Tomorrow · 6:05AM", event.rideData.pickupTime)
        assertEquals("Maida Ter & Maida Way", event.rideData.pickupLocation)
        assertEquals("East Rd & Leonardville Rd", event.rideData.dropoffLocation)
        assertEquals("9 min", event.rideData.duration)
        assertEquals("3.6 mi", event.rideData.distance)
        assertEquals("Kathleen", event.rideData.riderName)
        assertEquals("2026-02-09T14:30:00Z", event.createdAt)
        assertEquals(127, response.total)
        assertEquals(50, response.limit)
        assertEquals(0, response.offset)
    }

    // endregion
}
