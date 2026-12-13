package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A planned task the user wants to work on, with an estimate in pomodoros.
 * Completed focus sessions linked to the task increase [completedPomodoros].
 */
@Entity(tableName = "focus_tasks")
data class FocusTask(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val tag: String = "",
    val estimatedPomodoros: Int = 1,
    val completedPomodoros: Int = 0,
    val isDone: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long = 0
)

/** Pomodoros still estimated for this task (kept outside the entity so Room ignores it). */
val FocusTask.remainingPomodoros: Int
    get() = (estimatedPomodoros - completedPomodoros).coerceAtLeast(0)
