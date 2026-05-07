package com.example.wearosapp.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import java.util.Locale
import androidx.compose.foundation.layout.fillMaxWidth

@Composable
fun DistanceSpeedScreen(
    distanceInMeters: Float,
    averageSpeedMps: Float,
    isTracking: Boolean,
    onToggleTracking: () -> Unit,
    modifier: Modifier = Modifier
) {
    val distanceInMiles = distanceInMeters * 0.000621371f
    val speedInMph = averageSpeedMps * 2.23694f

    // Safe formatting using Locale.US to prevent comma-decimal crashes
    // Checks against 0.01f to prevent "0.00 mi" from showing
    val displayDistance = if (distanceInMiles >= 0.01f) "%.2f mi".format(Locale.US, distanceInMiles) else "--"
    val displaySpeed = if (speedInMph >= 0.01f) "%.2f mph".format(Locale.US, speedInMph) else "--"

    val showSummary = !isTracking && distanceInMeters > 0f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 16.dp) // Adds padding to prevent edge-clipping
        ) {

            if (showSummary) {
                Text(text = "SESSION SUMMARY", color = Color.Yellow, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(2.dp))
            }

            Text(text = displayDistance, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text(text = "Distance", fontSize = 12.sp, color = Color.Gray)

            Spacer(modifier = Modifier.height(4.dp))

            Text(text = displaySpeed, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colors.secondary)
            Text(
                text = "Speed",
                fontSize = 12.sp,
                color = Color.Gray,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Replaced Button with Chip for text-based actions
            Chip(
                onClick = onToggleTracking,
                modifier = Modifier.fillMaxWidth(0.8f),
                label = {
                    // The Box consumes the entire internal space of the Chip
                    // and forces everything inside it to the absolute dead center
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isTracking) "STOP" else "START",
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                },
                colors = if (isTracking) ChipDefaults.primaryChipColors(backgroundColor = Color.Red)
                else ChipDefaults.primaryChipColors(backgroundColor = Color.Green)
            )
        }
    }
}