package com.sargam.backgroundnotifier.service

import android.content.Context
import android.content.Intent
import android.util.Log

/** The only place that sends commands to [NotifierService]. */
object NotifierController {

    private const val TAG = "NotifierController"

    /** Returns false if Android refused to start the service. */
    fun start(context: Context): Boolean = try {
        context.startForegroundService(Intent(context, NotifierService::class.java))
        true
    } catch (e: IllegalStateException) {
        Log.w(TAG, "Could not start the service", e)
        false
    }

    /**
     * Stop is sent as a command instead of calling stopService(). Commands are handled
     * in order, so a fast Start then Stop cannot destroy the service before it has
     * called startForeground(), which would crash the app.
     */
    fun stop(context: Context) {
        try {
            context.startService(
                Intent(context, NotifierService::class.java)
                    .setAction(NotifierService.ACTION_STOP),
            )
        } catch (e: IllegalStateException) {
            Log.w(TAG, "Could not send stop, stopping directly", e)
            context.stopService(Intent(context, NotifierService::class.java))
        }
    }
}
