package com.example.timer

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.data.db.AppDatabase
import com.example.data.model.AmbientMix
import com.example.data.model.AmbientSoundType
import com.example.data.model.FocusSession
import com.example.data.model.FocusTask
import com.example.data.model.PomodoroConfig
import com.example.data.model.SessionType
import com.example.data.repository.PomodoroRepository
import com.example.reminder.ReminderScheduler
import com.example.ui.viewmodel.TimerStatus
import com.example.util.AmbientSoundEngine
import com.example.util.SoundHapticManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Single source of truth for the Pomodoro timer, shared by the UI, the foreground
 * service, notification actions and alarms. It lives for the whole process (not just
 * while a screen is open), persists its state, and schedules an alarm for the end of
 * each phase so sessions finish on time even if the app is closed.
 */
class FocusTimerController private constructor(context: Context) {

    private val appContext: Context = context.applicationContext
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val repository: PomodoroRepository =
        PomodoroRepository(AppDatabase.getDatabase(appContext, scope).focusDao())

    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val soundHaptics = SoundHapticManager(appContext)
    private val ambientEngine = AmbientSoundEngine(appContext)
    private val alarmManager: AlarmManager? = appContext.getSystemService(AlarmManager::class.java)
    val dnd = DndController(appContext, prefs)

    private val completionMutex = Mutex()
    private val configMutex = Mutex()

    private val _state = MutableStateFlow(TimerStateStore.load(prefs))
    val state: StateFlow<TimerState> = _state.asStateFlow()

    private val _ambient = MutableStateFlow(AmbientUiState())
    val ambient: StateFlow<AmbientUiState> = _ambient.asStateFlow()

    @Volatile
    private var config: PomodoroConfig = PomodoroConfig()
    private var configLoaded = false

    private var tickerJob: Job? = null
    private var ambientSaveJob: Job? = null
    private var recoveryJob: Job? = null

    // Lets the user preview a soundscape while idle, or mute it during a running focus.
    private var ambientManualOn = false
    private var ambientManualOff = false

    init {
        TimerNotifications.ensureChannels(appContext)
        scope.launch {
            repository.config.collect { onConfigChanged(it) }
        }
        recoverAfterRestart()
    }

    // ---------------------------------------------------------------------------------
    // Timer actions
    // ---------------------------------------------------------------------------------

    fun start() {
        val s = _state.value
        if (s.status == TimerStatus.RUNNING) return
        val now = System.currentTimeMillis()
        val remainingMs = (if (s.status == TimerStatus.PAUSED) s.pausedRemainingMs else s.totalSeconds * 1000L)
            .coerceAtLeast(1000L)
        val updated = s.copy(
            status = TimerStatus.RUNNING,
            endTimeMs = now + remainingMs,
            pausedRemainingMs = 0L,
            phaseStartedAtMs = if (s.status == TimerStatus.IDLE || s.phaseStartedAtMs == 0L) now else s.phaseStartedAtMs,
            remainingSeconds = ceilSeconds(remainingMs)
        )
        _state.value = updated
        persist()
        TimerNotifications.cancelPhaseComplete(appContext)
        soundHaptics.vibrateShort(config.vibrationEnabled)
        scheduleCompletionAlarm(updated.endTimeMs)
        startTicker()
        applyDndForState()
        syncAmbient(resetManual = true)
        ensureServiceRunning()
    }

    fun pause() {
        val s = _state.value
        if (s.status != TimerStatus.RUNNING) return
        val remainingMs = s.remainingMs()
        stopTicker()
        cancelCompletionAlarm()
        _state.value = s.copy(
            status = TimerStatus.PAUSED,
            pausedRemainingMs = remainingMs,
            endTimeMs = 0L,
            remainingSeconds = ceilSeconds(remainingMs)
        )
        persist()
        soundHaptics.vibrateShort(config.vibrationEnabled)
        applyDndForState()
        syncAmbient(resetManual = true)
    }

    fun toggleStartPause() {
        if (_state.value.status == TimerStatus.RUNNING) pause() else start()
    }

