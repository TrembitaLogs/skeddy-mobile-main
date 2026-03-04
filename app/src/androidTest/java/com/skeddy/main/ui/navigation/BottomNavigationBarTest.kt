package com.skeddy.main.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.testing.TestNavHostController
import androidx.test.platform.app.InstrumentationRegistry
import com.skeddy.main.HiltTestActivity
import com.skeddy.main.data.remote.LogoutEventManager
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test

@HiltAndroidTest
class BottomNavigationBarTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeTestRule = createAndroidComposeRule<HiltTestActivity>()

    private lateinit var navController: TestNavHostController

    private fun setupWithNavigation() {
        composeTestRule.setContent {
            navController = TestNavHostController(
                InstrumentationRegistry.getInstrumentation().targetContext
            ).apply {
                navigatorProvider.addNavigator(ComposeNavigator())
            }
            Scaffold(
                bottomBar = { BottomNavigationBar(navController = navController) }
            ) { innerPadding ->
                Box(modifier = Modifier.padding(innerPadding)) {
                    AppNavigation(
                        navController = navController,
                        isLoggedIn = true,
                        logoutEventManager = LogoutEventManager()
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
    }

    // Display tests

    @Test
    fun displaysAllFourTabs() {
        setupWithNavigation()
        composeTestRule.onNodeWithTag("nav_tab_dashboard").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_tab_events").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_tab_filters").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_tab_settings").assertIsDisplayed()
    }

    // Default selected state

    @Test
    fun dashboardTabIsSelectedByDefault() {
        setupWithNavigation()
        composeTestRule.onNodeWithTag("nav_tab_dashboard").assertIsSelected()
    }

    @Test
    fun otherTabsAreNotSelectedByDefault() {
        setupWithNavigation()
        composeTestRule.onNodeWithTag("nav_tab_events").assertIsNotSelected()
        composeTestRule.onNodeWithTag("nav_tab_filters").assertIsNotSelected()
        composeTestRule.onNodeWithTag("nav_tab_settings").assertIsNotSelected()
    }

    // Click navigation tests

    @Test
    fun clickEventsTab_navigatesToEventsScreen() {
        setupWithNavigation()
        composeTestRule.onNodeWithTag("nav_tab_events").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("screen_events").assertIsDisplayed()
    }

    @Test
    fun clickFiltersTab_navigatesToFiltersScreen() {
        setupWithNavigation()
        composeTestRule.onNodeWithTag("nav_tab_filters").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("screen_filters").assertIsDisplayed()
    }

    @Test
    fun clickSettingsTab_navigatesToSettingsScreen() {
        setupWithNavigation()
        composeTestRule.onNodeWithTag("nav_tab_settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("screen_settings").assertIsDisplayed()
    }

    @Test
    fun clickDashboardTab_afterNavigatingAway_returnsToDashboard() {
        setupWithNavigation()
        composeTestRule.onNodeWithTag("nav_tab_events").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_tab_dashboard").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("screen_dashboard").assertIsDisplayed()
    }

    // Active tab highlight tests

    @Test
    fun clickEventsTab_eventsTabBecomesSelected() {
        setupWithNavigation()
        composeTestRule.onNodeWithTag("nav_tab_events").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_tab_events").assertIsSelected()
        composeTestRule.onNodeWithTag("nav_tab_dashboard").assertIsNotSelected()
    }

    @Test
    fun clickFiltersTab_filtersTabBecomesSelected() {
        setupWithNavigation()
        composeTestRule.onNodeWithTag("nav_tab_filters").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_tab_filters").assertIsSelected()
        composeTestRule.onNodeWithTag("nav_tab_dashboard").assertIsNotSelected()
    }

    @Test
    fun clickSettingsTab_settingsTabBecomesSelected() {
        setupWithNavigation()
        composeTestRule.onNodeWithTag("nav_tab_settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_tab_settings").assertIsSelected()
        composeTestRule.onNodeWithTag("nav_tab_dashboard").assertIsNotSelected()
    }
}
