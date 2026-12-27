package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.AmbientActions
import com.example.ui.components.FitText
import com.example.ui.components.elapsedShare
import com.example.ui.navigation.NavDestination
import com.example.ui.theme.AmbientBackdrop
import com.example.ui.theme.InnerShape
import com.example.ui.theme.Space
import com.example.ui.theme.activeTint
import com.example.ui.theme.fadeEdges
import com.example.ui.theme.litRim
import com.example.ui.theme.soft
import com.example.ui.viewmodel.PomodoroViewModel
import com.example.ui.viewmodel.TimerStatus
import com.example.ui.viewmodel.UiEvent
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource

@Composable
fun MainAppScaffold(
    viewModel: PomodoroViewModel,
    modifier: Modifier = Modifier
) {
    var currentTab by rememberSaveable { mutableStateOf(NavDestination.TIMER) }
    var zenMode by rememberSaveable { mutableStateOf(false) }
    var askedNotificationPermission by rememberSaveable { mutableStateOf(false) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val ambientActions = remember(viewModel) {
        AmbientActions(
            onToggleSound = viewModel::toggleAmbientSound,
            onSoundLevelChange = viewModel::setAmbientSoundLevel,
            onMixChange = viewModel::setAmbientMix,
            onTogglePlay = viewModel::toggleAmbientAudio,
            onVolumeChange = viewModel::setAmbientVolume
        )
    }

    // Android 13+: ask for notification permission the first time a timer is started,
    // so the live countdown and "session finished" alerts can be shown.
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* The timer works either way; notifications are optional. */ }

    val startTimerWithPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !askedNotificationPermission &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            askedNotificationPermission = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        viewModel.startTimer()
    }

    // Keep the screen awake while a session is running (optional setting).
    val keepAwake = uiState.config.keepScreenOn && uiState.timerStatus == TimerStatus.RUNNING
    val view = LocalView.current
    DisposableEffect(keepAwake, zenMode) {
        view.keepScreenOn = keepAwake || zenMode
        onDispose { view.keepScreenOn = false }
    }

    // One-off messages (exports, undo for deletions)
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.Message -> snackbarHostState.showSnackbar(event.text, duration = SnackbarDuration.Short)
                is UiEvent.SessionDeleted -> {
                    val result = snackbarHostState.showSnackbar(
                        message = "Session deleted",
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) viewModel.restoreSession(event.session)
                }
                is UiEvent.TaskDeleted -> {
                    val result = snackbarHostState.showSnackbar(
                        message = "Task \"${event.task.title}\" deleted",
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) viewModel.restoreTask(event.task)
                }
            }
        }
    }

    if (zenMode) {
        ZenModeScreen(
            state = uiState,
            onToggleStartPause = {
                if (uiState.timerStatus == TimerStatus.RUNNING) viewModel.pauseTimer() else startTimerWithPermission()
            },
            onSkip = { viewModel.skipCurrentPhase() },
            onExit = { zenMode = false }
        )
        return
    }

    val hazeState = remember { HazeState() }

    Scaffold(
        modifier = modifier.fillMaxSize().testTag("main_scaffold"),
        contentColor = MaterialTheme.colorScheme.onBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = { GlassNavBar(currentTab, onSelect = { currentTab = it }, hazeState = hazeState) }
    ) { innerPadding ->
        AmbientBackdrop(
            phase = uiState.currentPhase,
            elapsed = elapsedShare(uiState.remainingSeconds, uiState.totalPhaseDurationSeconds),
            bright = uiState.timerStatus == TimerStatus.RUNNING,
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState),
            sounds = uiState.ambientMix,
            soundPlaying = uiState.isAmbientPlaying
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .fadeEdges(
                        top = innerPadding.calculateTopPadding(),
                        bottom = innerPadding.calculateBottomPadding() / 2
                    )
            ) {
                when (currentTab) {
                    NavDestination.TIMER -> {
                        TimerScreen(
                            state = uiState,
                            contentPadding = innerPadding,
                            onStartTimer = startTimerWithPermission,
                            onPauseTimer = { viewModel.pauseTimer() },
                            onResetTimer = { viewModel.resetTimer() },
                            onSkipPhase = { viewModel.skipCurrentPhase() },
                            onAddExtraMinutes = { viewModel.addExtraMinutes(it) },
                            onSwitchPhase = { viewModel.switchPhase(it) },
                            onSelectTag = { viewModel.setSelectedTag(it) },
                            onSetTaskNote = { viewModel.setTaskNote(it) },
                            onDismissCompletionDialog = { viewModel.dismissCompletionDialog() },
                            onFinishCompletion = { rating, startNext, markDone ->
                                viewModel.finishCompletion(rating, startNext = false, markTaskDone = markDone)
                                if (startNext && uiState.timerStatus != TimerStatus.RUNNING) {
                                    startTimerWithPermission()
                                }
                            },
                            ambientActions = ambientActions,
                            onUpdateDailyGoal = { type, value -> viewModel.updateDailyGoal(type, value) },
                            onSelectActiveTask = { viewModel.setActiveTask(it) },
                            onOpenTasks = { currentTab = NavDestination.TASKS },
                            onEnterZenMode = { zenMode = true }
                        )
                    }
                    NavDestination.TASKS -> {
                        TasksScreen(
                            state = uiState,
                            contentPadding = innerPadding,
                            onAddTask = { title, estimate, tag -> viewModel.addTask(title, estimate, tag) },
                            onUpdateTask = { viewModel.updateTask(it) },
                            onToggleDone = { task, done -> viewModel.setTaskDone(task, done) },
                            onDeleteTask = { viewModel.deleteTask(it) },
                            onFocusOnTask = { task ->
                                viewModel.setActiveTask(task)
                                currentTab = NavDestination.TIMER
                            },
                            onClearCompleted = { viewModel.clearCompletedTasks() }
                        )
                    }
                    NavDestination.ANALYTICS -> {
                        AnalyticsScreen(
                            state = uiState,
                            contentPadding = innerPadding,
                            onDeleteSession = { viewModel.deleteSession(it) }
                        )
                    }
                    NavDestination.SETTINGS -> {
                        SettingsScreen(
                            state = uiState,
                            contentPadding = innerPadding,
                            onUpdateConfig = { viewModel.updateConfig(it) },
                            onAddTag = { name, color -> viewModel.addCustomTag(name, color) },
                            onDeleteTag = { viewModel.removeTag(it) },
                            onClearAllData = { viewModel.clearAllData() },
                            ambientActions = ambientActions,
                            onAmbientOnlyDuringFocusChange = { viewModel.setAmbientOnlyDuringFocus(it) },
                            onSelectThemePalette = { viewModel.selectThemePalette(it) },
                            onSelectThemeMode = { viewModel.setThemeMode(it) },
                            onKeepScreenOnChange = { viewModel.setKeepScreenOn(it) },
                            onDndDuringFocusChange = { viewModel.setDndDuringFocus(it) },
                            onAskFocusRatingChange = { viewModel.setAskFocusRating(it) },
                            onDailyReminderChange = { enabled, hour, minute -> viewModel.setDailyReminder(enabled, hour, minute) },
                            hasDndAccess = { viewModel.hasDndAccess() },
                            canScheduleExactAlarms = { viewModel.canScheduleExactAlarms() },
                            onExportCsv = { viewModel.exportCsv(it) },
                            onExportBackup = { viewModel.exportBackup(it) },
                            onImportBackup = { viewModel.importBackup(it) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Floating navigation. Screens scroll underneath it and show through as a blur (Android 12 and
 * newer; older versions get a nearly opaque pane instead).
 */
@Composable
private fun GlassNavBar(current: NavDestination, onSelect: (NavDestination) -> Unit, hazeState: HazeState) {
    val soft = MaterialTheme.soft
    val style = HazeStyle(
        backgroundColor = soft.base,
        tints = listOf(HazeTint(if (soft.isDark) soft.base.copy(alpha = 0.62f) else Color.White.copy(alpha = 0.62f))),
        blurRadius = Space.x3,
        noiseFactor = 0f,
        fallbackTint = HazeTint(lerp(soft.solid, soft.focusLight, 0.06f).copy(alpha = 0.95f))
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = Space.x2, end = Space.x2, bottom = Space.x1)
            .clip(NavShape)
            .hazeEffect(hazeState, style)
            .litRim(NavShape)
            .selectableGroup()
            .padding(Space.half)
            .testTag("bottom_nav_bar"),
        horizontalArrangement = Arrangement.spacedBy(Space.half)
    ) {
        NavDestination.entries.forEach { destination ->
            val isSelected = current == destination
            val color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = Space.x6)
                    .clip(InnerShape)
                    .background(if (isSelected) MaterialTheme.activeTint else Color.Transparent)
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(destination) })
                    .padding(vertical = Space.half)
                    .testTag(destination.testTag),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // The label below says the same, so the icon stays silent for screen readers.
                Icon(
                    imageVector = if (isSelected) destination.selectedIcon else destination.unselectedIcon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
                FitText(
                    text = destination.title,
                    style = MaterialTheme.typography.labelSmall,
                    color = color,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                )
            }
        }
    }
}

private val NavShape = RoundedCornerShape(20.dp)
