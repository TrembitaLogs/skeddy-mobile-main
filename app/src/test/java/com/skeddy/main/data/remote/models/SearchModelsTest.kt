package com.skeddy.main.data.remote.models

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchModelsTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `SearchStatusResponse deserializes with all fields`() {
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
    fun `SearchStatusResponse deserializes with null last_ping_at`() {
        val jsonString = """
            {
                "is_active": false,
                "is_online": false,
                "last_ping_at": null
            }
        """.trimIndent()

        val response = json.decodeFromString<SearchStatusResponse>(jsonString)

        assertEquals(false, response.isActive)
        assertEquals(false, response.isOnline)
        assertNull(response.lastPingAt)
    }

    @Test
    fun `SearchStatusResponse deserializes force_update true`() {
        val jsonString = """
            {
                "is_active": true,
                "is_online": true,
                "last_ping_at": "2026-02-09T14:58:30Z",
                "force_update": true
            }
        """.trimIndent()

        val response = json.decodeFromString<SearchStatusResponse>(jsonString)

        assertTrue(response.forceUpdate)
    }

    @Test
    fun `SearchStatusResponse defaults forceUpdate to false when missing`() {
        val jsonString = """
            {
                "is_active": false,
                "is_online": false,
                "last_ping_at": null
            }
        """.trimIndent()

        val response = json.decodeFromString<SearchStatusResponse>(jsonString)

        assertFalse(response.forceUpdate)
    }

    @Test
    fun `SearchStatusResponse deserializes paired true`() {
        val jsonString = """
            {
                "is_active": true,
                "is_online": true,
                "last_ping_at": "2026-02-09T14:58:30Z",
                "paired": true
            }
        """.trimIndent()

        val response = json.decodeFromString<SearchStatusResponse>(jsonString)

        assertTrue(response.paired)
    }

    @Test
    fun `SearchStatusResponse defaults paired to false when missing`() {
        val jsonString = """
            {
                "is_active": false,
                "is_online": false,
                "last_ping_at": null
            }
        """.trimIndent()

        val response = json.decodeFromString<SearchStatusResponse>(jsonString)

        assertFalse(response.paired)
    }

    @Test
    fun `FcmRegisterRequest serializes with snake_case fcm_token`() {
        val request = FcmRegisterRequest(fcmToken = "firebase_token_string")
        val result = json.encodeToString(request)

        val expected = """{"fcm_token":"firebase_token_string"}"""
        assertEquals(expected, result)
    }
}
