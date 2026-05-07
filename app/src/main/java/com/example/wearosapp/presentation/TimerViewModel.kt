package com.example.wearosapp.presentation

import android.app.Application
import android.content.Context
import android.os.CountDownTimer
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.wearosapp.service.ReminderEventBus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// Singleton datastore instance
val Context.dataStore by preferencesDataStore(name = "break_reminders")

/**
 * Handles the the time information that needs to be utilized for sending out break alerts
 * @param application Threshold app
 */
class TimerViewModel(application: Application) : AndroidViewModel(application) {

    private val REMINDERS_KEY = stringPreferencesKey("reminders")

    // Provides an observable stream of the current reminder list for the Compose UI
    private val _reminders = MutableStateFlow<List<BreakReminder>>(emptyList())
    val reminders: StateFlow<List<BreakReminder>> = _reminders

    private val _timeLeft = MutableLiveData<Long>()
    val timeLeft: LiveData<Long> = _timeLeft

    private val _breakTriggered = MutableLiveData<Boolean>()
    val breakTriggered: LiveData<Boolean> = _breakTriggered

    private var countDownTimer: CountDownTimer? = null

    init {
        loadReminders()
        viewModelScope.launch {
            ReminderEventBus.reminderFinished.collect { id ->
                deleteReminder(id)
            }
        }
    }

    /**
     * Loads saved reminders from the datastore and updates the UI state
     */
    private fun loadReminders() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            getApplication<Application>().dataStore.data.collect { prefs ->
                val json = prefs[REMINDERS_KEY] ?: "[]"
                val loaded = Json.decodeFromString(kotlinx.serialization.builtins.ListSerializer(BreakReminder.serializer()), json)
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    _reminders.value = loaded
                }
            }
        }
    }

    /**
     * Adds a new break reminder to the list
     * @param hour Hour of the given time
     * @param minute Minute of the given time
     * @param isAM Flag on if the current time in am or pm
     * @param id ID used to identify particular time
     */
    fun addReminder(hour: Int, minute: Int, isAM: Boolean, id: Int) {
        viewModelScope.launch {
            val newReminder = BreakReminder(
                id = id,
                hour = hour,
                minute = minute,
                isAM = isAM
            )
            val updated = _reminders.value + newReminder
            saveReminders(updated)
        }
    }

    /**
     * Removes a reminder depending on the id of the reminder that's passed
     * @param id ID of the reminder to be removed
     */
    fun deleteReminder(id: Int) {
        viewModelScope.launch {
            val updated = _reminders.value.filter { it.id != id }
            saveReminders(updated)
        }
    }

    /**
     * Helper used to write the current list of reminders to the datastore as a JSON
     */
    private suspend fun saveReminders(reminder: List<BreakReminder>) {
        getApplication<Application>().dataStore.edit { prefs ->
            prefs[REMINDERS_KEY] = Json.encodeToString(kotlinx.serialization.builtins.ListSerializer(BreakReminder.serializer()), reminder)
        }
        _reminders.value = reminder
    }

    /**
     * Starts a timer for when the notification should go off
     */
    fun startTimer(durationMillis: Long) {
        countDownTimer?.cancel()
        countDownTimer = object : CountDownTimer(durationMillis, 1000) {

            override fun onTick(millisUntilFinished: Long) {
                _timeLeft.value = millisUntilFinished
            }

            override fun onFinish() {
                _timeLeft.value = 0
                _breakTriggered.value = true  // Signals break time
            }
        }.start()
    }

    fun resetBreakTrigger() {
        _breakTriggered.value = false
    }

    override fun onCleared() {
        super.onCleared()
        countDownTimer?.cancel()
    }
}

/**
 * Data model representing a scheduled break
 */
@Serializable
data class BreakReminder(
    val id: Int,
    val hour: Int,
    val minute: Int,
    val isAM: Boolean
) {
    fun toTotalMinutes() : Int {
        if (!isAM && hour != 12) {
            return (hour + 12) * 60 + minute
        } else if (isAM && hour == 12) {
            return minute
        } else {
            return hour * 60 + minute
        }
    }

    /**
     * Formats the reminder for display in the UI list
     */
    fun toDisplayString(): String {
        return "%02d:%02d %s".format(hour, minute, if (isAM) "AM" else "PM")
    }
}