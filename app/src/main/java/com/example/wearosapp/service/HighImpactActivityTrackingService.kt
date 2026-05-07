package com.example.wearosapp.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings // Added for Dynamic ID
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.wearosapp.data.HeartRateHistory
import com.example.wearosapp.network.MqttManager
import com.example.wearosapp.sensor.HeartRateSensorManager
import com.example.wearosapp.sensor.LocationSensorManager
import com.example.wearosapp.sensor.VibrationSensorManager
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.math.abs // Added for Dynamic ID hashing

/**
 * Represents the three distinct states from the UI sketch.
 */
enum class TrackingState {
    STOPPED, RUNNING, PAUSED
}

/**
 * The UI observes these values to draw the screen, and the Service updates them in the background.
 */
object HighImpactState {
    val state = MutableStateFlow(TrackingState.STOPPED)

    // The target to beat (default value is set to 130)
    val thresholdBpm = MutableStateFlow(130)
    val currentBpm = MutableStateFlow(0)

    val currentDistance = MutableStateFlow(0f)
    val currentSpeed = MutableStateFlow(0f)

    // Central Data Hub
    val currentAcceleration = MutableStateFlow(0f)
    val accumulatedVibrationSeconds = MutableStateFlow(0L)
    val vibrationLimitMinutes = MutableStateFlow(30)
    val isCurrentlyVibrating = MutableStateFlow(false)

    // The live timer for the CURRENT session
    val sessionSeconds = MutableStateFlow(0L)

    // The accumulated total for the day (adds after cancelled)
    val dailyTotalSeconds = MutableStateFlow(0L)
}

/**
 * Foreground service that handles the counting, pausing, saving of HIA time,
 * offline CPU management, and live MQTT broadcasting.
 */
class HighImpactActivityTrackingService : Service() {
    private lateinit var sensorManager: HeartRateSensorManager
    private lateinit var locationSensorManager: LocationSensorManager

    // Vibration manager and duplicate-alert safety flag
    private lateinit var vibrationSensorManager: VibrationSensorManager
    private var hasFiredVibrationAlert = false

    private val serviceScope = CoroutineScope(Dispatchers.IO + Job())

    private lateinit var dbHelper: HeartRateHistory   // Database

    // MQTT: Changed to lateinit so we can initialize it with Context and Dynamic IDs in onCreate
    private lateinit var mqttManager: MqttManager

    // US 4: Hardware controls for screen-off tracking
    private var wakeLock: PowerManager.WakeLock? = null
    private lateinit var vibrator: Vibrator

    // actions so the UI buttons can send specific commands to this service
    companion object {
        const val ACTION_START = "ACTION_START"
        const val ACTION_PAUSE = "ACTION_PAUSE"
        const val ACTION_RESUME = "ACTION_RESUME"
        const val ACTION_STOP = "ACTION_STOP"
    }

    override fun onCreate() {
        super.onCreate()

        dbHelper = HeartRateHistory.getInstance(this) // grab DB Connection [SINGLETON]
        HighImpactState.dailyTotalSeconds.value = dbHelper.getTodayHighImpactTotal()  // load Daily Total immediately

        // US 4: Initialize the vibrator for silent haptics
        vibrator = getSystemService(Vibrator::class.java)

        // DYNAMIC MQTT SETUP
        // Grab the unique hardware string from the watch OS
        val watchDeviceId = Settings.Secure.getString(contentResolver, Settings.Secure.ANDROID_ID)

        // Hash it into a positive integer for the backend database
        val dynamicUserId = abs(watchDeviceId.hashCode()+2)

        // Create a readable username using the last 4 digits
        val shortId = dynamicUserId.toString().takeLast(4)
        val dynamicUserName = "TradeWorker_$shortId"

        // Initialize the MqttManager with Context (for Break Timers) and Dynamic IDs
        mqttManager = MqttManager(
            context = this,
            userId = dynamicUserId,
            userName = dynamicUserName
        )

        // MQTT: Connect to the Mosquitto broker as soon as the service spins up
        Thread { mqttManager.connect() }.start()
    }