    /** Stops the current phase. A focus session of at least a minute is kept as "partial". */
    fun reset() {
        val s = _state.value
        logPartialFocusIfMeaningful(s)
        stopTicker()
        cancelCompletionAlarm()
        _state.value = idleState(s, s.phase, s.completedCycles)
        persist()
        soundHaptics.vibrateShort(config.vibrationEnabled)
        applyDndForState()
        syncAmbient(resetManual = true)
    }

    fun addMinutes(minutes: Int) {
        if (minutes <= 0) return
        val extraSec = minutes * 60
        val extraMs = extraSec * 1000L
        val s = _state.value
        val extended = when (s.status) {
            TimerStatus.RUNNING -> s.copy(totalSeconds = s.totalSeconds + extraSec, endTimeMs = s.endTimeMs + extraMs)
            TimerStatus.PAUSED -> s.copy(totalSeconds = s.totalSeconds + extraSec, pausedRemainingMs = s.pausedRemainingMs + extraMs)
            TimerStatus.IDLE -> s.copy(totalSeconds = s.totalSeconds + extraSec)
        }
        val updated = extended.copy(remainingSeconds = ceilSeconds(extended.remainingMs()))
        _state.value = updated
        persist()
        if (updated.status == TimerStatus.RUNNING) scheduleCompletionAlarm(updated.endTimeMs)
        soundHaptics.vibrateShort(config.vibrationEnabled)
    }

    fun switchPhase(phase: SessionType) {
        val s = _state.value
        if (s.phase == phase) return
        logPartialFocusIfMeaningful(s)
        stopTicker()
        cancelCompletionAlarm()
        _state.value = idleState(s, phase, s.completedCycles)
        persist()
        soundHaptics.vibrateShort(config.vibrationEnabled)
        applyDndForState()
        syncAmbient(resetManual = true)
    }

    /** Jumps to the next phase. Partial focus time (1 min+) is logged as an incomplete session. */
    fun skip() {
        val s = _state.value
        logPartialFocusIfMeaningful(s)
        stopTicker()
        cancelCompletionAlarm()
        val (next, cycles) = nextPhase(s.phase, s.completedCycles, config, countFocus = s.isActive)
        _state.value = idleState(s, next, cycles)
        persist()
        soundHaptics.vibrateShort(config.vibrationEnabled)
        applyDndForState()
        syncAmbient(resetManual = true)
    }

    /** Used by launcher shortcuts / reminder actions: switch to [phase] if needed and start. */
    fun startPhase(phase: SessionType) {
        val s = _state.value
        if (s.status == TimerStatus.RUNNING) return
        if (s.phase != phase) switchPhase(phase)
        start()
    }

    fun handleAction(action: String) {
        when (action) {
            TimerActionReceiver.ACTION_PAUSE -> pause()
            TimerActionReceiver.ACTION_RESUME, TimerActionReceiver.ACTION_START -> start()
            TimerActionReceiver.ACTION_SKIP -> skip()
            TimerActionReceiver.ACTION_RESET -> reset()
            TimerActionReceiver.ACTION_ADD_FIVE -> addMinutes(5)
            TimerActionReceiver.ACTION_START_FOCUS -> startPhase(SessionType.FOCUS)
        }
    }

    // ---------------------------------------------------------------------------------
    // Session context (tag, note, active task)
    // ---------------------------------------------------------------------------------

    fun setSelectedTag(tag: String) {
        _state.update { it.copy(selectedTag = tag) }
        persist()
        updateConfig { it.copy(activeTag = tag) }
    }

    fun setTaskNote(note: String) {
        _state.update { it.copy(taskNote = note) }
        persist()
    }

    fun setActiveTask(task: FocusTask?) {
        _state.update { s ->
            if (task == null) {
                s.copy(activeTaskId = 0L, taskNote = "")
            } else {
                s.copy(
                    activeTaskId = task.id,
                    taskNote = task.title,
                    selectedTag = if (task.tag.isNotBlank()) task.tag else s.selectedTag
                )
            }
        }
        persist()
        if (task != null && task.tag.isNotBlank()) {
            updateConfig { it.copy(activeTag = task.tag) }
        }
    }

