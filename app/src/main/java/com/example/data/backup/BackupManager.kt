package com.example.data.backup

import android.content.Context
import android.net.Uri
import com.example.data.model.FocusSession
import com.example.data.model.FocusTag
import com.example.data.model.FocusTask
import com.example.data.model.PomodoroConfig
import com.example.data.repository.PomodoroRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class RestoreResult(
    val sessionsAdded: Int,
    val tasksAdded: Int,
    val tagsRestored: Int
)

/**
 * Local-only data portability: export history as CSV (for spreadsheets) and full
 * JSON backups that can be restored on this or another device. Files are written
 * through the system file picker, so no storage permission is needed.
 */
class BackupManager(private val context: Context, private val repository: PomodoroRepository) {

    suspend fun exportCsv(uri: Uri): Int = withContext(Dispatchers.IO) {
        val sessions = repository.getAllSessionsOnce()
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val timeFormat = SimpleDateFormat("HH:mm", Locale.US)
        val stream = context.contentResolver.openOutputStream(uri)
            ?: throw IllegalStateException("Could not open the selected file")
        OutputStreamWriter(stream, Charsets.UTF_8).use { writer ->
            writer.write("date,end_time,type,tag,task,duration_minutes,planned_minutes,completed,focus_rating\n")
            sessions.forEach { s ->
                val date = Date(s.timestamp)
                val row = listOf(
                    dateFormat.format(date),
                    timeFormat.format(date),
                    s.sessionType,
                    s.tag,
                    s.taskTitle,
                    String.format(Locale.US, "%.1f", s.durationSeconds / 60.0),
                    String.format(Locale.US, "%.1f", s.targetDurationSeconds / 60.0),
                    if (s.isCompleted) "yes" else "no",
                    if (s.focusRating > 0) s.focusRating.toString() else ""
                ).joinToString(",") { csvEscape(it) }
                writer.write(row)
                writer.write("\n")
            }
        }
        sessions.size
    }

    suspend fun exportJson(uri: Uri): Int = withContext(Dispatchers.IO) {
        val sessions = repository.getAllSessionsOnce()
        val root = JSONObject()
            // The old app name stays here, so backups work between versions.
            .put("app", "PomodoroFocus")
            .put("formatVersion", FORMAT_VERSION)
            .put("exportedAt", System.currentTimeMillis())
            .put("config", configToJson(repository.getConfigOnce()))
            .put("tags", JSONArray().apply { repository.getTagsOnce().forEach { put(tagToJson(it)) } })
            .put("tasks", JSONArray().apply { repository.getTasksOnce().forEach { put(taskToJson(it)) } })
            .put("sessions", JSONArray().apply { sessions.forEach { put(sessionToJson(it)) } })
        val stream = context.contentResolver.openOutputStream(uri)
            ?: throw IllegalStateException("Could not open the selected file")
        OutputStreamWriter(stream, Charsets.UTF_8).use { it.write(root.toString(2)) }
        sessions.size
    }

    /**
     * Merges a JSON backup into the current data. Sessions already present (same
     * timestamp, type and duration) are skipped, so restoring twice is harmless.
     */
    suspend fun importJson(uri: Uri): RestoreResult = withContext(Dispatchers.IO) {
        val stream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Could not open the selected file")
        val text = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
        val root = JSONObject(text)
        if (root.optString("app") != "PomodoroFocus") {
            throw IllegalArgumentException("This file is not a Focus Go backup")
        }

        // Tags
        val tags = root.optJSONArray("tags")?.let { arr ->
            (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let { tagFromJson(it) } }
        }.orEmpty().filter { it.name.isNotBlank() }
        repository.upsertTags(tags)

        // Sessions (deduplicated)
        val existingKeys = repository.getAllSessionsOnce()
            .map { sessionKey(it) }
            .toHashSet()
        val newSessions = root.optJSONArray("sessions")?.let { arr ->
            (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let { sessionFromJson(it) } }
        }.orEmpty()
            .filter { existingKeys.add(sessionKey(it)) }
            .map { it.copy(id = 0, taskId = 0) }
        repository.insertSessions(newSessions)

        // Tasks (skip ones with an identical title + creation time)
        val existingTasks = repository.getTasksOnce().map { it.title to it.createdAt }.toHashSet()
        val newTasks = root.optJSONArray("tasks")?.let { arr ->
            (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let { taskFromJson(it) } }
        }.orEmpty()
            .filter { it.title.isNotBlank() && existingTasks.add(it.title to it.createdAt) }
            .map { it.copy(id = 0) }
        repository.insertTasks(newTasks)

        // Settings
        root.optJSONObject("config")?.let { json ->
            repository.updateConfig(configFromJson(json, repository.getConfigOnce()))
        }

        RestoreResult(sessionsAdded = newSessions.size, tasksAdded = newTasks.size, tagsRestored = tags.size)
    }

