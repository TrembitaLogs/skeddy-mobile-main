package com.skeddy.main.data.remote.models

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PairingModelsTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `PairingCodeResponse deserializes from snake_case JSON`() {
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
    fun `PairingStatusResponse deserializes when paired`() {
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
    fun `PairingStatusResponse deserializes when not paired with null device_id`() {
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
}
