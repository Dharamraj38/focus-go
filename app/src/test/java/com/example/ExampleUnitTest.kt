package com.example

import com.example.analytics.FocusAnalyticsCalculator
import com.example.data.model.DailyGoalType
import com.example.data.model.FocusSession
import com.example.data.model.FocusTag
import com.example.data.model.PomodoroConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun testAnalyticsMinutesGoalCalculation() {
        val now = System.currentTimeMillis()
        val sessions = listOf(
            FocusSession(
                id = 1,
                sessionType = "FOCUS",
                durationSeconds = 1500, // 25 min
                targetDurationSeconds = 1500,
                tag = "Coding",
                taskTitle = "Build room db",
                timestamp = now,
                isCompleted = true
            ),
            FocusSession(
                id = 2,
                sessionType = "FOCUS",
                durationSeconds = 3000, // 50 min
                targetDurationSeconds = 3000,
                tag = "Study",
                taskTitle = "Math homework",
                timestamp = now,
                isCompleted = true
            )
        )

        val config = PomodoroConfig(
            dailyGoalType = DailyGoalType.MINUTES.name,
            dailyGoalMinutes = 120
        )

        val summary = FocusAnalyticsCalculator.calculate(
            sessions = sessions,
            config = config,
            knownTags = FocusTag.DEFAULT_TAGS
        )

        assertEquals(75, summary.todayFocusMinutes)
        assertEquals(75, summary.totalFocusMinutes)
        assertEquals(2, summary.todaySessionsCount)
        assertEquals(1, summary.currentStreakDays)
        assertEquals(75, summary.currentGoalValue)
        assertEquals(120, summary.targetGoalValue)
        assertEquals(45, summary.remainingToGoal)
        assertEquals(62, summary.goalProgressPercent)
        assertFalse(summary.isGoalAchieved)
    }

    @Test
    fun testAnalyticsSessionsGoalCalculation() {
        val now = System.currentTimeMillis()
        val sessions = listOf(
            FocusSession(
                id = 1,
                sessionType = "FOCUS",
                durationSeconds = 1500,
                targetDurationSeconds = 1500,
                tag = "Coding",
                taskTitle = "Task 1",
                timestamp = now,
                isCompleted = true
            ),
            FocusSession(
                id = 2,
                sessionType = "FOCUS",
                durationSeconds = 1500,
                targetDurationSeconds = 1500,
                tag = "Study",
                taskTitle = "Task 2",
                timestamp = now,
                isCompleted = true
            )
        )

        val config = PomodoroConfig(
            dailyGoalType = DailyGoalType.SESSIONS.name,
            dailyGoalSessions = 2
        )

        val summary = FocusAnalyticsCalculator.calculate(
            sessions = sessions,
            config = config,
            knownTags = FocusTag.DEFAULT_TAGS
        )

        assertEquals(2, summary.todaySessionsCount)
        assertEquals(2, summary.currentGoalValue)
        assertEquals(2, summary.targetGoalValue)
        assertEquals(0, summary.remainingToGoal)
        assertEquals(100, summary.goalProgressPercent)
        assertTrue(summary.isGoalAchieved)
    }
}
