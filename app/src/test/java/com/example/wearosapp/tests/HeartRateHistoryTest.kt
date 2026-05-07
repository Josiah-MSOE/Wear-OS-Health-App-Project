package com.example.wearosapp.tests

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.wearosapp.data.HeartRateHistory
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.Calendar
import org.robolectric.annotation.Config

/**
 * Robolectric runs these tests on your computer's JVM but fakes the Android OS,
 * allowing us to test real SQLite queries instantly without an emulator.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HeartRateHistoryTest {

    private lateinit var context: Context
    private lateinit var historyDb: HeartRateHistory

    @Before
    fun setup() {
        // Grab the fake Robolectric Android context
        context = ApplicationProvider.getApplicationContext()

        // Wipes out any old test databases from the hard drive before starting a new test [all Tables]
        context.deleteDatabase("heart_rate.db")

        historyDb = HeartRateHistory(context)
    }

    @After
    fun teardown() {
        // Close the connection and delete the file after the test finishes
        historyDb.close()
        context.deleteDatabase("heart_rate.db")
    }

    @Test
    fun calculateDailyAvg_returnsNegativeOne_whenDatabaseIsEmpty() {
        val avg = historyDb.calculateDailyAvg()
        assertEquals("Expected -1 for an empty database", -1, avg)
    }

    @Test
    fun calculateDailyAvg_calculatesCorrectAverage_forTodaySamples() {
        val now = System.currentTimeMillis()

        // Insert three samples
        historyDb.addSample(70, now)
        historyDb.addSample(80, now + 1000)
        historyDb.addSample(90, now + 2000)

        // The SQL query should execute AVG() and return exactly 80
        val avg = historyDb.calculateDailyAvg()
        assertEquals(80, avg)
    }

    @Test
    fun calculateDailyAvg_truncatesDecimals_whenAveraging() {
        val now = System.currentTimeMillis()

        // 70 + 75 = 145. Divided by 2 is 72.5.
        // Because the 'bpm' column is an INTEGER, SQLite's AVG() or cursor.getInt()
        // will naturally truncate the decimal, returning 72.
        historyDb.addSample(70, now)
        historyDb.addSample(75, now + 1000)

        val avg = historyDb.calculateDailyAvg()
        assertEquals(72, avg)
    }

    @Test
    fun calculateDailyAvg_ignoresSamples_fromYesterday() {
        // Find exact midnight for today
        val midnight = getMidnightInstance()

        // 1. Add a sample from 1 millisecond BEFORE midnight (Yesterday)
        historyDb.addSample(150, midnight - 1)

        // 2. Add a sample from 1 second AFTER midnight (Today)
        historyDb.addSample(80, midnight + 1000)

        // The database should execute: "WHERE timestamp >= midnight"
        // It must completely ignore the 150 from yesterday.
        val avg = historyDb.calculateDailyAvg()
        assertEquals("Expected 80, yesterday's data should be ignored", 80, avg)
    }

    @Test
    fun addSample_handlesDuplicateTimestamps_withoutCrashing() {
        val exactSameMillisecond = System.currentTimeMillis()

        // First insert works fine
        historyDb.addSample(75, exactSameMillisecond)

        // Second insert with the SAME primary key will throw a SQLiteConstraintException!
        historyDb.addSample(80, exactSameMillisecond)

        // If it doesn't crash, we want to ensure it kept the newest data (80)
        val avg = historyDb.calculateDailyAvg()
        assertEquals(80, avg)
    }

    @Test
    fun calculateDailyAvg_includesSamples_fromExactMidnight() {
        // Find exact midnight for today
        val midnight = getMidnightInstance()

        // Insert exactly on the millisecond of midnight
        historyDb.addSample(75, midnight)

        // The query uses "timestamp >= midnight", so it MUST include this 75
        val avg = historyDb.calculateDailyAvg()
        assertEquals("Expected 75, exact midnight must be included in today's average", 75, avg)
    }


    @Test
    fun calculateDailyAvg_returnsNegativeOne_whenOnlyOldDataExists() {
        val midnight = getMidnightInstance()

        // Add multiple samples, all from yesterday or earlier
        historyDb.addSample(70, midnight - 1000)
        historyDb.addSample(80, midnight - 5000)
        historyDb.addSample(90, midnight - 100000)

        // Since there is NO data for today, it must safely return -1
        val avg = historyDb.calculateDailyAvg()
        assertEquals("Expected -1 because all data is strictly from before midnight", -1, avg)
    }


    // Tests from us-3 for Hourly Averages calculation

    @Test
    fun calculateHourlyAverage_noDataAvailable() {
        val hourlyAverages = historyDb.calculateHourlyAverage()
        assertEquals("No data available, expected empty map",
                    mapOf<Int, Int>(), hourlyAverages)
    }

    @Test
    fun calculateHourlyAverage_multipleHoursWithSamples() {
        // Hour Time set to exactly 12:00 PM (Noon)
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val noonMs = calendar.timeInMillis
        val elevenAmMs = noonMs - 3600000L // Exactly 1 hour earlier (3,600,000 ms)

        // Add multiple samples in ONE Hour
        historyDb.addSample(100, noonMs + 1000)
        historyDb.addSample(80, noonMs + 5000)

        // Sample in PREVIOUS Hour [should be EXCLUDED from AVG]
        historyDb.addSample(70, elevenAmMs + 1000)

        // Calculate Averages for each Hour in DB
        val hourlyAverages = historyDb.calculateHourlyAverage()

        assertEquals(90, hourlyAverages[12])  // Average at Hour 12 (Noon)
        assertEquals(70, hourlyAverages[11])  // Average at Hour 11 (11am)

        // Only 2 hours in total with DATA, so only should be 2 Averages
        assertEquals(2, hourlyAverages.size)
    }

    @Test
    fun calculateHourlyAverage_afterMidnightReset() {
        val midnight = getMidnightInstance()

        // Add BPM Data after Midnight (today)
        historyDb.addSample(100, midnight + 1000)
        historyDb.addSample(80, midnight + 5000)
        historyDb.addSample(95, midnight + 8000)

        // Sample in PREVIOUS day (before midnight)
        historyDb.addSample(70, midnight - 3600000L)

        // Calculate Averages for each Hour in DB
        val hourlyAverages = historyDb.calculateHourlyAverage()

        assertEquals(91, hourlyAverages[0])  // Average after midnight
        assertNull("No data from Previous day", hourlyAverages[23])  // Average at (11 PM)

        // Only 1hr in total with BPM DATA after midnight, so only should be 1 Averages!
        assertEquals(1, hourlyAverages.size)
    }

    // Tests from us-6 for the new High-Impact activity Table (Total HIA Time per day storage; retrieving Today's time [after midnight])
    @Test
    fun getTodayHighImpactSeconds_noData() {
        val todayHIATotal = historyDb.getTodayHighImpactTotal()
        assertEquals("No HIA time yet today",0L, todayHIATotal)
    }

    @Test
    fun addHighImpactTimeToday() {
        historyDb.addHighImpactTimeToday(1000L)
        historyDb.addHighImpactTimeToday(50L)  // Multiple different HIA Sessions
        historyDb.addHighImpactTimeToday(100L)

        // Upsert will should add ALL times in one total for the same day
        val expectedHIATime = 1000L + 50L + 100L
        assertEquals(expectedHIATime, historyDb.getTodayHighImpactTotal())
    }

    @Test
    fun highImpactRetrieval_afterMidnight() {
        val midnight = getMidnightInstance()

        // Simulate HIA Data from "yesterday" in the DB
        val yesterdayCalendar = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -1) // Go back exactly one day
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val yesterdayMidnight = yesterdayCalendar.timeInMillis

        // insert into DB
        val db = historyDb.writableDatabase
        val values = android.content.ContentValues().apply {
            put("date", yesterdayMidnight)
            put("total_hia_seconds", 5000L)
        }
        db.insert("high_impact_activity", null, values)

        // Zero time should be logged today, therefore it will not show on the screen
        assertEquals(0L, historyDb.getTodayHighImpactTotal())

    }


    // Helper Function to Find exact midnight for today
    private fun getMidnightInstance(): Long {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }
}