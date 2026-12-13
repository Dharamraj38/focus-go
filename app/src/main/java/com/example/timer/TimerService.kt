package com.example.timer

import android.app.Notification
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import com.example.ui.viewmodel.TimerStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Foreground service that keeps the app alive while a timer is running or paused and
 * shows a live countdown notification with Pause / Resume / Skip / +5 min actions.
 * It stops itself shortly after the timer becomes idle.
 */
class TimerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var controller: FocusTimerController
    private var isInForeground = false

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        controller = FocusTimerController.get(this)
        TimerNotifications.ensureChannels(this)

        serviceScope.launch {
            controller.state
                // The chronometer counts down on its own, so only re-post the
                // notification when something visible actually changes.
                .map { s ->
                    NotificationKey(
                        status = s.status,
                        phase = s.phase.name,
                        endTimeMs = s.endTimeMs,
                        pausedSeconds = if (s.status == TimerStatus.PAUSED) s.remainingSeconds else 0,
                        tag = s.selectedTag,
                        note = s.taskNote
                    )
                }
                .distinctUntilChanged()
                .collectLatest { key ->
                    if (key.status == TimerStatus.IDLE) {
                        // Small grace period so an auto-started next phase keeps the service alive.
                        delay(STOP_GRACE_MS)
                        if (controller.state.value.status == TimerStatus.IDLE) {
                            stopTimerService()
                        }
                    } else {
                        postNotification(TimerNotifications.buildOngoing(this@TimerService, controller.state.value))
                    }
                }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // startForeground must always be called promptly after startForegroundService().
        val notification = TimerNotifications.buildOngoing(this, controller.state.value)
        enterForeground(notification)
        if (controller.state.value.status == TimerStatus.IDLE) {
            stopTimerService()
        }
        return START_NOT_STICKY
    }

    private fun enterForeground(notification: Notification) {
        try {
            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            } else {
                0
            }
            ServiceCompat.startForeground(this, TimerNotifications.ID_ONGOING, notification, type)
            isInForeground = true
        } catch (e: Exception) {
            // Foreground start was refused (e.g. background start limits). Keep running
            // without the ongoing notification; the alarm still finishes the session.
            isInForeground = false
        }
    }

    private fun postNotification(notification: Notification) {
        if (!isInForeground) {
            enterForeground(notification)
            return
        }
        try {
            NotificationManagerCompat.from(this).notify(TimerNotifications.ID_ONGOING, notification)
        } catch (e: SecurityException) {
            // Notification permission missing: the foreground service still runs.
        }
    }

    private fun stopTimerService() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        isInForeground = false
        stopSelf()
    }

    override fun onDestroy() {
        isRunning = false
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private data class NotificationKey(
        val status: TimerStatus,
        val phase: String,
        val endTimeMs: Long,
        val pausedSeconds: Int,
        val tag: String,
        val note: String
    )

    companion object {
        private const val STOP_GRACE_MS = 600L

        @Volatile
        var isRunning: Boolean = false
            private set
    }
}
