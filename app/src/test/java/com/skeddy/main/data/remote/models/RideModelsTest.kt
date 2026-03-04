package com.skeddy.main.data.remote.models

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class RideModelsTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `RidesResponse deserializes with pagination fields`() {
        val jsonString = """
            {
                "events": [
                    {
                        "id": "ride-uuid-1",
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
        assertEquals(127, response.total)
        assertEquals(50, response.limit)
        assertEquals(0, response.offset)
    }

    @Test
    fun `RideEvent deserializes with nested ride_data`() {
        val jsonString = """
            {
                "id": "ride-uuid-1",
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
        """.trimIndent()

        val event = json.decodeFromString<RideEvent>(jsonString)

        assertEquals("ride-uuid-1", event.id)
        assertEquals("ACCEPTED", event.eventType)
        assertEquals("2026-02-09T14:30:00Z", event.createdAt)
        assertEquals(25.50, event.rideData.price, 0.001)
        assertEquals("Tomorrow · 6:05AM", event.rideData.pickupTime)
        assertEquals("Maida Ter & Maida Way", event.rideData.pickupLocation)
        assertEquals("East Rd & Leonardville Rd", event.rideData.dropoffLocation)
        assertEquals("9 min", event.rideData.duration)
        assertEquals("3.6 mi", event.rideData.distance)
        assertEquals("Kathleen", event.rideData.riderName)
    }

    @Test
    fun `RidesResponse deserializes empty events list`() {
        val jsonString = """
            {
                "events": [],
                "total": 0,
                "limit": 50,
                "offset": 0
            }
        """.trimIndent()

        val response = json.decodeFromString<RidesResponse>(jsonString)

        assertEquals(0, response.events.size)
        assertEquals(0, response.total)
    }

    @Test
    fun `RidesResponse deserializes with offset for pagination`() {
        val jsonString = """
            {
                "events": [
                    {
                        "id": "ride-uuid-51",
                        "event_type": "ACCEPTED",
                        "ride_data": {
                            "price": 30.00,
                            "pickup_time": "Today · 2:00PM",
                            "pickup_location": "Main St",
                            "dropoff_location": "Oak Ave",
                            "duration": "15 min",
                            "distance": "5.2 mi",
                            "rider_name": "John"
                        },
                        "created_at": "2026-02-09T10:00:00Z"
                    }
                ],
                "total": 127,
                "limit": 50,
                "offset": 50
            }
        """.trimIndent()

        val response = json.decodeFromString<RidesResponse>(jsonString)

        assertEquals(1, response.events.size)
        assertEquals(127, response.total)
        assertEquals(50, response.limit)
        assertEquals(50, response.offset)
    }
}
