package com.example.wearosapp.tests

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.wearosapp.presentation.BreakReminderHapticBehavior
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BreakReminderHapticBehaviorTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    // ✅ Does it run without crashing?
    @Test
    fun `triggerBreakHaptic does not throw an exception`() {
        BreakReminderHapticBehavior.triggerBreakHaptic(context)
    }

    // ✅ Can it be called repeatedly without crashing?
    @Test
    fun `triggerBreakHaptic can be called multiple times safely`() {
        repeat(3) {
            BreakReminderHapticBehavior.triggerBreakHaptic(context)
        }
    }

}