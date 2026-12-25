package com.sargam.backgroundnotifier.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sargam.backgroundnotifier.data.NotifierPreferences

/** Resumes reminders after a reboot or an app update, if they were on. */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val isExpected = intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        if (isExpected && NotifierPreferences(context).isEnabled) {
            NotifierController.start(context)
        }
    }
}
