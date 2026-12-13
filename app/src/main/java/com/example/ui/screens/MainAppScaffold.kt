package com.example.ui.screens

import com.example.ui.theme.soft
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.AmbientActions
import com.example.ui.navigation.NavDestination
import com.example.ui.viewmodel.PomodoroViewModel
import com.example.ui.viewmodel.TimerStatus
import com.example.ui.viewmodel.UiEvent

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

    Scaffold(
        modifier = modifier.fillMaxSize().testTag("main_scaffold"),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.background,
                tonalElevation = 0.dp,
                modifier = Modifier.testTag("bottom_nav_bar")
            ) {
                NavDestination.entries.forEach { destination ->
                    val isSelected = currentTab == destination
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { currentTab = destination },
                        icon = {
                            Icon(
                                imageVector = if (isSelected) destination.selectedIcon else destination.unselectedIcon,
                                contentDescription = destination.title
                            )
                        },
                        label = {
                            Text(
                                text = destination.title,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onSurface,
                            selectedTextColor = MaterialTheme.colorScheme.onSurface,
                            indicatorColor = MaterialTheme.soft.mint,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag(destination.testTag)
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                NavDestination.TIMER -> {
                    TimerScreen(
                        state = uiState,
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
                        onDeleteSession = { viewModel.deleteSession(it) }
                    )
                }
                NavDestination.SETTINGS -> {
                    SettingsScreen(
                        state = uiState,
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
