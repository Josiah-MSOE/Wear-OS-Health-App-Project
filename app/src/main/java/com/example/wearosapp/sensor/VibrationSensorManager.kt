package com.example.wearosapp.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.sqrt

/**
 * Manager that tracks linear acceleration (excluding gravity)
 * to determine if the user is operating a high vibration power tool
 */
class VibrationSensorManager(
    context: Context,
    private val onVibrationUpdate: (magnitude: Float, isHeavyVibration: Boolean) -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val linearAccelSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)

    // The threshold for what constitutes a Power Tool vs regular motion
    private val HEAVY_VIBRATION_THRESHOLD = 5.0f

    // The noise floor. Anything below this is considered "sitting perfectly still"
    private val NOISE_FLOOR = 0.2f

    fun start() {
        linearAccelSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    fun stop() {
        sensorManager.unregisterListener(this)
        onVibrationUpdate(0f, false)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_LINEAR_ACCELERATION) {
            val x = event.values[0]
            val y = event.values[1]
            val z = event.values[2]

            // Calculate the raw magnitude of the acceleration vector
            val rawMagnitude = sqrt((x * x + y * y + z * z).toDouble()).toFloat()

            // Apply the Noise Gate to clamp microscopic jitter down to exactly 0.0
            val cleanMagnitude = if (rawMagnitude < NOISE_FLOOR) 0f else rawMagnitude

            // Determine if the shake is violently strong
            val isHeavy = cleanMagnitude >= HEAVY_VIBRATION_THRESHOLD

            // Pass the CLEAN data back to the Central Data Hub
            onVibrationUpdate(cleanMagnitude, isHeavy)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Not needed for linear acceleration
    }
}