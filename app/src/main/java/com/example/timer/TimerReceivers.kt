package com.example.timer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Handles taps on notification action buttons (Pause, Resume, Skip, +5 min, Stop, Start). */
class TimerActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        FocusTimerController.get(context).handleAction(action)
    }

    companion object {
        const val ACTION_PAUSE = "com.example.timer.action.PAUSE"
        const val ACTION_RESUME = "com.example.timer.action.RESUME"
        const val ACTION_START = "com.example.timer.action.START"
        const val ACTION_SKIP = "com.example.timer.action.SKIP"
        const val ACTION_RESET = "com.example.timer.action.RESET"
        const val ACTION_ADD_FIVE = "com.example.timer.action.ADD_FIVE"
        const val ACTION_START_FOCUS = "com.example.timer.action.START_FOCUS"
    }
}

/** Fires when a phase is due to end, even if the app process was killed in the meantime. */
class TimerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_PHASE_END) return
        val pending = goAsync()
        val endTime = intent.getLongExtra(EXTRA_END_TIME, 0L)
        FocusTimerController.get(context).onAlarmFired(endTime) { pending.finish() }
    }

    companion object {
        const val ACTION_PHASE_END = "com.example.timer.action.PHASE_END"
        const val EXTRA_END_TIME = "end_time_ms"
    }
}

/** Alarms are cleared on reboot: restore the running timer's alarm and the daily reminder. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }
        val pending = goAsync()
        FocusTimerController.get(context).onBootCompleted { pending.finish() }
    }
}
