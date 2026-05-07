package com.example.wearosapp.sensor

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.os.Looper
import androidx.core.app.ActivityCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority

/**
 * Manages GPS tracking using Google's Fused Location Provider
 * Calculates total accumulated distance and instantaneous speed for the session
 */
class LocationSensorManager(
    private val context: Context,
    private val onLocationUpdate: (distanceMeters: Float, speedMps: Float) -> Unit,
    private val onError: (String) -> Unit,
    // allows us to pass a Mock client during testing, while defaulting to the real Google service normally
    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)
) {

    private val SPEED_NOISE_FLOOR = 0.2f

    // State tracking for the math
    private var totalDistance = 0f
    private var lastLocation: Location? = null

    // callback that fires every time the GPS antenna gets a new coordinate
    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(locationResult: LocationResult) {
            val currentLocation = locationResult.lastLocation ?: return

            // If this is the very first reading, set the baseline and exit early
            if (lastLocation == null) {
                lastLocation = currentLocation
                return
            }

            // Grab the hardware's instantaneous speed, or fallback to manual math if missing
            val rawSpeed = if (currentLocation.hasSpeed()) {
                currentLocation.speed
            } else {
                val timeDelta = (currentLocation.time - lastLocation!!.time) / 1000f
                if (timeDelta > 0) lastLocation!!.distanceTo(currentLocation) / timeDelta else 0f
            }

            // Clamp the speed down to absolute zero if it's below the walking threshold
            val cleanSpeed = if (rawSpeed < SPEED_NOISE_FLOOR) 0f else rawSpeed

            // Only accumulate distance if we are genuinely moving
            if (cleanSpeed > 0f) {
                val distanceInMeters = lastLocation!!.distanceTo(currentLocation)
                totalDistance += distanceInMeters
            }

            // Always update last location to prevent teleportation jumps when they finally walk
            lastLocation = currentLocation

            // Fire the callback to update the UI and MQTT with perfectly clean data
            onLocationUpdate(totalDistance, cleanSpeed)
        }
    }

    /**
     * Starts tracking high accuracy GPS coordinates
     */
    fun start() {
        // check permissions just to be safe
        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            onError("Location permission not granted.")
            return
        }

        // Reset session data for a fresh start
        totalDistance = 0f
        lastLocation = null

        // Instantly clear the UI to show 0.00
        onLocationUpdate(0f, 0f)

        // configure the GPS engine: high accuracy, updating roughly every 5 seconds
        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000)
            .setMinUpdateIntervalMillis(3000)
            .build()

        fusedLocationClient.requestLocationUpdates(
            locationRequest,
            locationCallback,
            Looper.getMainLooper()
        )
    }

    /**
     * Stops tracking to save battery life
     */
    fun stop() {
        fusedLocationClient.removeLocationUpdates(locationCallback)
    }
}