    fun clearPendingCompletion() {
        _state.update { it.copy(pendingCompletion = null) }
        persist()
        TimerNotifications.cancelPhaseComplete(appContext)
    }

    // ---------------------------------------------------------------------------------
    // Settings
    // ---------------------------------------------------------------------------------

    fun saveConfig(newConfig: PomodoroConfig) {
        scope.launch {
            configMutex.withLock { repository.updateConfig(newConfig) }
        }
    }

    /** Read-modify-write on the latest stored config, serialized so updates never clobber each other. */
    fun updateConfig(transform: (PomodoroConfig) -> PomodoroConfig) {
        scope.launch { updateConfigNow(transform) }
    }

    private suspend fun updateConfigNow(transform: (PomodoroConfig) -> PomodoroConfig) {
        configMutex.withLock {
            val latest = repository.getConfigOnce()
            repository.updateConfig(transform(latest))
        }
    }

    fun canScheduleExactAlarms(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager?.canScheduleExactAlarms() == true

    // ---------------------------------------------------------------------------------
    // Ambient soundscapes
    // ---------------------------------------------------------------------------------

    /** Adds a sound to the mix, or removes it. Adding one also starts playback. */
    fun toggleAmbientSound(sound: AmbientSoundType) {
        val mix = _ambient.value.mix.toggle(sound)
        changeAmbientMix(mix, startPlaying = sound in mix)
    }

    fun setAmbientSoundLevel(sound: AmbientSoundType, level: Float) =
        changeAmbientMix(_ambient.value.mix.withLevel(sound, level), startPlaying = false)

    fun setAmbientMix(mix: AmbientMix) = changeAmbientMix(mix, startPlaying = !mix.isEmpty)

    private fun changeAmbientMix(mix: AmbientMix, startPlaying: Boolean) {
        _ambient.update { it.copy(mix = mix) }
        if (startPlaying) allowAmbientPlayback()
        syncAmbient(resetManual = false)
        saveAmbientSoon()
    }

    fun toggleAmbient() {
        val current = _ambient.value
        if (current.isPlaying) {
            if (ambientAutoCondition()) ambientManualOff = true else ambientManualOn = false
            syncAmbient(resetManual = false)
        } else if (current.mix.isEmpty) {
            toggleAmbientSound(AmbientSoundType.RAIN)
        } else {
            allowAmbientPlayback()
            syncAmbient(resetManual = false)
        }
    }

    private fun allowAmbientPlayback() {
        if (ambientAutoCondition()) ambientManualOff = false else ambientManualOn = true
    }

    fun setAmbientVolume(volume: Float) {
        val v = volume.coerceIn(0f, 1f)
        _ambient.update { it.copy(volume = v) }
        ambientEngine.setVolume(v)
        saveAmbientSoon()
    }

    /** Persists once the user stops adjusting instead of writing on every slider frame. */
    private fun saveAmbientSoon() {
        ambientSaveJob?.cancel()
        ambientSaveJob = scope.launch {
            delay(400L)
            val a = _ambient.value
            updateConfigNow { it.copy(ambientSound = a.mix.serialize(), ambientVolume = a.volume) }
        }
    }

    // ---------------------------------------------------------------------------------
    // Lifecycle hooks
    // ---------------------------------------------------------------------------------

    /** Called when the app UI becomes visible. Restores the ongoing notification if needed. */
    fun onUiVisible() {
        if (_state.value.isActive) ensureServiceRunning()
        TimerNotifications.cancelPhaseComplete(appContext)
    }

    /** Stop a soundscape preview when the user leaves the app with no timer running. */
    fun onAppBackgrounded() {
        if (_state.value.status != TimerStatus.RUNNING && ambientManualOn) {
            ambientManualOn = false
            syncAmbient(resetManual = false)
        }
    }

    fun onAlarmFired(expectedEndTime: Long, onDone: () -> Unit) {
        scope.launch {
            try {
                recoveryJob?.join()
                val s = _state.value
                if (s.status == TimerStatus.RUNNING) {
                    val now = System.currentTimeMillis()
                    if (now >= s.endTimeMs - ALARM_TOLERANCE_MS &&
                        (expectedEndTime <= 0L || expectedEndTime == s.endTimeMs)
                    ) {
                        completePhase(s.endTimeMs)
                    } else if (s.endTimeMs > now) {
                        // Stale alarm (e.g. time was extended): make sure the real one is set.
                        scheduleCompletionAlarm(s.endTimeMs)
                    }
                }
            } finally {
                onDone()
            }
        }
    }

    fun onBootCompleted(onDone: () -> Unit) {
        scope.launch {
            try {
                recoveryJob?.join()
                val s = _state.value
                if (s.status == TimerStatus.RUNNING && s.endTimeMs > System.currentTimeMillis()) {
                    scheduleCompletionAlarm(s.endTimeMs)
                }
                ReminderScheduler.schedule(appContext, repository.getConfigOnce())
            } finally {
                onDone()
            }
        }
    }

    // ---------------------------------------------------------------------------------
    // Internals
    // ---------------------------------------------------------------------------------

    private fun onConfigChanged(cfg: PomodoroConfig) {
        val previous = config
        val firstLoad = !configLoaded
        config = cfg
        configLoaded = true

        // While an edit is waiting to be saved, what is on screen is newer than the database.
        if (ambientSaveJob?.isActive != true) {
            _ambient.update { it.copy(mix = AmbientMix.parse(cfg.ambientSound), volume = cfg.ambientVolume) }
        }
        ambientEngine.setVolume(_ambient.value.volume)

        _state.update { s ->
            var updated = s
            if (updated.selectedTag.isBlank()) updated = updated.copy(selectedTag = cfg.activeTag)
            if (updated.status == TimerStatus.IDLE) {
                val duration = phaseDurationSeconds(updated.phase, cfg)
                updated = updated.copy(totalSeconds = duration, remainingSeconds = duration)
            }
            updated
        }
        persist()

        if (!firstLoad && previous.dndDuringFocus != cfg.dndDuringFocus) {
            applyDndForState()
        }
        if (firstLoad ||
            previous.dailyReminderEnabled != cfg.dailyReminderEnabled ||
            previous.dailyReminderHour != cfg.dailyReminderHour ||
            previous.dailyReminderMinute != cfg.dailyReminderMinute
        ) {
            ReminderScheduler.schedule(appContext, cfg)
        }
        if (firstLoad ||
            previous.ambientSound != cfg.ambientSound ||
            previous.ambientOnlyDuringFocus != cfg.ambientOnlyDuringFocus
        ) {
            syncAmbient(resetManual = false)
        }
    }

    private fun recoverAfterRestart() {
        val s = _state.value
        if (s.status != TimerStatus.RUNNING) return
        if (s.endTimeMs <= System.currentTimeMillis()) {
            // The phase ended while the app was not running: log it now.
            recoveryJob = scope.launch { completePhase(s.endTimeMs) }
        } else {
            scheduleCompletionAlarm(s.endTimeMs)
            startTicker()
        }
    }

    private suspend fun completePhase(expectedEndTime: Long) {
        completionMutex.withLock {
            if (!isStillRunning(expectedEndTime)) return@withLock
            val cfg = if (configLoaded) config else repository.getConfigOnce()
            // Re-check in case the user acted while settings were loading.
            val s = _state.value
            if (s.status != TimerStatus.RUNNING || s.endTimeMs != expectedEndTime) return@withLock

            stopTicker()
            cancelCompletionAlarm()

            val finished = buildSession(s, s.totalSeconds, completed = true, timestamp = s.endTimeMs, cfg = cfg)
            val (next, cycles) = nextPhase(s.phase, s.completedCycles, cfg, countFocus = true)
            val autoStart = if (s.phase == SessionType.FOCUS) cfg.autoStartBreaks else cfg.autoStartFocus

            _state.value = idleState(s, next, cycles, cfg).copy(pendingCompletion = finished)
            persist()

            // Only make noise if we are reasonably on time (not when recovering hours later).
            val onTime = System.currentTimeMillis() - s.endTimeMs < LATE_ALERT_THRESHOLD_MS
            if (onTime) {
                soundHaptics.playSessionCompleteSound(cfg.soundEnabled, scope)
                soundHaptics.vibrateComplete(cfg.vibrationEnabled)
                if (!AppVisibility.isForeground) {
                    TimerNotifications.showPhaseComplete(appContext, finished, next, autoStart && onTime)
                }
            }

            if (autoStart && onTime) {
                start()
            } else {
                applyDndForState()
                syncAmbient(resetManual = true)
            }

            // Persist the finished session and credit the linked task.
            try {
                val id = repository.logSession(finished)
                if (s.phase == SessionType.FOCUS && s.activeTaskId != 0L) {
                    repository.incrementTaskPomodoro(s.activeTaskId)
                }
                _state.update { current ->
                    if (current.pendingCompletion === finished) {
                        current.copy(pendingCompletion = finished.copy(id = id))
                    } else {
                        current
                    }
                }
                persist()
            } catch (e: Exception) {
                Log.e(TAG, "Failed to log finished session", e)
            }
        }
    }

    private fun isStillRunning(expectedEndTime: Long): Boolean {
        val s = _state.value
        return s.status == TimerStatus.RUNNING && s.endTimeMs == expectedEndTime
    }

    private fun idleState(
        from: TimerState,
        phase: SessionType,
        cycles: Int,
        cfg: PomodoroConfig = config
    ): TimerState {
        val duration = phaseDurationSeconds(phase, cfg)
        return from.copy(
            phase = phase,
            completedCycles = cycles,
            status = TimerStatus.IDLE,
            totalSeconds = duration,
            remainingSeconds = duration,
            endTimeMs = 0L,
            pausedRemainingMs = 0L,
            phaseStartedAtMs = 0L
        )
    }

    private fun logPartialFocusIfMeaningful(s: TimerState) {
        if (s.phase != SessionType.FOCUS || !s.isActive) return
        val elapsed = s.elapsedSeconds()
        if (elapsed < MIN_PARTIAL_SECONDS) return
        val session = buildSession(s, elapsed, completed = false, timestamp = System.currentTimeMillis(), cfg = config)
        scope.launch {
            try {
                repository.logSession(session)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to log partial session", e)
            }
        }
    }

    private fun buildSession(
        s: TimerState,
        durationSeconds: Int,
        completed: Boolean,
        timestamp: Long,
        cfg: PomodoroConfig
    ): FocusSession {
        val isFocus = s.phase == SessionType.FOCUS
        return FocusSession(
            sessionType = s.phase.name,
            durationSeconds = durationSeconds,
            targetDurationSeconds = s.totalSeconds,
            tag = s.selectedTag.ifBlank { cfg.activeTag },
            taskTitle = if (isFocus) s.taskNote.trim() else "",
            timestamp = timestamp,
            isCompleted = completed,
            taskId = if (isFocus) s.activeTaskId else 0L
        )
    }

    private fun nextPhase(
        current: SessionType,
        cycles: Int,
        cfg: PomodoroConfig,
        countFocus: Boolean
    ): Pair<SessionType, Int> = when (current) {
        SessionType.FOCUS -> {
            val newCycles = if (countFocus) cycles + 1 else cycles
            if (newCycles >= cfg.longBreakInterval) {
                Pair(SessionType.LONG_BREAK, 0)
            } else {
                Pair(SessionType.SHORT_BREAK, newCycles)
            }
        }
        SessionType.SHORT_BREAK, SessionType.LONG_BREAK -> Pair(SessionType.FOCUS, cycles)
    }

    private fun phaseDurationSeconds(phase: SessionType, cfg: PomodoroConfig): Int {
        val minutes = when (phase) {
            SessionType.FOCUS -> cfg.focusDurationMinutes
            SessionType.SHORT_BREAK -> cfg.shortBreakMinutes
            SessionType.LONG_BREAK -> cfg.longBreakMinutes
        }
        return minutes.coerceAtLeast(1) * 60
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                val s = _state.value
                if (s.status != TimerStatus.RUNNING) break
                val remaining = s.endTimeMs - System.currentTimeMillis()
                if (remaining <= 0L) {
                    val end = s.endTimeMs
                    scope.launch { completePhase(end) }
                    break
                }
                val secs = ceilSeconds(remaining)
                if (secs != s.remainingSeconds) {
                    _state.update { current ->
                        if (current.status == TimerStatus.RUNNING && current.endTimeMs == s.endTimeMs) {
                            current.copy(remainingSeconds = secs)
                        } else {
                            current
                        }
                    }
                }
                // Wake up right when the displayed second changes.
                val untilNextChange = remaining - (secs - 1) * 1000L
                delay(untilNextChange.coerceIn(20L, 1000L))
            }
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    private fun completionIntent(endTime: Long): PendingIntent {
        val intent = Intent(appContext, TimerAlarmReceiver::class.java)
            .setAction(TimerAlarmReceiver.ACTION_PHASE_END)
            .putExtra(TimerAlarmReceiver.EXTRA_END_TIME, endTime)
        return PendingIntent.getBroadcast(
            appContext,
            REQUEST_PHASE_END,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun scheduleCompletionAlarm(endTime: Long) {
        val am = alarmManager ?: return
        val pendingIntent = completionIntent(endTime)
        try {
            if (canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endTime, pendingIntent)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endTime, pendingIntent)
            }
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endTime, pendingIntent)
        }
    }

