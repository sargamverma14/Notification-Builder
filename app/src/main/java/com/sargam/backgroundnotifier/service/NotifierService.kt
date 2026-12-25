package com.sargam.backgroundnotifier.service

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import com.sargam.backgroundnotifier.data.NotifierPreferences
import com.sargam.backgroundnotifier.notification.Notifications
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Foreground service that posts the reminders.
 *
 * It holds a partial wake lock because a foreground service alone does not keep
 * the CPU awake: with the screen off, coroutine delays would stretch.
 */
class NotifierService : Service() {

    private val scope = MainScope()
    private var tickerJob: Job? = null

    private lateinit var preferences: NotifierPreferences
    private lateinit var notifications: Notifications
    private lateinit var wakeLock: PowerManager.WakeLock

    override fun onCreate() {
        super.onCreate()
        preferences = NotifierPreferences(this)
        notifications = Notifications(this).apply { createChannels() }
        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "BackgroundNotifier:ticker")
            .apply { setReferenceCounted(false) }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // intent is null when Android recreates a sticky service after killing it.
        if (intent?.action == ACTION_STOP) return shutDown(startId)

        // Must go foreground before anything else, even if we are about to stop.
        if (!enterForeground() || !preferences.isEnabled) return shutDown(startId)

        startTicking()
        return START_STICKY
    }

    /** Does nothing if already running, so repeated starts never create two timers. */
    private fun startTicking() {
        if (tickerJob?.isActive == true) return
        keepCpuAwake()
        tickerJob = scope.launch {
            runReminderSchedule(SystemClock::elapsedRealtime) {
                keepCpuAwake()
                if (preferences.isEnabled) {
                    notifications.showReminder(preferences.nextCount())
                }
            }
        }
    }

    /** The timeout is a safety net: the lock frees itself if ticks ever stop. */
    private fun keepCpuAwake() = wakeLock.acquire(INTERVAL_MS * 2)

    private fun enterForeground(): Boolean = try {
        val notification = notifications.serviceNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                Notifications.SERVICE_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(Notifications.SERVICE_ID, notification)
        }
        true
    } catch (e: IllegalStateException) {
        // Android 12+ can refuse a foreground start made from the background.
        Log.w(TAG, "Could not enter the foreground", e)
        false
    }

    private fun shutDown(startId: Int): Int {
        stopTicking()
        stopForeground(STOP_FOREGROUND_REMOVE)
        // With startId, a newer Start command already in the queue keeps the service alive.
        stopSelf(startId)
        return START_NOT_STICKY
    }

    private fun stopTicking() {
        tickerJob?.cancel()
        tickerJob = null
        if (wakeLock.isHeld) wakeLock.release()
    }

    override fun onDestroy() {
        stopTicking()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_STOP = "com.sargam.backgroundnotifier.STOP"
        private const val TAG = "NotifierService"
    }
}
