package com.example.wearosapp.presentation

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Switch
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.ToggleChip
import com.example.wearosapp.view.WristViewModel

/**
 * Setting screen for setting up wrist orientation. Simple toggle
 */
@Composable
fun WristSettingsScreen() {
    val context = LocalContext.current

    // Setting up view model for storage communication
    val wristViewModel: WristViewModel = viewModel(
        factory = ViewModelProvider.AndroidViewModelFactory.getInstance(
            context.applicationContext as Application
        )
    )

    // Variable for collecting which wrist watch is on
    val isLeftWrist by wristViewModel.isLeftWrist.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colors.background),
        contentAlignment = Alignment.Center
    ) {
        Column (
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(text = if (isLeftWrist) "Left Wrist" else "Right Wrist")

            Spacer(modifier = Modifier.height(8.dp))

            // Toggle used to select which wrist the user wishes to select
            ToggleChip(
                checked = isLeftWrist,
                onCheckedChange = { wristViewModel.saveWristPreference(it) },
                label = { Text("Wrist") },
                toggleControl = {
                    Switch(
                        checked = isLeftWrist,
                        onCheckedChange = null
                    )
                }
            )
        }
    }
}