package com.sargam.backgroundnotifier.service

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReminderTickerTest {

    @Test
    fun `first tick is after 5 seconds, then every 30 seconds`() = runTest {
        val ticks = mutableListOf<Long>()
        val job = launch {
            runReminderSchedule({ testScheduler.currentTime }) {
                ticks += testScheduler.currentTime
            }
        }

        advanceTimeBy(65_000)
        runCurrent()
        job.cancel()

        assertEquals(listOf(5_000L, 35_000L, 65_000L), ticks)
    }

    @Test
    fun `no tick after cancel`() = runTest {
        var ticks = 0
        val job = launch { runReminderSchedule({ testScheduler.currentTime }) { ticks++ } }

        advanceTimeBy(4_000)
        job.cancel()
        advanceTimeBy(60_000)

        assertEquals(0, ticks)
    }
}
