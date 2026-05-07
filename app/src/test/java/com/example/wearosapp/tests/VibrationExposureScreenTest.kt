package com.example.wearosapp.view

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VibrationExposureScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `initial state displays default 30 min limit and 0 time`() {
        composeTestRule.setContent {
            VibrationExposureScreen()
        }

        // Assert the default UI states
        composeTestRule.onNodeWithText("30 min Limit").assertIsDisplayed()
        composeTestRule.onNodeWithText("Total: 0m 0s").assertIsDisplayed()
        composeTestRule.onNodeWithText("Live: 0.0 m/s²").assertIsDisplayed()
    }

    @Test
    fun `decrease limit button successfully lowers limit by 5`() {
        composeTestRule.setContent {
            VibrationExposureScreen()
        }

        // Click the minus button
        composeTestRule.onNodeWithText("-").performClick()

        // Assert it dropped to 25
        composeTestRule.onNodeWithText("25 min Limit").assertIsDisplayed()
    }

    @Test
    fun `decrease limit button enforces a floor of 5 minutes`() {
        composeTestRule.setContent {
            VibrationExposureScreen()
        }

        // Click the minus button 10 times (which would normally go to -20)
        repeat(10) {
            composeTestRule.onNodeWithText("-").performClick()
        }

        // Assert it stopped at the 5-minute floor
        composeTestRule.onNodeWithText("5 min Limit").assertIsDisplayed()
    }

    @Test
    fun `increase limit button successfully raises limit by 5`() {
        composeTestRule.setContent {
            VibrationExposureScreen()
        }

        // Click the plus button
        composeTestRule.onNodeWithText("+").performClick()

        // Assert it jumped to 35
        composeTestRule.onNodeWithText("35 min Limit").assertIsDisplayed()
    }
}