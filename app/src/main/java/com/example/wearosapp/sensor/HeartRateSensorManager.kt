package com.example.wearosapp.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

/**
 * Manages interaction with the device heart rate sensor.
 *
 * Responsibilities:
 * - Detect availability of heart rate sensor
 * - Register/unregister sensor listener
 * - Emit BPM updates via callback
 * - Report errors when sensor unavailable
 *
 * This class is lifecycle-aware but does not directly depend on Activity.
 * The caller must manually call start() and stop().
 */
class HeartRateSensorManager(
    private val context: Context,
    private val onHeartRate: (Int) -> Unit,
    private val onError: (String) -> Unit
) : SensorEventListener {

    private val sensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    private val heartRateSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_HEART_RATE)

    /**
     * Starts listening to heart rate sensor updates.
     */
    fun start() {
        if (heartRateSensor == null) {
            onError("Heart rate sensor not available on this device.")
            return
        }

        sensorManager.registerListener(
            this,
            heartRateSensor,
            SensorManager.SENSOR_DELAY_NORMAL
        )
    }

    /**
     * Stops listening to heart rate sensor updates.
     * Must be called to avoid memory leaks and battery drain.
     */
    fun stop() {
        sensorManager.unregisterListener(this)
    }

    /**
     * Called whenever sensor accuracy changes.
     * Not required for this app but included for completeness.
     */
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // No implementation needed for basic BPM reading
    }

    /**
     * Called whenever new heart rate data is available.
     * validates if data is within acceptable boundaries according to
     * https://www.heart.org/en/healthy-living/fitness/fitness-basics/target-heart-rates
     */
    override fun onSensorChanged(event: SensorEvent?) {

        if (event?.sensor?.type != Sensor.TYPE_HEART_RATE) return

        // 1. HARDWARE CHECK: Check if the sensor has lost contact with the skin
        // If it's unreliable or no contact, instantly zero out the state
        if (event.accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE ||
            event.accuracy == SensorManager.SENSOR_STATUS_NO_CONTACT) {

            onHeartRate(0) // Force the reading to zero to stop the timer
            onError("Invalid heart rate reading detected. Please adjust watch.")
            return
        }

        // 2. SOFTWARE CHECK: Filter out invalid or unrealistic readings
        val bpm = event.values.firstOrNull()?.toInt() ?: return

        if (bpm <= 0 || bpm > 280) {
            onHeartRate(0) // Force the reading to zero to stop the timer
            onError("Invalid heart rate reading detected.")
            return
        }

        // 3. SUCCESS: Pass the valid reading through
        onHeartRate(bpm)
    }
}
