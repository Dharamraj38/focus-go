package com.example.ui.screens

import com.example.ui.theme.soft
import com.example.ui.theme.BlockShape
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.components.FitText
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DailyGoalType
import com.example.data.model.FocusSession
import com.example.data.model.FocusTask
import com.example.data.model.SessionType
import com.example.ui.components.AmbientActions
import com.example.ui.components.AmbientSoundQuickBar
import com.example.ui.components.CircularTimerDisplay
import com.example.ui.components.DailyFocusGoalCard
import com.example.ui.components.FocusTagChip
import com.example.ui.components.PomodoroProgressDots
import com.example.ui.components.PrivacyBadge
import com.example.ui.theme.readableOn
import com.example.ui.viewmodel.PomodoroUiState
import com.example.ui.viewmodel.TimerStatus

@Composable
fun TimerScreen(
    state: PomodoroUiState,
    onStartTimer: () -> Unit,
    onPauseTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onSkipPhase: () -> Unit,
    onAddExtraMinutes: (Int) -> Unit,
    onSwitchPhase: (SessionType) -> Unit,
    onSelectTag: (String) -> Unit,
    onSetTaskNote: (String) -> Unit,
    onDismissCompletionDialog: () -> Unit,
    onFinishCompletion: (rating: Int, startNext: Boolean, markTaskDone: Boolean) -> Unit = { _, _, _ -> onDismissCompletionDialog() },
    ambientActions: AmbientActions = AmbientActions(),
    onUpdateDailyGoal: (DailyGoalType, Int) -> Unit = { _, _ -> },
    onSelectActiveTask: (FocusTask?) -> Unit = {},
    onOpenTasks: () -> Unit = {},
    onEnterZenMode: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    var showTaskPicker by remember { mutableStateOf(false) }

    val activeColor = when (state.currentPhase) {
        SessionType.FOCUS -> MaterialTheme.colorScheme.primary
        SessionType.SHORT_BREAK -> MaterialTheme.colorScheme.secondary
        SessionType.LONG_BREAK -> MaterialTheme.colorScheme.tertiary
    }
    val soft = MaterialTheme.soft
    val openTasks = state.tasks.filter { !it.isDone }
    val isRunning = state.timerStatus == TimerStatus.RUNNING

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Phase Selection Tabs
        Row(
            modifier = Modifier.fillMaxWidth().testTag("phase_tabs"),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SessionType.entries.forEach { phase ->
                val isSelected = state.currentPhase == phase
                TextButton(
                    onClick = { onSwitchPhase(phase) },
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.textButtonColors(
                        containerColor = if (isSelected) soft.ink else soft.neutral,
                        contentColor = if (isSelected) soft.onInk else MaterialTheme.colorScheme.onSurface
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(if (phase == SessionType.FOCUS) 0.8f else 1f)
                        .heightIn(min = 48.dp)
                        .testTag("phase_tab_${phase.name.lowercase()}")
                ) {
                    FitText(
                        text = phase.shortLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = LocalContentColor.current,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // The dial. Slightly smaller on short screens, so that Start stays visible without scrolling.
        val dialSize = (LocalConfiguration.current.screenHeightDp * 0.37f).dp.coerceIn(220.dp, 300.dp)
        CircularTimerDisplay(
            remainingSeconds = state.remainingSeconds,
            totalSeconds = state.totalPhaseDurationSeconds,
            currentPhase = state.currentPhase,
            timerStatus = state.timerStatus,
            completedCycles = state.completedCyclesInRound,
            targetCycles = state.config.longBreakInterval,
            timerSize = dialSize
        )

        Spacer(modifier = Modifier.height(12.dp))

        val activeTask = state.activeTask
        if (state.currentPhase != SessionType.FOCUS) {
            Text(
                text = "Step away from the screen for a moment",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        } else if (activeTask != null) {
            ActiveTaskLine(
                task = activeTask,
                accentColor = soft.accent,
                onChange = { showTaskPicker = true },
                onUnlink = { onSelectActiveTask(null) }
            )
        } else {
            TaskNoteField(
                note = state.taskNote,
                onSetTaskNote = onSetTaskNote,
                onPickTask = { if (openTasks.isEmpty()) onOpenTasks() else showTaskPicker = true }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Primary Control Buttons Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SideButton(Icons.Default.Refresh, "Reset Timer", onResetTimer, Modifier.testTag("timer_reset_button"))
            Button(
                onClick = { if (isRunning) onPauseTimer() else onStartTimer() },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = soft.ink, contentColor = soft.onInk),
                contentPadding = PaddingValues(horizontal = 16.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(76.dp)
                    .testTag("timer_play_pause_button")
            ) {
                Icon(
                    imageVector = if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                FitText(
                    text = when {
                        isRunning -> "Pause"
                        state.timerStatus == TimerStatus.PAUSED -> "Resume"
                        else -> "Start"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = LocalContentColor.current,
                    fontWeight = FontWeight.SemiBold
                )
            }
            SideButton(Icons.Default.SkipNext, "Skip to Next Phase", onSkipPhase, Modifier.testTag("timer_skip_button"))
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (state.currentPhase == SessionType.FOCUS) {
            // Tag Selector Chips (Horizontal scrollable)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                state.tags.forEach { tag ->
                    FocusTagChip(
                        tag = tag,
                        isSelected = state.selectedTag == tag.name,
                        onSelect = { onSelectTag(tag.name) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Daily goal and streak
        DailyFocusGoalCard(
            analytics = state.analytics,
            onUpdateGoal = onUpdateDailyGoal
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Background Focus Soundscapes (mix of nature sounds)
        AmbientSoundQuickBar(
            mix = state.ambientMix,
            isPlaying = state.isAmbientPlaying,
            volume = state.ambientVolume,
            actions = ambientActions
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Quick actions: +5 min and Zen mode
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickAction(Icons.Default.Add, "5 min", "Add 5 minutes", { onAddExtraMinutes(5) }, Modifier.weight(1f).testTag("add_5_minutes_button"))
            QuickAction(Icons.Default.Fullscreen, "Zen mode", "Zen mode", onEnterZenMode, Modifier.weight(1f).testTag("zen_mode_button"))
        }

        Spacer(modifier = Modifier.height(8.dp))

        PrivacyBadge()
    }

    if (showTaskPicker) {
        TaskPickerDialog(
            tasks = openTasks,
            activeTaskId = state.activeTaskId,
            onSelect = {
                onSelectActiveTask(it)
                showTaskPicker = false
            },
            onManageTasks = {
                showTaskPicker = false
                onOpenTasks()
            },
            onDismiss = { showTaskPicker = false }
        )
    }

    // Phase Completion Dialog
    val completed = state.lastCompletedSession
    if (state.showSessionCompletionDialog && completed != null) {
        SessionCompleteDialog(
            session = completed,
            nextPhase = state.currentPhase,
            nextAlreadyRunning = state.timerStatus == TimerStatus.RUNNING,
            askRating = state.config.askFocusRating,
            activeTask = state.activeTask,
            accentColor = activeColor,
            onFinish = onFinishCompletion
        )
    }
}

@Composable
private fun SideButton(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = BlockShape,
        color = MaterialTheme.soft.lilac,
        modifier = modifier.size(width = 72.dp, height = 76.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
private fun QuickAction(icon: ImageVector, text: String, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        shape = BlockShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.soft.lilac,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 16.dp),
        modifier = modifier
    ) {
        Icon(imageVector = icon, contentDescription = if (label == text) null else label, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(6.dp))
        FitText(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = LocalContentColor.current,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun TaskNoteField(note: String, onSetTaskNote: (String) -> Unit, onPickTask: () -> Unit) {
    Surface(shape = BlockShape, color = MaterialTheme.soft.neutral, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 4.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = note,
                onValueChange = onSetTaskNote,
                placeholder = {
                    Text(
                        "What are you working on?",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    disabledBorderColor = Color.Transparent
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("task_note_input")
            )
            IconButton(onClick = onPickTask, modifier = Modifier.testTag("pick_task_button")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.List,
                    contentDescription = "Pick a task",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun ActiveTaskLine(
    task: FocusTask,
    accentColor: Color,
    onChange: () -> Unit,
    onUnlink: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(BlockShape)
            .clickable(onClickLabel = "Choose another task", onClick = onChange)
            .testTag("active_task_card"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Same width as the button on the right, so the title is centered.
        Spacer(modifier = Modifier.width(48.dp))
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            PomodoroProgressDots(
                completed = task.completedPomodoros,
                estimated = task.estimatedPomodoros,
                color = accentColor
            )
        }
        IconButton(onClick = onUnlink, modifier = Modifier.testTag("unlink_task_button")) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Stop working on this task",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TaskPickerDialog(
    tasks: List<FocusTask>,
    activeTaskId: Long,
    onSelect: (FocusTask) -> Unit,
    onManageTasks: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose a task") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                if (tasks.isEmpty()) {
                    Text(
                        "No open tasks yet. Add some in the Tasks tab.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                tasks.forEachIndexed { index, task ->
                    if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(task) }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (task.id == activeTaskId) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${task.completedPomodoros}/${task.estimatedPomodoros} pomodoros" +
                                    if (task.tag.isNotBlank()) " · ${task.tag}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (task.id == activeTaskId) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Current task",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onManageTasks) { Text("Manage tasks") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun SessionCompleteDialog(
    session: FocusSession,
    nextPhase: SessionType,
    nextAlreadyRunning: Boolean,
    askRating: Boolean,
    activeTask: FocusTask?,
    accentColor: Color,
    onFinish: (rating: Int, startNext: Boolean, markTaskDone: Boolean) -> Unit
) {
    val wasFocus = session.sessionType == SessionType.FOCUS.name
    var rating by remember(session.timestamp) { mutableIntStateOf(0) }
    val taskReachedEstimate = wasFocus && activeTask != null &&
        activeTask.completedPomodoros >= activeTask.estimatedPomodoros
    var markTaskDone by remember(session.timestamp) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { onFinish(rating, false, markTaskDone) },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(accentColor, shape = CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = readableOn(accentColor),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = if (wasFocus) "Focus session complete!" else "Break finished!",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (wasFocus) {
                        "Nice work! You logged ${(session.durationSeconds / 60).coerceAtLeast(1)} minutes of ${session.tag} focus" +
                            if (session.taskTitle.isNotBlank()) " on \"${session.taskTitle}\"." else "."
                    } else {
                        "Break time is over. Ready to dive back into deep focus?"
                    },
                    style = MaterialTheme.typography.bodyMedium
                )

                if (wasFocus && askRating) {
                    Text(
                        text = "How focused were you?",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.testTag("focus_rating_row")
                    ) {
                        (1..5).forEach { value ->
                            IconButton(
                                onClick = { rating = if (rating == value) 0 else value },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = if (value <= rating) Icons.Default.Star else Icons.Default.StarBorder,
                                    contentDescription = "$value stars",
                                    tint = if (value <= rating) Color(0xFFFFB300) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    }
                }

                if (taskReachedEstimate && activeTask != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { markTaskDone = !markTaskDone }
                    ) {
                        Checkbox(checked = markTaskDone, onCheckedChange = { markTaskDone = it })
                        Text(
                            text = "Mark \"${activeTask.title}\" as done",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Text(
                    text = "Saved on this device. Your stats and streak are updated.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onFinish(rating, !nextAlreadyRunning, markTaskDone) },
                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = readableOn(accentColor)),
                modifier = Modifier.testTag("completion_dialog_ok_button")
            ) {
                Text(if (nextAlreadyRunning) "Continue" else "Start ${nextPhase.shortLabel.lowercase()}")
            }
        },
        dismissButton = {
            if (!nextAlreadyRunning) {
                TextButton(onClick = { onFinish(rating, false, markTaskDone) }) {
                    Text("Later")
                }
            }
        }
    )
}
