package com.example.wearosapp.network

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.wearosapp.service.BreakTimerService
import com.example.wearosapp.service.HighImpactState
import com.example.wearosapp.service.TrackingState
import kotlinx.coroutines.*
import org.eclipse.paho.client.mqttv3.*
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

// Add 'context' to the constructor so we can launch the Service
class MqttManager(
    private val context: Context,
    private val userId: Int = 9,
    private val userName: String = "Watch9"
) {

    private var mqttClient: MqttClient? = null
    // Change depending on network your on just use IPv4 address
    private val serverUri = "tcp://10.199.252.101:1883"
    private val clientId = UUID.randomUUID().toString()
    private val groupTopic = "msoe"

    // The autonomous broadcasting loop
    private var broadcastJob: Job? = null

    private fun getCurrentIsoTime(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("America/Chicago")
        }
        return sdf.format(Date())
    }

    fun connect() {
        try {
            mqttClient = MqttClient(serverUri, clientId, MemoryPersistence())

            val options = MqttConnectOptions().apply {
                isCleanSession = true
                connectionTimeout = 10
                keepAliveInterval = 20
                isAutomaticReconnect = true
            }

            mqttClient?.setCallback(object : MqttCallback {
                override fun connectionLost(cause: Throwable?) {
                    Log.e("MQTT", "Connection lost!", cause)
                }

                override fun messageArrived(topic: String?, message: MqttMessage?) {
                    val payload = message?.payload?.let { String(it) }
                    Log.d("MQTT", "Received on $topic: $payload")

                    // Catch the Break Cadence from the manager's dashboard
                    if (topic?.endsWith("/break/cadence") == true && payload != null) {
                        try {
                            val json = JSONObject(payload)
                            // The dashboard sends the time in the "value" key (e.g., "60" for 60 mins)
                            val minutesString = json.optString("value", "0")
                            val minutes = minutesString.toLongOrNull() ?: 0L

                            if (minutes > 0) {
                                // Convert to milliseconds for service
                                val durationMillis = minutes * 60 * 1000

                                // Launch the BreakTimerService using the context
                                val intent = Intent(context, BreakTimerService::class.java).apply {
                                    putExtra("extra_duration_millis", durationMillis)
                                    // Use a high ID (like 9999) to separate manager breaks from local ones
                                    putExtra(BreakTimerService.ERID, 9999)
                                }
                                context.startService(intent)
                                Log.d("MQTT", "Started BreakTimerService for $minutes minutes")
                            }
                        } catch (e: Exception) {
                            Log.e("MQTT", "Error parsing break cadence", e)
                        }
                    }
                }

                override fun deliveryComplete(token: IMqttDeliveryToken?) {}
            })

            mqttClient?.connect(options)
            Log.d("MQTT", "Connected successfully to $serverUri")

            // Subscribe to both standard alerts AND the new break cadence topic
            val userAlertTopic = "$groupTopic/alerts/$userId"
            val breakCadenceTopic = "$groupTopic/$userId/break/cadence"

            mqttClient?.subscribe(arrayOf(userAlertTopic, breakCadenceTopic), intArrayOf(1, 1))
            Log.d("MQTT", "Subscribed to alerts and breaks for User $userId")

        } catch (e: MqttException) {
            Log.e("MQTT", "Failed to connect", e)
        }
    }

    /**
     * Starts a continuous background loop that safely reads from the global state
     * and broadcasts every 1 second without interfering with the sensors.
     */
    fun startBroadcasting(coroutineScope: CoroutineScope) {
        broadcastJob = coroutineScope.launch(Dispatchers.IO) {
            while (isActive) {
                if (HighImpactState.state.value == TrackingState.RUNNING) {
                    val currentHr = HighImpactState.currentBpm.value
                    val currentDist = HighImpactState.currentDistance.value
                    val currentSpd = HighImpactState.currentSpeed.value
                    val currentAcc = HighImpactState.currentAcceleration.value

                    publishActivityRecord(currentHr,
                        currentDist,
                        currentSpd,
                        acceleration = currentAcc)
                }
                delay(1000)
            }
        }
    }

    /**
     * Halts the broadcasting loop to save battery
     */
    fun stopBroadcasting() {
        broadcastJob?.cancel()
    }

    suspend fun publishActivityRecord(heartRate: Int, distance: Float = 0f, speed: Float = 0f, acceleration: Float = 0f) {
        withContext(Dispatchers.IO) {
            try {
                if (mqttClient?.isConnected == true) {
                    val jsonPayload = JSONObject().apply {
                        put("user_id", userId)
                        put("user_name", userName)
                        put("heartrate", heartRate)
                        put("time", getCurrentIsoTime())
                        put("distance", distance)
                        put("speed", speed)
                        put("acceleration", acceleration)
                    }

                    val message = MqttMessage(jsonPayload.toString().toByteArray()).apply { qos = 1 }
                    mqttClient?.publish("$groupTopic/activity", message)
                    Log.d("MQTT", "Published activity: $jsonPayload")
                } else {
                    // TRAP A SILENT FAILURE
                    Log.e("MQTT", "SILENT FAIL: Cannot publish, mqttClient is disconnected!")
                }
            } catch (e: Exception) {
                Log.e("MQTT", "Error publishing message", e)
            }
        }
    }

    fun disconnect() {
        Thread {
            try {
                if (mqttClient?.isConnected == true) {
                    mqttClient?.disconnect()
                }
                mqttClient?.close()
                Log.d("MQTT", "Disconnected successfully.")
            } catch (e: Exception) {
                Log.e("MQTT", "Error disconnecting", e)
            }
        }.start() // push off main thread to prevent crash
    }
}