    private fun sessionKey(s: FocusSession) = "${s.timestamp}|${s.sessionType}|${s.durationSeconds}"

    private fun csvEscape(value: String): String {
        val needsQuotes = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        val escaped = value.replace("\"", "\"\"")
        return if (needsQuotes) "\"$escaped\"" else escaped
    }

    private fun sessionToJson(s: FocusSession) = JSONObject()
        .put("sessionType", s.sessionType)
        .put("durationSeconds", s.durationSeconds)
        .put("targetDurationSeconds", s.targetDurationSeconds)
        .put("tag", s.tag)
        .put("taskTitle", s.taskTitle)
        .put("timestamp", s.timestamp)
        .put("isCompleted", s.isCompleted)
        .put("focusRating", s.focusRating)

    private fun sessionFromJson(j: JSONObject): FocusSession? {
        val timestamp = j.optLong("timestamp", -1L)
        if (timestamp <= 0L) return null
        return FocusSession(
            sessionType = j.optString("sessionType", "FOCUS"),
            durationSeconds = j.optInt("durationSeconds", 0).coerceAtLeast(0),
            targetDurationSeconds = j.optInt("targetDurationSeconds", 0).coerceAtLeast(0),
            tag = j.optString("tag", "General"),
            taskTitle = j.optString("taskTitle", ""),
            timestamp = timestamp,
            isCompleted = j.optBoolean("isCompleted", true),
            focusRating = j.optInt("focusRating", 0).coerceIn(0, 5)
        )
    }

    private fun tagToJson(t: FocusTag) = JSONObject()
        .put("name", t.name)
        .put("colorHex", t.colorHex)
        .put("iconName", t.iconName)
        .put("isDefault", t.isDefault)

    private fun tagFromJson(j: JSONObject) = FocusTag(
        name = j.optString("name", ""),
        colorHex = j.optLong("colorHex", 0xFF607D8B),
        iconName = j.optString("iconName", "label"),
        isDefault = j.optBoolean("isDefault", false)
    )

    private fun taskToJson(t: FocusTask) = JSONObject()
        .put("title", t.title)
        .put("tag", t.tag)
        .put("estimatedPomodoros", t.estimatedPomodoros)
        .put("completedPomodoros", t.completedPomodoros)
        .put("isDone", t.isDone)
        .put("createdAt", t.createdAt)
        .put("completedAt", t.completedAt)

    private fun taskFromJson(j: JSONObject) = FocusTask(
        title = j.optString("title", ""),
        tag = j.optString("tag", ""),
        estimatedPomodoros = j.optInt("estimatedPomodoros", 1).coerceIn(1, 99),
        completedPomodoros = j.optInt("completedPomodoros", 0).coerceAtLeast(0),
        isDone = j.optBoolean("isDone", false),
        createdAt = j.optLong("createdAt", System.currentTimeMillis()),
        completedAt = j.optLong("completedAt", 0L)
    )

