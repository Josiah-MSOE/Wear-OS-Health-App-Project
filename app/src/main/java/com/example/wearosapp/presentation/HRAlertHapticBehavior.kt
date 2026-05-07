package com.example.wearosapp.presentation

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat

/**
 * Manages the Alert system. When a problem occurs,
 * the manager should be able to send out a notification to the user.
 * @param context The current information that's being held in the watch
 */
class HrAlertManager(private val context: Context) {

    private val vibrator: Vibrator = if (android.os.Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
        manager.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channelId = "hr_alert_channel"
            val name = "Heart Rate Alerts"
            val descriptionText = "Notifications for high/low heart rate thresholds"
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(channelId, name, importance).apply {
                description = descriptionText
            }
            val notificationManager: NotificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    // Tracks which side of the threshold we last alerted for.
    // 0 = None (Inside zone), 1 = Low, 2 = High
    private var lastAlertSide = 0

    /**
     * Call this whenever a new HR reading comes in.
     * @param bpm         Current heart rate reading
     * @param minHr       User's minimum threshold
     * @param maxHr       User's maximum threshold
     * @param alertsEnabled Whether the user has alerts turned on
     */
    fun onHrReading(bpm: Int, minHr: Int, maxHr: Int, alertsEnabled: Boolean) {
        val currentSide = when {
            bpm < minHr -> 1 // Low
            bpm > maxHr -> 2 // High
            else -> 0        // Normal
        }

        // If we are back in the safe zone, reset so we can alert again if it goes out.
        if (currentSide == 0) {
            lastAlertSide = 0
            return
        }

        // Alert if:
        // 1. Alerts are enabled
        // 2. We haven't alerted for this side yet (prevents spam if it stays high)
        // 3. Allows a new alert if jumping directly from High to Low.
        if (alertsEnabled && currentSide != lastAlertSide) {
            triggerHapticAlert()
            sendVisualNotif(bpm = bpm, isHigh = (currentSide == 2))
            lastAlertSide = currentSide
        }
    }

    /**
     * Sends a visual notification to the manager
     * @param bpm Current bpm of the user
     * @param isHigh Check for when the bpm is higher than the current threshold
     */
    private fun sendVisualNotif(bpm: Int, isHigh: Boolean) {
        val title = if (isHigh) {
            "High Heart Rate!"
        } else {
            "Low Heart Rate!"
        }

        val notif = NotificationCompat.Builder(context, "hr_alert_channel")
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText("Current BPM: $bpm")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        val notifManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notifManager.notify(2, notif)
    }

    /** When called, triggers a haptic alert through vibration */
    private fun triggerHapticAlert() {
        val pattern = longArrayOf(0, 300, 200, 300, 200, 300) // vibrate 3 times
        val amplitudes = intArrayOf(0, 200, 0, 200, 0, 200)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(
                VibrationEffect.createWaveform(pattern, amplitudes, -1) // -1 = no repeat
            )
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(pattern, -1)
        }
    }

    /** Call this to reset state, e.g. when settings change */
    fun reset() {
        lastAlertSide = 0
        vibrator.cancel()
    }
}
