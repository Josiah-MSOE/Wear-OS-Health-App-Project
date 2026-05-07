package com.example.wearosapp.tests

import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BreakIntervalSchedulingTest {
    private fun calculateDuration(hour: Int, minute: Int, currMillis: Long): Long {
        val now = Calendar.getInstance().apply { timeInMillis = currMillis }
        val target = Calendar.getInstance().apply {
            timeInMillis = currMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (target.before(now)) {
            target.add(Calendar.DAY_OF_YEAR, 1)
        }

        return target.timeInMillis - now.timeInMillis
    }

    @Test
    fun `test duration calculation for later today`() {
        val now = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val duration = calculateDuration(10, 30, now)

        assertEquals(30 * 60 * 1000L, duration)
    }

    @Test
    fun `test duration calculation for next day`() {
        val now = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 22)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val duration = calculateDuration(8, 0, now)

        assertEquals(10 * 60 * 60 * 1000L, duration)
        assertTrue("Duration should be positive", duration > 0)
    }

    @Test
    fun `test duration for exactly now defaults to 24 hours`() {
        val now = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 5) // Want to make sure it's a little past the minute
        }.timeInMillis

        val duration = calculateDuration(12, 0, now)

        assertTrue(duration > 23 * 60 * 60 * 1000L)
    }

}