    private fun configToJson(c: PomodoroConfig) = JSONObject()
        .put("focusDurationMinutes", c.focusDurationMinutes)
        .put("shortBreakMinutes", c.shortBreakMinutes)
        .put("longBreakMinutes", c.longBreakMinutes)
        .put("longBreakInterval", c.longBreakInterval)
        .put("dailyGoalType", c.dailyGoalType)
        .put("dailyGoalMinutes", c.dailyGoalMinutes)
        .put("dailyGoalSessions", c.dailyGoalSessions)
        .put("autoStartBreaks", c.autoStartBreaks)
        .put("autoStartFocus", c.autoStartFocus)
        .put("soundEnabled", c.soundEnabled)
        .put("vibrationEnabled", c.vibrationEnabled)
        .put("activeTag", c.activeTag)
        .put("ambientSound", c.ambientSound)
        .put("ambientVolume", c.ambientVolume.toDouble())
        .put("ambientOnlyDuringFocus", c.ambientOnlyDuringFocus)
        .put("themePalette", c.themePalette)
        .put("themeMode", c.themeMode)
        .put("keepScreenOn", c.keepScreenOn)
        .put("dndDuringFocus", c.dndDuringFocus)
        .put("dailyReminderEnabled", c.dailyReminderEnabled)
        .put("dailyReminderHour", c.dailyReminderHour)
        .put("dailyReminderMinute", c.dailyReminderMinute)
        .put("askFocusRating", c.askFocusRating)

    private fun configFromJson(j: JSONObject, base: PomodoroConfig) = base.copy(
        focusDurationMinutes = j.optInt("focusDurationMinutes", base.focusDurationMinutes).coerceIn(1, 180),
        shortBreakMinutes = j.optInt("shortBreakMinutes", base.shortBreakMinutes).coerceIn(1, 60),
        longBreakMinutes = j.optInt("longBreakMinutes", base.longBreakMinutes).coerceIn(1, 90),
        longBreakInterval = j.optInt("longBreakInterval", base.longBreakInterval).coerceIn(2, 10),
        dailyGoalType = j.optString("dailyGoalType", base.dailyGoalType),
        dailyGoalMinutes = j.optInt("dailyGoalMinutes", base.dailyGoalMinutes).coerceAtLeast(1),
        dailyGoalSessions = j.optInt("dailyGoalSessions", base.dailyGoalSessions).coerceAtLeast(1),
        autoStartBreaks = j.optBoolean("autoStartBreaks", base.autoStartBreaks),
        autoStartFocus = j.optBoolean("autoStartFocus", base.autoStartFocus),
        soundEnabled = j.optBoolean("soundEnabled", base.soundEnabled),
        vibrationEnabled = j.optBoolean("vibrationEnabled", base.vibrationEnabled),
        activeTag = j.optString("activeTag", base.activeTag),
        ambientSound = j.optString("ambientSound", base.ambientSound),
        ambientVolume = j.optDouble("ambientVolume", base.ambientVolume.toDouble()).toFloat().coerceIn(0f, 1f),
        ambientOnlyDuringFocus = j.optBoolean("ambientOnlyDuringFocus", base.ambientOnlyDuringFocus),
        themePalette = j.optString("themePalette", base.themePalette),
        themeMode = j.optString("themeMode", base.themeMode),
        keepScreenOn = j.optBoolean("keepScreenOn", base.keepScreenOn),
        dndDuringFocus = j.optBoolean("dndDuringFocus", base.dndDuringFocus),
        dailyReminderEnabled = j.optBoolean("dailyReminderEnabled", base.dailyReminderEnabled),
        dailyReminderHour = j.optInt("dailyReminderHour", base.dailyReminderHour).coerceIn(0, 23),
        dailyReminderMinute = j.optInt("dailyReminderMinute", base.dailyReminderMinute).coerceIn(0, 59),
        askFocusRating = j.optBoolean("askFocusRating", base.askFocusRating)
    )

    companion object {
        const val FORMAT_VERSION = 1
    }
}
