package com.example.wearosapp.view

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text

@Composable
fun HourlyAverageGraph(
    hourlyAverages: Map<Int, Int>,
    modifier: Modifier = Modifier
) {
    // No Hourly Data
    if (hourlyAverages.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "No Hourly Data!",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Red
            )
        }
        return
    }

    // Max Y-Value for TOP BPM; Scales the y-Axis. 
    // Use toFloat() to prevent integer division (which causes the "one bar" issue)
    val minBpm = hourlyAverages.values.minOrNull()?.toFloat()?.coerceAtLeast(1f) ?: 1f  // Adding for BPM Range at bottom
    val maxYBpm = hourlyAverages.values.maxOrNull()?.toFloat()?.coerceAtLeast(1f) ?: 1f
    val latestBPMAvg = hourlyAverages.values.last()    // Pulls last hour's BPM Average

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(text = "Hourly BPM Averages", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colors.primaryVariant)
            }


            Spacer(modifier = Modifier.height(10.dp))

            // Row to hold the Y-Axis and the Graph side-by-side
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp), // Heavy padding to avoid the circular watch edges
                //verticalAlignment = Alignment.Bottom
            ) {

                // 1. The subtle Y-Axis on the left
                Column(
                    modifier = Modifier
                        .height(60.dp)
                        .padding(horizontal = 3.dp), // Padding to Space Y-Axis and first hour
                    verticalArrangement = Arrangement.SpaceBetween, // Pushes Max to top, 0 to bottom
                    horizontalAlignment = Alignment.End
                ) {
                    Text(text = maxYBpm.toInt().toString(), fontSize = 10.sp, color = Color.DarkGray)
                    Text(text = "0", fontSize = 10.sp, color = Color.DarkGray)
                }

                //Spacer(modifier = Modifier.width(6.dp))

                // Graph and X-Axis time labels together
                Column(
                   modifier = Modifier.weight(1f)  // fill the remaining width
                ) {
                    // Graph
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth() // Tells the canvas to fill the remaining width of the Row
                            .height(60.dp)
                    ) {
                        val slotWidth = size.width / 24f
                        val spacing = 2.dp.toPx()
                        val barWidth = slotWidth - spacing

                        for (hour in 0..23) {
                            val barHeight = 7.0f    // low height
                            val xPos = hour * slotWidth
                            val yPos = size.height - barHeight

                            // Draw in FILLER values for each Hour Bucket
                            drawRoundRect(
                                color = Color.Red,
                                topLeft = Offset(xPos, yPos),
                                size = Size(barWidth, barHeight),
                                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                            )
                        }

                        // Draw in Hourly Averages data
                        hourlyAverages.forEach { (hour, bpm) ->
                            val barHeight = (bpm / maxYBpm) * size.height
                            val xPos = hour * slotWidth
                            val yPos = size.height - barHeight

                            drawRoundRect(
                                color = Color.Cyan,
                                topLeft = Offset(xPos, yPos + 2),
                                size = Size(barWidth, barHeight),
                                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier=Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        // Add 12 am, 6am, 12 pm, 6pm
                        Text("12am", fontSize = 8.sp, color = Color.DarkGray)
                        Text("6am", fontSize = 8.sp, color = Color.DarkGray)
                        Text("12pm", fontSize = 8.sp, color = Color.DarkGray)
                        Text("6pm", fontSize = 8.sp, color = Color.DarkGray)
                        Text("", fontSize = 8.sp, color = Color.DarkGray)   // FILLER for even Spacing
                    }
                }

            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Range:  ${minBpm.toInt()} - ${maxYBpm.toInt()} BPM",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colors.secondary
            )
        }
    }
}


// PREVIEWS
// to see the sample UI in split view.

@Preview(
    name = "Sample Graph",
    group = "Dashboard",
    widthDp = 192,
    heightDp = 192
)
@Composable
fun PreviewHourlyAvgGraphSample() {
    val keys = listOf(0, 5 , 6, 7, 8)
    val BPMs = listOf(20, 70, 80, 120, 85)
    val map = keys.zip(BPMs).toMap()

    HourlyAverageGraph(
        hourlyAverages = map
    )
}

@Preview(
    name = "No Data",
    group = "Dashboard",
    widthDp = 192,
    heightDp = 192 // Standard Wear OS round screen dimensions
)
@Composable
fun PreviewHourlyAvgGraphNoData() {
    HourlyAverageGraph(
        hourlyAverages = mapOf()
    )
}


