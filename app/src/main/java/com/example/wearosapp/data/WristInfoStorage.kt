package com.example.wearosapp.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Stores wrist information. When the user changes which wrist is being used,
 * saves that information for whenever the user opens the watch
 * @param context Grabs context for the app
 */
class WristInfoStorage(private val context: Context) {

    //DataStore val to keep information retained
    private val dataStore = context.dataStore

    //Checks if user currently has the left wrist selected. Defaults to left wrist
    val isLeftWrist: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[IS_LEFT_WRIST_KEY] ?: true
    }

    /**
     * Saves the information of what wrist the user has selected
     * @param isLeftWrist Flag to check which wrist is selected
     */
    suspend fun saveWristInfo(isLeftWrist: Boolean) {
    dataStore.edit { preferences ->
        preferences[IS_LEFT_WRIST_KEY] = isLeftWrist
        }
    }

    companion object {
        private val IS_LEFT_WRIST_KEY = booleanPreferencesKey("is_left_wrist")
    }
}

//File level extension
val Context.dataStore by preferencesDataStore(name = "wrist_settings")