package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DailyGoalType
import com.example.data.model.FocusSession
import com.example.data.model.FocusTask
import com.example.data.model.SessionType
import com.example.ui.components.AmbientActions
import com.example.ui.components.AmbientSoundQuickBar
import com.example.ui.components.DailyFocusGoalCard
import com.example.ui.components.FitText
import com.example.ui.components.FocusTagChip
import com.example.ui.components.PomodoroProgressDots
import com.example.ui.components.PrivacyBadge
import com.example.ui.components.TimerHero
import androidx.compose.ui.zIndex
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.InnerShape
import com.example.ui.theme.PillShape
import com.example.ui.theme.Space
import com.example.ui.theme.glass
import com.example.ui.theme.readableOn
import com.example.ui.theme.soft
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
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues()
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
            .padding(contentPadding)
            .padding(top = Space.x1, bottom = Space.x2),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Above the hero, whose light would otherwise shine over the tabs
        PhaseTabs(state.currentPhase, onSwitchPhase, Modifier.zIndex(1f).padding(horizontal = Space.x2))

        Spacer(modifier = Modifier.height(Space.x1))

        // Slightly lower on short screens, so that Start stays visible without scrolling.
        val heroHeight = (LocalConfiguration.current.screenHeightDp * 0.38f).dp.coerceIn(232.dp, 328.dp)
        TimerHero(
            remainingSeconds = state.remainingSeconds,
            totalSeconds = state.totalPhaseDurationSeconds,
            currentPhase = state.currentPhase,
            timerStatus = state.timerStatus,
            completedCycles = state.completedCyclesInRound,
            targetCycles = state.config.longBreakInterval,
            height = heroHeight
        )

        Spacer(modifier = Modifier.height(Space.x2))

        // What you work on and the controls belong together, so they share one pane.
        GlassPanel(modifier = Modifier.padding(horizontal = Space.x2).fillMaxWidth(), shape = RoundedCornerShape(Space.x5)) {
            Column(modifier = Modifier.padding(Space.x2), verticalArrangement = Arrangement.spacedBy(Space.x2)) {
                val activeTask = state.activeTask
                if (state.currentPhase != SessionType.FOCUS) {
                    Text(
                        text = "Step away from the screen for a moment",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = Space.x1)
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Space.x1)
                ) {
                    SideButton(Icons.Default.Refresh, "Reset Timer", onResetTimer, Modifier.testTag("timer_reset_button"))
                    Button(
                        onClick = { if (isRunning) onPauseTimer() else onStartTimer() },
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(containerColor = soft.ink, contentColor = soft.onInk),
                        contentPadding = PaddingValues(horizontal = Space.x2),
                        modifier = Modifier
                            .weight(1f)
                            .height(Space.x8)
                            .testTag("timer_play_pause_button")
                    ) {
                        Icon(
                            imageVector = if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(Space.x3)
                        )
                        Spacer(modifier = Modifier.width(Space.x1))
                        FitText(
                            text = when {
                                isRunning -> "Pause"
                                state.timerStatus == TimerStatus.PAUSED -> "Resume"
                                else -> "Start"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = LocalContentColor.current
                        )
                    }
                    SideButton(Icons.Default.SkipNext, "Skip to Next Phase", onSkipPhase, Modifier.testTag("timer_skip_button"))
                }
            }
        }

        Spacer(modifier = Modifier.height(Space.x2))

        if (state.currentPhase == SessionType.FOCUS) {
            // Categories scroll from edge to edge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = Space.x2),
                horizontalArrangement = Arrangement.spacedBy(Space.x1),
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
            Spacer(modifier = Modifier.height(Space.x2))
        }

        Column(
            modifier = Modifier.padding(horizontal = Space.x2),
            verticalArrangement = Arrangement.spacedBy(Space.x1)
        ) {
            // Daily goal and streak
            DailyFocusGoalCard(
                analytics = state.analytics,
                onUpdateGoal = onUpdateDailyGoal
            )

            // Background Focus Soundscapes (mix of nature sounds)
            AmbientSoundQuickBar(
                mix = state.ambientMix,
                isPlaying = state.isAmbientPlaying,
                volume = state.ambientVolume,
                actions = ambientActions
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Space.x1)
            ) {
                QuickAction(Icons.Default.Add, "5 min", "Add 5 minutes", { onAddExtraMinutes(5) }, Modifier.weight(1f).testTag("add_5_minutes_button"))
                QuickAction(Icons.Default.Fullscreen, "Zen mode", "Zen mode", onEnterZenMode, Modifier.weight(1f).testTag("zen_mode_button"))
            }

            PrivacyBadge()
        }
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

/** One pane of glass with the current phase lying on it as a second, brighter one. */
@Composable
private fun PhaseTabs(current: SessionType, onSwitchPhase: (SessionType) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .glass(PillShape)
            .padding(Space.half)
            .testTag("phase_tabs"),
        horizontalArrangement = Arrangement.spacedBy(Space.half)
    ) {
        SessionType.entries.forEach { phase ->
            val isSelected = current == phase
            Box(
                modifier = Modifier
                    .weight(if (phase == SessionType.FOCUS) 0.8f else 1f)
                    .heightIn(min = Space.x6)
                    .then(if (isSelected) Modifier.glass(PillShape, raised = true) else Modifier.clip(PillShape))
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSwitchPhase(phase) })
                    .padding(horizontal = Space.x1)
                    .testTag("phase_tab_${phase.name.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                FitText(
                    text = phase.shortLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun SideButton(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = PillShape,
        color = MaterialTheme.soft.inner,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.size(Space.x8)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(imageVector = icon, contentDescription = label, modifier = Modifier.size(Space.x3))
        }
    }
}

@Composable
private fun QuickAction(icon: ImageVector, text: String, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .heightIn(min = Space.x7)
            .glass(PillShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Space.x2),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = if (label == text) null else label,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(Space.x3)
        )
        Spacer(modifier = Modifier.width(Space.x1))
        FitText(text = text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun TaskNoteField(note: String, onSetTaskNote: (String) -> Unit, onPickTask: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(Space.x3),
        color = MaterialTheme.soft.inner,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(end = Space.half),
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
            .clip(InnerShape)
            .clickable(onClickLabel = "Choose another task", onClick = onChange)
            .testTag("active_task_card"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(start = Space.x1)) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(Space.x1))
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
