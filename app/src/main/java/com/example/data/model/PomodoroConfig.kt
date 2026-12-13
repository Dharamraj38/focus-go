package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class DailyGoalType(val displayName: String, val unitLabel: String) {
    MINUTES("Focus Minutes", "min"),
    SESSIONS("Focus Sessions", "sessions")
}

/**
 * Customizable Pomodoro timing & user preferences.
 * Stored locally with a single row id = 1.
 *
 * When adding a field here, also add a matching `ALTER TABLE` statement to the
 * Room migration in [com.example.data.db.AppDatabase] so existing users keep their data.
 */
@Entity(tableName = "pomodoro_config")
data class PomodoroConfig(
    @PrimaryKey
    val id: Int = 1,
    val focusDurationMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val longBreakInterval: Int = 4, // Number of focus sessions before a long break
    val dailyGoalType: String = DailyGoalType.MINUTES.name,
    val dailyGoalMinutes: Int = 120, // 2 hours daily goal in minutes
    val dailyGoalSessions: Int = 4, // 4 sessions daily goal
    val autoStartBreaks: Boolean = false,
    val autoStartFocus: Boolean = false,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val activeTag: String = "Deep Work",
    val ambientSound: String = AmbientMix.NONE, // see AmbientMix for the format
    val ambientVolume: Float = 0.65f,
    val ambientOnlyDuringFocus: Boolean = true,
    val themePalette: String = "CRIMSON_FOCUS",
    val themeMode: String = "SYSTEM",
    // --- Added in database version 5 ---
    val keepScreenOn: Boolean = true,
    val dndDuringFocus: Boolean = false,
    val dailyReminderEnabled: Boolean = false,
    val dailyReminderHour: Int = 9,
    val dailyReminderMinute: Int = 0,
    val askFocusRating: Boolean = true
)
