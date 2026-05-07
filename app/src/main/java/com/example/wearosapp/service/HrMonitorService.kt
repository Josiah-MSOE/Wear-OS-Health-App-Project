package com.example.wearosapp.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.wearosapp.data.HeartRateHistory
import com.example.wearosapp.presentation.HrAlertManager
import com.example.wearosapp.sensor.HeartRateSensorManager

/**
 * Monitoring service to make the watch able to keep track of bpm in the background
 */
class HrMonitorService : Service() {

    private lateinit var sensorManager: HeartRateSensorManager
    private lateinit var alertManager: HrAlertManager
    private lateinit var history: HeartRateHistory

    /**
     * When submit is pressed, start background tracking through this command
     * @param intent The current context that the watch is in currently
     * @param flags Any flags sent by context
     * @param startId ID of the command
     */
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val min = intent?.getIntExtra("min", 60) ?: 60
        val max = intent?.getIntExtra("max", 150) ?: 150

        history = HeartRateHistory(this)
        alertManager = HrAlertManager(this)

        sensorManager = HeartRateSensorManager(this, onHeartRate = { bpm ->
            history.addSample(bpm)
            alertManager.onHrReading(bpm, min, max, true)
        }, onError = { error ->

        })

        sensorManager.start()
        startForeground(1, createNotification())
        return START_STICKY

    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    override fun onDestroy() {
        super.onDestroy()
        if(::sensorManager.isInitialized) {
            sensorManager.stop()
        }
    }

    /**
     * Create a notification for when background monitoring is started
     */
    private fun createNotification() : Notification {
        val channelID = "hr_monitor_channel"
        val channelName = "Heart Rate Monitor"
        val notificationManager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            channelID,
            channelName,
            NotificationManager.IMPORTANCE_LOW
        )

        notificationManager.createNotificationChannel(channel)

        return NotificationCompat.Builder(this, channelID)
            .setContentTitle(channelName)
            .setContentText("Background Monitoring")
            .setOngoing(true)
            .build()
    }

}