    private fun cancelCompletionAlarm() {
        alarmManager?.cancel(completionIntent(0L))
    }

    private fun applyDndForState() {
        val s = _state.value
        if (config.dndDuringFocus && s.status == TimerStatus.RUNNING && s.phase == SessionType.FOCUS) {
            dnd.enterFocus()
        } else {
            dnd.exitFocus()
        }
    }

    private fun ambientAutoCondition(): Boolean {
        val s = _state.value
        if (s.status != TimerStatus.RUNNING) return false
        return if (config.ambientOnlyDuringFocus) s.phase == SessionType.FOCUS else true
    }

    private fun syncAmbient(resetManual: Boolean) {
        if (resetManual) {
            ambientManualOn = false
            ambientManualOff = false
        }
        val a = _ambient.value
        val auto = ambientAutoCondition()
        val shouldPlay = !a.mix.isEmpty &&
            ((auto && !ambientManualOff) || (!auto && ambientManualOn))
        if (shouldPlay) ambientEngine.play(a.mix, a.volume) else ambientEngine.stop()
        if (a.isPlaying != shouldPlay) _ambient.update { it.copy(isPlaying = shouldPlay) }
    }

    private fun ensureServiceRunning() {
        if (TimerService.isRunning) return
        try {
            ContextCompat.startForegroundService(appContext, Intent(appContext, TimerService::class.java))
        } catch (e: Exception) {
            // Android 12+ may refuse to start a foreground service while the app is in the
            // background. The alarm still completes the session; the notification returns
            // the next time the app is opened.
            Log.w(TAG, "Could not start timer service", e)
        }
    }

    private fun persist() {
        TimerStateStore.save(prefs, _state.value)
    }

    companion object {
        private const val TAG = "FocusTimer"
        private const val PREFS_NAME = "focus_timer_state"
        private const val REQUEST_PHASE_END = 2001
        private const val MIN_PARTIAL_SECONDS = 60
        private const val ALARM_TOLERANCE_MS = 1500L
        private const val LATE_ALERT_THRESHOLD_MS = 2 * 60 * 1000L

        @Volatile
        private var INSTANCE: FocusTimerController? = null

        fun get(context: Context): FocusTimerController =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: FocusTimerController(context.applicationContext).also { INSTANCE = it }
            }
    }
}
