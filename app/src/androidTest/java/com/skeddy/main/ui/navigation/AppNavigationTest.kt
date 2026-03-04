package com.skeddy.main.ui.navigation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.testing.TestNavHostController
import androidx.navigation.toRoute
import androidx.test.platform.app.InstrumentationRegistry
import com.skeddy.main.HiltTestActivity
import com.skeddy.main.data.remote.LogoutEventManager
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@HiltAndroidTest
class AppNavigationTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeTestRule = createAndroidComposeRule<HiltTestActivity>()

    private lateinit var navController: TestNavHostController

    private fun setupNavigation(isLoggedIn: Boolean) {
        composeTestRule.setContent {
            navController = TestNavHostController(
                InstrumentationRegistry.getInstrumentation().targetContext
            ).apply {
                navigatorProvider.addNavigator(ComposeNavigator())
            }
            AppNavigation(
                navController = navController,
                isLoggedIn = isLoggedIn,
                logoutEventManager = LogoutEventManager()
            )
        }
        composeTestRule.waitForIdle()
    }

    // Start destination tests

    @Test
    fun startDestination_whenNotLoggedIn_showsLoginScreen() {
        setupNavigation(isLoggedIn = false)
        composeTestRule.onNodeWithTag("screen_login").assertIsDisplayed()
    }

    @Test
    fun startDestination_whenLoggedIn_showsDashboardScreen() {
        setupNavigation(isLoggedIn = true)
        composeTestRule.onNodeWithTag("screen_dashboard").assertIsDisplayed()
    }

    // Forward navigation tests

    @Test
    fun navigation_toRegisterScreen() {
        setupNavigation(isLoggedIn = false)
        composeTestRule.runOnUiThread { navController.navigate(Register) }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("screen_register").assertIsDisplayed()
    }

    @Test
    fun navigation_toForgotPasswordScreen() {
        setupNavigation(isLoggedIn = false)
        composeTestRule.runOnUiThread { navController.navigate(ForgotPassword) }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("screen_forgot_password").assertIsDisplayed()
    }

    @Test
    fun navigation_toResetCodeScreen() {
        setupNavigation(isLoggedIn = false)
        composeTestRule.runOnUiThread {
            navController.navigate(ResetCode(email = "user@test.com"))
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("screen_reset_code").assertIsDisplayed()

        val route = navController.currentBackStackEntry?.toRoute<ResetCode>()
        assertEquals("user@test.com", route?.email)
    }

    @Test
    fun navigation_toResetPasswordScreen() {
        setupNavigation(isLoggedIn = false)
        composeTestRule.runOnUiThread {
            navController.navigate(ResetPassword(email = "user@test.com", code = "847291"))
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("screen_reset_password").assertIsDisplayed()

        val route = navController.currentBackStackEntry?.toRoute<ResetPassword>()
        assertEquals("user@test.com", route?.email)
        assertEquals("847291", route?.code)
    }

    @Test
    fun navigation_toVerifyEmailScreen() {
        setupNavigation(isLoggedIn = false)
        composeTestRule.runOnUiThread {
            navController.navigate(VerifyEmail(email = "user@test.com"))
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("screen_verify_email").assertIsDisplayed()

        val route = navController.currentBackStackEntry?.toRoute<VerifyEmail>()
        assertEquals("user@test.com", route?.email)
    }

    @Test
    fun navigation_toEventsScreen() {
        setupNavigation(isLoggedIn = true)
        composeTestRule.runOnUiThread { navController.navigate(Events) }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("screen_events").assertIsDisplayed()
    }

    @Test
    fun navigation_toFiltersScreen() {
        setupNavigation(isLoggedIn = true)
        composeTestRule.runOnUiThread { navController.navigate(Filters) }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("screen_filters").assertIsDisplayed()
    }

    @Test
    fun navigation_toSettingsScreen() {
        setupNavigation(isLoggedIn = true)
        composeTestRule.runOnUiThread { navController.navigate(Settings) }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("screen_settings").assertIsDisplayed()
    }

    // Pairing navigation tests

    @Test
    fun navigation_toPairingScreen() {
        setupNavigation(isLoggedIn = true)
        composeTestRule.runOnUiThread { navController.navigate(Pairing) }
        composeTestRule.waitForIdle()
        // Pairing route is reachable (placeholder — no screen_pairing tag yet)
        composeTestRule.onNodeWithTag("screen_dashboard").assertDoesNotExist()
    }

    @Test
    fun backNavigation_fromPairing_returnsToDashboard() {
        setupNavigation(isLoggedIn = true)
        composeTestRule.runOnUiThread { navController.navigate(Pairing) }
        composeTestRule.waitForIdle()

        composeTestRule.runOnUiThread { navController.popBackStack() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("screen_dashboard").assertIsDisplayed()
    }

    // Back navigation tests

    @Test
    fun backNavigation_fromRegister_returnsToLogin() {
        setupNavigation(isLoggedIn = false)
        composeTestRule.runOnUiThread { navController.navigate(Register) }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("screen_register").assertIsDisplayed()

        composeTestRule.runOnUiThread { navController.popBackStack() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("screen_login").assertIsDisplayed()
    }

    @Test
    fun backNavigation_fromResetCode_returnsToPreviousScreen() {
        setupNavigation(isLoggedIn = false)
        composeTestRule.runOnUiThread { navController.navigate(ForgotPassword) }
        composeTestRule.waitForIdle()
        composeTestRule.runOnUiThread {
            navController.navigate(ResetCode(email = "user@test.com"))
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("screen_reset_code").assertIsDisplayed()

        composeTestRule.runOnUiThread { navController.popBackStack() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("screen_forgot_password").assertIsDisplayed()
    }

    @Test
    fun backNavigation_fromEvents_returnsToDashboard() {
        setupNavigation(isLoggedIn = true)
        composeTestRule.runOnUiThread { navController.navigate(Events) }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("screen_events").assertIsDisplayed()

        composeTestRule.runOnUiThread { navController.popBackStack() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("screen_dashboard").assertIsDisplayed()
    }
}
