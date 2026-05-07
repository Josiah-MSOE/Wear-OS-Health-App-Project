package com.example.wearosapp.tests

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorManager
import com.example.wearosapp.sensor.HeartRateSensorManager
import org.junit.Before
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.mockito.Mockito.*
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock

class HeartRateSensorManagerTest {

    private lateinit var context: Context
    private lateinit var sensorManager: SensorManager
    private lateinit var sensor: Sensor

    private var receivedBpm: Int? = null
    private var errorMessage: String? = null

    @Before
    fun setup() {
        context = mock()
        sensorManager = mock()
        sensor = mock()

        `when`(context.getSystemService(Context.SENSOR_SERVICE)).thenReturn(sensorManager)
        `when`(sensorManager.getDefaultSensor(Sensor.TYPE_HEART_RATE)).thenReturn(sensor)
        `when`(sensor.type).thenReturn(Sensor.TYPE_HEART_RATE)

        // Reset callback values before each test
        receivedBpm = null
        errorMessage = null
    }

    // Helper method to bypass Android's final fields on SensorEvent using Reflection
    // Helper method to bypass Android's stubbed classes and final fields
    private fun createSensorEvent(eventValues: FloatArray, eventSensor: Sensor): SensorEvent {
        // 1. Create a mock of the class to bypass the missing constructor
        val event = mock(SensorEvent::class.java)

        // 2. Use reflection to force-inject our fake sensor into the final 'sensor' field
        val sensorField = SensorEvent::class.java.getField("sensor")
        sensorField.isAccessible = true
        sensorField.set(event, eventSensor)

        // 3. Use reflection to force-inject our fake BPM into the final 'values' field
        val valuesField = SensorEvent::class.java.getField("values")
        valuesField.isAccessible = true
        valuesField.set(event, eventValues)

        return event
    }

    @Test
    fun start_registersListener_whenSensorAvailable() {
        val manager = HeartRateSensorManager(context, { }, { })
        manager.start()
        verify(sensorManager).registerListener(any(), eq(sensor), eq(SensorManager.SENSOR_DELAY_NORMAL))
    }

    @Test
    fun start_triggersError_whenSensorNotAvailable() {
        `when`(sensorManager.getDefaultSensor(Sensor.TYPE_HEART_RATE)).thenReturn(null)
        val manager = HeartRateSensorManager(context, { }, { errorMessage = it })
        manager.start()
        assertEquals("Heart rate sensor not available on this device.", errorMessage)
    }

    @Test
    fun stop_unregistersListener() {
        val manager = HeartRateSensorManager(context, { }, { })
        manager.stop()
        verify(sensorManager).unregisterListener(manager)
    }


    @Test
    fun onSensorChanged_callsOnHeartRate_withValidBpm() {
        val manager = HeartRateSensorManager(context, { receivedBpm = it }, { errorMessage = it })

        val event = createSensorEvent(floatArrayOf(72f), sensor)
        manager.onSensorChanged(event)

        assertEquals(72, receivedBpm)
        assertNull(errorMessage)
    }

    @Test
    fun onSensorChanged_triggersError_forZeroBpm() {
        val manager = HeartRateSensorManager(context, { receivedBpm = it }, { errorMessage = it })

        val event = createSensorEvent(floatArrayOf(0f), sensor)
        manager.onSensorChanged(event)

        assertNull(receivedBpm)
        assertEquals("Invalid heart rate reading detected.", errorMessage)
    }

    @Test
    fun onSensorChanged_triggersError_forUnrealisticallyHighBpm() {
        val manager = HeartRateSensorManager(context, { receivedBpm = it }, { errorMessage = it })

        val event = createSensorEvent(floatArrayOf(281f), sensor) // Boundary is > 280
        manager.onSensorChanged(event)

        assertNull(receivedBpm)
        assertEquals("Invalid heart rate reading detected.", errorMessage)
    }

    @Test
    fun onSensorChanged_ignoresEvent_ifWrongSensorType() {
        val manager = HeartRateSensorManager(context, { receivedBpm = it }, { errorMessage = it })

        val wrongSensor = mock<Sensor>()
        `when`(wrongSensor.type).thenReturn(Sensor.TYPE_STEP_COUNTER)

        val event = createSensorEvent(floatArrayOf(100f), wrongSensor)
        manager.onSensorChanged(event)

        // Should silently return without updating anything
        assertNull(receivedBpm)
        assertNull(errorMessage)
    }
}