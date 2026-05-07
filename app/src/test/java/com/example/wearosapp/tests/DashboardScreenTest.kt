package com.example.wearosapp.tests

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.example.wearosapp.view.DashboardScreen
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
class DashboardScreenTest {

    // Launch Compose UI in a Test Environment
    @get:Rule
    val composeTestRule = createComposeRule()

    // Checking for Dashes? when no Data is available
    @Test
    fun no_Data_Available() {
        composeTestRule.setContent {
            DashboardScreen(
                currentBpm = 0,
                dailyAvgBpm = 0
            )
        }

        // Assert for dashes; seeking the PreviewDashboardScreenNoData look
        composeTestRule.onNodeWithText("--").assertIsDisplayed()
        composeTestRule.onNodeWithText("Daily Avg: --").assertIsDisplayed()

        // Testing FALSE cases; should NOT display these
        composeTestRule.onNodeWithText("Heart rate sensor not available on this device.").assertDoesNotExist()
        composeTestRule.onNodeWithText("Invalid heart rate reading detected.").assertDoesNotExist()
    }

    @Test
    fun display_Exact_BPM_Data() {
        composeTestRule.setContent {
            DashboardScreen(
                currentBpm = 82,
                dailyAvgBpm = 74
            )
        }

        composeTestRule.onNodeWithText("82").assertIsDisplayed()
        composeTestRule.onNodeWithText("Daily Avg: 74").assertIsDisplayed()

        // Testing FALSE cases; should NOT display these anymore with data
        composeTestRule.onNodeWithText("--").assertDoesNotExist()
        composeTestRule.onNodeWithText("Daily Avg: --").assertDoesNotExist()
    }

    @Test
    fun invalid_data(){
        // Create a reactive state variable
        var liveBPM by mutableStateOf(-1)
        var liveAVG by mutableStateOf(80)

        composeTestRule.setContent {
            DashboardScreen(
                currentBpm = liveBPM,  // intentionally Negative/Invalid data
                dailyAvgBpm = liveAVG
            )
        }

        // First case: Average should still display since it is valid
        composeTestRule.onNodeWithText("--").assertIsDisplayed()
        composeTestRule.onNodeWithText("Daily Avg: 80").assertIsDisplayed()

        // Second case: Current BPM is valid, but AVG is invalid, so will not display
        liveBPM = 85
        liveAVG = -1

        composeTestRule.onNodeWithText("85").assertIsDisplayed()
        composeTestRule.onNodeWithText("Daily Avg: --").assertIsDisplayed()
    }

    @Test
    fun change_in_BPM_update_Dashboard() {
        // Create a reactive state variable
        var liveBPM by mutableStateOf(80)

        composeTestRule.setContent {
            DashboardScreen(
                currentBpm = liveBPM,
                dailyAvgBpm = 75
            )
        }

        // Assert initial state
        composeTestRule.onNodeWithText("80").assertIsDisplayed()

        // Change BPM live (simulating a Sensor value)
        liveBPM = 120

        // Assert the UI updated to the new BPM and the old BPM value is gone
        composeTestRule.onNodeWithText("120").assertIsDisplayed()
        composeTestRule.onNodeWithText("80").assertDoesNotExist()

    }
}