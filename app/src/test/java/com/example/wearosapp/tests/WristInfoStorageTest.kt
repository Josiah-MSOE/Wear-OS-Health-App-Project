package com.example.wearosapp.tests

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.wearosapp.data.WristInfoStorage
import com.example.wearosapp.data.dataStore
import junit.framework.TestCase.assertFalse
import junit.framework.TestCase.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.intArrayOf

/**
 * us-5 Tests for Wrist Orientation Storage
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)   // Allows us to use ApplicationProvider for Context
@Config(sdk = [34])
class WristInfoStorageTest {
    private lateinit var context: Context
    private lateinit var wristInfoStorage: WristInfoStorage

    @Before
    fun setup() {
        // Grab the mock context provided by AndroidX Test
        context = ApplicationProvider.getApplicationContext()
        wristInfoStorage = WristInfoStorage(context)
    }

    @After
    fun teardown() = runTest {
        // CRITICAL: Clear the DataStore after each test to prevent state bleeding
        // between tests, which causes flaky test failures.
        context.dataStore.edit { it.clear() }
    }

    @Test
    fun `default wrist preference should be left wrist (true)`() = runTest {
        // Act: Read the first emitted value from the Flow
        val isLeftWrist = wristInfoStorage.isLeftWrist.first()

        // Assert: Your code states it defaults to true
        assertTrue("Default should be true (Left Wrist)", isLeftWrist)
    }

    @Test
    fun `change to right wrist`() = runTest {
        wristInfoStorage.saveWristInfo(false)

        val isLeftWrist = wristInfoStorage.isLeftWrist.first()
        assertFalse("Right wrist should be TRUE now, Left Wrist false", isLeftWrist)
    }

    @Test
    fun `change to BACK left wrist`() = runTest {
        wristInfoStorage.saveWristInfo(false)  // default is tested to be LEFT on start
        wristInfoStorage.saveWristInfo(true) // from right back to LEFT

        val isLeftWrist = wristInfoStorage.isLeftWrist.first()
        assertTrue("Back Left wrist should be TRUE now", isLeftWrist)
    }

}