package com.example.wearosapp.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.wear.compose.material.*
import androidx.wear.tooling.preview.devices.WearDevices
import java.util.Calendar


/**
 * This is the setting screen UI for creating a break reminder
 * Also manages the toggle between the time setting screen and break time list
 */
@Composable
fun BreakReminderScreen(
    initHour: Int = 8,
    initMin: Int = 0,
    timerViewModel: TimerViewModel = viewModel()
) {
    val context = LocalContext.current
    val reminders by timerViewModel.reminders.collectAsState()
    var showTimePicker by remember { mutableStateOf(false) }

    if (showTimePicker) {
        BreakReminderTimePicker(
            initHour = initHour,
            initMin = initMin,
            existingReminders = reminders,
            onSave = { hour, min, isAM, id ->
                timerViewModel.addReminder(hour, min, isAM, id)
                showTimePicker = false
            },
            onCancel = { showTimePicker = false }
        )
    } else {
        ReminderListScreen(
            reminders = reminders,
            onAddClick = { showTimePicker = true },
            onDeleteClick =  { id ->
                timerViewModel.deleteReminder(id)

                // This notifies the service to cancel the background timer
                val intent = android.content.Intent(context, com.example.wearosapp.service.BreakTimerService::class.java).apply {
                    action = "action_stop"
                    putExtra(com.example.wearosapp.service.BreakTimerService.ERID, id)
                }
                context.startService(intent)
            }
        )
    }
}

/**
 * Time selection interface for WearOS
 */
@Composable
fun BreakReminderTimePicker(
    initHour: Int = 8,
    initMin: Int = 0,
    existingReminders: List<BreakReminder>,
    onSave: (hour: Int, min: Int, isAM: Boolean, id: Int) -> Unit,
    onCancel: () -> Unit
) {

    var totalMinutes by remember { mutableStateOf(initHour * 60 + initMin) }

    // Derived states for UI display
    val displayHour = (totalMinutes / 60) % 12
    val displayHourAdjusted = if (displayHour == 0) 12 else displayHour
    val displayMinute = totalMinutes % 60
    val isAM = totalMinutes < 720
    val isDuplicate = existingReminders.any { it.id == totalMinutes }

    val context = LocalContext.current

    ScalingLazyColumn(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 32.dp)
    ) {
        item {
            Text(
                text = "Set Break",
                style = MaterialTheme.typography.title2,
                textAlign = TextAlign.Center
            )
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }

        /**
         * Contains the information to update the time
         */
        item {
            TimeStepperRow(
                displayHour = displayHourAdjusted,
                displayMinute = displayMinute,
                onLargeDecrement = { totalMinutes = (totalMinutes - 30 + 1440) % 1440 },
                onLargeIncrement = { totalMinutes = (totalMinutes + 30 + 1440) % 1440 },
                onSmallDecrement = { totalMinutes = (totalMinutes - 5 + 1440) % 1440 },
                onSmallIncrement = { totalMinutes = (totalMinutes + 5 + 1440) % 1440 },
                meridiemToggle = { totalMinutes = (totalMinutes + 720) % 1440 },
                isAM = isAM
            )
        }

        item { Spacer(modifier = Modifier.height(4.dp)) }

        /**
         * Save Button
         */
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button (
                    onClick = onCancel,
                    colors = ButtonDefaults.secondaryButtonColors(),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {

                        val reminderId = totalMinutes
                        val now = Calendar.getInstance()
                        val target = Calendar.getInstance().apply {
                            set(Calendar.HOUR_OF_DAY, totalMinutes / 60)
                            set(Calendar.MINUTE, totalMinutes % 60)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }

                        if (target.before(now)) {
                            target.add(Calendar.DAY_OF_YEAR, 1)
                        }

                        val duration = target.timeInMillis - now.timeInMillis

                        onSave(displayHourAdjusted, displayMinute, isAM, reminderId)

                        // Launch the foreground service to track the timer
                        val intent = android.content.Intent(
                            context,
                            com.example.wearosapp.service.BreakTimerService::class.java
                        ).apply {
                            putExtra("extra_duration_millis", duration)
                            putExtra(com.example.wearosapp.service.BreakTimerService.ERID, reminderId)
                        }
                        context.startService(intent)
                    },
                    modifier = Modifier.weight(1f),
                    enabled = !isDuplicate
                ) {
                    Text(if (isDuplicate) "Exists" else "Save")
                }
            }
        }
    }
}

