package com.mayank.focuslab.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.mayank.focuslab.data.FocusLabState
import com.mayank.focuslab.data.todayIsoDate
import com.mayank.focuslab.engine.EngagementEngine
import java.util.Calendar

private data class NotifCopy(
    val title: String,
    val body: String,
)

/**
 * Schedules phone-only native AlarmManager reminders matching exact FocusLab IDs:
 *  - 4104: 09:00 Morning focus check-in
 *  - 4105: 15:00 Afternoon reflex & logic boost
 *  - 4101: Usual play hour (clamped 07:00..23:00, default 19:00)
 *  - 4102: 21:00 Streak alert (ONLY if streak > 0 && 0 drills completed today)
 *  - 4106: 24h comeback
 *  - 4107: 48h comeback
 */
object ReminderScheduler {

    const val ID_USUAL_HOUR = 4101
    const val ID_STREAK_ALERT = 4102
    const val ID_MORNING = 4104
    const val ID_AFTERNOON = 4105
    const val ID_COMEBACK_24H = 4106
    const val ID_COMEBACK_48H = 4107

    private const val PREFS_NAME = "fl_reminder_prefs"
    private const val KEY_STREAK = "streak"
    private const val KEY_PLAYED_TODAY = "played_today"
    private const val KEY_LAST_DATE = "last_date"
    private const val KEY_USUAL_HOUR = "usual_hour"
    private const val KEY_SUGGESTED_GAME = "suggested_game"
    private const val KEY_MSG_INDEX = "msg_idx"

    private val MORNING_POOL = listOf(
        NotifCopy("Morning Focus Check", "2 minutes of Schulte or reaction work primes your attention for the day."),
        NotifCopy("Fresh Brain, Sharp Start", "Your morning focus window is open. Knock out 1 quick drill."),
        NotifCopy("Warm Up Your Cortex", "Start strong with today's Daily Brain Age Check."),
    )

    private val AFTERNOON_POOL = listOf(
        NotifCopy("Afternoon Reset", "Beat the 3 PM dip with a 90-second reflex sprint."),
        NotifCopy("Quick Reflex Tune-Up", "Keep your reaction time razor sharp between tasks."),
        NotifCopy("Midday Clarity Check", "One short logic drill resets focus faster than scrolling."),
    )

    private val USUAL_HOUR_POOL = listOf(
        NotifCopy("It's Your Focus Hour", "You usually train around now. Ready to beat your personal best?"),
        NotifCopy("Your Daily Lab Slot", "Jump back in for your recommended drill before the evening flies by."),
        NotifCopy("Peak Training Window", "Consistency compounds. Lock in today's session now."),
    )

    private val COMEBACK_24H_POOL = listOf(
        NotifCopy("Don't Lose Momentum", "A 60-second drill keeps your neural reflexes dialed in."),
        NotifCopy("Your Lab Awaits", "One quick run today keeps your brain training rhythm alive."),
    )

    private val COMEBACK_48H_POOL = listOf(
        NotifCopy("Ready for a Comeback?", "Return for 1 short session and reclaim your edge."),
        NotifCopy("48-Hour Check-In", "Your drills are primed with adaptive pacing. Jump back in!"),
    )

    fun scheduleAll(context: Context, state: FocusLabState) {
        val today = todayIsoDate()
        val playedToday = state.todayDate == today && state.todayCount > 0
        val usualHour = computeUsualHour(state.v15.playHourCounts)
        val suggestedDrillId = runCatching {
            EngagementEngine.coachAriaRecommendation(state).drill.id
        }.getOrDefault("conc_1")

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val nextIdx = (prefs.getInt(KEY_MSG_INDEX, 0) + 1) % 100
        prefs.edit()
            .putInt(KEY_STREAK, state.streak)
            .putBoolean(KEY_PLAYED_TODAY, playedToday)
            .putString(KEY_LAST_DATE, today)
            .putInt(KEY_USUAL_HOUR, usualHour)
            .putString(KEY_SUGGESTED_GAME, suggestedDrillId)
            .putInt(KEY_MSG_INDEX, nextIdx)
            .apply()

        scheduleInternal(
            context = context,
            streak = state.streak,
            playedToday = playedToday,
            usualHour = usualHour,
            suggestedGameId = suggestedDrillId,
            msgIdx = nextIdx,
        )
    }

