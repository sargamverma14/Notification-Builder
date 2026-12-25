package com.sargam.backgroundnotifier.notification

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.sargam.backgroundnotifier.MainActivity
import com.sargam.backgroundnotifier.R

/** Everything about building and posting notifications. */
class Notifications(private val context: Context) {

    private val manager = context.getSystemService(NotificationManager::class.java)

    /** Safe to call repeatedly: creating an existing channel changes nothing. */
    fun createChannels() {
        manager.createNotificationChannels(
            listOf(
                NotificationChannel(
                    CHANNEL_REMINDERS,
                    context.getString(R.string.channel_reminders),
                    NotificationManager.IMPORTANCE_HIGH,
                ),
                NotificationChannel(
                    CHANNEL_SERVICE,
                    context.getString(R.string.channel_service),
                    NotificationManager.IMPORTANCE_LOW,
                ),
            ),
        )
    }

    fun hasPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    /** False if the user blocked the whole app or just the reminders channel. */
    fun canShowReminders(): Boolean {
        createChannels()
        val channel = manager.getNotificationChannel(CHANNEL_REMINDERS)
        return hasPermission() &&
            manager.areNotificationsEnabled() &&
            channel?.importance != NotificationManager.IMPORTANCE_NONE
    }

    /** The permanent notification Android requires for a foreground service. */
    fun serviceNotification(): Notification {
        val builder = baseBuilder(CHANNEL_SERVICE)
            .setContentTitle(context.getString(R.string.service_title))
            .setContentText(context.getString(R.string.service_text))
            .setOngoing(true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
        }
        return builder.build()
    }

    /** Reuses one ID, so the latest count replaces the previous one and alerts again. */
    fun showReminder(count: Int) {
        val notification = baseBuilder(CHANNEL_REMINDERS)
            .setContentTitle(context.getString(R.string.reminder_title))
            .setContentText(context.getString(R.string.reminder_text, count))
            .setAutoCancel(true)
            .build()
        manager.notify(REMINDER_ID, notification)
    }

    private fun baseBuilder(channelId: String) =
        Notification.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(openAppIntent())

    private fun openAppIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    companion object {
        const val SERVICE_ID = 1
        private const val REMINDER_ID = 2
        private const val CHANNEL_REMINDERS = "reminders"
        private const val CHANNEL_SERVICE = "service"
    }
}
