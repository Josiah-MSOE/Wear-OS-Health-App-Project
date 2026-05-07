package com.example.wearosapp.tests

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.mock
import com.example.wearosapp.presentation.TimerViewModel

class TimerViewModelTest {

    @get:Rule
    val instantTaskRule = InstantTaskExecutorRule()

    private lateinit var viewModel: TimerViewModel

    @Before
    fun setup() {
        viewModel = TimerViewModel(mock())
    }

    // Does the timer actually start?
    @Test
    fun `timer starts and emits timeLeft`() {
        viewModel.startTimer(5000L)
        assertNotNull(viewModel.timeLeft.value)
    }

    // Does it NOT trigger break early?
    @Test
    fun `breakTriggered is not true before timer finishes`() {
        viewModel.startTimer(10000L)
        assertNotEquals(true, viewModel.breakTriggered.value)
    }

    // Does the break signal fire when timer ends?
    @Test
    fun `breakTriggered becomes true when timer finishes`() {
        viewModel.startTimer(1L) // 1ms — finishes instantly
        Thread.sleep(200)
        assertEquals(true, viewModel.breakTriggered.value)
    }

    //  Does reset actually clear the break signal?
    @Test
    fun `resetBreakTrigger sets breakTriggered to false`() {
        viewModel.startTimer(1L)
        Thread.sleep(200)
        viewModel.resetBreakTrigger()
        assertNotEquals(true, viewModel.breakTriggered.value)
    }

    // Does starting a new timer cancel the old one?
    @Test
    fun `restarting timer does not run two timers at once`() {
        viewModel.startTimer(60000L)
        viewModel.startTimer(10000L)
        val value = viewModel.timeLeft.value!!
        assertTrue(value <= 10000L)
    }
}