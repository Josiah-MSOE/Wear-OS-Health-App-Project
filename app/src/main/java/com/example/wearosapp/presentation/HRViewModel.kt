package com.example.wearosapp.presentation

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import com.example.wearosapp.service.HrMonitorService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Handles the logic of sensors and services that need to be utilized in the main activity
 * @param application Threshold app
 */
class HrViewModel(application: Application) : AndroidViewModel(application) {

    private val alertManager = HrAlertManager(application)

    // HR zone settings
    val minHr = MutableStateFlow(60)
    val maxHr = MutableStateFlow(150)
    val alertsEnabled = MutableStateFlow(true)

    // Current simulated BPM (replace with real sensor data later)
    private val _currentBpm = MutableStateFlow(75)
    val currentBpm: StateFlow<Int> = _currentBpm

    // Status shown on screen
    private val _statusMessage = MutableStateFlow("HR Normal")
    val statusMessage: StateFlow<String> = _statusMessage

    /**
     * Call this when a new HR reading arrives from the sensor.
     * For now you can call it manually to test.
     */
    fun onNewHrReading(bpm: Int) {
        _currentBpm.value = bpm

        val min = minHr.value
        val max = maxHr.value
        val enabled = alertsEnabled.value

        // Update status message
        _statusMessage.value = when {
            bpm < min -> "⚠️ HR Too Low! ($bpm BPM)"
            bpm > max -> "⚠️ HR Too High! ($bpm BPM)"
            else      -> "✓ HR Normal ($bpm BPM)"
        }

        // Trigger haptic logic (handles deduplication internally)
        alertManager.onHrReading(bpm, min, max, enabled)
    }

    /**
     * Save the heart rate settings in the app
     * @param min Minimum heart rate
     * @param max Maximum heart rate
     */
    fun saveSettings(min: Int, max: Int) {
        minHr.value = min
        maxHr.value = max
        alertManager.reset() // Reset alert state when settings change
    }

    /**
     * Allows alerts to be displayed
     * @param enabled Boolean to verify if alerts are enabled
     */
    fun setAlertsEnabled(enabled: Boolean) {
        alertsEnabled.value = enabled
        if (!enabled) alertManager.reset()
    }

    /**
     * Used to start and save background monitoring
     * @param min Minimum heart rate
     * @param max Maximum heart rate
     */
    fun startAndSaveMonitoring(min: Int, max: Int) {
        this.minHr.value = min
        this.maxHr.value = max

        val intent = Intent(getApplication(), HrMonitorService::class.java).apply {
            putExtra("min", min)
            putExtra("max", max)
        }
        getApplication<Application>().startForegroundService(intent)
    }

    override fun onCleared() {
        super.onCleared()
        alertManager.reset()
    }
}