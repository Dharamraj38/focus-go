package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.analytics.FocusAnalyticsCalculator
import com.example.analytics.FocusAnalyticsSummary
import com.example.data.backup.BackupManager
import com.example.data.model.AmbientMix
import com.example.data.model.AmbientSoundType
import com.example.data.model.DailyGoalType
import com.example.data.model.FocusSession
import com.example.data.model.FocusTag
import com.example.data.model.FocusTask
import com.example.data.model.PomodoroConfig
import com.example.data.model.SessionType
import com.example.timer.AmbientUiState
import com.example.timer.FocusTimerController
import com.example.timer.TimerState
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.AppThemePalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PomodoroUiState(
    val currentPhase: SessionType = SessionType.FOCUS,
    val timerStatus: TimerStatus = TimerStatus.IDLE,
    val remainingSeconds: Int = 25 * 60,
    val totalPhaseDurationSeconds: Int = 25 * 60,
    val completedCyclesInRound: Int = 0,
    val selectedTag: String = "Deep Work",
    val taskNote: String = "",
    val config: PomodoroConfig = PomodoroConfig(),
    val tags: List<FocusTag> = FocusTag.DEFAULT_TAGS,
    val allSessions: List<FocusSession> = emptyList(),
    val analytics: FocusAnalyticsSummary = FocusAnalyticsSummary(),
    val showSessionCompletionDialog: Boolean = false,
    val lastCompletedSession: FocusSession? = null,
    val ambientMix: AmbientMix = AmbientMix(),
    val ambientVolume: Float = 0.65f,
    val isAmbientPlaying: Boolean = false,
    val selectedPalette: AppThemePalette = AppThemePalette.CRIMSON_FOCUS,
    val selectedThemeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val tasks: List<FocusTask> = emptyList(),
    val activeTaskId: Long = 0L,
    val isDataLoaded: Boolean = false
) {
    val activeTask: FocusTask?
        get() = if (activeTaskId == 0L) null else tasks.firstOrNull { it.id == activeTaskId }
}

/** One-off messages for the UI (shown as snackbars). */
sealed interface UiEvent {
    data class Message(val text: String) : UiEvent
    data class SessionDeleted(val session: FocusSession) : UiEvent
    data class TaskDeleted(val task: FocusTask) : UiEvent
}

private data class DataSnapshot(
    val config: PomodoroConfig,
    val tags: List<FocusTag>,
    val sessions: List<FocusSession>,
    val tasks: List<FocusTask>,
    val analytics: FocusAnalyticsSummary
)

class PomodoroViewModel(application: Application) : AndroidViewModel(application) {

    private val controller = FocusTimerController.get(application)
    private val repository = controller.repository
    private val backupManager = BackupManager(application.applicationContext, repository)

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    // Analytics are only recomputed when stored data changes, not on every timer tick.
    private val dataFlow = combine(
        repository.config,
        repository.tags,
        repository.allSessions,
        repository.tasks
    ) { config, tags, sessions, tasks ->
        DataSnapshot(
            config = config,
            tags = tags,
            sessions = sessions,
            tasks = tasks,
            analytics = FocusAnalyticsCalculator.calculate(sessions, config, tags)
        )
    }.flowOn(Dispatchers.Default)

    val uiState: StateFlow<PomodoroUiState> = combine(
        controller.state,
        controller.ambient,
        dataFlow
    ) { timer, ambient, data -> buildUiState(timer, ambient, data) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, PomodoroUiState())

