package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.PomodoroConfig
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.InnerShape
import com.example.ui.theme.activeTint
import com.example.ui.theme.readableOn
import com.example.ui.theme.soft
import kotlin.math.roundToInt

data class DurationPreset(
    val name: String,
    val focusMin: Int,
    val shortBreakMin: Int,
    val longBreakMin: Int,
    val rounds: Int
)

val PRESET_OPTIONS = listOf(
    DurationPreset("Classic 25/5", 25, 5, 15, 4),
    DurationPreset("Deep Work 50/10", 50, 10, 20, 4),
    DurationPreset("Sprint 15/3", 15, 3, 10, 4),
    DurationPreset("Extended 90/20", 90, 20, 30, 3)
)

@Composable
fun DurationStepperCard(
    title: String,
    subtitle: String,
    valueMinutes: Int,
    range: IntRange,
    step: Int = 1,
    accentColor: Color,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String,
    unit: String = "min"
) {
    // A row of a panel, not a panel: the durations belong together.
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_card")
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Value Display & Stepper Buttons
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = {
                            val next = (valueMinutes - step).coerceAtLeast(range.first)
                            onValueChange(next)
                        },
                        enabled = valueMinutes > range.first,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("${testTagPrefix}_minus")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = "Decrease",
                            tint = if (valueMinutes > range.first) accentColor else MaterialTheme.colorScheme.outlineVariant
                        )
                    }

                    Surface(
                        shape = InnerShape,
                        color = MaterialTheme.soft.inner
                    ) {
                        Text(
                            text = "$valueMinutes $unit",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .padding(horizontal = 8.dp, vertical = 8.dp)
                                .testTag("${testTagPrefix}_value")
                        )
                    }

                    IconButton(
                        onClick = {
                            val next = (valueMinutes + step).coerceAtMost(range.last)
                            onValueChange(next)
                        },
                        enabled = valueMinutes < range.last,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("${testTagPrefix}_plus")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Increase",
                            tint = if (valueMinutes < range.last) accentColor else MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Slider
            Slider(
                value = valueMinutes.toFloat(),
                // Snapped here instead of with `steps`, which draws a dot for every minute.
                onValueChange = {
                    val next = (range.first + ((it - range.first) / step).roundToInt() * step).coerceIn(range)
                    if (next != valueMinutes) onValueChange(next)
                },
                valueRange = range.first.toFloat()..range.last.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = accentColor,
                    activeTrackColor = accentColor,
                    inactiveTrackColor = MaterialTheme.soft.inner
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_slider")
            )
        }
    }
}

@Composable
fun PresetsRow(
    currentConfig: PomodoroConfig,
    onSelectPreset: (DurationPreset) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PRESET_OPTIONS.forEach { preset ->
                val isSelected = currentConfig.focusDurationMinutes == preset.focusMin &&
                        currentConfig.shortBreakMinutes == preset.shortBreakMin &&
                        currentConfig.longBreakMinutes == preset.longBreakMin

                GlassPanel(
                    shape = InnerShape,
                    tint = if (isSelected) MaterialTheme.activeTint else Color.Transparent,
                    onClick = { onSelectPreset(preset) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("preset_${preset.name.lowercase().replace(" ", "_").replace("/", "_")}")
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        FitText(
                            text = preset.name.substringBefore(" "),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        FitText(
                            text = "${preset.focusMin}/${preset.shortBreakMin}m",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DailyGoalSettingsCard(
    config: PomodoroConfig,
    onUpdateConfig: (PomodoroConfig) -> Unit,
    accentColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.secondary,
    modifier: Modifier = Modifier
) {
    val currentType = try {
        com.example.data.model.DailyGoalType.valueOf(config.dailyGoalType)
    } catch (e: Exception) {
        com.example.data.model.DailyGoalType.MINUTES
    }

    GlassPanel(
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Daily Focus Goal",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (currentType == com.example.data.model.DailyGoalType.MINUTES) "Target: ${config.dailyGoalMinutes} focus min/day" else "Target: ${config.dailyGoalSessions} focus sessions/day",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = InnerShape,
                    color = MaterialTheme.soft.inner
                ) {
                    Text(
                        text = if (currentType == com.example.data.model.DailyGoalType.MINUTES) "${config.dailyGoalMinutes} min" else "${config.dailyGoalSessions} sess",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                    )
                }
            }

            // Segmented goal type selector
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
                    com.example.data.model.DailyGoalType.entries.forEach { type ->
                        val isSelected = currentType == type
                        Surface(
                            shape = InnerShape,
                            color = if (isSelected) accentColor else androidx.compose.ui.graphics.Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .clip(InnerShape)
                                .clickable { onUpdateConfig(config.copy(dailyGoalType = type.name)) }
                        ) {
                            Text(
                                text = type.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) readableOn(accentColor) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 8.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Stepper and Slider
            if (currentType == com.example.data.model.DailyGoalType.MINUTES) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(30, 60, 90, 120, 180, 240).forEach { min ->
                        val isSelected = config.dailyGoalMinutes == min
                        Surface(
                            shape = InnerShape,
                            color = if (isSelected) accentColor.copy(alpha = 0.15f) else MaterialTheme.soft.inner,
                            border = if (isSelected) androidx.compose.foundation.BorderStroke(1.dp, accentColor) else null,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onUpdateConfig(config.copy(dailyGoalMinutes = min)) }
                        ) {
                            FitText(
                                text = "${min}m",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                ),
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                            )
                        }
                    }
                }

                Slider(
                    value = config.dailyGoalMinutes.toFloat(),
                    onValueChange = {
                        val next = (it / 15f).roundToInt() * 15
                        if (next != config.dailyGoalMinutes) onUpdateConfig(config.copy(dailyGoalMinutes = next))
                    },
                    valueRange = 15f..480f,
                    colors = SliderDefaults.colors(
                        thumbColor = accentColor,
                        activeTrackColor = accentColor,
                        inactiveTrackColor = MaterialTheme.soft.inner
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("stepper_daily_goal_slider")
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(2, 4, 6, 8, 10, 12).forEach { sess ->
                        val isSelected = config.dailyGoalSessions == sess
                        Surface(
                            shape = InnerShape,
                            color = if (isSelected) accentColor.copy(alpha = 0.15f) else MaterialTheme.soft.inner,
                            border = if (isSelected) androidx.compose.foundation.BorderStroke(1.dp, accentColor) else null,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onUpdateConfig(config.copy(dailyGoalSessions = sess)) }
                        ) {
                            Text(
                                text = "$sess",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(vertical = 8.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }

                Slider(
                    value = config.dailyGoalSessions.toFloat(),
                    onValueChange = {
                        val next = it.roundToInt()
                        if (next != config.dailyGoalSessions) onUpdateConfig(config.copy(dailyGoalSessions = next))
                    },
                    valueRange = 1f..20f,
                    colors = SliderDefaults.colors(
                        thumbColor = accentColor,
                        activeTrackColor = accentColor,
                        inactiveTrackColor = MaterialTheme.soft.inner
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("stepper_daily_sessions_slider")
                )
            }
        }
    }
}

