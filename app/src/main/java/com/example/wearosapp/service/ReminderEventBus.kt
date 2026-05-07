package com.example.wearosapp.service

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Global event bus that's used to carry notification updates across UIs and interfaces
 */
object ReminderEventBus {

    // SharedFlow that's used to broadcast the ID of a completed reminder
    private val _reminderFinished = MutableSharedFlow<Int>(extraBufferCapacity = 1)
    val reminderFinished = _reminderFinished.asSharedFlow()

    /**
     * Broadcasts the reminder completion event
     * @param id ID of the reminder
     */
    fun postReminderFinished(id: Int) {
        _reminderFinished.tryEmit(id)
    }
}