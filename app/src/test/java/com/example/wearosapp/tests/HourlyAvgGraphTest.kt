package com.example.wearosapp.tests

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.example.wearosapp.view.HourlyAverageGraph
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.intArrayOf

/**
 * Robolectric runs these tests on your computer's JVM but fakes the Android OS,
 * allowing us to test real SQLite queries instantly without an emulator.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HourlyAvgGraphTest {
    // Launch Compose UI in a Test Environment
    @get:Rule
    val composeTestRule = createComposeRule()

    // Checking for Dashes? when no Data is available
    @Test
    fun no_Data_Available() {
        composeTestRule.setContent {
            HourlyAverageGraph(
                hourlyAverages = mapOf()
            )
        }

        // Assert for dashes; seeking the PreviewDashboardScreenNoData look
        composeTestRule.onNodeWithText("No Hourly Data!").assertIsDisplayed()

        // Testing FALSE cases; should NOT display these
        composeTestRule.onNodeWithText("Daily Avg: --").assertIsNotDisplayed() // from Dashboard screen
        composeTestRule.onNodeWithText("Heart rate sensor not available on this device.").assertDoesNotExist()
        composeTestRule.onNodeWithText("Invalid heart rate reading detected.").assertDoesNotExist()
        composeTestRule.onNodeWithText("HOURLY AVERAGES").assertDoesNotExist()
    }

    // Testing Hourly AVG Graph to best of ability with RoboElectric simulation
    @Test
    fun hourlyGraph_Displays_Data_Available() {
        val keys = listOf(0, 5 , 6, 7, 8)
        val BPMs = listOf(20, 70, 80, 120, 85)
        val data = keys.zip(BPMs).toMap()

        composeTestRule.setContent {
            HourlyAverageGraph(
                hourlyAverages = data
            )
        }

        composeTestRule.onNodeWithText("Hourly BPM Averages").assertIsDisplayed() // Title
        composeTestRule.onNodeWithText("6am").assertIsDisplayed()  // TimeStamp on X-axis
        composeTestRule.onNodeWithText("Range:  20 - 120 BPM").assertIsDisplayed()    // custom BPM range above

        // Check Y-Axis
        composeTestRule.onNodeWithText("120").assertIsDisplayed()
        composeTestRule.onNodeWithText("0").assertIsDisplayed()

        composeTestRule.onNodeWithText("No data").assertDoesNotExist()
    }
}