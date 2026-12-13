package com.example.timer

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.FocusSession
import com.example.data.model.SessionType
import com.example.ui.viewmodel.TimerStatus
import java.util.Locale

/** Builds and posts every notification the app shows. */
object TimerNotifications {

    const val CHANNEL_TIMER = "timer_ongoing"
    const val CHANNEL_ALERTS = "timer_alerts"
    const val CHANNEL_REMINDERS = "daily_reminders"

    const val ID_ONGOING = 1001
    const val ID_COMPLETE = 1002
    const val ID_REMINDER = 1003

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val ongoing = NotificationChannel(
            CHANNEL_TIMER,
            "Running timer",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Live countdown while a focus session or break is running"
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
        }

        // The app plays its own chime/vibration (respecting in-app settings),
        // so this channel is visually prominent but silent.
        val alerts = NotificationChannel(
            CHANNEL_ALERTS,
            "Session finished",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Lets you know when a focus session or break ends"
            setSound(null, null)
            enableVibration(false)
        }

        val reminders = NotificationChannel(
            CHANNEL_REMINDERS,
            "Daily focus reminder",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Optional daily nudge to start focusing"
        }

        manager.createNotificationChannels(listOf(ongoing, alerts, reminders))
    }

    fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    private fun openAppIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun actionIntent(context: Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, TimerActionReceiver::class.java).setAction(action)
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun phaseTitle(state: TimerState): String = when (state.phase) {
        SessionType.FOCUS -> if (state.selectedTag.isNotBlank()) "Focus · ${state.selectedTag}" else "Focus"
        SessionType.SHORT_BREAK -> "Short break"
        SessionType.LONG_BREAK -> "Long break"
    }

    private fun formatClock(totalSeconds: Int): String {
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
    }

    /** Ongoing notification shown by [TimerService] while the timer is running or paused. */
    fun buildOngoing(context: Context, state: TimerState): Notification {
        val builder = NotificationCompat.Builder(context, CHANNEL_TIMER)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle(phaseTitle(state))
            .setContentIntent(openAppIntent(context))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_LOW)

        val detail = when {
            state.phase != SessionType.FOCUS -> "Rest your eyes and stretch"
            state.taskNote.isNotBlank() -> state.taskNote
            else -> "Stay with one thing"
        }

        if (state.status == TimerStatus.RUNNING) {
            builder
                .setContentText(detail)
                .setWhen(state.endTimeMs)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .addAction(android.R.drawable.ic_media_pause, "Pause", actionIntent(context, TimerActionReceiver.ACTION_PAUSE, 11))
                .addAction(android.R.drawable.ic_input_add, "+5 min", actionIntent(context, TimerActionReceiver.ACTION_ADD_FIVE, 12))
                .addAction(android.R.drawable.ic_media_next, "Skip", actionIntent(context, TimerActionReceiver.ACTION_SKIP, 13))
        } else {
            builder
                .setContentText("Paused · ${formatClock(state.remainingSeconds)} left · $detail")
                .setShowWhen(false)
                .setUsesChronometer(false)
                .addAction(android.R.drawable.ic_media_play, "Resume", actionIntent(context, TimerActionReceiver.ACTION_RESUME, 14))
                .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop", actionIntent(context, TimerActionReceiver.ACTION_RESET, 15))
                .addAction(android.R.drawable.ic_media_next, "Skip", actionIntent(context, TimerActionReceiver.ACTION_SKIP, 13))
        }
        return builder.build()
    }

    /** Heads-up alert when a phase ends while the app is not on screen. */
    @SuppressLint("MissingPermission")
    fun showPhaseComplete(context: Context, finished: FocusSession, nextPhase: SessionType, autoStarted: Boolean) {
        if (!canPostNotifications(context)) return
        val wasFocus = finished.sessionType == SessionType.FOCUS.name
        val title = if (wasFocus) "Focus session complete" else "Break is over"
        val minutes = (finished.durationSeconds / 60).coerceAtLeast(1)
        val text = when {
            wasFocus && autoStarted -> "$minutes min of ${finished.tag} logged. ${nextPhase.shortLabel} started."
            wasFocus -> "$minutes min of ${finished.tag} logged. Time for a ${nextPhase.shortLabel.lowercase(Locale.getDefault())}."
            autoStarted -> "Next focus session started."
            else -> "Ready to dive back in?"
        }
        val builder = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        if (!autoStarted) {
            builder.addAction(
                android.R.drawable.ic_media_play,
                "Start ${nextPhase.shortLabel.lowercase(Locale.getDefault())}",
                actionIntent(context, TimerActionReceiver.ACTION_START, 16)
            )
        }
        try {
            NotificationManagerCompat.from(context).notify(ID_COMPLETE, builder.build())
        } catch (e: SecurityException) {
            // Permission revoked between the check and the call; nothing else to do.
        }
    }

    fun cancelPhaseComplete(context: Context) {
        NotificationManagerCompat.from(context).cancel(ID_COMPLETE)
    }

    @SuppressLint("MissingPermission")
    fun showDailyReminder(context: Context, text: String) {
        if (!canPostNotifications(context)) return
        val startIntent = actionIntent(context, TimerActionReceiver.ACTION_START_FOCUS, 17)
        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle("Time for a focus session")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .addAction(android.R.drawable.ic_media_play, "Start focus", startIntent)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(ID_REMINDER, notification)
        } catch (e: SecurityException) {
            // Ignore: notifications were disabled.
        }
    }
}
