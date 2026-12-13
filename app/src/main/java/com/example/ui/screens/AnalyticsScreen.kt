package com.example.ui.screens

import com.example.ui.theme.soft
import com.example.ui.theme.BlockShape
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.FocusSession
import com.example.ui.components.AchievementsCard
import com.example.ui.components.FocusHeatmapCard
import com.example.ui.components.InsightsCard
import com.example.ui.components.PrivacyBadge
import com.example.ui.components.SessionHistoryItem
import com.example.ui.components.SummaryStatsSection
import com.example.ui.components.TagDistributionChart
import com.example.ui.components.TimeOfDayChart
import com.example.ui.components.WeeklyBarChart
import com.example.ui.viewmodel.PomodoroUiState

@Composable
fun AnalyticsScreen(
    state: PomodoroUiState,
    onDeleteSession: (FocusSession) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilterTag by remember { mutableStateOf<String?>(null) }
    var visibleCount by remember { mutableIntStateOf(PAGE_SIZE) }
    val primaryColor = MaterialTheme.colorScheme.primary

    val filteredSessions = if (selectedFilterTag == null) {
        state.allSessions
    } else {
        state.allSessions.filter { it.tag == selectedFilterTag }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header
        Column {
            Text(
                text = "Your focus",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "How much, when and on what",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Summary KPI Metrics (Today Goal + Streak + Total Focus + Completion)
        SummaryStatsSection(
            analytics = state.analytics
        )

        // 7-Day Interactive Activity Bar Chart
        WeeklyBarChart(
            dailyBars = state.analytics.past7Days,
            dailyAverageMinutes = state.analytics.dailyAverageWeeklyMinutes,
            dailyGoalMinutes = state.config.dailyGoalMinutes
        )

        // Category / Tag Distribution Donut & Progress
        TagDistributionChart(
            tagStats = state.analytics.tagBreakdown
        )

        // Time of Day Breakdown
        TimeOfDayChart(
            stats = state.analytics.timeOfDayBreakdown
        )

        // 16-week focus calendar
        FocusHeatmapCard(
            weeks = state.analytics.heatmapWeeks,
            maxMinutes = state.analytics.heatmapMaxMinutes
        )

        // Patterns & trends
        InsightsCard(insights = state.analytics.insights)

        // Milestones
        AchievementsCard(achievements = state.analytics.achievements)

        // Session History Header & Filter
        Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Session History",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${filteredSessions.size} logged sessions",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (selectedFilterTag != null) {
                    TextButton(
                        onClick = { selectedFilterTag = null },
                        modifier = Modifier.testTag("clear_filter_button")
                    ) {
                        Text("Show All", color = primaryColor)
                    }
                }
            }

            // Tag Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (selectedFilterTag == null) MaterialTheme.soft.ink else MaterialTheme.soft.neutral,
                    modifier = Modifier.testTag("filter_all")
                ) {
                    TextButton(
                        onClick = {
                            selectedFilterTag = null
                            visibleCount = PAGE_SIZE
                        },
                        modifier = Modifier.padding(horizontal = 4.dp)
                    ) {
                        Text(
                            text = "All Tags",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selectedFilterTag == null) FontWeight.Bold else FontWeight.Normal,
                            color = if (selectedFilterTag == null) MaterialTheme.soft.onInk else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                state.tags.forEach { tag ->
                    val isSelected = selectedFilterTag == tag.name
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isSelected) MaterialTheme.soft.ink else MaterialTheme.soft.neutral,
                        modifier = Modifier.testTag("filter_tag_${tag.name.lowercase().replace(" ", "_")}")
                    ) {
                        TextButton(
                            onClick = {
                                selectedFilterTag = tag.name
                                visibleCount = PAGE_SIZE
                            },
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            Text(
                                text = tag.name,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) MaterialTheme.soft.onInk else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Session List Items
            if (filteredSessions.isEmpty()) {
                Surface(
                    shape = BlockShape,
                    color = MaterialTheme.soft.neutral,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (selectedFilterTag == null) "No focus sessions recorded yet. Start your first session!" else "No sessions found for tag '$selectedFilterTag'",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Render a page at a time: long histories stay smooth.
                    filteredSessions.take(visibleCount).forEach { session ->
                        SessionHistoryItem(
                            session = session,
                            knownTags = state.tags,
                            onDelete = { onDeleteSession(session) }
                        )
                    }
                    if (filteredSessions.size > visibleCount) {
                        TextButton(
                            onClick = { visibleCount += PAGE_SIZE },
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .testTag("show_more_sessions")
                        ) {
                            Text(
                                "Show more (${filteredSessions.size - visibleCount} older)",
                                color = primaryColor
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Privacy Footer
        PrivacyBadge()
    }
}

private const val PAGE_SIZE = 30
