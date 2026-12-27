package com.mayank.focuslab.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Restores scheduled FocusLab AlarmManager reminders after reboot or clock/timezone changes.
 * Wired to NotificationScheduler in Phase 8.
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
            // Marks pending alarm restore so ReminderScheduler restores exact alarms
            context.getSharedPreferences("fl_boot_flags", Context.MODE_PRIVATE)
                .edit()
                .putBoolean("needs_reschedule", true)
                .apply()
        }
    }
}
