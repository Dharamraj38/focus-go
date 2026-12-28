package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.analytics.FocusAnalyticsSummary
import com.example.data.model.DailyGoalType
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.InnerShape
import com.example.ui.theme.Space
import com.example.ui.theme.readableOn
import com.example.ui.theme.soft

val MINUTE_PRESETS = listOf(30, 60, 90, 120, 180, 240)
val SESSION_PRESETS = listOf(2, 4, 6, 8, 10)

@Composable
fun DailyFocusGoalCard(
    analytics: FocusAnalyticsSummary,
    onUpdateGoal: (DailyGoalType, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var showEditDialog by remember { mutableStateOf(false) }
    val animatedProgress by animateFloatAsState(
        targetValue = analytics.todayGoalProgress,
        animationSpec = tween(600),
        label = "goal_progress"
    )

    val unitLabel = if (analytics.goalType == DailyGoalType.MINUTES) "min" else "sessions"
    val soft = MaterialTheme.soft

    GlassPanel(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max)) {
            Column(
                modifier = Modifier
                    .weight(1.3f)
                    .fillMaxHeight()
                    .clickable(onClickLabel = "Adjust goal") { showEditDialog = true }
                    .testTag("daily_focus_goal_card")
                    .padding(horizontal = Space.x2, vertical = 12.dp)
            ) {
                StatNumber("${analytics.currentGoalValue}", "of ${analytics.targetGoalValue} $unitLabel")
                Text(
                    text = if (analytics.isGoalAchieved) "goal reached" else "today",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(Space.x1).weight(1f))
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(Space.half),
                    color = soft.accent,
                    trackColor = soft.inner,
                    strokeCap = StrokeCap.Round,
                    gapSize = (-4).dp,
                    drawStopIndicator = {}
                )
            }

            Box(
                modifier = Modifier
                    .padding(vertical = Space.x2)
                    .fillMaxHeight()
                    .width(1.dp)
                    .background(soft.inner)
            )

            val streak = analytics.currentStreakDays
            Column(modifier = Modifier.weight(1f).padding(horizontal = Space.x2, vertical = 12.dp)) {
                StatNumber("$streak", if (streak == 1) "day" else "days")
                Text(
                    text = when {
                        streak == 0 -> "focus today to start a streak"
                        streak >= analytics.bestStreakDays -> "streak, your best"
                        else -> "streak, best is ${analytics.bestStreakDays}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    // Edit Goal Dialog
    if (showEditDialog) {
        EditDailyGoalDialog(
            currentGoalType = analytics.goalType,
            currentMinutes = analytics.todayGoalMinutes,
            currentSessions = analytics.todayGoalSessions,
            onDismiss = { showEditDialog = false },
            onSave = { type, value ->
                onUpdateGoal(type, value)
                showEditDialog = false
            }
        )
    }
}

/** The number leads, its unit follows quietly. */
@Composable
private fun StatNumber(value: String, unit: String) {
    Row {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.alignByBaseline()
        )
        Spacer(modifier = Modifier.width(Space.half))
        FitText(
            text = unit,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.alignByBaseline()
        )
    }
}

@Composable
fun EditDailyGoalDialog(
    currentGoalType: DailyGoalType,
    currentMinutes: Int,
    currentSessions: Int,
    onDismiss: () -> Unit,
    onSave: (DailyGoalType, Int) -> Unit
) {
    var selectedType by remember { mutableStateOf(currentGoalType) }
    var targetMinutes by remember { mutableIntStateOf(currentMinutes) }
    var targetSessions by remember { mutableIntStateOf(currentSessions) }

    val primaryColor = MaterialTheme.colorScheme.primary

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Flag,
                    contentDescription = null,
                    tint = primaryColor
                )
                Text("Set Daily Focus Goal")
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Choose your tracking metric and set a realistic target to build daily consistency.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Metric Toggle (Minutes vs Sessions)
                Surface(
                    shape = InnerShape,
                    color = MaterialTheme.soft.inner,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        DailyGoalType.entries.forEach { type ->
                            val isSelected = selectedType == type
                            Surface(
                                shape = InnerShape,
                                color = if (isSelected) primaryColor else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(InnerShape)
                                    .clickable { selectedType = type }
                                    .testTag("goal_type_${type.name.lowercase()}")
                            ) {
                                Text(
                                    text = type.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) readableOn(primaryColor) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }
                }

                // Value Stepper & Presets
                if (selectedType == DailyGoalType.MINUTES) {
                    // Minutes Controls
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Target Minutes",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IconButton(
                                    onClick = { targetMinutes = (targetMinutes - 15).coerceAtLeast(15) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "Decrease")
                                }
                                Text(
                                    text = "$targetMinutes min",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryColor,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                                IconButton(
                                    onClick = { targetMinutes = (targetMinutes + 15).coerceAtMost(600) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Increase")
                                }
                            }
                        }

                        // Presets
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MINUTE_PRESETS.take(4).forEach { min ->
                                val isSelected = targetMinutes == min
                                Surface(
                                    shape = InnerShape,
                                    color = if (isSelected) primaryColor.copy(alpha = 0.15f) else MaterialTheme.soft.inner,
                                    border = if (isSelected) BorderStroke(1.dp, primaryColor) else null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { targetMinutes = min }
                                ) {
                                    Text(
                                        text = "${min}m",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) primaryColor else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Sessions Controls
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Target Sessions",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IconButton(
                                    onClick = { targetSessions = (targetSessions - 1).coerceAtLeast(1) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "Decrease")
                                }
                                Text(
                                    text = "$targetSessions sessions",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryColor,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                                IconButton(
                                    onClick = { targetSessions = (targetSessions + 1).coerceAtMost(30) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Increase")
                                }
                            }
                        }

                        // Presets
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SESSION_PRESETS.forEach { sess ->
                                val isSelected = targetSessions == sess
                                Surface(
                                    shape = InnerShape,
                                    color = if (isSelected) primaryColor.copy(alpha = 0.15f) else MaterialTheme.soft.inner,
                                    border = if (isSelected) BorderStroke(1.dp, primaryColor) else null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { targetSessions = sess }
                                ) {
                                    Text(
                                        text = "$sess",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) primaryColor else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = if (selectedType == DailyGoalType.MINUTES) targetMinutes else targetSessions
                    onSave(selectedType, value)
                },
                modifier = Modifier.testTag("save_daily_goal_button")
            ) {
                Text("Save Goal")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
