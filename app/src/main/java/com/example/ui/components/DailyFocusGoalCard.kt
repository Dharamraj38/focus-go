package com.example.ui.components

import com.example.ui.theme.readableOn
import com.example.ui.theme.soft
import com.example.ui.theme.BlockShape
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.analytics.FocusAnalyticsSummary
import com.example.data.model.DailyGoalType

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

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            onClick = { showEditDialog = true },
            shape = BlockShape,
            color = soft.mint,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .testTag("daily_focus_goal_card")
        ) {
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                FitText(
                    text = "${analytics.currentGoalValue} of ${analytics.targetGoalValue} $unitLabel",
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (analytics.isGoalAchieved) "goal reached" else "today",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = "Adjust Goal",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                    color = soft.mintStrong,
                    trackColor = soft.inner,
                    strokeCap = StrokeCap.Round,
                    gapSize = (-8).dp,
                    drawStopIndicator = {}
                )
            }
        }

        Surface(
            shape = BlockShape,
            color = soft.butter,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            val streak = analytics.currentStreakDays
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                FitText(
                    text = if (streak == 1) "1 day" else "$streak days",
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = when {
                        streak == 0 -> "focus today to start a streak"
                        streak >= analytics.bestStreakDays -> "streak, your best"
                        else -> "streak, best is ${analytics.bestStreakDays}"
                    },
                    style = MaterialTheme.typography.bodyMedium,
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
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Choose your tracking metric and set a realistic target to build daily consistency.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Metric Toggle (Minutes vs Sessions)
                Surface(
                    shape = RoundedCornerShape(20.dp),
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
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) primaryColor else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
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
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MINUTE_PRESETS.take(4).forEach { min ->
                                val isSelected = targetMinutes == min
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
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
                                        modifier = Modifier.padding(vertical = 6.dp),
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
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SESSION_PRESETS.forEach { sess ->
                                val isSelected = targetSessions == sess
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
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
                                        modifier = Modifier.padding(vertical = 6.dp),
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
