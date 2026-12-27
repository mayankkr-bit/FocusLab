package com.mayank.focuslab.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mayank.focuslab.notifications.ReminderScheduler

/**
 * Restores scheduled FocusLab AlarmManager reminders after reboot or clock/timezone changes.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (
            action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_LOCKED_BOOT_COMPLETED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            ReminderScheduler.rescheduleFromPrefs(context)
        }
    }
}
