package com.example.ui.components

import com.example.ui.theme.soft
import com.example.ui.theme.BlockShape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timelapse
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.analytics.Achievement
import com.example.analytics.FocusInsights
import com.example.analytics.HeatmapDay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

// ---------------------------------------------------------------------------------------
// Focus calendar heatmap
// ---------------------------------------------------------------------------------------

@Composable
fun FocusHeatmapCard(
    weeks: List<List<HeatmapDay>>,
    maxMinutes: Int,
    modifier: Modifier = Modifier
) {
    val accent = MaterialTheme.soft.accent
    val empty = MaterialTheme.soft.inner
    val todayOutline = MaterialTheme.colorScheme.onSurface
    var selected by remember { mutableStateOf<HeatmapDay?>(null) }
    val dateFormat = remember { SimpleDateFormat("EEE, MMM d", Locale.getDefault()) }
    val dayLetterFormat = remember { SimpleDateFormat("EEE", Locale.getDefault()) }
    val dayLabelSize = with(LocalDensity.current) { 9.dp.toSp() }
    val activeDays = weeks.flatten().count { it.minutes > 0 }

    Card(
        shape = BlockShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.soft.neutral),
        modifier = modifier
            .fillMaxWidth()
            .testTag("focus_heatmap_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CardHeader(
                icon = Icons.Default.DateRange,
                title = "Focus Calendar",
                subtitle = "$activeDays active days in the last ${weeks.size} weeks"
            )

            Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                // Day-of-week labels from the first column
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    weeks.firstOrNull()?.forEach { day ->
                        Box(modifier = Modifier.size(14.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = dayLetterFormat.format(Date(day.dayStartMs)).take(1),
                                // Sized to the calendar squares, which do not grow with the text size.
                                fontSize = dayLabelSize,
                                lineHeight = dayLabelSize,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Visible,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(4.dp))
                weeks.forEach { week ->
                    Column(
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.padding(end = 3.dp)
                    ) {
                        week.forEach { day ->
                            val intensity = if (maxMinutes > 0) day.minutes.toFloat() / maxMinutes else 0f
                            val color = when {
                                day.isFuture -> Color.Transparent
                                day.minutes == 0 -> empty
                                else -> accent.copy(alpha = 0.25f + 0.75f * intensity.coerceIn(0f, 1f))
                            }
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(color)
                                    .then(
                                        if (day.isToday) {
                                            Modifier.border(1.5.dp, todayOutline, RoundedCornerShape(5.dp))
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clickable(enabled = !day.isFuture) { selected = day }
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selected?.let { "${dateFormat.format(Date(it.dayStartMs))}: ${it.minutes} min" }
                        ?: "Tap a day to see its focus time",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Text("Less", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.width(4.dp))
                listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { level ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 1.dp)
                            .size(10.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (level == 0f) empty else accent.copy(alpha = 0.25f + 0.75f * level))
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text("More", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// ---------------------------------------------------------------------------------------
// Insights
// ---------------------------------------------------------------------------------------

@Composable
fun InsightsCard(
    insights: FocusInsights,
    modifier: Modifier = Modifier
) {
    Card(
        shape = BlockShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.soft.lilac),
        modifier = modifier
            .fillMaxWidth()
            .testTag("insights_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CardHeader(
                icon = Icons.Default.Insights,
                title = "Insights",
                subtitle = "Patterns found in your focus history"
            )

            val wow = insights.weekOverWeekPercent
            InsightRow(
                icon = Icons.Default.Whatshot,
                label = "This week",
                value = "${insights.thisWeekMinutes} min" + when {
                    wow == null -> ""
                    wow >= 0 -> "  (+$wow% vs last week)"
                    else -> "  ($wow% vs last week)"
                }
            )
            InsightRow(
                icon = Icons.Default.Today,
                label = "Most productive day",
                value = insights.bestWeekdayName?.let { "$it · ${insights.bestWeekdaySharePercent}% of focus" } ?: "Not enough data yet"
            )
            InsightRow(
                icon = Icons.Default.Schedule,
                label = "Peak focus hour",
                value = insights.peakHourLabel ?: "Not enough data yet"
            )
            InsightRow(
                icon = Icons.Default.Timelapse,
                label = "Average / longest session",
                value = "${insights.averageSessionMinutes} min / ${insights.longestSessionMinutes} min"
            )
            InsightRow(
                icon = Icons.Default.Star,
                label = "Focus quality",
                value = if (insights.ratedSessionsCount > 0) {
                    String.format(Locale.getDefault(), "%.1f / 5 from %d rated sessions", insights.averageRating, insights.ratedSessionsCount)
                } else {
                    "Rate sessions when they finish to see this"
                }
            )
            if (insights.partialSessionsCount > 0) {
                Text(
                    text = "${insights.partialSessionsCount} sessions were stopped early. Their minutes still count toward your totals.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun InsightRow(icon: ImageVector, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(MaterialTheme.soft.inner, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

// ---------------------------------------------------------------------------------------
// Achievements
// ---------------------------------------------------------------------------------------

@Composable
fun AchievementsCard(
    achievements: List<Achievement>,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val unlocked = achievements.count { it.unlocked }
    // Unlocked first, then the ones closest to completion.
    val ordered = achievements.sortedWith(compareByDescending<Achievement> { it.unlocked }.thenByDescending { it.progress })
    val visible = if (expanded) ordered else ordered.take(4)

    Card(
        shape = BlockShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.soft.neutral),
        modifier = modifier
            .fillMaxWidth()
            .testTag("achievements_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CardHeader(
                icon = Icons.Default.EmojiEvents,
                title = "Achievements",
                subtitle = "$unlocked of ${achievements.size} unlocked"
            )
            visible.forEach { achievement ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(
                                if (achievement.unlocked) MaterialTheme.soft.butter else MaterialTheme.soft.inner,
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (achievement.unlocked) Icons.Default.EmojiEvents else Icons.Default.Lock,
                            contentDescription = null,
                            tint = if (achievement.unlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = achievement.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = achievement.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!achievement.unlocked) {
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { achievement.progress },
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.soft.inner,
                                strokeCap = StrokeCap.Round,
                                gapSize = (-4).dp,
                                drawStopIndicator = {},
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                            )
                        }
                    }
                    Text(
                        text = if (achievement.unlocked) "✓" else "${(achievement.progress * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (achievement.unlocked) MaterialTheme.soft.mintStrong else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (achievements.size > 4) {
                TextButton(onClick = { expanded = !expanded }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text(if (expanded) "Show less" else "Show all ${achievements.size}")
                }
            }
        }
    }
}

@Composable
private fun CardHeader(icon: ImageVector, title: String, subtitle: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(22.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
