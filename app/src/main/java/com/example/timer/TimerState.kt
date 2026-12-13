package com.example.timer

import android.content.SharedPreferences
import com.example.data.model.AmbientMix
import com.example.data.model.FocusSession
import com.example.data.model.SessionType
import com.example.ui.viewmodel.TimerStatus
import org.json.JSONObject

/**
 * Snapshot of the Pomodoro timer. Time is tracked against the wall clock ([endTimeMs])
 * instead of counting ticks, so the countdown stays accurate when the phone sleeps,
 * the app is in the background, or the process is restarted.
 */
data class TimerState(
    val phase: SessionType = SessionType.FOCUS,
    val status: TimerStatus = TimerStatus.IDLE,
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    /** Wall-clock time the current phase ends. Only meaningful while RUNNING. */
    val endTimeMs: Long = 0L,
    /** Remaining time captured when paused. Only meaningful while PAUSED. */
    val pausedRemainingMs: Long = 0L,
    val completedCycles: Int = 0,
    /** When the current phase was first started (0 = not started yet). */
    val phaseStartedAtMs: Long = 0L,
    val selectedTag: String = "",
    val taskNote: String = "",
    val activeTaskId: Long = 0L,
    /** Session that just finished and has not been acknowledged in the UI yet. */
    val pendingCompletion: FocusSession? = null
) {
    fun remainingMs(now: Long = System.currentTimeMillis()): Long = when (status) {
        TimerStatus.RUNNING -> (endTimeMs - now).coerceAtLeast(0L)
        TimerStatus.PAUSED -> pausedRemainingMs.coerceAtLeast(0L)
        TimerStatus.IDLE -> totalSeconds * 1000L
    }

    /** Seconds actually spent in this phase so far (includes any +5 min extensions). */
    fun elapsedSeconds(now: Long = System.currentTimeMillis()): Int {
        if (status == TimerStatus.IDLE) return 0
        val elapsedMs = totalSeconds * 1000L - remainingMs(now)
        return (elapsedMs / 1000L).toInt().coerceIn(0, totalSeconds)
    }

    val isActive: Boolean get() = status != TimerStatus.IDLE
}

data class AmbientUiState(
    val mix: AmbientMix = AmbientMix(),
    val volume: Float = 0.65f,
    val isPlaying: Boolean = false
)

fun ceilSeconds(ms: Long): Int = ((ms.coerceAtLeast(0L) + 999L) / 1000L).toInt()

/** Persists [TimerState] so a running timer survives process death. */
internal object TimerStateStore {
    private const val KEY_PHASE = "phase"
    private const val KEY_STATUS = "status"
    private const val KEY_TOTAL = "total_seconds"
    private const val KEY_END = "end_time_ms"
    private const val KEY_PAUSED_REMAINING = "paused_remaining_ms"
    private const val KEY_CYCLES = "completed_cycles"
    private const val KEY_PHASE_STARTED = "phase_started_ms"
    private const val KEY_TAG = "selected_tag"
    private const val KEY_NOTE = "task_note"
    private const val KEY_TASK_ID = "active_task_id"
    private const val KEY_PENDING = "pending_completion"

    fun save(prefs: SharedPreferences, state: TimerState) {
        prefs.edit()
            .putString(KEY_PHASE, state.phase.name)
            .putString(KEY_STATUS, state.status.name)
            .putInt(KEY_TOTAL, state.totalSeconds)
            .putLong(KEY_END, state.endTimeMs)
            .putLong(KEY_PAUSED_REMAINING, state.pausedRemainingMs)
            .putInt(KEY_CYCLES, state.completedCycles)
            .putLong(KEY_PHASE_STARTED, state.phaseStartedAtMs)
            .putString(KEY_TAG, state.selectedTag)
            .putString(KEY_NOTE, state.taskNote)
            .putLong(KEY_TASK_ID, state.activeTaskId)
            .putString(KEY_PENDING, state.pendingCompletion?.let { sessionToJson(it).toString() })
            .apply()
    }

    fun load(prefs: SharedPreferences): TimerState {
        val phase = SessionType.fromString(prefs.getString(KEY_PHASE, SessionType.FOCUS.name) ?: SessionType.FOCUS.name)
        val status = try {
            TimerStatus.valueOf(prefs.getString(KEY_STATUS, TimerStatus.IDLE.name) ?: TimerStatus.IDLE.name)
        } catch (e: IllegalArgumentException) {
            TimerStatus.IDLE
        }
        val total = prefs.getInt(KEY_TOTAL, 25 * 60).coerceAtLeast(1)
        val endTime = prefs.getLong(KEY_END, 0L)
        val pausedRemaining = prefs.getLong(KEY_PAUSED_REMAINING, 0L)
        val pending = prefs.getString(KEY_PENDING, null)?.let { raw ->
            try {
                sessionFromJson(JSONObject(raw))
            } catch (e: Exception) {
                null
            }
        }
        val base = TimerState(
            phase = phase,
            status = status,
            totalSeconds = total,
            endTimeMs = endTime,
            pausedRemainingMs = pausedRemaining,
            completedCycles = prefs.getInt(KEY_CYCLES, 0),
            phaseStartedAtMs = prefs.getLong(KEY_PHASE_STARTED, 0L),
            selectedTag = prefs.getString(KEY_TAG, "") ?: "",
            taskNote = prefs.getString(KEY_NOTE, "") ?: "",
            activeTaskId = prefs.getLong(KEY_TASK_ID, 0L),
            pendingCompletion = pending
        )
        return base.copy(remainingSeconds = ceilSeconds(base.remainingMs()))
    }

    fun sessionToJson(session: FocusSession): JSONObject = JSONObject()
        .put("id", session.id)
        .put("sessionType", session.sessionType)
        .put("durationSeconds", session.durationSeconds)
        .put("targetDurationSeconds", session.targetDurationSeconds)
        .put("tag", session.tag)
        .put("taskTitle", session.taskTitle)
        .put("timestamp", session.timestamp)
        .put("isCompleted", session.isCompleted)
        .put("focusRating", session.focusRating)
        .put("taskId", session.taskId)

    fun sessionFromJson(json: JSONObject): FocusSession = FocusSession(
        id = json.optLong("id", 0L),
        sessionType = json.optString("sessionType", SessionType.FOCUS.name),
        durationSeconds = json.optInt("durationSeconds", 0),
        targetDurationSeconds = json.optInt("targetDurationSeconds", 0),
        tag = json.optString("tag", "General"),
        taskTitle = json.optString("taskTitle", ""),
        timestamp = json.optLong("timestamp", System.currentTimeMillis()),
        isCompleted = json.optBoolean("isCompleted", true),
        focusRating = json.optInt("focusRating", 0),
        taskId = json.optLong("taskId", 0L)
    )
}
