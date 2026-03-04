package com.skeddy.main.ui.filters

import android.widget.Toast
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.skeddy.main.R
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun FiltersScreen(
    viewModel: FiltersViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.saveSuccessEvent.collect {
            Toast.makeText(context, R.string.filters_saved, Toast.LENGTH_LONG).show()
        }
    }

    FiltersContent(
        uiState = uiState,
        onMinPriceChanged = viewModel::updateMinPrice,
        onStartTimeChanged = viewModel::updateStartTime,
        onWorkingTimeChanged = viewModel::updateWorkingTime,
        onDayToggled = viewModel::toggleDay,
        onSave = viewModel::saveFilters,
        onDismissError = viewModel::clearError,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FiltersContent(
    uiState: FiltersUiState,
    onMinPriceChanged: (Int) -> Unit,
    onStartTimeChanged: (LocalTime) -> Unit,
    onWorkingTimeChanged: (Int) -> Unit,
    onDayToggled: (DayOfWeek) -> Unit,
    onSave: () -> Unit,
    onDismissError: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }

    val errorMessage = uiState.errorResId?.let { stringResource(it) }
    LaunchedEffect(uiState.errorResId) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(
                message = it,
                duration = SnackbarDuration.Short,
            )
            onDismissError()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("screen_filters"),
    ) {
        if (uiState.isLoading) {
            CircularProgressIndicator(
                modifier = Modifier
                    .align(Alignment.Center)
                    .testTag("filters_loading"),
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Minimum Ride Payout - Dropdown
                MinPriceDropdown(
                    selectedIndex = uiState.minPriceIndex,
                    onSelected = onMinPriceChanged,
                )

                // Start Time - Time Picker
                StartTimePicker(
                    time = uiState.startTime,
                    onTimeChanged = onStartTimeChanged,
                )

                // Working Time - Slider
                WorkingTimeSlider(
                    hours = uiState.workingTime,
                    onHoursChanged = onWorkingTimeChanged,
                )

                // Working Days - Filter Chips
                WorkingDaysSelector(
                    selectedDays = uiState.workingDays,
                    onDayToggled = onDayToggled,
                )

                // Save Button
                Button(
                    onClick = onSave,
                    enabled = uiState.workingDays.isNotEmpty() && !uiState.isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("filters_save_button"),
                ) {
                    if (uiState.isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.testTag("filters_saving_indicator"),
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Text(text = stringResource(R.string.filter_save))
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .testTag("filters_snackbar_host"),
        )
    }
}

// region Minimum Ride Payout Dropdown

private val PRICE_LABELS = listOf(
    "$10", "$15", "$20", "$25", "$30", "$35", "$40", "$45", "$50",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MinPriceDropdown(
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = Modifier.testTag("filters_min_price_dropdown"),
    ) {
        OutlinedTextField(
            value = PRICE_LABELS.getOrElse(selectedIndex) { PRICE_LABELS[DEFAULT_MIN_PRICE_INDEX] },
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.filter_min_price)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            PRICE_LABELS.forEachIndexed { index, label ->
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = {
                        onSelected(index)
                        expanded = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                    modifier = Modifier.testTag("filters_price_option_$index"),
                )
            }
        }
    }
}

// endregion

// region Start Time Picker

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StartTimePicker(
    time: LocalTime,
    onTimeChanged: (LocalTime) -> Unit,
) {
    var showDialog by rememberSaveable { mutableStateOf(false) }

    val displayText = remember(time) {
        val hour12 = when {
            time.hour == 0 -> 12
            time.hour > 12 -> time.hour - 12
            else -> time.hour
        }
        val amPm = if (time.hour < 12) "AM" else "PM"
        "%d:%02d %s".format(hour12, time.minute, amPm)
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    LaunchedEffect(isPressed) {
        if (isPressed) showDialog = true
    }

    OutlinedTextField(
        value = displayText,
        onValueChange = {},
        readOnly = true,
        label = { Text(stringResource(R.string.filter_start_time)) },
        interactionSource = interactionSource,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("filters_start_time_field"),
    )

    if (showDialog) {
        val timePickerState = rememberTimePickerState(
            initialHour = time.hour,
            initialMinute = time.minute,
            is24Hour = false,
        )

        TimePickerDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(stringResource(R.string.filter_start_time)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onTimeChanged(LocalTime.of(timePickerState.hour, timePickerState.minute))
                        showDialog = false
                    },
                    modifier = Modifier.testTag("filters_time_confirm"),
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDialog = false },
                    modifier = Modifier.testTag("filters_time_dismiss"),
                ) {
                    Text(stringResource(R.string.cancel))
                }
            },
        ) {
            TimePicker(state = timePickerState)
        }
    }
}

// endregion

// region Working Time Slider

@Composable
private fun WorkingTimeSlider(
    hours: Int,
    onHoursChanged: (Int) -> Unit,
) {
    Column {
        Text(
            text = stringResource(R.string.filter_working_time, hours),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.testTag("filters_working_time_label"),
        )
        Slider(
            value = hours.toFloat(),
            onValueChange = { onHoursChanged(it.toInt()) },
            valueRange = 1f..24f,
            steps = 22,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("filters_working_time_slider"),
        )
    }
}

// endregion

// region Working Days Selector

private val ORDERED_DAYS = listOf(
    DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
    DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY,
)

@Composable
private fun WorkingDaysSelector(
    selectedDays: Set<DayOfWeek>,
    onDayToggled: (DayOfWeek) -> Unit,
) {
    Column {
        Text(
            text = stringResource(R.string.filter_working_days),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.testTag("filters_working_days_label"),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            ORDERED_DAYS.forEach { day ->
                val shortName = day.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                FilterChip(
                    selected = day in selectedDays,
                    onClick = { onDayToggled(day) },
                    label = { Text(shortName, maxLines = 1) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("filters_day_${day.name}"),
                )
            }
        }
    }
}

// endregion

