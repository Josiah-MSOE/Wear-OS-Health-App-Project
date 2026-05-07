package com.example.wearosapp.tests

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.wearosapp.view.DistanceSpeedScreen
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DistanceSpeedScreenTest {

    // Compose UI inside a local unit test
    @get:Rule
    val composeTestRule = createComposeRule()


    @Test
    fun standardConversion_displaysCorrectMilesAndMph() {
        composeTestRule.setContent {
            // 1609.34m = 1.00 mile. 1.34 m/s = 3.00 mph
            DistanceSpeedScreen(
                distanceInMeters = 1609.34f,
                averageSpeedMps = 1.34f,
                isTracking = true,
                onToggleTracking = {}
            )
        }

        // Verify the UI did the math and formatted the strings correctly
        composeTestRule.onNodeWithText("1.00 mi").assertIsDisplayed()
        composeTestRule.onNodeWithText("3.00 mph").assertIsDisplayed()
    }

    @Test
    fun edgeCase_zeroValues_displayDashes() {
        composeTestRule.setContent {
            DistanceSpeedScreen(
                distanceInMeters = 0f,
                averageSpeedMps = 0f,
                isTracking = false,
                onToggleTracking = {}
            )
        }

        // We expect exactly two text nodes showing "--" (one for distance, one for speed)
        composeTestRule.onAllNodesWithText("--")[0].assertIsDisplayed()
        composeTestRule.onAllNodesWithText("--")[1].assertIsDisplayed()
    }

    @Test
    fun edgeCase_negativeValues_displayDashes() {
        composeTestRule.setContent {
            // Simulating a GPS glitch returning negative values
            DistanceSpeedScreen(
                distanceInMeters = -5f,
                averageSpeedMps = -1.2f,
                isTracking = true,
                onToggleTracking = {}
            )
        }

        composeTestRule.onAllNodesWithText("--")[0].assertIsDisplayed()
    }

    @Test
    fun buttonState_whenNotTracking_showsStart() {
        composeTestRule.setContent {
            DistanceSpeedScreen(
                distanceInMeters = 0f,
                averageSpeedMps = 0f,
                isTracking = false,
                onToggleTracking = {}
            )
        }

        // Button should say START
        composeTestRule.onNodeWithText("START").assertIsDisplayed()
        // Should not show session summary because distance is 0
        composeTestRule.onNodeWithText("SESSION SUMMARY").assertDoesNotExist()
    }

    @Test
    fun buttonState_whenTracking_showsStopAndHidesSummary() {
        composeTestRule.setContent {
            DistanceSpeedScreen(
                distanceInMeters = 100f,
                averageSpeedMps = 2f,
                isTracking = true,
                onToggleTracking = {}
            )
        }

        // Button should say STOP
        composeTestRule.onNodeWithText("STOP").assertIsDisplayed()
        // Should NOT show session summary while tracking is active
        composeTestRule.onNodeWithText("SESSION SUMMARY").assertDoesNotExist()
    }

    @Test
    fun finalSummary_whenStoppedWithData_showsSessionSummary() {
        composeTestRule.setContent {
            DistanceSpeedScreen(
                distanceInMeters = 150f, // Has distance
                averageSpeedMps = 1.5f,
                isTracking = false,      // Tracking is stopped
                onToggleTracking = {}
            )
        }

        // Button should say START (ready for next session)
        composeTestRule.onNodeWithText("START").assertIsDisplayed()
        // Session Summary MUST be visible since distance > 0 and tracking is false
        composeTestRule.onNodeWithText("SESSION SUMMARY").assertIsDisplayed()
    }

    @Test
    fun buttonClick_triggersToggleCallback() {
        var buttonClicked = false

        composeTestRule.setContent {
            DistanceSpeedScreen(
                distanceInMeters = 0f,
                averageSpeedMps = 0f,
                isTracking = false,
                onToggleTracking = { buttonClicked = true } // Flips to true when clicked
            )
        }

        // Find the START button and physically click it in the test
        composeTestRule.onNodeWithText("START").performClick()

        // Verify the callback fired successfully
        assertTrue("Button click did not trigger the callback", buttonClicked)
    }
}