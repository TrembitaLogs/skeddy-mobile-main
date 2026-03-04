package com.skeddy.main.data.remote.models

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class FilterModelsTest {

    private val json = Json { ignoreUnknownKeys = true }

    // region Deserialization tests

    @Test
    fun `FiltersResponse deserializes with all working days`() {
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
        assertEquals(listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN"), response.workingDays)
    }

    @Test
    fun `FiltersResponse deserializes with weekdays only`() {
        val jsonString = """
            {
                "min_price": 50.0,
                "start_time": "07:00",
                "working_time": 12,
                "working_days": ["MON", "TUE", "WED", "THU", "FRI"]
            }
        """.trimIndent()

        val response = json.decodeFromString<FiltersResponse>(jsonString)

        assertEquals(50.0, response.minPrice, 0.001)
        assertEquals("07:00", response.startTime)
        assertEquals(12, response.workingTime)
        assertEquals(5, response.workingDays.size)
        assertEquals(listOf("MON", "TUE", "WED", "THU", "FRI"), response.workingDays)
    }

    @Test
    fun `FiltersResponse deserializes with single working day`() {
        val jsonString = """
            {
                "min_price": 100.0,
                "start_time": "14:00",
                "working_time": 8,
                "working_days": ["SAT"]
            }
        """.trimIndent()

        val response = json.decodeFromString<FiltersResponse>(jsonString)

        assertEquals(100.0, response.minPrice, 0.001)
        assertEquals(1, response.workingDays.size)
        assertEquals("SAT", response.workingDays[0])
    }

    // endregion

    // region Serialization tests

    @Test
    fun `UpdateFiltersRequest serializes with snake_case keys`() {
        val request = UpdateFiltersRequest(
            minPrice = 25.0,
            startTime = "07:00",
            workingTime = 12,
            workingDays = listOf("MON", "TUE", "WED", "THU", "FRI"),
        )
        val result = json.encodeToString(request)

        val expected = """{"min_price":25.0,"start_time":"07:00","working_time":12,"working_days":["MON","TUE","WED","THU","FRI"]}"""
        assertEquals(expected, result)
    }

    // endregion
}
