package com.example

import com.example.analytics.FocusAnalyticsCalculator
import com.example.data.model.DailyGoalType
import com.example.data.model.FocusSession
import com.example.data.model.FocusTag
import com.example.data.model.PomodoroConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class FocusAnalyticsTest {

    private fun focus(
        timestamp: Long,
        minutes: Int = 25,
        completed: Boolean = true,
        rating: Int = 0,
        tag: String = "Coding"
    ) = FocusSession(
        sessionType = "FOCUS",
        durationSeconds = minutes * 60,
        targetDurationSeconds = 25 * 60,
        tag = tag,
        timestamp = timestamp,
        isCompleted = completed,
        focusRating = rating
    )

    private fun at(year: Int, month: Int, day: Int, hour: Int = 12): Long =
        Calendar.getInstance().apply {
            clear()
            set(year, month, day, hour, 0, 0)
        }.timeInMillis

    @Test
    fun streakContinuesAcrossNewYear() {
        val now = at(2027, Calendar.JANUARY, 2)
        val sessions = listOf(
            focus(at(2026, Calendar.DECEMBER, 30)),
            focus(at(2026, Calendar.DECEMBER, 31)),
            focus(at(2027, Calendar.JANUARY, 1)),
            focus(at(2027, Calendar.JANUARY, 2))
        )
        val summary = FocusAnalyticsCalculator.calculate(sessions, PomodoroConfig(), now = now)
        assertEquals(4, summary.currentStreakDays)
        assertEquals(4, summary.bestStreakDays)
    }

    @Test
    fun streakStaysAliveUntilTodayEnds() {
        val now = at(2026, Calendar.MARCH, 10, 9)
        val sessions = listOf(
            focus(at(2026, Calendar.MARCH, 8)),
            focus(at(2026, Calendar.MARCH, 9))
        )
        val summary = FocusAnalyticsCalculator.calculate(sessions, PomodoroConfig(), now = now)
        assertEquals(2, summary.currentStreakDays)
    }

    @Test
    fun streakBreaksAfterMissedDay() {
        val now = at(2026, Calendar.MARCH, 10)
        val sessions = listOf(
            focus(at(2026, Calendar.MARCH, 5)),
            focus(at(2026, Calendar.MARCH, 6)),
            focus(at(2026, Calendar.MARCH, 7)),
            focus(at(2026, Calendar.MARCH, 8))
        )
        val summary = FocusAnalyticsCalculator.calculate(sessions, PomodoroConfig(), now = now)
        assertEquals(0, summary.currentStreakDays)
        assertEquals(4, summary.bestStreakDays)
    }

    @Test
    fun partialSessionsCountMinutesButNotSessions() {
        val now = System.currentTimeMillis()
        val sessions = listOf(
            focus(now, minutes = 25, completed = true),
            focus(now, minutes = 10, completed = false)
        )
        val config = PomodoroConfig(dailyGoalType = DailyGoalType.SESSIONS.name, dailyGoalSessions = 2)
        val summary = FocusAnalyticsCalculator.calculate(sessions, config, FocusTag.DEFAULT_TAGS, now)
        assertEquals(35, summary.todayFocusMinutes)
        assertEquals(1, summary.todaySessionsCount)
        assertEquals(1, summary.currentGoalValue)
        assertFalse(summary.isGoalAchieved)
        assertEquals(50, summary.completionRatePercent)
        assertEquals(1, summary.insights.partialSessionsCount)
    }

    @Test
    fun breaksAreIgnoredInFocusTotals() {
        val now = System.currentTimeMillis()
        val sessions = listOf(
            focus(now),
            FocusSession(sessionType = "SHORT_BREAK", durationSeconds = 300, targetDurationSeconds = 300, tag = "Coding", timestamp = now)
        )
        val summary = FocusAnalyticsCalculator.calculate(sessions, PomodoroConfig(), now = now)
        assertEquals(25, summary.totalFocusMinutes)
        assertEquals(1, summary.totalSessionsCount)
        assertEquals(100, summary.completionRatePercent)
    }

    @Test
    fun heatmapHasSixteenFullWeeksEndingThisWeek() {
        val now = System.currentTimeMillis()
        val summary = FocusAnalyticsCalculator.calculate(listOf(focus(now, minutes = 50)), PomodoroConfig(), now = now)
        assertEquals(FocusAnalyticsCalculator.HEATMAP_WEEKS, summary.heatmapWeeks.size)
        assertTrue(summary.heatmapWeeks.all { it.size == 7 })
        val today = summary.heatmapWeeks.flatten().single { it.isToday }
        assertEquals(50, today.minutes)
        assertEquals(50, summary.heatmapMaxMinutes)
        assertTrue(summary.heatmapWeeks.last().any { it.isToday })
        assertFalse(summary.heatmapWeeks.first().any { it.isFuture })
    }

    @Test
    fun ratingsAndAchievements() {
        val now = System.currentTimeMillis()
        val sessions = listOf(
            focus(now, minutes = 55, rating = 4),
            focus(now - 60 * 60 * 1000L, minutes = 25, rating = 2)
        )
        val summary = FocusAnalyticsCalculator.calculate(sessions, PomodoroConfig(), now = now)
        assertEquals(3f, summary.insights.averageRating, 0.001f)
        assertEquals(2, summary.insights.ratedSessionsCount)
        assertEquals(55, summary.insights.longestSessionMinutes)
        val unlocked = summary.achievements.filter { it.unlocked }.map { it.id }
        assertTrue("first_focus" in unlocked)
        assertTrue("deep_dive" in unlocked)
        assertFalse("ten_sessions" in unlocked)
    }

    @Test
    fun weekOverWeekIsNullWithoutHistory() {
        val now = System.currentTimeMillis()
        val summary = FocusAnalyticsCalculator.calculate(listOf(focus(now)), PomodoroConfig(), now = now)
        assertNull(summary.insights.weekOverWeekPercent)
        assertEquals(25, summary.insights.thisWeekMinutes)
    }

    @Test
    fun localEpochDayIsStableAcrossDst() {
        val tz = TimeZone.getTimeZone("Europe/Berlin")
        val beforeDst = Calendar.getInstance(tz).apply { clear(); set(2026, Calendar.MARCH, 28, 23, 30) }.timeInMillis
        val afterDst = Calendar.getInstance(tz).apply { clear(); set(2026, Calendar.MARCH, 29, 0, 30) }.timeInMillis
        assertEquals(
            FocusAnalyticsCalculator.localEpochDay(beforeDst, tz) + 1,
            FocusAnalyticsCalculator.localEpochDay(afterDst, tz)
        )
    }
}
