package com.example.ui.screens

import com.example.ui.theme.soft
import com.example.ui.theme.BlockShape
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.FocusTag
import com.example.data.model.FocusTask
import com.example.data.model.PomodoroConfig
import com.example.data.model.remainingPomodoros
import com.example.ui.components.PomodoroProgressDots
import com.example.ui.viewmodel.PomodoroUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TasksScreen(
    state: PomodoroUiState,
    onAddTask: (title: String, estimate: Int, tag: String) -> Unit,
    onUpdateTask: (FocusTask) -> Unit,
    onToggleDone: (FocusTask, Boolean) -> Unit,
    onDeleteTask: (FocusTask) -> Unit,
    onFocusOnTask: (FocusTask) -> Unit,
    onClearCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var taskToEdit by remember { mutableStateOf<FocusTask?>(null) }
    var showCompleted by remember { mutableStateOf(false) }

    val openTasks = state.tasks.filter { !it.isDone }
    val doneTasks = state.tasks.filter { it.isDone }
    val primaryColor = MaterialTheme.colorScheme.primary

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Tasks",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Plan your day in pomodoros",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = { showAddDialog = true },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.soft.ink, contentColor = MaterialTheme.soft.onInk),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                modifier = Modifier.testTag("add_task_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add task")
            }
        }

        if (openTasks.isNotEmpty()) {
            PlanSummaryCard(openTasks = openTasks, config = state.config)
        }

        if (state.tasks.isEmpty()) {
            EmptyTasksCard(onAdd = { showAddDialog = true })
        }

        openTasks.forEach { task ->
            TaskRow(
                task = task,
                tagColor = tagColor(task.tag, state.tags, primaryColor),
                isActive = task.id == state.activeTaskId,
                onToggleDone = { onToggleDone(task, it) },
                onFocus = { onFocusOnTask(task) },
                onEdit = { taskToEdit = task },
                onDelete = { onDeleteTask(task) }
            )
        }

        if (doneTasks.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { showCompleted = !showCompleted }, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = if (showCompleted) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Completed (${doneTasks.size})",
                        modifier = Modifier.weight(1f),
                        fontWeight = FontWeight.SemiBold
                    )
                }
                TextButton(onClick = onClearCompleted, modifier = Modifier.testTag("clear_completed_tasks")) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Clear")
                }
            }
            if (showCompleted) {
                doneTasks.forEach { task ->
                    TaskRow(
                        task = task,
                        tagColor = tagColor(task.tag, state.tags, primaryColor),
                        isActive = false,
                        onToggleDone = { onToggleDone(task, it) },
                        onFocus = { onFocusOnTask(task) },
                        onEdit = { taskToEdit = task },
                        onDelete = { onDeleteTask(task) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }

    if (showAddDialog) {
        TaskEditorDialog(
            initial = null,
            tags = state.tags,
            defaultTag = state.selectedTag,
            onSave = { title, estimate, tag ->
                onAddTask(title, estimate, tag)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }

    taskToEdit?.let { editing ->
        TaskEditorDialog(
            initial = editing,
            tags = state.tags,
            defaultTag = editing.tag,
            onSave = { title, estimate, tag ->
                onUpdateTask(editing.copy(title = title, estimatedPomodoros = estimate, tag = tag))
                taskToEdit = null
            },
            onDismiss = { taskToEdit = null }
        )
    }
}

private fun tagColor(tagName: String, tags: List<FocusTag>, fallback: Color): Color =
    tags.firstOrNull { it.name == tagName }?.let { Color(it.colorHex) } ?: fallback

@Composable
private fun PlanSummaryCard(openTasks: List<FocusTask>, config: PomodoroConfig) {
    val remaining = openTasks.sumOf { it.remainingPomodoros }
    val minutesNeeded = estimateMinutes(remaining, config)
    val finishAt = SimpleDateFormat("h:mm a", Locale.getDefault())
        .format(Date(System.currentTimeMillis() + minutesNeeded * 60_000L))

    Card(
        shape = BlockShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.soft.lilac),
        modifier = Modifier.fillMaxWidth().testTag("plan_summary_card")
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(MaterialTheme.soft.inner, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${openTasks.size} open · $remaining pomodoros left",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (remaining > 0) {
                        "About ${formatDuration(minutesNeeded)} incl. breaks · done around $finishAt"
                    } else {
                        "All estimates reached. Mark tasks done or add more."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Focus time plus the breaks between pomodoros (long break every N sessions). */
private fun estimateMinutes(pomodoros: Int, config: PomodoroConfig): Int {
    if (pomodoros <= 0) return 0
    var total = pomodoros * config.focusDurationMinutes
    for (i in 1 until pomodoros) {
        total += if (i % config.longBreakInterval.coerceAtLeast(1) == 0) config.longBreakMinutes else config.shortBreakMinutes
    }
    return total
}

private fun formatDuration(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h == 0 -> "${m}m"
        m == 0 -> "${h}h"
        else -> "${h}h ${m}m"
    }
}

@Composable
private fun EmptyTasksCard(onAdd: () -> Unit) {
    Surface(
        shape = BlockShape,
        color = MaterialTheme.soft.neutral,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.CheckBox,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp)
            )
            Text("No tasks yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                text = "Break your work into tasks and estimate how many pomodoros each needs. " +
                    "Pick one on the timer and its count goes up as you finish sessions.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(onClick = onAdd) { Text("Add your first task") }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskRow(
    task: FocusTask,
    tagColor: Color,
    isActive: Boolean,
    onToggleDone: (Boolean) -> Unit,
    onFocus: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    Surface(
        shape = BlockShape,
        color = if (isActive) MaterialTheme.soft.hero else MaterialTheme.soft.neutral,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("task_row_${task.id}")
    ) {
        Row(
            modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = task.isDone,
                onCheckedChange = onToggleDone,
                colors = CheckboxDefaults.colors(checkedColor = tagColor)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (task.isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (task.isDone) TextDecoration.LineThrough else null,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PomodoroProgressDots(
                        completed = task.completedPomodoros,
                        estimated = task.estimatedPomodoros,
                        color = tagColor,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    if (task.tag.isNotBlank()) {
                        Text(
                            text = task.tag,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (isActive) {
                        Text(
                            text = "In focus now",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            if (!task.isDone) {
                FilledTonalIconButton(
                    colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = MaterialTheme.soft.inner, contentColor = MaterialTheme.colorScheme.onSurface),
                    onClick = onFocus,
                    modifier = Modifier.size(38.dp).testTag("focus_task_${task.id}")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = "Focus on this task", modifier = Modifier.size(20.dp))
                }
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "More options")
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Edit") },
                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            onEdit()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete") },
                        leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TaskEditorDialog(
    initial: FocusTask?,
    tags: List<FocusTag>,
    defaultTag: String,
    onSave: (title: String, estimate: Int, tag: String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var estimate by remember { mutableIntStateOf(initial?.estimatedPomodoros ?: 1) }
    var tag by remember { mutableStateOf(initial?.tag ?: defaultTag) }
    val canSave = title.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New task" else "Edit task") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(120) },
                    label = { Text("Task") },
                    placeholder = { Text("e.g. Draft project proposal") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("task_title_input")
                )

                Text("Estimated pomodoros", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FilledTonalIconButton(onClick = { estimate = (estimate - 1).coerceAtLeast(1) }) {
                        Icon(Icons.Default.Remove, contentDescription = "Fewer")
                    }
                    Text(
                        text = "$estimate",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("task_estimate_value")
                    )
                    FilledTonalIconButton(onClick = { estimate = (estimate + 1).coerceAtMost(20) }) {
                        Icon(Icons.Default.Add, contentDescription = "More")
                    }
                }

                Text("Category", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = tag.isBlank(),
                        onClick = { tag = "" },
                        label = { Text("None") }
                    )
                    tags.forEach { option ->
                        FilterChip(
                            selected = tag == option.name,
                            onClick = { tag = option.name },
                            label = { Text(option.name) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .background(Color(option.colorHex), CircleShape)
                                )
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title.trim(), estimate, tag) },
                enabled = canSave,
                modifier = Modifier.testTag("save_task_button")
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
