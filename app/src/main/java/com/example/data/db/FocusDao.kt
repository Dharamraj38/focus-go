package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.FocusSession
import com.example.data.model.FocusTag
import com.example.data.model.FocusTask
import com.example.data.model.PomodoroConfig
import kotlinx.coroutines.flow.Flow

@Dao
interface FocusDao {

    // --- Focus Sessions ---

    @Query("SELECT * FROM focus_sessions ORDER BY timestamp DESC")
    fun getAllSessions(): Flow<List<FocusSession>>

    @Query("SELECT * FROM focus_sessions WHERE timestamp >= :startTime AND timestamp <= :endTime ORDER BY timestamp DESC")
    fun getSessionsBetween(startTime: Long, endTime: Long): Flow<List<FocusSession>>

    @Query("SELECT * FROM focus_sessions WHERE sessionType = 'FOCUS' ORDER BY timestamp DESC")
    fun getFocusSessionsOnly(): Flow<List<FocusSession>>

    @Query("SELECT * FROM focus_sessions ORDER BY timestamp DESC")
    suspend fun getAllSessionsOnce(): List<FocusSession>

    @Query("SELECT * FROM focus_sessions WHERE timestamp >= :startTime ORDER BY timestamp DESC")
    suspend fun getSessionsSince(startTime: Long): List<FocusSession>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: FocusSession): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessions(sessions: List<FocusSession>)

    @Query("UPDATE focus_sessions SET focusRating = :rating WHERE id = :id")
    suspend fun updateSessionRating(id: Long, rating: Int)

    @Query("DELETE FROM focus_sessions WHERE id = :id")
    suspend fun deleteSessionById(id: Long)

    @Query("DELETE FROM focus_sessions")
    suspend fun clearAllSessions()

    // --- Configuration / Settings ---

    @Query("SELECT * FROM pomodoro_config WHERE id = 1 LIMIT 1")
    fun getConfig(): Flow<PomodoroConfig?>

    @Query("SELECT * FROM pomodoro_config WHERE id = 1 LIMIT 1")
    suspend fun getConfigOnce(): PomodoroConfig?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveConfig(config: PomodoroConfig)

    // --- Focus Tags ---

    @Query("SELECT * FROM focus_tags")
    fun getAllTags(): Flow<List<FocusTag>>

    @Query("SELECT * FROM focus_tags")
    suspend fun getAllTagsOnce(): List<FocusTag>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTag(tag: FocusTag)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTags(tags: List<FocusTag>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTags(tags: List<FocusTag>)

    @Query("DELETE FROM focus_tags WHERE name = :name")
    suspend fun deleteTagByName(name: String)

    // --- Tasks ---

    @Query("SELECT * FROM focus_tasks ORDER BY isDone ASC, createdAt ASC")
    fun getAllTasks(): Flow<List<FocusTask>>

    @Query("SELECT * FROM focus_tasks ORDER BY createdAt ASC")
    suspend fun getAllTasksOnce(): List<FocusTask>

    @Query("SELECT * FROM focus_tasks WHERE id = :id LIMIT 1")
    suspend fun getTaskById(id: Long): FocusTask?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: FocusTask): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(tasks: List<FocusTask>)

    @Update
    suspend fun updateTask(task: FocusTask)

    @Query("UPDATE focus_tasks SET completedPomodoros = completedPomodoros + 1 WHERE id = :id")
    suspend fun incrementTaskPomodoro(id: Long)

    @Query("DELETE FROM focus_tasks WHERE id = :id")
    suspend fun deleteTaskById(id: Long)

    @Query("DELETE FROM focus_tasks WHERE isDone = 1")
    suspend fun clearCompletedTasks()
}
