package com.sargam.backgroundnotifier.data

import android.content.Context

/**
 * The single source of truth for "are notifications on?".
 * It survives process death and reboot, unlike anything held in memory.
 */
class NotifierPreferences(context: Context) {

    private val prefs =
        context.applicationContext.getSharedPreferences("notifier", Context.MODE_PRIVATE)

    val isEnabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, false)

    /** Turns notifications on. A new session starts counting from 1 again. */
    fun enable() {
        if (isEnabled) return
        prefs.edit().putBoolean(KEY_ENABLED, true).putInt(KEY_COUNT, 0).apply()
    }

    fun disable() {
        prefs.edit().putBoolean(KEY_ENABLED, false).apply()
    }

    /** Persisted so the count carries on after a process restart or reboot. */
    fun nextCount(): Int {
        val next = prefs.getInt(KEY_COUNT, 0) + 1
        prefs.edit().putInt(KEY_COUNT, next).apply()
        return next
    }

    private companion object {
        const val KEY_ENABLED = "enabled"
        const val KEY_COUNT = "count"
    }
}