/**
 * Row in break time setter used for changing the time of the break
 */
@Composable
fun TimeStepperRow(
    displayHour: Int,
    displayMinute: Int,
    onLargeDecrement: () -> Unit,
    onLargeIncrement: () -> Unit,
    onSmallDecrement: () -> Unit,
    onSmallIncrement: () -> Unit,
    meridiemToggle: () -> Unit,
    isAM: Boolean
) {

    val timeText = "%02d:%02d".format(displayHour, displayMinute)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier.fillMaxWidth()
        ) {

            // Large decrement (30 min)
            Button(
                onClick = onLargeDecrement,
                modifier = Modifier.size(30.dp),
                colors = ButtonDefaults.secondaryButtonColors()
            ) { Text("−") }

            // Small decrement (5 min)
            Button(
                onClick = onSmallDecrement,
                modifier = Modifier.size(25.dp),
                colors = ButtonDefaults.secondaryButtonColors()
            ) { Text("−") }

            // Toggles the meridiem. Starts as AM, switched to PM
            Button(
                onClick = meridiemToggle,
                modifier = Modifier.size(width = 48.dp, height = 36.dp),
                colors = ButtonDefaults.secondaryButtonColors()
            ) { Text(if (isAM) "AM" else "PM") }

            // Small increment (5 min)
            Button(
                onClick = onSmallIncrement,
                modifier = Modifier.size(25.dp),
                colors = ButtonDefaults.secondaryButtonColors()
            ) { Text("+") }

            // Large increment (30 min)
            Button(
                onClick = onLargeIncrement,
                modifier = Modifier.size(30.dp),
                colors = ButtonDefaults.secondaryButtonColors()
            ) { Text("+") }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Display that gets updated for when the break should go off.b
        Text(
            text = timeText,
            style = MaterialTheme.typography.display2,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Contains a scrollable list of currently active break reminders.
 */
@Composable
fun ReminderListScreen(
    reminders: List<BreakReminder>,
    onAddClick: () -> Unit,
    onDeleteClick: (Int) -> Unit
) {
    ScalingLazyColumn(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 32.dp)
    ) {
        item {
            Text(
                text = "Break Reminders",
                style = MaterialTheme.typography.title2,
                textAlign = TextAlign.Center
            )
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }

        if (reminders.isEmpty()) {
            item {
                Text(
                    text = "No reminders set",
                    style = MaterialTheme.typography.caption1,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            items(reminders.size) { i ->
                val reminder = reminders[i]
                ReminderItem(
                    reminder = reminder,
                    onDeleteClick = { onDeleteClick(reminder.id) }
                )
                Spacer(modifier = Modifier.height(4.dp))

            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }

        item {
            Button(
                onClick = onAddClick,
                modifier = Modifier.fillMaxWidth(0.8f)
            ) {
                Text("Add Reminder")
            }
        }
    }
}

@Composable
fun ReminderItem(
    reminder: BreakReminder,
    onDeleteClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
    ) {
        Text(
            text = reminder.toDisplayString(),
            style = MaterialTheme.typography.caption1
        )
        Button(
            onClick = onDeleteClick,
            modifier = Modifier.size(36.dp),
            colors = ButtonDefaults.secondaryButtonColors()
        ) {
            Text("✕")
        }
    }
}

@Preview(device = WearDevices.SMALL_ROUND, showSystemUi = true)
@Composable
fun BreakReminderPreview() {
    BreakReminderScreen()
}