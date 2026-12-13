package com.example.data.repository

import com.example.data.db.FocusDao
import com.example.data.model.FocusSession
import com.example.data.model.FocusTag
import com.example.data.model.FocusTask
import com.example.data.model.PomodoroConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PomodoroRepository(private val focusDao: FocusDao) {

    val allSessions: Flow<List<FocusSession>> = focusDao.getAllSessions()
    val focusSessionsOnly: Flow<List<FocusSession>> = focusDao.getFocusSessionsOnly()

    val config: Flow<PomodoroConfig> = focusDao.getConfig().map { stored ->
        stored ?: PomodoroConfig()
    }

    val tags: Flow<List<FocusTag>> = focusDao.getAllTags().map { list ->
        if (list.isEmpty()) FocusTag.DEFAULT_TAGS else list
    }

    val tasks: Flow<List<FocusTask>> = focusDao.getAllTasks()

    // --- Sessions ---

    suspend fun logSession(session: FocusSession): Long {
        return focusDao.insertSession(session)
    }

    suspend fun restoreSession(session: FocusSession) {
        focusDao.insertSession(session)
    }

    suspend fun insertSessions(sessions: List<FocusSession>) {
        if (sessions.isNotEmpty()) focusDao.insertSessions(sessions)
    }

    suspend fun rateSession(id: Long, rating: Int) {
        focusDao.updateSessionRating(id, rating.coerceIn(0, 5))
    }

    suspend fun deleteSession(id: Long) {
        focusDao.deleteSessionById(id)
    }

    suspend fun clearHistory() {
        focusDao.clearAllSessions()
    }

    suspend fun getAllSessionsOnce(): List<FocusSession> = focusDao.getAllSessionsOnce()

    suspend fun getSessionsSince(startTime: Long): List<FocusSession> = focusDao.getSessionsSince(startTime)

    // --- Config ---

    suspend fun getConfigOnce(): PomodoroConfig = focusDao.getConfigOnce() ?: PomodoroConfig()

    suspend fun updateConfig(config: PomodoroConfig) {
        focusDao.saveConfig(config)
    }

    // --- Tags ---

    suspend fun getTagsOnce(): List<FocusTag> = focusDao.getAllTagsOnce()

    suspend fun addTag(tag: FocusTag) {
        focusDao.insertTag(tag)
    }

    suspend fun upsertTags(tags: List<FocusTag>) {
        if (tags.isNotEmpty()) focusDao.upsertTags(tags)
    }

    suspend fun removeTag(name: String) {
        focusDao.deleteTagByName(name)
    }

    // --- Tasks ---

    suspend fun getTasksOnce(): List<FocusTask> = focusDao.getAllTasksOnce()

    suspend fun getTask(id: Long): FocusTask? = focusDao.getTaskById(id)

    suspend fun addTask(task: FocusTask): Long = focusDao.insertTask(task)

    suspend fun insertTasks(tasks: List<FocusTask>) {
        if (tasks.isNotEmpty()) focusDao.insertTasks(tasks)
    }

    suspend fun updateTask(task: FocusTask) {
        focusDao.updateTask(task)
    }

    suspend fun incrementTaskPomodoro(id: Long) {
        focusDao.incrementTaskPomodoro(id)
    }

    suspend fun deleteTask(id: Long) {
        focusDao.deleteTaskById(id)
    }

    suspend fun clearCompletedTasks() {
        focusDao.clearCompletedTasks()
    }
}
