package com.example.wearosapp.presentation

// Android & Lifecycle
import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen

// Compose Runtime & State
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

// Compose UI & Layout
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

// Wear OS Material
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText

// Project Specific Classes (Verify these paths match your package structure)
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.wearosapp.data.HeartRateHistory
import com.example.wearosapp.presentation.theme.WearOSAppTheme
import com.example.wearosapp.sensor.HeartRateSensorManager
import com.example.wearosapp.view.DashboardScreen
import androidx.core.app.ActivityCompat
import androidx.lifecycle.ViewModelProvider
import com.example.wearosapp.view.DistanceSpeedScreen
import com.example.wearosapp.sensor.LocationSensorManager
import com.example.wearosapp.service.HighImpactState
import com.example.wearosapp.view.HighImpactActivityScreen
import com.example.wearosapp.view.HourlyAverageGraph
import com.example.wearosapp.view.VibrationExposureScreen
import com.example.wearosapp.view.WristViewModel


/**
 * Main entry point of the WearOS application.
 */
class MainActivity : ComponentActivity() {
    private lateinit var alertManager: HrAlertManager
    private lateinit var timerViewModel: TimerViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        timerViewModel = ViewModelProvider(this)[TimerViewModel::class.java]

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)  // Added to keep screen from "Sleep" when simulating input (can remove if affecting other things) - Josiah

        val dbHelper = HeartRateHistory.getInstance(this) // SINGLETON

        // Pre-load the RAM singleton so the UI immediately sees it
        HighImpactState.dailyTotalSeconds.value = dbHelper.getTodayHighImpactTotal()

        setTheme(android.R.style.Theme_DeviceDefault)

        alertManager = HrAlertManager(this) // transferred by Josiah

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    1001
                );
            }
        }

        setContent {
            WearOSAppTheme {
                SwipeableAppScreen(timerViewModel)
            }
        }
    }
}

/**
 * The Master Screen that holds the swipeable Pager.
 */
@Composable
fun SwipeableAppScreen(timerViewModel : TimerViewModel, hrViewModel: HrViewModel = viewModel()) {
    val context = LocalContext.current
    val wristViewModel: WristViewModel = viewModel(
        factory = ViewModelProvider.AndroidViewModelFactory.getInstance(
            context.applicationContext as Application
        )
    )
    val isLeftWrist by wristViewModel.isLeftWrist.collectAsState()
    val rotation = if (isLeftWrist) 0f else 180f
    // Defines that we have 6 pages to swipe between
    val pagerState = rememberPagerState(pageCount = { 8 })

    Box(modifier = Modifier.fillMaxSize()) {
        TimeText() // Keeps the clock persistent across all screens

        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 8, // keeps all pages active in memory
            modifier = Modifier.graphicsLayer { rotationZ = rotation } // us-5
        ) { page ->
            when (page) {
                0 -> HeartRateScreen()
                1 -> LocationScreen()
                2 -> AlertScreen(hrViewModel)   // us-2
                3 -> HourlyAvgScreen()          // us-3
                4 -> HighImpactActivityScreen() // us-6
                5 -> BreakReminderScreen(timerViewModel = timerViewModel)      // us-10
                6 -> VibrationExposureScreen()
                7 -> WristSettingsScreen()      // us-5
            }
        }
    }
}

// SCREEN 1: HEART RATE

sealed class HeartRateUiState {
    object PermissionMissing : HeartRateUiState()
    object PermissionDenied : HeartRateUiState()
    object WaitingForData : HeartRateUiState()
    data class Active(val bpm: Int, val average: Int) : HeartRateUiState()
    data class Error(val message: String) : HeartRateUiState()
}

@Composable
fun HeartRateScreen() {
    val context = LocalContext.current
    val heartRateHistory = remember { HeartRateHistory.getInstance(context) }
    var uiState by remember { mutableStateOf<HeartRateUiState>(HeartRateUiState.WaitingForData) }

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.BODY_SENSORS) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted: Boolean ->
        hasPermission = granted
        uiState = if (granted) HeartRateUiState.WaitingForData else HeartRateUiState.PermissionDenied
    }

    LaunchedEffect(Unit) {
        if (!hasPermission) {
            uiState = HeartRateUiState.PermissionMissing
            permissionLauncher.launch(Manifest.permission.BODY_SENSORS)
        }
    }

    val sensorManager = remember {
        HeartRateSensorManager(
            context = context,
            onHeartRate = { newBpm ->
                if (newBpm !in 30..280) return@HeartRateSensorManager
                heartRateHistory.addSample(newBpm)
                val average = heartRateHistory.calculateDailyAvg()
                uiState = HeartRateUiState.Active(bpm = newBpm, average = average)
            },
            onError = { error ->
                uiState = HeartRateUiState.Error(error)
            }
        )
    }

    DisposableEffect(hasPermission) {
        if (hasPermission) sensorManager.start()
        onDispose { sensorManager.stop() }
    }

    Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colors.background),
        contentAlignment = Alignment.Center
    ) {
        when (val state = uiState) {
            is HeartRateUiState.PermissionMissing -> Text("Requesting heart sensor...", modifier = Modifier.padding(16.dp))
            is HeartRateUiState.PermissionDenied -> Text("Heart sensor denied.\nEnable in settings.", modifier = Modifier.padding(16.dp))
            is HeartRateUiState.WaitingForData -> DashboardScreen(currentBpm = 0, dailyAvgBpm = 0)
            is HeartRateUiState.Error -> Text("Sensor Error:\n${state.message}", modifier = Modifier.padding(16.dp))
            is HeartRateUiState.Active -> DashboardScreen(currentBpm = state.bpm, dailyAvgBpm = state.average)
        }
    }
}

