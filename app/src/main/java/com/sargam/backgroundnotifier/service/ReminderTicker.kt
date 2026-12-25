package com.sargam.backgroundnotifier.service

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive

const val FIRST_DELAY_MS = 5_000L
const val INTERVAL_MS = 30_000L

/**
 * Calls [onTick] after [FIRST_DELAY_MS] and then every [INTERVAL_MS] until cancelled.
 *
 * Each delay is measured against a fixed schedule rather than "30 s after the last
 * tick finished", so small delays do not add up over time. If the process was
 * stalled for a long time, missed ticks are skipped instead of fired in a burst.
 *
 * [now] must be a monotonic clock in milliseconds.
 */
suspend fun runReminderSchedule(now: () -> Long, onTick: () -> Unit) {
    var nextAt = now() + FIRST_DELAY_MS
    while (true) {
        delay(nextAt - now())
        currentCoroutineContext().ensureActive()
        onTick()
        nextAt += INTERVAL_MS
        if (nextAt <= now()) nextAt = now() + INTERVAL_MS
    }
}
