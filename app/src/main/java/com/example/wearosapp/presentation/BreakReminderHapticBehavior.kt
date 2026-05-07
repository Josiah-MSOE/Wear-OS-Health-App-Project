package com.example.wearosapp.presentation

import android.Manifest
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.annotation.RequiresPermission

/**
 * Creates a haptic response for when the notification comes off
 */
object BreakReminderHapticBehavior {

    /**
     * Triggers the break haptic sequence
     * @param context The application context to access system services
     */
    @RequiresPermission(Manifest.permission.VIBRATE)
    fun triggerBreakHaptic(context: Context) {

        // Initializes the vibrator based on the version of the watch
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

        // Wear OS supports amplitude control — this pattern works well on watches
        if (vibrator.hasAmplitudeControl()) {
            val effect = VibrationEffect.createWaveform(
                longArrayOf(0, 300, 100, 300, 100, 500),
                intArrayOf(0, 200, 0, 200, 0, 255),
                -1
            )
            vibrator.vibrate(effect)
        } else {
            // Fallback for watches without amplitude control
            val effect = VibrationEffect.createOneShot(500, VibrationEffect.DEFAULT_AMPLITUDE)
            vibrator.vibrate(effect)
        }
    }
}