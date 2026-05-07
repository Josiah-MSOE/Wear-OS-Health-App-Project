package com.example.wearosapp.view


import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text


/**
 * A strictly visual, stateless component for the Dashboard.
 * Handles the heart display and displaying the key metrics.
 */
@Composable
fun DashboardScreen(
    currentBpm: Int,
    dailyAvgBpm: Int,
    modifier: Modifier = Modifier
) {
    // Box with a black background to save battery life
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {

            // 1. The Heart Visual
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = "Heart Icon",
                tint = Color.Red,
                modifier = Modifier.size(36.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // 2. Current BPM Display
            // If BPM is 0 or less, show dashes to indicate "measuring" or "no data"
            val displayBpm = if (currentBpm > 0) currentBpm.toString() else "--"

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = displayBpm,
                    fontSize = 56.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "BPM",
                    fontSize = 16.sp,
                    color = Color.Gray,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 3. Daily Average Display
            val displayAvg = if (dailyAvgBpm > 0) dailyAvgBpm.toString() else "--"

            Text(
                text = "Daily Avg: $displayAvg",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colors.secondary // Standard Wear OS accent color
            )
        }
    }
}

// PREVIEWS
// to see the sample UI in split view.

@Preview(
    name = "Active Tracking",
    group = "Dashboard",
    widthDp = 192,
    heightDp = 192 // Standard Wear OS round screen dimensions
)
@Composable
fun PreviewDashboardScreenActive() {
    DashboardScreen(
        currentBpm = 82,
        dailyAvgBpm = 74
    )
}

@Preview(
    name = "No Data Yet",
    group = "Dashboard",
    widthDp = 192,
    heightDp = 192
)
@Composable
fun PreviewDashboardScreenNoData() {
    DashboardScreen(
        currentBpm = 0,
        dailyAvgBpm = 0
    )
}