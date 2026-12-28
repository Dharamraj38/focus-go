package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.analytics.FocusAnalyticsSummary
import com.example.data.model.DailyGoalType
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.Space
import com.example.ui.theme.soft
import java.util.Locale

@Composable
fun SummaryStatsSection(
    analytics: FocusAnalyticsSummary,
    modifier: Modifier = Modifier
) {
    val byMinutes = analytics.goalType == DailyGoalType.MINUTES
    val soft = MaterialTheme.soft
    val animatedProgress by animateFloatAsState(
        targetValue = analytics.todayGoalProgress,
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "goal_progress"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        // The answer to "how much today?" is the largest thing on the screen, without a box around it.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = Space.x2)
                .testTag("today_goal_card")
        ) {
            Row {
                Text(
                    text = "${analytics.currentGoalValue}",
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.alignByBaseline()
                )
                Spacer(modifier = Modifier.width(Space.x1))
                FitText(
                    text = "of ${analytics.targetGoalValue} ${if (byMinutes) "min" else "sessions"} today",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.alignByBaseline()
                )
            }
            Spacer(modifier = Modifier.height(Space.x1))
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier.fillMaxWidth().height(Space.half),
                color = soft.accent,
                trackColor = soft.inner,
                strokeCap = StrokeCap.Round,
                gapSize = (-4).dp,
                drawStopIndicator = {}
            )
            Spacer(modifier = Modifier.height(Space.x1))
            val logged = when {
                !byMinutes -> "${analytics.todayFocusMinutes} min logged"
                analytics.todaySessionsCount == 1 -> "1 session"
                else -> "${analytics.todaySessionsCount} sessions"
            }
            Text(
                text = "$logged, ${(analytics.todayGoalProgress * 100).toInt()}% of your goal",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // All-time figures: equal in rank, so they share one pane
        GlassPanel(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(Space.x2),
                horizontalArrangement = Arrangement.spacedBy(Space.x2)
            ) {
                Metric(
                    title = "Streak",
                    value = if (analytics.currentStreakDays == 1) "1 day" else "${analytics.currentStreakDays} days",
                    subtitle = "best ${analytics.bestStreakDays}",
                    modifier = Modifier.weight(1f).testTag("metric_streak")
                )
                Metric(
                    title = "Total",
                    value = String.format(Locale.getDefault(), "%.1f h", analytics.totalFocusMinutes / 60.0),
                    subtitle = "${analytics.totalSessionsCount} sessions",
                    modifier = Modifier.weight(1f).testTag("metric_total_time")
                )
                Metric(
                    title = "Finished",
                    value = "${analytics.completionRatePercent}%",
                    subtitle = "of sessions",
                    modifier = Modifier.weight(1f).testTag("metric_completion")
                )
            }
        }
    }
}

@Composable
private fun Metric(title: String, value: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        FitText(text = title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(Space.half))
        FitText(text = value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
        FitText(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
