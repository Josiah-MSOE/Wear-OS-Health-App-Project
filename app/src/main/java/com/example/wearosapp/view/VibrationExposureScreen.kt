package com.example.wearosapp.view

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material.*
import com.example.wearosapp.sensor.VibrationSensorManager
import kotlinx.coroutines.delay

@Composable
fun VibrationExposureScreen() {
    val context = LocalContext.current

    // Local states for the standalone UI
    var currentAcc by remember { mutableStateOf(0f) }
    var isCurrentlyVibrating by remember { mutableStateOf(false) }
    var accumulatedSecs by remember { mutableStateOf(0L) }
    var limitMins by remember { mutableStateOf(30) }

    // Initialize the standalone sensor manager
    val vibrationSensorManager = remember {
        VibrationSensorManager(
            context = context,
            onVibrationUpdate = { magnitude, isHeavy ->
                currentAcc = magnitude
                isCurrentlyVibrating = isHeavy
            }
        )
    }

    // Start the sensor when the screen appears, stop it when swiped away
    DisposableEffect(Unit) {
        vibrationSensorManager.start()
        onDispose {
            vibrationSensorManager.stop()
        }
    }

    // 1-second ticker for accumulation
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            if (isCurrentlyVibrating) {
                accumulatedSecs += 1
            }
        }
    }

    // Formatting the accumulated time (e.g., "12m 34s")
    val displayMins = accumulatedSecs / 60
    val displaySecs = accumulatedSecs % 60
    val timeString = "${displayMins}m ${displaySecs}s"

    ScalingLazyColumn(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 24.dp)
    ) {
        item {
            Text(
                text = "Vibration",
                style = MaterialTheme.typography.title3,
                color = MaterialTheme.colors.primary
            )
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }

        // Current Live Acceleration
        item {
            Text(
                text = "Live: ${String.format("%.1f", currentAcc)} m/s²",
                style = MaterialTheme.typography.body2,
                color = if (isCurrentlyVibrating) MaterialTheme.colors.error else MaterialTheme.colors.onBackground
            )
        }

        // Accumulated Time
        item {
            Text(
                text = "Total: $timeString",
                style = MaterialTheme.typography.title2,
                color = if (accumulatedSecs >= limitMins * 60) MaterialTheme.colors.error else MaterialTheme.colors.onBackground
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }

        // Threshold Setter
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = { if (limitMins > 5) limitMins -= 5 },
                    modifier = Modifier.size(36.dp),
                    colors = ButtonDefaults.secondaryButtonColors()
                ) { Text("-") }

                Text(
                    text = "$limitMins min Limit",
                    modifier = Modifier.padding(horizontal = 8.dp),
                    style = MaterialTheme.typography.body2
                )

                Button(
                    onClick = { limitMins += 5 },
                    modifier = Modifier.size(36.dp),
                    colors = ButtonDefaults.secondaryButtonColors()
                ) { Text("+") }
            }
        }
    }
}