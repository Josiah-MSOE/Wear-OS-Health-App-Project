package com.example.wearosapp.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorManager
import io.mockk.*
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

class VibrationSensorManagerTest {

    private lateinit var context: Context
    private lateinit var sensorManager: SensorManager
    private lateinit var sensor: Sensor
    private lateinit var vibrationSensorManager: VibrationSensorManager

    // Capture the callback values
    private var capturedMagnitude: Float = -1f
    private var capturedIsHeavy: Boolean = false

    @Before
    fun setup() {
        context = mockk()
        sensorManager = mockk(relaxed = true)
        sensor = mockk()

        every { context.getSystemService(Context.SENSOR_SERVICE) } returns sensorManager
        every { sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION) } returns sensor

        vibrationSensorManager = VibrationSensorManager(context) { magnitude, isHeavy ->
            capturedMagnitude = magnitude
            capturedIsHeavy = isHeavy
        }
    }

    @After
    fun teardown() {
        clearAllMocks()
    }

    @Test
    fun `start() registers sensor listener correctly`() {
        vibrationSensorManager.start()
        verify { sensorManager.registerListener(vibrationSensorManager, sensor, SensorManager.SENSOR_DELAY_NORMAL) }
    }

    @Test
    fun `stop() unregisters listener and broadcasts zeroes`() {
        vibrationSensorManager.stop()

        verify { sensorManager.unregisterListener(vibrationSensorManager) }
        assertEquals(0f, capturedMagnitude)
        assertFalse(capturedIsHeavy)
    }

    @Test
    fun `onSensorChanged calculates correct magnitude and flags false for low vibration`() {
        // x=0, y=3, z=4 -> sqrt(0+9+16) = sqrt(25) = 5.0.
        // test a low one: x=0, y=2, z=2 -> mag 2.82
        val mockEvent = createMockSensorEvent(floatArrayOf(0f, 2f, 2f))

        vibrationSensorManager.onSensorChanged(mockEvent)

        assertEquals(2.828427f, capturedMagnitude, 0.001f)
        assertFalse(capturedIsHeavy) // Below 5.0f threshold
    }

    @Test
    fun `onSensorChanged flags true when exceeding threshold`() {
        // x=0, y=6, z=8 -> sqrt(0+36+64) = sqrt(100) = 10.0
        val mockEvent = createMockSensorEvent(floatArrayOf(0f, 6f, 8f))

        vibrationSensorManager.onSensorChanged(mockEvent)

        assertEquals(10.0f, capturedMagnitude)
        assertTrue(capturedIsHeavy) // Above 5.0f threshold
    }

    /**
     * Helper to bypass Android's locked SensorEvent class
     */
    private fun createMockSensorEvent(mockValues: FloatArray): SensorEvent {
        // Tell MockK to create a completely blank instance
        val event = mockk<SensorEvent>(relaxed = true)

        // Create our fake linear acceleration sensor
        val mockSensor = mockk<Sensor>()
        every { mockSensor.type } returns Sensor.TYPE_LINEAR_ACCELERATION

        // Inject our fake sensor and fake math data directly into the public fields
        val sensorField = SensorEvent::class.java.getField("sensor")
        sensorField.isAccessible = true
        sensorField.set(event, mockSensor)

        val valuesField = SensorEvent::class.java.getField("values")
        valuesField.isAccessible = true
        valuesField.set(event, mockValues)

        return event
    }
}