    private fun buildUiState(timer: TimerState, ambient: AmbientUiState, data: DataSnapshot): PomodoroUiState {
        val palette = try {
            AppThemePalette.valueOf(data.config.themePalette)
        } catch (e: IllegalArgumentException) {
            AppThemePalette.CRIMSON_FOCUS
        }
        val mode = try {
            AppThemeMode.valueOf(data.config.themeMode)
        } catch (e: IllegalArgumentException) {
            AppThemeMode.SYSTEM
        }
        return PomodoroUiState(
            currentPhase = timer.phase,
            timerStatus = timer.status,
            remainingSeconds = timer.remainingSeconds,
            totalPhaseDurationSeconds = timer.totalSeconds,
            completedCyclesInRound = timer.completedCycles,
            selectedTag = timer.selectedTag.ifBlank { data.config.activeTag },
            taskNote = timer.taskNote,
            config = data.config,
            tags = data.tags,
            allSessions = data.sessions,
            analytics = data.analytics,
            showSessionCompletionDialog = timer.pendingCompletion != null,
            lastCompletedSession = timer.pendingCompletion,
            ambientMix = ambient.mix,
            ambientVolume = ambient.volume,
            isAmbientPlaying = ambient.isPlaying,
            selectedPalette = palette,
            selectedThemeMode = mode,
            tasks = data.tasks,
            activeTaskId = timer.activeTaskId,
            isDataLoaded = true
        )
    }

    // --- Timer ---

    fun startTimer() = controller.start()
    fun pauseTimer() = controller.pause()
    fun resetTimer() = controller.reset()
    fun addExtraMinutes(minutes: Int = 5) = controller.addMinutes(minutes)
    fun switchPhase(phase: SessionType) = controller.switchPhase(phase)
    fun skipCurrentPhase() = controller.skip()
    fun startPhase(phase: SessionType) = controller.startPhase(phase)

    fun onAppVisible() = controller.onUiVisible()
    fun onAppBackgrounded() = controller.onAppBackgrounded()

    fun dismissCompletionDialog() = controller.clearPendingCompletion()

    /** Saves the optional focus rating, closes the dialog and optionally starts the next phase. */
    fun finishCompletion(rating: Int, startNext: Boolean, markTaskDone: Boolean) {
        val session = uiState.value.lastCompletedSession
        val activeTask = uiState.value.activeTask
        controller.clearPendingCompletion()
        viewModelScope.launch {
            if (session != null && session.id != 0L && rating in 1..5) {
                repository.rateSession(session.id, rating)
            }
            if (markTaskDone && activeTask != null) {
                setTaskDoneInternal(activeTask, true)
            }
        }
        if (startNext && uiState.value.timerStatus != TimerStatus.RUNNING) {
            controller.start()
        }
    }

    fun rateSession(id: Long, rating: Int) {
        if (id == 0L) return
        viewModelScope.launch { repository.rateSession(id, rating) }
    }

    // --- Ambient ---

    fun toggleAmbientSound(sound: AmbientSoundType) = controller.toggleAmbientSound(sound)
    fun setAmbientSoundLevel(sound: AmbientSoundType, level: Float) = controller.setAmbientSoundLevel(sound, level)
    fun setAmbientMix(mix: AmbientMix) = controller.setAmbientMix(mix)
    fun setAmbientVolume(volume: Float) = controller.setAmbientVolume(volume)
    fun toggleAmbientAudio() = controller.toggleAmbient()
    fun setAmbientOnlyDuringFocus(enabled: Boolean) =
        controller.updateConfig { it.copy(ambientOnlyDuringFocus = enabled) }

    // --- Tags / notes ---

    fun setSelectedTag(tag: String) = controller.setSelectedTag(tag)
    fun setTaskNote(note: String) = controller.setTaskNote(note)

