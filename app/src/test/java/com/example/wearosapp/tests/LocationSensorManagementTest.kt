package com.example.wearosapp.tests

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import com.example.wearosapp.sensor.LocationSensorManager
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.*
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LocationSensorManagerTest {

    private lateinit var mockContext: Context
    private lateinit var mockFusedLocationClient: FusedLocationProviderClient
    private lateinit var manager: LocationSensorManager

    // capture the data passed to the callbacks so we can assert against them
    private var reportedDistance = 0f
    private var reportedSpeed = 0f
    private var errorReported = false

    @Before
    fun setup() {
        mockContext = mock(Context::class.java)
        mockFusedLocationClient = mock(FusedLocationProviderClient::class.java)

        // Tell the mock context to return itself if asked for an application context
        `when`(mockContext.applicationContext).thenReturn(mockContext)

        // Reset our callback trackers
        reportedDistance = 0f
        reportedSpeed = 0f
        errorReported = false

        // default: pretend we have permissions
        `when`(ContextCompat.checkSelfPermission(mockContext, Manifest.permission.ACCESS_FINE_LOCATION))
            .thenReturn(PackageManager.PERMISSION_GRANTED)

        manager = LocationSensorManager(
            context = mockContext,
            onLocationUpdate = { dist, speed ->
                reportedDistance = dist
                reportedSpeed = speed
            },
            onError = { errorReported = true },
            fusedLocationClient = mockFusedLocationClient // pass the mock client in
        )
    }

    @Test
    fun permissionCheck_failsGracefullyWhenDenied() {
        // override the default setup to simulate denied permissions
        `when`(ContextCompat.checkSelfPermission(mockContext, Manifest.permission.ACCESS_FINE_LOCATION))
            .thenReturn(PackageManager.PERMISSION_DENIED)

        manager.start()

        // assert the onError callback was fired
        assertTrue("Expected onError to be called due to missing permission", errorReported)
    }

    @Test
    fun gpsJitter_filtersOutSmallMovements() {
        // need to extract the private LocationCallback from the manager using Mockito
        manager.start()
        val captor = ArgumentCaptor.forClass(LocationCallback::class.java)
        verify(mockFusedLocationClient).requestLocationUpdates(any(), captor.capture(), any())
        val callback = captor.value

        // create mock GPS points
        val point1 = mock(Location::class.java)
        val point2 = mock(Location::class.java)

        // tell point1 that point2 is only 0.5 meters away (movement jitter)
        `when`(point1.distanceTo(point2)).thenReturn(0.5f)

        // send the points to the callback
        callback.onLocationResult(LocationResult.create(listOf(point1))) // First fix (Baseline)
        callback.onLocationResult(LocationResult.create(listOf(point2))) // Second fix (Jitter)

        // 4. assert distance did NOT increase because 0.5 < 1.0f
        assertEquals("Distance should be 0 due to jitter filter", 0f, reportedDistance)
    }

    @Test
    fun accumulationLogic_addsValidDistances() {
        manager.start()
        val captor = ArgumentCaptor.forClass(LocationCallback::class.java)
        verify(mockFusedLocationClient).requestLocationUpdates(any(), captor.capture(), any())
        val callback = captor.value

        val point1 = mock(Location::class.java)
        val point2 = mock(Location::class.java)
        val point3 = mock(Location::class.java)

        // Point 1 to 2 is 5 meters. Point 2 to 3 is 10 meters.
        `when`(point1.distanceTo(point2)).thenReturn(5f)
        `when`(point2.distanceTo(point3)).thenReturn(10f)

        // Send the points
        callback.onLocationResult(LocationResult.create(listOf(point1))) // Baseline
        callback.onLocationResult(LocationResult.create(listOf(point2))) // +5m
        callback.onLocationResult(LocationResult.create(listOf(point3))) // +10m

        // Total should be 15 meters
        assertEquals("Total distance should accumulate to 15m", 15f, reportedDistance)
    }
}