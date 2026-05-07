package com.example.wearosapp.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.util.Calendar

/**
 * Store Heart Rate (BPM) Data here from the watch into the model.
 * Uses the SQL Interface built in on Android
 */
class HeartRateHistory(context: Context) : SQLiteOpenHelper(context, "heart_rate.db", null, 1) {
    // Time -> BPM
    // 1. This runs once to physically create the table on the watch's hard drive
    override fun onCreate(db: SQLiteDatabase) {
        val createTable = """
            CREATE TABLE heart_rate_history (
                timestamp INTEGER PRIMARY KEY, 
                bpm INTEGER
            )
        """.trimIndent()
        db.execSQL(createTable)


        // (us-6) ADDING a new Persistent HIA table
        val createHIATable = """
            CREATE TABLE high_impact_activity (
                date INTEGER PRIMARY KEY,
                total_hia_seconds INTEGER DEFAULT 0
            )
        """.trimIndent()
        db.execSQL(createHIATable)
    }

    // Not needed for this app but included for completeness for the SQL Interface
    override fun onUpgrade(db: SQLiteDatabase?, oldVersion: Int, newVersion: Int) {

    }


    // Creates a SINGLE DB connection for all currently in Main Activity and in HIATrackingService (simplifies layering)
    companion object {
        @Volatile
        private var INSTANCE: HeartRateHistory? = null

        fun getInstance(context: Context): HeartRateHistory {
            return INSTANCE ?: synchronized(this) {
                val instance = HeartRateHistory(context.applicationContext)
                INSTANCE = instance
                instance
            }
        }
    }

    // 2. Add a new row to the database
    // The default parameter allows the app to just pass 'bpm',
    // while tests can pass both 'bpm' and 'timestamp'.
    fun addSample(bpm: Int, timestamp: Long = System.currentTimeMillis()) {
        val db = this.writableDatabase

        val values = ContentValues().apply {
            put("timestamp", timestamp)
            put("bpm", bpm)
        }

        // Use insertWithOnConflict so if two readings happen at the exact
        // same millisecond, the newer one overwrites the older one instead of failing.
        db.insertWithOnConflict(
            "heart_rate_history",
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        )

        db.close()
    }

    // 3. Query the database for the daily average
    fun calculateDailyAvg(): Int {
        val db = this.readableDatabase
        val midnight = getMidnightInstance()

        // Run the SQL Query
        val cursor = db.rawQuery(
            "SELECT AVG(bpm) FROM heart_rate_history WHERE timestamp >= ?",
            arrayOf(midnight.toString())
        )

        var avg = -1

        // Read the result
        if (cursor.moveToFirst()) {
            if (!cursor.isNull(0)) {
                avg = cursor.getInt(0)
            }
        }

        cursor.close()
        db.close()
        return avg
    }



    /**
     * Calculates the average BPM for all HOURS. (us-3)
     * Returns a MAP of hour -> AVG BPM; or Empty MAP if no Data is available.
     */
    fun calculateHourlyAverage(): Map<Int, Int> {
        val db = this.readableDatabase

        // Find Midnight (same as above)  [Extract later on]
        val midnight = getMidnightInstance()

        // Run the SQL Query
        val cursor = db.rawQuery(
            "SELECT timestamp, bpm FROM heart_rate_history WHERE timestamp >= ?",
            arrayOf(midnight.toString())
        )

        val hourlyBuckets = mutableMapOf<Int, MutableList<Int>>() // Hour -> List of BPMs

        // Sort BPMs by hour
        if (cursor.moveToFirst()) {
            do {
                val timeStamp = cursor.getLong(0)   // Time Column
                val bpm = cursor.getInt(1)         // bpm column

                // Find Hour this BPM reading belongs to
                val cal = Calendar.getInstance().apply { timeInMillis = timeStamp }
                val hour = cal.get(Calendar.HOUR_OF_DAY)


                // make bucket-list for this hour if not already in place!
                if (!hourlyBuckets.containsKey(hour)) {
                    hourlyBuckets[hour] = mutableListOf()
                }

                // Add bpm to its Hour-Bucket
                hourlyBuckets[hour]?.add(bpm)

            } while (cursor.moveToNext())
        }
        cursor.close()
        db.close()


        val hourlyAverages = mutableMapOf<Int, Int>()   // Map of: Hour -> Avg
        for ((hour, bpms) in hourlyBuckets) {
            val avg = bpms.average().toInt()
            hourlyAverages[hour] = avg
        }

        return hourlyAverages
    }

    // (us-6) Add new row to the HIA table
    fun addHighImpactTimeToday(sessionSeconds : Long) {
        if (sessionSeconds <= 0) return  // empty so BREAK

        val db =this.writableDatabase
        val todayMidnight = getMidnightInstance()

        var currentTotal = 0L
        val cursor = db.rawQuery(
            "SELECT total_hia_seconds FROM high_impact_activity WHERE date = ?",
            arrayOf(todayMidnight.toString())
        )

        if (cursor.moveToFirst()) {
            currentTotal = cursor.getLong(0)
        }
        cursor.close()

        // Add new session to existing total
        val newTotal = currentTotal + sessionSeconds

        // Resave total session time
        val values = ContentValues().apply {
            put("date", todayMidnight)
            put("total_hia_seconds", newTotal)
        }

        db.insertWithOnConflict(
            "high_impact_activity",
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        )

        db.close()
    }

    // Grabs value from TODAY (prevents before MIDNIGHT [standard]) (us-6)
    fun getTodayHighImpactTotal(): Long {
        val db = this.readableDatabase
        val todayMidnight = getMidnightInstance()
        var total = 0L // Placeholder

        val cursor = db.rawQuery(
            "SELECT total_hia_seconds FROM high_impact_activity WHERE date = ?",
            arrayOf(todayMidnight.toString())
        )

        if(cursor.moveToFirst()) {
            total = cursor.getLong(0)
        }

        cursor.close()
        db.close()
        return total
    }


    // Extracted Helper function to Find Midnight
    private fun getMidnightInstance(): Long {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val midnight = calendar.timeInMillis
        return midnight
    }
}