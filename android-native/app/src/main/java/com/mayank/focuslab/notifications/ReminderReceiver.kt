package com.mayank.focuslab.notifications

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.mayank.focuslab.FocusLabApp
import com.mayank.focuslab.MainActivity
import com.mayank.focuslab.R

/**
 * Displays FocusLab phone-only OS notifications triggered by AlarmManager.
 * Notification tap deep-links directly into the suggested drill via [EXTRA_GAME_ID].
 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, ReminderScheduler.ID_MORNING)
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "FocusLab"
        val body = intent.getStringExtra(EXTRA_BODY) ?: "Ready for a quick 2-minute focus drill?"
        val gameId = intent.getStringExtra(EXTRA_GAME_ID).orEmpty()

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (gameId.isNotBlank()) {
                putExtra(EXTRA_GAME_ID, gameId)
            }
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            notifId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, FocusLabApp.REMINDER_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.notify(notifId, notification)

        // Automatically roll daily repeating alarms forward to the next day
        if (notifId == ReminderScheduler.ID_MORNING ||
            notifId == ReminderScheduler.ID_AFTERNOON ||
            notifId == ReminderScheduler.ID_USUAL_HOUR ||
            notifId == ReminderScheduler.ID_STREAK_ALERT
        ) {
            ReminderScheduler.rescheduleFromPrefs(context)
        }
    }

    companion object {
        const val EXTRA_NOTIF_ID = "extra_notif_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_BODY = "extra_body"
        const val EXTRA_GAME_ID = "extra_game_id"
    }
}
