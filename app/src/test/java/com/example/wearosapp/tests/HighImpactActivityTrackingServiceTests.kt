package com.example.wearosapp.tests

import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.wearosapp.service.HighImpactActivityTrackingService
import com.example.wearosapp.service.HighImpactState
import com.example.wearosapp.service.TrackingState
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HighImpactActivityTrackingServiceTests {

    @Before
    fun setup() {
        // Reset the shared singleton state before every single test
        HighImpactState.state.value = TrackingState.STOPPED
        HighImpactState.thresholdBpm.value = 120
        HighImpactState.currentBpm.value = 0
        HighImpactState.sessionSeconds.value = 0L
        HighImpactState.dailyTotalSeconds.value = 0L
    }

    // Helper function to simulate a UI button click sending an Intent to the Service
    private fun sendCommandToService(actionCommand: String) {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val intent = Intent(context, HighImpactActivityTrackingService::class.java).apply {
            action = actionCommand
        }
        Robolectric.buildService(HighImpactActivityTrackingService::class.java, intent)
            .create()
            .startCommand(0, 1)
    }


    // ACTION TESTS
    @Test
    fun actionStart_changesStateToRunning_andResetsSession() {
        // Given some leftover data from a previous theoretical run
        HighImpactState.sessionSeconds.value = 500L

        // When the user clicks START
        sendCommandToService(HighImpactActivityTrackingService.ACTION_START)

        // Then the state is running and the session timer is wiped clean
        assertEquals(TrackingState.RUNNING, HighImpactState.state.value)
        assertEquals(0L, HighImpactState.sessionSeconds.value)
    }

    @Test
    fun actionPause_changesStateToPaused() {
        // Given we are currently running
        sendCommandToService(HighImpactActivityTrackingService.ACTION_START)

        // When the user clicks PAUSE
        sendCommandToService(HighImpactActivityTrackingService.ACTION_PAUSE)

        // Then the state is updated
        assertEquals(TrackingState.PAUSED, HighImpactState.state.value)
    }

    @Test
    fun actionResume_changesStateBackToRunning() {
        // Given we are paused
        HighImpactState.state.value = TrackingState.PAUSED

        // When the user clicks RESUME
        sendCommandToService(HighImpactActivityTrackingService.ACTION_RESUME)

        // Then the state goes back to running
        assertEquals(TrackingState.RUNNING, HighImpactState.state.value)
    }

    // THE MATH & ACCUMULATION TESTS
    @Test
    fun actionStop_addsSessionToDailyTotal_andResetsState() {
        // Given the user has been working out for 120 seconds today already
        HighImpactState.dailyTotalSeconds.value = 120L

        // and they just finished a new session that lasted 60 seconds
        HighImpactState.sessionSeconds.value = 60L
        HighImpactState.state.value = TrackingState.RUNNING

        // When the user clicks STOP (Cancel)
        sendCommandToService(HighImpactActivityTrackingService.ACTION_STOP)

        // THEN:
        // The 60 seconds is added to the 120 daily total (180s total)
        assertEquals(180L, HighImpactState.dailyTotalSeconds.value)

        // The session timer is wiped clean for next time
        assertEquals(0L, HighImpactState.sessionSeconds.value)

        // The state goes back to stopped
        assertEquals(TrackingState.STOPPED, HighImpactState.state.value)
    }
}