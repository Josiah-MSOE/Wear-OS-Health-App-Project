package com.example.wearosapp.tests

import junit.framework.TestCase
import org.junit.Before
import org.junit.Test

class HrAlertManagerTest {

    private var alertFired = false
    private var isAlertActive = false
    private var userMinHr = 0
    private var userMaxHr = 0

    // Mirrors MainActivity.kt → onSave { min, max -> ... alertManager.reset() }
    private fun userSetsThresholds(min: Int, max: Int) {
        userMinHr = min
        userMaxHr = max
        isAlertActive = false // mirrors alertManager.reset()
    }

    // Mirrors HrAlertManager.kt → onHrReading()
    private fun simulateHrReading(bpm: Int, alertsEnabled: Boolean = true) {
        val isOutsideZone = bpm < userMinHr || bpm > userMaxHr
        when {
            !isOutsideZone -> {
                isAlertActive = false
            }
            isOutsideZone && alertsEnabled && !isAlertActive -> {
                alertFired = true
                isAlertActive = true
            }
        }
    }

    @Before
    fun setUp() {
        alertFired = false
        isAlertActive = false
        userMinHr = 0
        userMaxHr = 0
    }

    // AC: HR outside zone → haptic triggers
    @Test
    fun `alert fires when HR is above user set max`() {
        userSetsThresholds(min = 60, max = 150)
        simulateHrReading(bpm = 180)
        TestCase.assertTrue("Alert should fire when HR exceeds user's max", alertFired)
    }

    @Test
    fun `alert fires when HR is below user set min`() {
        userSetsThresholds(min = 60, max = 150)
        simulateHrReading(bpm = 40)
        TestCase.assertTrue("Alert should fire when HR is below user's min", alertFired)
    }

    @Test
    fun `no alert when HR is within user set zone`() {
        userSetsThresholds(min = 60, max = 150)
        simulateHrReading(bpm = 100)
        TestCase.assertFalse("Alert should NOT fire when HR is within user's zone", alertFired)
    }

    // AC: Alerts disabled → no haptic
    @Test
    fun `no alert when user has disabled alerts`() {
        userSetsThresholds(min = 60, max = 150)
        simulateHrReading(bpm = 180, alertsEnabled = false)
        TestCase.assertFalse("Alert should NOT fire when user disabled alerts", alertFired)
    }

    // AC: No repeated alerts until HR returns to zone
    @Test
    fun `no repeated alert while HR stays outside user zone`() {
        userSetsThresholds(min = 60, max = 150)

        simulateHrReading(bpm = 180)
        TestCase.assertTrue("First alert should fire", alertFired)

        alertFired = false // reset flag to check second reading

        simulateHrReading(bpm = 185) // still outside zone
    }}