package com.example.timer

import android.app.NotificationManager
import android.content.Context
import android.content.SharedPreferences

/**
 * Optional "Do Not Disturb during focus". Only touches the system setting when the user
 * granted notification-policy access, and only restores it if this app was the one
 * that turned it on (so a DND the user set themselves is never switched off).
 */
class DndController(context: Context, private val prefs: SharedPreferences) {

    private val notificationManager: NotificationManager? =
        context.applicationContext.getSystemService(NotificationManager::class.java)

    fun hasAccess(): Boolean = notificationManager?.isNotificationPolicyAccessGranted == true

    fun enterFocus() {
        val nm = notificationManager ?: return
        if (!hasAccess()) return
        if (prefs.getBoolean(KEY_APPLIED, false)) return
        val current = nm.currentInterruptionFilter
        if (current == NotificationManager.INTERRUPTION_FILTER_ALL ||
            current == NotificationManager.INTERRUPTION_FILTER_UNKNOWN
        ) {
            try {
                nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                prefs.edit().putBoolean(KEY_APPLIED, true).apply()
            } catch (e: SecurityException) {
                // Access was revoked; silently skip.
            }
        }
    }

    fun exitFocus() {
        if (!prefs.getBoolean(KEY_APPLIED, false)) return
        prefs.edit().putBoolean(KEY_APPLIED, false).apply()
        val nm = notificationManager ?: return
        if (!hasAccess()) return
        if (nm.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_PRIORITY) {
            try {
                nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
            } catch (e: SecurityException) {
                // Ignore.
            }
        }
    }

    private companion object {
        const val KEY_APPLIED = "dnd_applied_by_app"
    }
}

/** Tracks whether any app screen is visible, so alerts are not duplicated in-app and in the shade. */
object AppVisibility {
    @Volatile
    var isForeground: Boolean = false
}