// SCREEN 2: LOCATION & SPEED
sealed class LocationUiState {
    object PermissionMissing : LocationUiState()
    object PermissionDenied : LocationUiState()
    object WaitingForData : LocationUiState()
    data class Active(val distanceMeters: Float, val speedMps: Float) : LocationUiState()
}

@Composable
fun LocationScreen() {
    val context = LocalContext.current
    var uiState by remember { mutableStateOf<LocationUiState>(LocationUiState.WaitingForData) }

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] ?: false
        hasLocationPermission = fineGranted && coarseGranted

        uiState = if (hasLocationPermission) LocationUiState.WaitingForData else LocationUiState.PermissionDenied
    }

    LaunchedEffect(Unit) {
        if (!hasLocationPermission) {
            uiState = LocationUiState.PermissionMissing
            locationPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    var currentDistance by remember { mutableStateOf(0f) }
    var currentSpeed by remember { mutableStateOf(0f) }
    var isTracking by remember { mutableStateOf(false) }

    val locationSensorManager = remember {
        LocationSensorManager(
            context = context,
            onLocationUpdate = { distance, speed ->
                currentDistance = distance
                currentSpeed = speed
                uiState = LocationUiState.Active(distanceMeters = distance, speedMps = speed)
            },
            onError = { }
        )
    }

    Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colors.background),
        contentAlignment = Alignment.Center
    ) {
        when (uiState) {
            is LocationUiState.PermissionMissing -> Text("Requesting GPS...", modifier = Modifier.padding(16.dp))
            is LocationUiState.PermissionDenied -> Text("GPS denied.\nEnable in settings.", modifier = Modifier.padding(16.dp))
            is LocationUiState.WaitingForData, is LocationUiState.Active -> {
                DistanceSpeedScreen(
                    distanceInMeters = currentDistance,
                    averageSpeedMps = currentSpeed,
                    isTracking = isTracking,
                    onToggleTracking = {
                        if (isTracking) {
                            locationSensorManager.stop()
                            isTracking = false
                        } else {
                            locationSensorManager.start()
                            isTracking = true
                        }
                    }
                )
            }
        }
    }
}

// SCREEN 3: HR ALERTS & THRESHOLDS
@Composable
fun AlertScreen(viewModel: HrViewModel) {
    // Observe the data
    val minHr by viewModel.minHr.collectAsState()
    val maxHr by viewModel.maxHr.collectAsState()

    Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colors.background),
        contentAlignment = Alignment.Center
    ) {
        // Display UI component and connect the save button
        HrSettingsScreen(
            initialMin = minHr,
            initialMax = maxHr,
            onSave = { min, max ->

                viewModel.startAndSaveMonitoring(min, max)
            }


        )
    }

}

// SCREEN 4: Hourly BPM Averages Graph
sealed class HourlyAvgUiState {
    object PermissionMissing : HourlyAvgUiState()
    object PermissionDenied : HourlyAvgUiState()
    object WaitingForData : HourlyAvgUiState()
    data class Active(val hourlyAverages: Map<Int, Int>) : HourlyAvgUiState()
}

@Composable
fun HourlyAvgScreen() {
    val context = LocalContext.current
    val heartRateHistory = remember { HeartRateHistory.getInstance(context) }
    var uiState by remember { mutableStateOf<HourlyAvgUiState>(HourlyAvgUiState.WaitingForData) }

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.BODY_SENSORS) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted: Boolean ->
        hasPermission = granted
        uiState = if (granted) HourlyAvgUiState.WaitingForData else HourlyAvgUiState.PermissionDenied
    }

    LaunchedEffect(Unit) {
        if (!hasPermission) {
            uiState = HourlyAvgUiState.PermissionMissing
            permissionLauncher.launch(Manifest.permission.BODY_SENSORS)
        }
    }

    val sensorManager = remember {
        HeartRateSensorManager(
            context = context,
            onHeartRate = { newBpm ->
                if (newBpm !in 30..280) return@HeartRateSensorManager
                heartRateHistory.addSample(newBpm)
                uiState = HourlyAvgUiState.Active(heartRateHistory.calculateHourlyAverage())
            },
            onError = { }
        )
    }

    DisposableEffect(hasPermission) {
        if (hasPermission) sensorManager.start()
        onDispose { sensorManager.stop() }
    }

    Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colors.background),
        contentAlignment = Alignment.Center
    ) {
        when (val state = uiState) {
            is HourlyAvgUiState.PermissionMissing -> Text("Requesting heart sensor...", modifier = Modifier.padding(16.dp))
            is HourlyAvgUiState.PermissionDenied -> Text("Heart sensor denied.\nEnable in settings.", modifier = Modifier.padding(16.dp))
            is HourlyAvgUiState.WaitingForData -> HourlyAverageGraph(heartRateHistory.calculateHourlyAverage())
            is HourlyAvgUiState.Active -> HourlyAverageGraph(state.hourlyAverages)
        }
    }
}
