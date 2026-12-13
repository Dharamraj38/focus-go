package com.example.ui.components

import com.example.ui.theme.soft
import com.example.ui.theme.BlockShape
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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

@Composable
fun SummaryStatsSection(
    analytics: FocusAnalyticsSummary,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Today Goal Card with Circular Indicator
        Card(
            shape = BlockShape,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.soft.mint
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("today_goal_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Today",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${analytics.currentGoalValue}",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val unitLabel = if (analytics.goalType == com.example.data.model.DailyGoalType.MINUTES) "min" else "sessions"
                        Text(
                            text = " / ${analytics.targetGoalValue} $unitLabel",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp, start = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (analytics.goalType == com.example.data.model.DailyGoalType.MINUTES) if (analytics.todaySessionsCount == 1) "1 session completed" else "${analytics.todaySessionsCount} sessions completed" else "${analytics.todayFocusMinutes} min logged today",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Animated Circular Goal Progress
                val animatedProgress by animateFloatAsState(
                    targetValue = analytics.todayGoalProgress,
                    animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
                    label = "goal_progress"
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(68.dp)
                ) {
                    CircularProgressIndicator(
                        progress = { 1f },
                        modifier = Modifier.size(68.dp),
                        color = MaterialTheme.soft.inner,
                        trackColor = Color.Transparent,
                        strokeWidth = 7.dp,
                        strokeCap = StrokeCap.Round,
                    )
                    CircularProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier.size(68.dp),
                        color = MaterialTheme.soft.mintStrong,
                        trackColor = Color.Transparent,
                        strokeWidth = 7.dp,
                        strokeCap = StrokeCap.Round,
                    )
                    Text(
                        text = "${(analytics.todayGoalProgress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // 3 Key Badges Row (Streak, Total Hours, Completion Rate)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Streak Card
            MetricBadge(
                icon = Icons.Default.LocalFireDepartment,
                blockColor = MaterialTheme.soft.butter,
                title = "Streak",
                value = "${analytics.currentStreakDays} days",
                subtitle = "Best: ${analytics.bestStreakDays}d",
                modifier = Modifier.weight(1f),
                testTag = "metric_streak"
            )

            // Total Focus Time Card
            val totalHours = (analytics.totalFocusMinutes / 60.0)
            val formattedHours = String.format(java.util.Locale.getDefault(), "%.1fh", totalHours)
            MetricBadge(
                icon = Icons.Default.Timer,
                blockColor = MaterialTheme.soft.sky,
                title = "Total Focus",
                value = formattedHours,
                subtitle = "${analytics.totalSessionsCount} sessions",
                modifier = Modifier.weight(1f),
                testTag = "metric_total_time"
            )

            // Completion Rate Card
            MetricBadge(
                icon = Icons.Default.CheckCircle,
                blockColor = MaterialTheme.soft.lilac,
                title = "Completion",
                value = "${analytics.completionRatePercent}%",
                subtitle = "Success rate",
                modifier = Modifier.weight(1f),
                testTag = "metric_completion"
            )
        }
    }
}

@Composable
private fun MetricBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    blockColor: Color,
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    testTag: String
) {
    Surface(
        shape = BlockShape,
        color = blockColor,
        modifier = modifier.testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(MaterialTheme.soft.inner, shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            FitText(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            FitText(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            FitText(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
