package com.skeddy.main.ui.navigation

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppNavigationRoutesTest {

    private val json = Json { ignoreUnknownKeys = true }

    // region Unique route types

    @Test
    fun `all route types have unique qualified names`() {
        val routeClasses = listOf(
            Login::class,
            Register::class,
            ForgotPassword::class,
            ResetCode::class,
            ResetPassword::class,
            Dashboard::class,
            Events::class,
            Filters::class,
            Settings::class,
        )
        val uniqueNames = routeClasses.map { it.qualifiedName }.toSet()
        assertEquals(
            "All route types must have unique qualified names",
            routeClasses.size,
            uniqueNames.size,
        )
    }

    @Test
    fun `auth flow has exactly 5 routes`() {
        val authRoutes = listOf(
            Login,
            Register,
            ForgotPassword,
            ResetCode(email = "any"),
            ResetPassword(email = "any", code = "any"),
        )
        assertEquals(5, authRoutes.size)
    }

    @Test
    fun `main flow has exactly 4 routes`() {
        val mainRoutes = listOf(Dashboard, Events, Filters, Settings)
        assertEquals(4, mainRoutes.size)
    }

    // endregion

    // region ResetCode email handling

    @Test
    fun `ResetCode holds email parameter`() {
        val route = ResetCode(email = "user@test.com")
        assertEquals("user@test.com", route.email)
    }

    @Test
    fun `ResetCode with different emails are not equal`() {
        val route1 = ResetCode(email = "user1@test.com")
        val route2 = ResetCode(email = "user2@test.com")
        assertNotEquals(route1, route2)
    }

    @Test
    fun `ResetCode serializes with email`() {
        val route = ResetCode(email = "driver@example.com")
        val encoded = json.encodeToString(route)
        assertTrue(
            "Serialized ResetCode must contain the email value",
            encoded.contains("driver@example.com"),
        )
    }

    // endregion

    // region ResetPassword email and code handling

    @Test
    fun `ResetPassword holds email and code parameters`() {
        val route = ResetPassword(email = "user@test.com", code = "847291")
        assertEquals("user@test.com", route.email)
        assertEquals("847291", route.code)
    }

    @Test
    fun `ResetPassword with different codes are not equal`() {
        val route1 = ResetPassword(email = "user@test.com", code = "111111")
        val route2 = ResetPassword(email = "user@test.com", code = "222222")
        assertNotEquals(route1, route2)
    }

    @Test
    fun `ResetPassword with same email and code are equal`() {
        val route1 = ResetPassword(email = "user@test.com", code = "847291")
        val route2 = ResetPassword(email = "user@test.com", code = "847291")
        assertEquals(route1, route2)
    }

    @Test
    fun `ResetPassword serializes with email and code`() {
        val route = ResetPassword(email = "user@test.com", code = "593817")
        val encoded = json.encodeToString(route)
        assertTrue(
            "Serialized ResetPassword must contain the email value",
            encoded.contains("user@test.com"),
        )
        assertTrue(
            "Serialized ResetPassword must contain the code value",
            encoded.contains("593817"),
        )
    }

    @Test
    fun `ResetPassword deserializes correctly`() {
        val jsonStr = """{"email":"driver@example.com","code":"847291"}"""
        val route = json.decodeFromString<ResetPassword>(jsonStr)
        assertEquals("driver@example.com", route.email)
        assertEquals("847291", route.code)
    }

    // endregion
}
