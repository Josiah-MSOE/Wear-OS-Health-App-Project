package com.example.wearosapp.view

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.wearosapp.data.WristInfoStorage
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * View model used to for screen to storage communication
 * @param
 */
class WristViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = WristInfoStorage(application)

    val isLeftWrist: StateFlow<Boolean> = storage.isLeftWrist.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    /**
     * Saves the wrist preference and puts it in storage
     * @param isLeftWrist Flag to check which wrist is selected
     */
    fun saveWristPreference(isLeftWrist: Boolean) {
        viewModelScope.launch {
            storage.saveWristInfo(isLeftWrist)
        }
    }
}