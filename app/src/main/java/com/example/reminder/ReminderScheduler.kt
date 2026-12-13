package com.example.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.analytics.FocusAnalyticsCalculator
import com.example.data.model.DailyGoalType
import com.example.data.model.PomodoroConfig
import com.example.timer.FocusTimerController
import com.example.timer.TimerNotifications
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * Optional once-a-day "time to focus" nudge. Uses an inexact window alarm (no special
 * permission needed) and re-arms itself for the next day every time it fires.
 */
object ReminderScheduler {

    private const val REQUEST_REMINDER = 3001
    private const val WINDOW_MS = 10 * 60 * 1000L
    const val ACTION_DAILY_REMINDER = "com.example.reminder.action.DAILY"

    private fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).setAction(ACTION_DAILY_REMINDER)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_REMINDER,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun schedule(context: Context, config: PomodoroConfig) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(AlarmManager::class.java) ?: return
        val pi = pendingIntent(appContext)
        alarmManager.cancel(pi)
        if (!config.dailyReminderEnabled) return

        val trigger = nextTriggerTime(config.dailyReminderHour, config.dailyReminderMinute, System.currentTimeMillis())
        alarmManager.setWindow(AlarmManager.RTC_WAKEUP, trigger, WINDOW_MS, pi)
    }

    fun nextTriggerTime(hour: Int, minute: Int, now: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= now) cal.add(Calendar.DAY_OF_YEAR, 1)
        return cal.timeInMillis
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ReminderScheduler.ACTION_DAILY_REMINDER) return
        val pending = goAsync()
        val controller = FocusTimerController.get(context)
        controller.scope.launch {
            try {
                val config = controller.repository.getConfigOnce()
                if (config.dailyReminderEnabled) {
                    val sessions = controller.repository.getSessionsSince(FocusAnalyticsCalculator.startOfToday())
                    val summary = FocusAnalyticsCalculator.calculate(sessions, config)
                    if (!summary.isGoalAchieved) {
                        val unit = if (summary.goalType == DailyGoalType.MINUTES) "min" else "sessions"
                        val text = if (summary.currentGoalValue == 0) {
                            "Your goal today is ${summary.targetGoalValue} $unit. One session is all it takes to start."
                        } else {
                            "${summary.currentGoalValue} of ${summary.targetGoalValue} $unit done today. Keep the streak going!"
                        }
                        TimerNotifications.showDailyReminder(context.applicationContext, text)
                    }
                }
                // Re-arm for tomorrow.
                ReminderScheduler.schedule(context, config)
            } finally {
                pending.finish()
            }
        }
    }
}
