package com.example.wearosapp.view

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.ButtonDefaults
import androidx.wear.compose.material.Text
import com.example.wearosapp.data.HeartRateHistory
import com.example.wearosapp.presentation.HrStepperRow
import com.example.wearosapp.service.HighImpactActivityTrackingService
import com.example.wearosapp.service.HighImpactState
import com.example.wearosapp.service.TrackingState

/**
 * HighImpactActivityScreen is the user interface for tracking HIA's
 * connects directly to the HighImpactActivityTrackingService via a shared state object
 *
 * Features:
 * Allows the user to set a custom BPM threshold for high impact
 * Displays a live stopwatch that changes color based on current BPM vs Threshold
 * Accumulates total high impact time across the entire day
 */
@Composable
fun HighImpactActivityScreen() {
    val context = LocalContext.current

    // These variables automatically trigger UI updates whenever the background service changes them
    val currentState by HighImpactState.state.collectAsState()
    val sessionSeconds by HighImpactState.sessionSeconds.collectAsState()
    val dailyTotalSeconds by HighImpactState.dailyTotalSeconds.collectAsState()
    val currentBpm by HighImpactState.currentBpm.collectAsState()
    val threshold by HighImpactState.thresholdBpm.collectAsState()

    // helper functions

    /**
     * Formats raw seconds into a readable HH:MM:SS format
     * Uses modulo math for smooth rollovers (59s -> 01m:00s)
     */
    fun formatTime(totalSeconds: Long): String {
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return String.format("%02d:%02d:%02d", hours, minutes, seconds)
    }

    val displaySessionTime = formatTime(sessionSeconds)
    val displayDailyTime = formatTime(dailyTotalSeconds)

    // Green means the user is actively accumulating time, Red means their heart rate is too low
    val timerColor = if (currentBpm >= threshold) Color.Green else Color.Red

    /**
     * Helper to send action intents (START, PAUSE, RESUME, STOP) to the tracking service
     * Using startService() prevents crashing on Pause/Stop
     */
    fun sendCommand(actionCommand: String) {
        val intent = Intent(context, HighImpactActivityTrackingService::class.java).apply {
            action = actionCommand
        }
        context.startService(intent)
    }

    // UI layout
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        if (currentState == TrackingState.STOPPED) {

            // setup screen
            // shown before a workout begins
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // start button
                Button(
                    onClick = { sendCommand(HighImpactActivityTrackingService.ACTION_START) },
                    modifier = Modifier
                        .width(90.dp)
                        .height(35.dp),
                    // 2. Apply the CircleShape to round out the edges perfectly
                    shape = CircleShape,
                    colors = ButtonDefaults.primaryButtonColors(backgroundColor = Color.DarkGray),
                    //horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "▶ High-Impact",
                        color = Color.Green,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        maxLines = 1
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Wrapping HR Threshold selector in an inner-row to shrink down slightly
                Row(modifier = Modifier.height(58.dp)) {
                    // threshold settings (same from us-2)
                    HrStepperRow(
                        label = "BPM Target",
                        value = threshold,
                        onDecrement = {
                            if (threshold > 80) HighImpactState.thresholdBpm.value -= 5
                        },
                        onIncrement = {
                            if (threshold < 200) HighImpactState.thresholdBpm.value += 5
                        }

                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // daily accumulated time
                // shows total completed high impact time for the day
                Text("Today's High-Impact Time:", color = Color.Gray, fontSize = 12.sp)
                //TODO: JOSIAH: reset at Midnight? pull clock from HRHistory if need be? this would likely be inside HIATrackingService; check tracking while watch is "off" sleeping"; test
                Text(
                    text = displayDailyTime,
                    color = Color.Cyan,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }

        } else {

            // active tracking (running/paused)
            // shown during an active workout
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // live stopwatch
                Text(
                    text = displaySessionTime,
                    fontSize = 35.sp,
                    fontWeight = FontWeight.Bold,
                    color = timerColor
                )

                Spacer(modifier = Modifier.height(4.dp))

                // shows live BPM vs the set Target
                Text(
                    text = "♡ BPM: $currentBpm",
                    color = Color.hsl(0F, 1f, .75f),  // custom Light Red to not conflict with not accumulating RED color
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )

                Text(
                    text = "Target: $threshold",
                    color = Color.hsl(80F, 1f, .77f),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                // controls
                // row containing Pause/Play and the Stop (X) button
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (currentState == TrackingState.RUNNING) {
                        // Pause Button
                        Button(
                            onClick = { sendCommand(HighImpactActivityTrackingService.ACTION_PAUSE) },
                            colors = ButtonDefaults.primaryButtonColors(backgroundColor = Color.DarkGray),
                            modifier = Modifier
                                    .width(40.dp)
                                    .height(40.dp)
                        ) {
                            Text("||", color = Color.Yellow, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.fillMaxHeight().offset(y = 5.dp)    // center text inside Button
                            )
                        }
                    } else {
                        // Resume (Play) Button
                        Button(
                            onClick = { sendCommand(HighImpactActivityTrackingService.ACTION_RESUME) },
                            colors = ButtonDefaults.primaryButtonColors(backgroundColor = Color.DarkGray),
                            modifier = Modifier
                                    .width(40.dp)
                                .height(40.dp),
                        ) {
                            Text("▶", color = Color.Green, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().offset(x = 1.dp).offset(y = -1.dp)   // used to center icon
                            )
                        }
                    }

                    // Stop Button (Ends session and adds time to daily total)
                    Button(
                        onClick = { sendCommand(HighImpactActivityTrackingService.ACTION_STOP) },
                        colors = ButtonDefaults.primaryButtonColors(backgroundColor = Color.DarkGray),
                        modifier = Modifier
                            .width(40.dp)
                            .height(40.dp)
                    ) {
                        Text("X", color = Color.Red, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                }

                //Spacer(modifier = Modifier.height(12.dp))

                // previous daily time accumulation
                // excludes the currently running session until stop is pressed

                /* Not needed during HIA Workout (clunky screen)
                Text(
                    text = "Today's High-Impact Total: $displayDailyTime",
                    color = Color.Cyan,
                    fontSize = 10.sp
                )
                */

            }
        }
    }
}

// PREVIEWS
// to see the sample UI in split view -->

@Preview(
    name = "Sample High Impact",
    group = "Dashboard",
    widthDp = 192,
    heightDp = 192
)
@Composable
fun PreviewHighImpact() {
    HighImpactActivityScreen()
}