    fun addCustomTag(name: String, colorHex: Long) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addTag(FocusTag(name = name.trim(), colorHex = colorHex, iconName = "label", isDefault = false))
        }
    }

    fun removeTag(name: String) {
        viewModelScope.launch { repository.removeTag(name) }
        if (uiState.value.selectedTag == name) {
            controller.setSelectedTag(uiState.value.config.activeTag.takeIf { it != name } ?: "General")
        }
    }

    // --- Settings ---

    fun updateConfig(config: PomodoroConfig) = controller.saveConfig(config)

    fun updateDailyGoal(goalType: DailyGoalType, targetValue: Int) {
        controller.updateConfig { current ->
            when (goalType) {
                DailyGoalType.MINUTES -> current.copy(dailyGoalType = goalType.name, dailyGoalMinutes = targetValue)
                DailyGoalType.SESSIONS -> current.copy(dailyGoalType = goalType.name, dailyGoalSessions = targetValue)
            }
        }
    }

    fun selectThemePalette(palette: AppThemePalette) =
        controller.updateConfig { it.copy(themePalette = palette.name) }

    fun setThemeMode(mode: AppThemeMode) =
        controller.updateConfig { it.copy(themeMode = mode.name) }

    fun setKeepScreenOn(enabled: Boolean) = controller.updateConfig { it.copy(keepScreenOn = enabled) }
    fun setDndDuringFocus(enabled: Boolean) = controller.updateConfig { it.copy(dndDuringFocus = enabled) }
    fun setAskFocusRating(enabled: Boolean) = controller.updateConfig { it.copy(askFocusRating = enabled) }

    fun setDailyReminder(enabled: Boolean, hour: Int, minute: Int) = controller.updateConfig {
        it.copy(dailyReminderEnabled = enabled, dailyReminderHour = hour, dailyReminderMinute = minute)
    }

    fun hasDndAccess(): Boolean = controller.dnd.hasAccess()
    fun canScheduleExactAlarms(): Boolean = controller.canScheduleExactAlarms()

    // --- History ---

    fun deleteSession(session: FocusSession) {
        viewModelScope.launch {
            repository.deleteSession(session.id)
            _events.emit(UiEvent.SessionDeleted(session))
        }
    }

    fun restoreSession(session: FocusSession) {
        viewModelScope.launch { repository.restoreSession(session) }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearHistory()
            _events.emit(UiEvent.Message("Focus history cleared"))
        }
    }

    // --- Tasks ---

    fun addTask(title: String, estimatedPomodoros: Int, tag: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            repository.addTask(
                FocusTask(
                    title = clean,
                    tag = tag,
                    estimatedPomodoros = estimatedPomodoros.coerceIn(1, 20)
                )
            )
        }
    }

    fun updateTask(task: FocusTask) {
        viewModelScope.launch { repository.updateTask(task.copy(title = task.title.trim())) }
        if (task.id == uiState.value.activeTaskId) {
            controller.setActiveTask(task)
        }
    }

    fun setTaskDone(task: FocusTask, done: Boolean) {
        viewModelScope.launch { setTaskDoneInternal(task, done) }
    }

    private suspend fun setTaskDoneInternal(task: FocusTask, done: Boolean) {
        val latest = repository.getTask(task.id) ?: task
        repository.updateTask(
            latest.copy(isDone = done, completedAt = if (done) System.currentTimeMillis() else 0L)
        )
        if (done && controller.state.value.activeTaskId == task.id) {
            controller.setActiveTask(null)
        }
    }

    fun deleteTask(task: FocusTask) {
        if (controller.state.value.activeTaskId == task.id) controller.setActiveTask(null)
        viewModelScope.launch {
            repository.deleteTask(task.id)
            _events.emit(UiEvent.TaskDeleted(task))
        }
    }

    fun restoreTask(task: FocusTask) {
        viewModelScope.launch { repository.addTask(task) }
    }

    fun setActiveTask(task: FocusTask?) = controller.setActiveTask(task)

    fun clearCompletedTasks() {
        viewModelScope.launch { repository.clearCompletedTasks() }
    }

    // --- Backup & export ---

    fun exportCsv(uri: Uri) {
        viewModelScope.launch {
            val message = try {
                val count = backupManager.exportCsv(uri)
                "Exported $count sessions to CSV"
            } catch (e: Exception) {
                "Export failed: ${e.message ?: "unknown error"}"
            }
            _events.emit(UiEvent.Message(message))
        }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val message = try {
                val count = backupManager.exportJson(uri)
                "Backup saved ($count sessions)"
            } catch (e: Exception) {
                "Backup failed: ${e.message ?: "unknown error"}"
            }
            _events.emit(UiEvent.Message(message))
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            val message = try {
                val result = backupManager.importJson(uri)
                "Restored ${result.sessionsAdded} sessions, ${result.tasksAdded} tasks, ${result.tagsRestored} tags"
            } catch (e: Exception) {
                "Restore failed: ${e.message ?: "unknown error"}"
            }
            _events.emit(UiEvent.Message(message))
        }
    }
}
