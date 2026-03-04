package com.skeddy.main.ui.filters

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.DayOfWeek
import java.time.LocalTime

@RunWith(AndroidJUnit4::class)
class FiltersScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // region Helper

    private fun defaultState() = FiltersUiState()

    private fun setContent(
        uiState: FiltersUiState = defaultState(),
        onMinPriceChanged: (Int) -> Unit = {},
        onStartTimeChanged: (LocalTime) -> Unit = {},
        onWorkingTimeChanged: (Int) -> Unit = {},
        onDayToggled: (DayOfWeek) -> Unit = {},
        onSave: () -> Unit = {},
        onDismissError: () -> Unit = {},
    ) {
        composeTestRule.setContent {
            FiltersContent(
                uiState = uiState,
                onMinPriceChanged = onMinPriceChanged,
                onStartTimeChanged = onStartTimeChanged,
                onWorkingTimeChanged = onWorkingTimeChanged,
                onDayToggled = onDayToggled,
                onSave = onSave,
                onDismissError = onDismissError,
            )
        }
    }

    // endregion

    // region 1. Dropdown shows current min_price value

    @Test
    fun dropdown_showsCurrentMinPriceValue() {
        setContent(uiState = defaultState().copy(minPriceIndex = 0))

        composeTestRule.onNodeWithTag("filters_min_price_dropdown").assertIsDisplayed()
        composeTestRule.onNodeWithText("\$10").assertIsDisplayed()
    }

    @Test
    fun dropdown_showsDefaultMinPrice() {
        setContent()

        // Default is index 2 = $20
        composeTestRule.onNodeWithText("\$20").assertIsDisplayed()
    }

    @Test
    fun dropdown_callsOnMinPriceChanged_whenOptionSelected() {
        var selectedIndex = -1
        setContent(onMinPriceChanged = { selectedIndex = it })

        composeTestRule.onNodeWithTag("filters_min_price_dropdown").performClick()
        composeTestRule.onNodeWithTag("filters_price_option_5").performClick()

        assertEquals(5, selectedIndex)
    }

    // endregion

    // region 2. Time picker opens and saves selected time

    @Test
    fun timePicker_showsFormattedTime() {
        setContent(uiState = defaultState().copy(startTime = LocalTime.of(6, 30)))

        composeTestRule.onNodeWithTag("filters_start_time_field").assertIsDisplayed()
        composeTestRule.onNodeWithText("6:30 AM").assertIsDisplayed()
    }

    @Test
    fun timePicker_showsPmTime() {
        setContent(uiState = defaultState().copy(startTime = LocalTime.of(14, 0)))

        composeTestRule.onNodeWithText("2:00 PM").assertIsDisplayed()
    }

    @Test
    fun timePicker_showsMidnightAs12AM() {
        setContent(uiState = defaultState().copy(startTime = LocalTime.of(0, 0)))

        composeTestRule.onNodeWithText("12:00 AM").assertIsDisplayed()
    }

    @Test
    fun timePicker_showsNoonAs12PM() {
        setContent(uiState = defaultState().copy(startTime = LocalTime.of(12, 0)))

        composeTestRule.onNodeWithText("12:00 PM").assertIsDisplayed()
    }

    // endregion

    // region 3. Slider changes working_time from 1 to 24

    @Test
    fun slider_showsWorkingTimeLabel() {
        setContent(uiState = defaultState().copy(workingTime = 12))

        composeTestRule.onNodeWithTag("filters_working_time_label").assertIsDisplayed()
        composeTestRule.onNodeWithTag("filters_working_time_label")
            .assertTextContains("12", substring = true)
    }

    @Test
    fun slider_isDisplayed() {
        setContent()

        composeTestRule.onNodeWithTag("filters_working_time_slider").assertIsDisplayed()
    }

    // endregion

    // region 4. Day chips are toggleable and reflect state

    @Test
    fun dayChips_allDisplayed() {
        setContent()

        DayOfWeek.entries.forEach { day ->
            composeTestRule.onNodeWithTag("filters_day_${day.name}").assertIsDisplayed()
        }
    }

    @Test
    fun dayChips_reflectSelectedState() {
        val selectedDays = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
        setContent(uiState = defaultState().copy(workingDays = selectedDays))

        composeTestRule.onNodeWithTag("filters_day_MONDAY").assertIsSelected()
        composeTestRule.onNodeWithTag("filters_day_TUESDAY").assertIsNotSelected()
        composeTestRule.onNodeWithTag("filters_day_WEDNESDAY").assertIsSelected()
        composeTestRule.onNodeWithTag("filters_day_THURSDAY").assertIsNotSelected()
        composeTestRule.onNodeWithTag("filters_day_FRIDAY").assertIsSelected()
        composeTestRule.onNodeWithTag("filters_day_SATURDAY").assertIsNotSelected()
        composeTestRule.onNodeWithTag("filters_day_SUNDAY").assertIsNotSelected()
    }

    @Test
    fun dayChips_callsOnDayToggled_whenClicked() {
        var toggledDay: DayOfWeek? = null
        setContent(onDayToggled = { toggledDay = it })

        composeTestRule.onNodeWithTag("filters_day_SATURDAY").performClick()

        assertEquals(DayOfWeek.SATURDAY, toggledDay)
    }

    // endregion

    // region 5. Save button disabled when no day selected

    @Test
    fun saveButton_disabled_whenNoDaysSelected() {
        setContent(uiState = defaultState().copy(workingDays = emptySet()))

        composeTestRule.onNodeWithTag("filters_save_button").assertIsNotEnabled()
    }

    @Test
    fun saveButton_enabled_whenDaysSelected() {
        setContent(uiState = defaultState().copy(workingDays = setOf(DayOfWeek.MONDAY)))

        composeTestRule.onNodeWithTag("filters_save_button").assertIsEnabled()
    }

    @Test
    fun saveButton_callsOnSave_whenClicked() {
        var saved = false
        setContent(onSave = { saved = true })

        composeTestRule.onNodeWithTag("filters_save_button").performClick()

        assertTrue(saved)
    }

    // endregion

    // region 6. Save button disabled during saving (isSaving=true)

    @Test
    fun saveButton_disabled_whenSaving() {
        setContent(uiState = defaultState().copy(isSaving = true))

        composeTestRule.onNodeWithTag("filters_save_button").assertIsNotEnabled()
    }

    @Test
    fun savingIndicator_displayed_whenSaving() {
        setContent(uiState = defaultState().copy(isSaving = true))

        composeTestRule.onNodeWithTag("filters_saving_indicator").assertIsDisplayed()
    }

    // endregion

    // region 7. Loading indicator displayed when loading filters

    @Test
    fun loadingIndicator_displayed_whenLoading() {
        setContent(uiState = defaultState().copy(isLoading = true))

        composeTestRule.onNodeWithTag("filters_loading").assertIsDisplayed()
    }

    @Test
    fun content_hidden_whenLoading() {
        setContent(uiState = defaultState().copy(isLoading = true))

        composeTestRule.onNodeWithTag("filters_min_price_dropdown").assertDoesNotExist()
        composeTestRule.onNodeWithTag("filters_save_button").assertDoesNotExist()
    }

    @Test
    fun content_displayed_whenNotLoading() {
        setContent(uiState = defaultState().copy(isLoading = false))

        composeTestRule.onNodeWithTag("filters_min_price_dropdown").assertIsDisplayed()
        composeTestRule.onNodeWithTag("filters_save_button").assertIsDisplayed()
    }

    // endregion

    // region Error snackbar

    @Test
    fun errorSnackbar_displayed_whenErrorPresent() {
        setContent(
            uiState = defaultState().copy(errorResId = com.skeddy.main.R.string.error_network),
            onDismissError = {},
        )

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Network error", substring = true).assertIsDisplayed()
    }

    @Test
    fun errorSnackbar_callsDismissError() {
        var dismissed = false
        setContent(
            uiState = defaultState().copy(errorResId = com.skeddy.main.R.string.error_network),
            onDismissError = { dismissed = true },
        )

        composeTestRule.waitForIdle()
        composeTestRule.waitUntil(timeoutMillis = 5_000) { dismissed }
        assertTrue(dismissed)
    }

    // endregion
}