    fun rescheduleFromPrefs(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = todayIsoDate()
        val sameDay = prefs.getString(KEY_LAST_DATE, "") == today
        val streak = prefs.getInt(KEY_STREAK, 0)
        val playedToday = sameDay && prefs.getBoolean(KEY_PLAYED_TODAY, false)
        val usualHour = prefs.getInt(KEY_USUAL_HOUR, 19).coerceIn(7, 23)
        val suggestedGameId = prefs.getString(KEY_SUGGESTED_GAME, "conc_1") ?: "conc_1"
        val msgIdx = prefs.getInt(KEY_MSG_INDEX, 0)

        scheduleInternal(
            context = context,
            streak = streak,
            playedToday = playedToday,
            usualHour = usualHour,
            suggestedGameId = suggestedGameId,
            msgIdx = msgIdx,
        )
    }

    private fun scheduleInternal(
        context: Context,
        streak: Int,
        playedToday: Boolean,
        usualHour: Int,
        suggestedGameId: String,
        msgIdx: Int,
    ) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val now = System.currentTimeMillis()

        // 4104: 09:00 Morning
        val morning = MORNING_POOL[msgIdx % MORNING_POOL.size]
        setAlarm(am, context, ID_MORNING, nextTimeMillis(hour = 9, minute = 0, now), morning, suggestedGameId)

        // 4105: 15:00 Afternoon
        val afternoon = AFTERNOON_POOL[msgIdx % AFTERNOON_POOL.size]
        setAlarm(am, context, ID_AFTERNOON, nextTimeMillis(hour = 15, minute = 0, now), afternoon, "refl_1")

        // 4101: Usual play hour (clamped 07..23, default 19:00)
        val usual = USUAL_HOUR_POOL[msgIdx % USUAL_HOUR_POOL.size]
        setAlarm(am, context, ID_USUAL_HOUR, nextTimeMillis(hour = usualHour, minute = 0, now), usual, suggestedGameId)

        // 4102: 21:00 Streak alert ONLY if streak > 0 and 0 drills today
        if (streak > 0 && !playedToday) {
            val streakCopy = NotifCopy(
                title = "Protect your $streak-day streak!",
                body = "Complete just 1 short FocusLab drill before midnight to keep it alive.",
            )
            val ninePm = Calendar.getInstance().apply {
                timeInMillis = now
                set(Calendar.HOUR_OF_DAY, 21)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            if (ninePm > now + 60_000L) {
                setAlarm(am, context, ID_STREAK_ALERT, ninePm, streakCopy, suggestedGameId)
            } else {
                cancelAlarm(am, context, ID_STREAK_ALERT)
            }
        } else {
            cancelAlarm(am, context, ID_STREAK_ALERT)
        }

        // 4106: 24h comeback & 4107: 48h comeback
        val comeback24 = COMEBACK_24H_POOL[msgIdx % COMEBACK_24H_POOL.size]
        setAlarm(am, context, ID_COMEBACK_24H, now + 24L * 3_600_000L, comeback24, suggestedGameId)

        val comeback48 = COMEBACK_48H_POOL[msgIdx % COMEBACK_48H_POOL.size]
        setAlarm(am, context, ID_COMEBACK_48H, now + 48L * 3_600_000L, comeback48, suggestedGameId)
    }

    private fun computeUsualHour(playHourCounts: Map<Int, Int>): Int {
        if (playHourCounts.isEmpty()) return 19
        val bestHour = playHourCounts.entries
            .filter { it.key in 7..23 }
            .maxByOrNull { it.value }
            ?.key
        return (bestHour ?: 19).coerceIn(7, 23)
    }

    private fun nextTimeMillis(hour: Int, minute: Int, now: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now + 30_000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return cal.timeInMillis
    }

    private fun setAlarm(
        am: AlarmManager,
        context: Context,
        notifId: Int,
        triggerAtMillis: Long,
        copy: NotifCopy,
        gameId: String,
    ) {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(ReminderReceiver.EXTRA_NOTIF_ID, notifId)
            putExtra(ReminderReceiver.EXTRA_TITLE, copy.title)
            putExtra(ReminderReceiver.EXTRA_BODY, copy.body)
            putExtra(ReminderReceiver.EXTRA_GAME_ID, gameId)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            notifId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        runCatching {
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                am.canScheduleExactAlarms()
            } else {
                true
            }
            if (canExact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        }
    }

    private fun cancelAlarm(am: AlarmManager, context: Context, notifId: Int) {
        val intent = Intent(context, ReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            notifId,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return
        am.cancel(pi)
        pi.cancel()
    }
}
