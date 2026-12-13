package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Represents a completed or logged Pomodoro / Break session.
 *
 * [durationSeconds] is the time actually spent in the session, while
 * [targetDurationSeconds] is what was planned. A focus session that was stopped or
 * skipped early is stored with [isCompleted] = false.
 */
@Entity(tableName = "focus_sessions")
data class FocusSession(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val sessionType: String, // "FOCUS", "SHORT_BREAK", "LONG_BREAK"
    val durationSeconds: Int,
    val targetDurationSeconds: Int,
    val tag: String,
    val taskTitle: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val isCompleted: Boolean = true,
    // --- Added in database version 5 ---
    val focusRating: Int = 0, // 0 = not rated, 1..5 self-reported focus quality
    val taskId: Long = 0 // 0 = not linked to a task
)

enum class SessionType(val displayName: String, val subtitle: String) {
    FOCUS("Focus Session", "Time to concentrate"),
    SHORT_BREAK("Short Break", "Rest your eyes & stretch"),
    LONG_BREAK("Long Break", "Recharge and refresh");

    val shortLabel: String
        get() = when (this) {
            FOCUS -> "Focus"
            SHORT_BREAK -> "Short Break"
            LONG_BREAK -> "Long Break"
        }

    companion object {
        fun fromString(type: String): SessionType {
            return entries.find { it.name.equals(type, ignoreCase = true) } ?: FOCUS
        }
    }
}