    // US 4: Helper to keep CPU awake while screen is black
    private fun acquireWakeLock() {
        if (wakeLock == null) {
            val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = powerManager.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "WearOSApp::HighImpactTrackingWakeLock"
            )
        }
        if (wakeLock?.isHeld == false) {
            wakeLock?.acquire()
        }
    }

    // US 4: Helper to let CPU sleep and save battery
    private fun releaseWakeLock() {
        if (wakeLock?.isHeld == true) {
            wakeLock?.release()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                startNewSession()
                acquireWakeLock() // US 4: Keep CPU running
                mqttManager.startBroadcasting(serviceScope) // Start the autonomous network loop
            }
            ACTION_PAUSE -> {
                HighImpactState.state.value = TrackingState.PAUSED
                releaseWakeLock() // US 4: Save battery while paused
            }
            ACTION_RESUME -> {
                HighImpactState.state.value = TrackingState.RUNNING
                acquireWakeLock() // US 4: Wake CPU back up
            }
            ACTION_STOP -> {
                stopAndSaveSession()
                releaseWakeLock() // US 4: Let CPU sleep
                mqttManager.stopBroadcasting() // Shut down network loop
            }
            else -> {
                startNewSession() // fallback
                acquireWakeLock()
                mqttManager.startBroadcasting(serviceScope)
            }
        }
        return START_STICKY
    }

    private fun startNewSession() {
        if (HighImpactState.state.value != TrackingState.STOPPED) return

        HighImpactState.sessionSeconds.value = 0L
        HighImpactState.state.value = TrackingState.RUNNING
        hasFiredVibrationAlert = false // Reset safety flag for new session

        // Set up the GPS Gatherer
        if (!::locationSensorManager.isInitialized) {
            locationSensorManager = LocationSensorManager(this, onLocationUpdate = { dist, spd ->
                HighImpactState.currentDistance.value = dist
                HighImpactState.currentSpeed.value = spd
            }, onError = {})
        }

        // Set up the HR Gatherer
        if (!::sensorManager.isInitialized) {
            sensorManager = HeartRateSensorManager(this, onHeartRate = { bpm ->
                HighImpactState.currentBpm.value = bpm
            }, onError = { errorMessage ->
                Log.w("MQTT", "Sensor Error: $errorMessage")
                HighImpactState.currentBpm.value = 0
            })

            startForeground(4, createNotification())
            startDurationTicker()
        }

        // Initialize Vibration Gatherer
        if (!::vibrationSensorManager.isInitialized) {
            vibrationSensorManager = VibrationSensorManager(this, onVibrationUpdate = { magnitude, isHeavy ->
                HighImpactState.currentAcceleration.value = magnitude
                HighImpactState.isCurrentlyVibrating.value = isHeavy
            })
        }

        serviceScope.launch {
            Log.d("MQTT", "Waiting for network handshake...")

            delay(1500)
            sensorManager.start()
            locationSensorManager.start()
            vibrationSensorManager.start() // Start accelerometer
            Log.d("MQTT", "All sensors started!")
        }
    }

    private fun stopAndSaveSession() {
        // Save THIS session HIA time to Database for persistence
        dbHelper.addHighImpactTimeToday(HighImpactState.sessionSeconds.value)

        // Move new TOTAL HIA time into the daily total (Query DB in HRHistory class)
        HighImpactState.dailyTotalSeconds.value = dbHelper.getTodayHighImpactTotal()

        // Reset state for the next session
        HighImpactState.state.value = TrackingState.STOPPED
        HighImpactState.sessionSeconds.value = 0L

        HighImpactState.currentDistance.value = 0f
        HighImpactState.currentSpeed.value = 0f

        // Zero out current acceleration, but DO NOT reset accumulatedVibrationSeconds
        // since we want exposure to stack throughout the workday
        HighImpactState.currentAcceleration.value = 0f
        HighImpactState.isCurrentlyVibrating.value = false

        if (::sensorManager.isInitialized) sensorManager.stop()
        if (::locationSensorManager.isInitialized) locationSensorManager.stop()
        if (::vibrationSensorManager.isInitialized) vibrationSensorManager.stop()

        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    /**
     * A continuous loop that ticks every second
     */
    private fun startDurationTicker() {
        serviceScope.launch {
            while (isActive) {
                delay(1000)

                // Only count up if we are started and above the threshold
                if (HighImpactState.state.value == TrackingState.RUNNING) {
                    // Heart Rate Ticker
                    if (HighImpactState.currentBpm.value >= HighImpactState.thresholdBpm.value) {
                        HighImpactState.sessionSeconds.value += 1
                    }

                    // Vibration Ticker
                    if (HighImpactState.isCurrentlyVibrating.value) {
                        HighImpactState.accumulatedVibrationSeconds.value += 1

                        val limitInSeconds = HighImpactState.vibrationLimitMinutes.value * 60

                        // Trigger alert if limit hit (and only trigger it once)
                        if (HighImpactState.accumulatedVibrationSeconds.value >= limitInSeconds && !hasFiredVibrationAlert) {
                            hasFiredVibrationAlert = true
                            fireVibrationWarningAlert()
                        }
                    }
                }
            }
        }
    }

    // Standard Android Notification & Haptics for the warning
    private fun fireVibrationWarningAlert() {
        if (vibrator.hasVibrator()) {
            vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 500, 200, 500), -1))
        }

        val manager = getSystemService(NotificationManager::class.java)
        val alert = NotificationCompat.Builder(this, "hia_channel")
            .setContentTitle("Vibration Limit Reached!")
            .setContentText("You have exceeded safe vibration exposure. Please rest your hands.")
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        manager.notify(999, alert)
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
        releaseWakeLock() // US 4: Safety net

        if (::mqttManager.isInitialized) mqttManager.disconnect()
        if (::sensorManager.isInitialized) sensorManager.stop()
        if (::locationSensorManager.isInitialized) locationSensorManager.stop()
        if (::vibrationSensorManager.isInitialized) vibrationSensorManager.stop()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotification(): Notification {
        val channelId = "hia_channel"
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(channelId, "High Impact Tracking", NotificationManager.IMPORTANCE_LOW)
        )
        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("Tracking High Impact Activity")
            .setContentText("Monitoring HIA duration")
            .setOngoing(true)
            .build()
    }
}