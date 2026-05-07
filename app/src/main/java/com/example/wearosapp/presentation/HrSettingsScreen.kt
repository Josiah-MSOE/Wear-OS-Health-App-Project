package com.example.wearosapp.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material.*
import androidx.wear.compose.material.dialog.Dialog
import androidx.wear.tooling.preview.devices.WearDevices
import kotlinx.coroutines.delay
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn

/**
 * This is the setting screen interface for creating heart rate thresholds
 */
@Composable
fun HrSettingsScreen(
    initialMin: Int = 60,
    initialMax: Int = 150,
    onSave: (min: Int, max: Int) -> Unit = { _, _ -> } //Saved thresholds are put in here
) {
    var minHr by remember { mutableIntStateOf(initialMin) }
    var maxHr by remember { mutableIntStateOf(initialMax) }
    var showConfirm by remember { mutableStateOf(false) }
    var showErrorDialog by remember { mutableStateOf(false) }
    val errorMessage = validateHrZone(minHr, maxHr)

    val isOutOfBounds = minHr < 60 || minHr > 150 || maxHr < 60 || maxHr > 150  // adjusted (below as well) to 150 to allow for a wider range of Threshold!

    ScalingLazyColumn(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 32.dp)
    ) {
        item {
            Text(
                text = "HR Alert Zones",
                style = MaterialTheme.typography.title2,
                textAlign = TextAlign.Center
            )
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }

        item {
            HrStepperRow(
                label = "Min BPM",
                value = minHr,
                onDecrement = { if (minHr > 30) minHr-- },
                onIncrement = { if (minHr < 250) minHr++ }
            )
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }

        item {
            HrStepperRow(
                label = "Max BPM",
                value = maxHr,
                onDecrement = { if (maxHr > 30) maxHr-- },
                onIncrement = { if (maxHr < 250) maxHr++ }
            )
        }

        if (errorMessage != null) {
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.caption2,
                    color = MaterialTheme.colors.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }

        item { Spacer(modifier = Modifier.height(10.dp)) }

        item {
            Button(
                onClick = {
                    if (errorMessage == null && !isOutOfBounds) {
                        onSave(minHr, maxHr)
                        showConfirm = true
                    } else {
                        showErrorDialog = true
                    }
                },
                enabled = errorMessage == null,
                modifier = Modifier.fillMaxWidth(0.8f)
            ) {
                Text("Save")
            }
        }
    }

    Dialog(
        showDialog = showErrorDialog,
        onDismissRequest = { showErrorDialog = false }
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Cannot Save",
                style = MaterialTheme.typography.title1,
                color = MaterialTheme.colors.error,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Values must be between 60 and 150 BPM.",
                style = MaterialTheme.typography.caption1,
                textAlign = TextAlign.Center
            )

            LaunchedEffect(Unit) {
                delay(2000)
                showErrorDialog = false
            }
        }
    }

    /** This dialog appears when the user presses submit, confirming their threshold decision */
    Dialog(
        showDialog = showConfirm,
        onDismissRequest = { showConfirm = false }
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "HR Thresholds Confirmed!",
                style = MaterialTheme.typography.title1,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Minimum HR: $minHr" ,
                style = MaterialTheme.typography.caption1,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Maximum HR: $maxHr" ,
                style = MaterialTheme.typography.caption1,
                textAlign = TextAlign.Center
            )

            LaunchedEffect(Unit) {
                delay(3000)
                showConfirm = false
            }
        }
    }
}

/**
 * Creates a row for where the minimum and maximum values should be adjusted
 */
@Composable
fun HrStepperRow(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    val textColor = if (value < 60 || value > 150) {
        MaterialTheme.colors.error
    } else {
        MaterialTheme.colors.onBackground
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
    ) {
        Button(
            onClick = onDecrement,
            modifier = Modifier.size(36.dp),
            colors = ButtonDefaults.secondaryButtonColors()
        ) {
            Text("−")
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = label, style = MaterialTheme.typography.caption1)
            Text(text = "$value", style = MaterialTheme.typography.display2, color= textColor)
        }

        Button(
            onClick = onIncrement,
            modifier = Modifier.size(36.dp),
            colors = ButtonDefaults.secondaryButtonColors()
        ) {
            Text("+")
        }
    }
}

/**
 * Used to confirm whether the heart rates inputted are valid
 * @param min Minimum bpm submitted
 * @param max Maximum bpm submitted
 */
fun validateHrZone(min: Int, max: Int): String? {
    return when {
        min < 30 || max < 30  -> "BPM values must be at least 30"
        min >= max            -> "Min must be less than Max"
        (max - min) < 5       -> "Zone range must be at least 5 BPM"
        max > 250             -> "BPM cannot exceed 250"
        else                  -> null
    }
}

@Preview(device = WearDevices.SMALL_ROUND, showSystemUi = true)
@Composable
fun HrSettingsPreview() {
    HrSettingsScreen()
}