package com.example.analytics

import com.example.data.model.DailyGoalType
import com.example.data.model.FocusSession
import com.example.data.model.FocusTag
import com.example.data.model.PomodoroConfig
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt

data class DailyFocusBar(
    val dayLabel: String, // e.g. "Mon", "Tue"
    val dateText: String, // e.g. "Aug 15"
    val minutes: Int,
    val isToday: Boolean,
    val timestampStart: Long
)

data class TagStat(
    val tagName: String,
    val colorHex: Long,
    val totalMinutes: Int,
    val sessionCount: Int,
    val percentage: Float // 0f..100f
)

data class TimeOfDayStat(
    val periodName: String, // "Morning", "Afternoon", "Evening", "Night"
    val timeRangeText: String, // "06:00 - 12:00"
    val totalMinutes: Int,
    val percentage: Float
)

/** One cell of the focus calendar heatmap. */
data class HeatmapDay(
    val dayStartMs: Long,
    val minutes: Int,
    val isToday: Boolean,
    val isFuture: Boolean
)

data class FocusInsights(
    val bestWeekdayName: String? = null,
    val bestWeekdaySharePercent: Int = 0,
    val peakHourLabel: String? = null,
    val averageSessionMinutes: Int = 0,
    val longestSessionMinutes: Int = 0,
    val averageRating: Float = 0f,
    val ratedSessionsCount: Int = 0,
    val partialSessionsCount: Int = 0,
    val thisWeekMinutes: Int = 0,
    val lastWeekMinutes: Int = 0,
    /** Week-over-week change in percent, or null when there is no data for last week. */
    val weekOverWeekPercent: Int? = null,
    val goalDaysHit: Int = 0
)

data class Achievement(
    val id: String,
    val title: String,
    val description: String,
    val progress: Float, // 0f..1f
    val progressText: String,
    val unlocked: Boolean
)

data class FocusAnalyticsSummary(
    val todayFocusMinutes: Int = 0,
    val todaySessionsCount: Int = 0,
    val goalType: DailyGoalType = DailyGoalType.MINUTES,
    val targetGoalValue: Int = 120, // either target minutes or target sessions
    val currentGoalValue: Int = 0, // either completed minutes or completed sessions today
    val todayGoalMinutes: Int = 120,
    val todayGoalSessions: Int = 4,
    val todayGoalProgress: Float = 0f, // 0f..1f
    val isGoalAchieved: Boolean = false,
    val remainingToGoal: Int = 120,
    val goalProgressPercent: Int = 0,
    val totalFocusMinutes: Int = 0,
    val totalSessionsCount: Int = 0,
    val currentStreakDays: Int = 0,
    val bestStreakDays: Int = 0,
    val weeklyFocusMinutes: Int = 0,
    val dailyAverageWeeklyMinutes: Int = 0,
    val completionRatePercent: Int = 100,
    val past7Days: List<DailyFocusBar> = emptyList(),
    val tagBreakdown: List<TagStat> = emptyList(),
    val timeOfDayBreakdown: List<TimeOfDayStat> = emptyList(),
    /** Columns = weeks (oldest first), rows = days of the week starting at the locale's first day. */
    val heatmapWeeks: List<List<HeatmapDay>> = emptyList(),
    val heatmapMaxMinutes: Int = 0,
    val insights: FocusInsights = FocusInsights(),
    val achievements: List<Achievement> = emptyList()
)

object FocusAnalyticsCalculator {

    private const val DAY_MS = 24L * 60 * 60 * 1000
    const val HEATMAP_WEEKS = 16

    fun startOfToday(now: Long = System.currentTimeMillis()): Long = startOfDay(now)

    fun startOfDay(timestamp: Long): Long = Calendar.getInstance().apply {
        timeInMillis = timestamp
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    /** Local calendar day number (days since epoch in the device time zone). DST and year safe. */
    fun localEpochDay(timestamp: Long, timeZone: TimeZone = TimeZone.getDefault()): Long =
        (timestamp + timeZone.getOffset(timestamp)).floorDiv(DAY_MS)

    fun calculate(
        sessions: List<FocusSession>,
        config: PomodoroConfig,
        knownTags: List<FocusTag> = emptyList(),
        now: Long = System.currentTimeMillis()
    ): FocusAnalyticsSummary {
        val tz = TimeZone.getDefault()
        // All focus time counts toward minutes; only completed sessions count as "sessions".
        val focusSessions = sessions.filter { it.sessionType == "FOCUS" }
        val completedFocus = focusSessions.filter { it.isCompleted }

        val todayKey = localEpochDay(now, tz)
        val todaySessions = focusSessions.filter { localEpochDay(it.timestamp, tz) == todayKey }
        val todayFocusMinutes = todaySessions.sumOf { it.durationSeconds } / 60
        val todaySessionsCount = todaySessions.count { it.isCompleted }

        val goalType = try {
            DailyGoalType.valueOf(config.dailyGoalType)
        } catch (e: IllegalArgumentException) {
            DailyGoalType.MINUTES
        }

        val (currentVal, targetVal) = when (goalType) {
            DailyGoalType.MINUTES -> Pair(todayFocusMinutes, config.dailyGoalMinutes.coerceAtLeast(1))
            DailyGoalType.SESSIONS -> Pair(todaySessionsCount, config.dailyGoalSessions.coerceAtLeast(1))
        }

        val todayGoalProgress = (currentVal.toFloat() / targetVal).coerceIn(0f, 1f)
        val isGoalAchieved = currentVal >= targetVal
        val remainingToGoal = (targetVal - currentVal).coerceAtLeast(0)
        val goalProgressPercent = ((currentVal.toFloat() / targetVal) * 100).toInt()

        // All time
        val totalFocusSeconds = focusSessions.sumOf { it.durationSeconds }
        val totalFocusMinutes = totalFocusSeconds / 60
        val totalSessionsCount = completedFocus.size

        // Completion rate: finished focus sessions vs. all focus sessions that were logged
        val completionRatePercent = if (focusSessions.isNotEmpty()) {
            ((completedFocus.size.toFloat() / focusSessions.size) * 100).roundToInt()
        } else 100

        // Per-day focus seconds (local days)
        val secondsByDay = HashMap<Long, Int>()
        val completedByDay = HashMap<Long, Int>()
        focusSessions.forEach { session ->
            val key = localEpochDay(session.timestamp, tz)
            secondsByDay[key] = (secondsByDay[key] ?: 0) + session.durationSeconds
            if (session.isCompleted) completedByDay[key] = (completedByDay[key] ?: 0) + 1
        }

        // Past 7 Days Chart Data
        val past7Days = mutableListOf<DailyFocusBar>()
        val dayFormat = SimpleDateFormat("EEE", Locale.getDefault())
        val dateFormat = SimpleDateFormat("MMM d", Locale.getDefault())
        for (i in 6 downTo 0) {
            val dayCal = Calendar.getInstance().apply {
                timeInMillis = now
                add(Calendar.DAY_OF_YEAR, -i)
            }
            val startOfDay = startOfDay(dayCal.timeInMillis)
            val key = localEpochDay(dayCal.timeInMillis, tz)
            past7Days.add(
                DailyFocusBar(
                    dayLabel = dayFormat.format(Date(startOfDay)),
                    dateText = dateFormat.format(Date(startOfDay)),
                    minutes = (secondsByDay[key] ?: 0) / 60,
                    isToday = i == 0,
                    timestampStart = startOfDay
                )
            )
        }

        val weeklyFocusMinutes = past7Days.sumOf { it.minutes }
        val dailyAverageWeeklyMinutes = (weeklyFocusMinutes / 7.0).toInt()

        // Streaks (days with any focus time)
        val (currentStreak, bestStreak) = calculateStreaks(secondsByDay.keys, todayKey)

        // Tag breakdown
        val tagColorMap = knownTags.associate { it.name to it.colorHex }
        val totalSecsForPct = if (totalFocusSeconds > 0) totalFocusSeconds else 1
        val tagStats = focusSessions.groupBy { it.tag }.map { (tag, tagSessions) ->
            val tagSec = tagSessions.sumOf { it.durationSeconds }
            TagStat(
                tagName = tag,
                colorHex = tagColorMap[tag] ?: defaultTagColor(tag),
                totalMinutes = tagSec / 60,
                sessionCount = tagSessions.count { it.isCompleted },
                percentage = (tagSec.toFloat() / totalSecsForPct) * 100f
            )
        }.sortedByDescending { it.totalMinutes }

        // Time of day breakdown (by session start time)
        val secondsByHour = IntArray(24)
        val hourCal = Calendar.getInstance()
        focusSessions.forEach { session ->
            hourCal.timeInMillis = session.timestamp - session.durationSeconds * 1000L
            secondsByHour[hourCal.get(Calendar.HOUR_OF_DAY)] += session.durationSeconds
        }
        fun secondsBetween(hours: IntRange) = hours.sumOf { secondsByHour[it] }
        val morningSec = secondsBetween(6..11)
        val afternoonSec = secondsBetween(12..16)
        val eveningSec = secondsBetween(17..21)
        val nightSec = secondsBetween(22..23) + secondsBetween(0..5)
        val timeOfDayStats = listOf(
            TimeOfDayStat("Morning", "06:00 - 12:00", morningSec / 60, (morningSec.toFloat() / totalSecsForPct) * 100f),
            TimeOfDayStat("Afternoon", "12:00 - 17:00", afternoonSec / 60, (afternoonSec.toFloat() / totalSecsForPct) * 100f),
            TimeOfDayStat("Evening", "17:00 - 22:00", eveningSec / 60, (eveningSec.toFloat() / totalSecsForPct) * 100f),
            TimeOfDayStat("Night", "22:00 - 06:00", nightSec / 60, (nightSec.toFloat() / totalSecsForPct) * 100f)
        )

        // Heatmap
        val heatmapWeeks = buildHeatmap(secondsByDay, now, tz)
        val heatmapMax = heatmapWeeks.flatten().maxOfOrNull { it.minutes } ?: 0

        // Days on which the daily goal was reached
        val goalDaysHit = when (goalType) {
            DailyGoalType.MINUTES -> secondsByDay.values.count { it / 60 >= targetVal }
            DailyGoalType.SESSIONS -> completedByDay.values.count { it >= targetVal }
        }

        val insights = buildInsights(focusSessions, completedFocus, secondsByDay, secondsByHour, todayKey, goalDaysHit)
        val achievements = buildAchievements(
            completedCount = completedFocus.size,
            totalMinutes = totalFocusMinutes,
            bestStreak = bestStreak,
            longestSessionMinutes = insights.longestSessionMinutes,
            goalDaysHit = goalDaysHit,
            secondsByHour = secondsByHour,
            ratedCount = insights.ratedSessionsCount
        )

        return FocusAnalyticsSummary(
            todayFocusMinutes = todayFocusMinutes,
            todaySessionsCount = todaySessionsCount,
            goalType = goalType,
            targetGoalValue = targetVal,
            currentGoalValue = currentVal,
            todayGoalMinutes = config.dailyGoalMinutes,
            todayGoalSessions = config.dailyGoalSessions,
            todayGoalProgress = todayGoalProgress,
            isGoalAchieved = isGoalAchieved,
            remainingToGoal = remainingToGoal,
            goalProgressPercent = goalProgressPercent,
            totalFocusMinutes = totalFocusMinutes,
            totalSessionsCount = totalSessionsCount,
            currentStreakDays = currentStreak,
            bestStreakDays = bestStreak,
            weeklyFocusMinutes = weeklyFocusMinutes,
            dailyAverageWeeklyMinutes = dailyAverageWeeklyMinutes,
            completionRatePercent = completionRatePercent,
            past7Days = past7Days,
            tagBreakdown = tagStats,
            timeOfDayBreakdown = timeOfDayStats,
            heatmapWeeks = heatmapWeeks,
            heatmapMaxMinutes = heatmapMax,
            insights = insights,
            achievements = achievements
        )
    }

    /** Returns (current streak, best streak) in days. Works across months and years. */
    fun calculateStreaks(activeDays: Collection<Long>, todayKey: Long): Pair<Int, Int> {
        if (activeDays.isEmpty()) return Pair(0, 0)
        val sorted = activeDays.toSortedSet().toList()

        var best = 1
        var run = 1
        for (i in 1 until sorted.size) {
            run = if (sorted[i] - sorted[i - 1] == 1L) run + 1 else 1
            if (run > best) best = run
        }

        val daySet = sorted.toHashSet()
        val anchor = when {
            daySet.contains(todayKey) -> todayKey
            daySet.contains(todayKey - 1) -> todayKey - 1 // streak still alive until today ends
            else -> null
        }
        var current = 0
        if (anchor != null) {
            var day = anchor
            while (daySet.contains(day)) {
                current++
                day--
            }
        }
        return Pair(current, maxOf(best, current))
    }

    private fun buildHeatmap(secondsByDay: Map<Long, Int>, now: Long, tz: TimeZone): List<List<HeatmapDay>> {
        val todayStart = startOfDay(now)
        val todayKey = localEpochDay(now, tz)
        val cal = Calendar.getInstance().apply { timeInMillis = todayStart }
        // Move back to the first day of the current week, then HEATMAP_WEEKS - 1 more weeks.
        val firstDayOfWeek = cal.firstDayOfWeek
        while (cal.get(Calendar.DAY_OF_WEEK) != firstDayOfWeek) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        cal.add(Calendar.WEEK_OF_YEAR, -(HEATMAP_WEEKS - 1))

        val weeks = ArrayList<List<HeatmapDay>>(HEATMAP_WEEKS)
        repeat(HEATMAP_WEEKS) {
            val days = ArrayList<HeatmapDay>(7)
            repeat(7) {
                val dayStart = cal.timeInMillis
                val key = localEpochDay(dayStart, tz)
                days.add(
                    HeatmapDay(
                        dayStartMs = dayStart,
                        minutes = (secondsByDay[key] ?: 0) / 60,
                        isToday = key == todayKey,
                        isFuture = key > todayKey
                    )
                )
                cal.add(Calendar.DAY_OF_YEAR, 1)
            }
            weeks.add(days)
        }
        return weeks
    }

    private fun buildInsights(
        focusSessions: List<FocusSession>,
        completedFocus: List<FocusSession>,
        secondsByDay: Map<Long, Int>,
        secondsByHour: IntArray,
        todayKey: Long,
        goalDaysHit: Int
    ): FocusInsights {
        if (focusSessions.isEmpty()) return FocusInsights()

        // Most productive weekday (share of all focus time)
        val secondsByWeekday = IntArray(8) // Calendar.SUNDAY(1)..SATURDAY(7)
        val cal = Calendar.getInstance()
        focusSessions.forEach { session ->
            cal.timeInMillis = session.timestamp
            secondsByWeekday[cal.get(Calendar.DAY_OF_WEEK)] += session.durationSeconds
        }
        val totalSeconds = secondsByWeekday.sum().coerceAtLeast(1)
        val bestWeekday = (Calendar.SUNDAY..Calendar.SATURDAY).maxByOrNull { secondsByWeekday[it] }
        val bestWeekdayName = bestWeekday?.takeIf { secondsByWeekday[it] > 0 }?.let { day ->
            cal.set(Calendar.DAY_OF_WEEK, day)
            SimpleDateFormat("EEEE", Locale.getDefault()).format(cal.time)
        }
        val bestShare = bestWeekday?.let { (secondsByWeekday[it] * 100f / totalSeconds).roundToInt() } ?: 0

        // Peak hour
        val peakHour = secondsByHour.indices.maxByOrNull { secondsByHour[it] }
        val peakHourLabel = peakHour?.takeIf { secondsByHour[it] > 0 }?.let { formatHourRange(it) }

        val avgSession = if (completedFocus.isNotEmpty()) {
            completedFocus.sumOf { it.durationSeconds } / completedFocus.size / 60
        } else 0
        val longest = (focusSessions.maxOfOrNull { it.durationSeconds } ?: 0) / 60

        val rated = focusSessions.filter { it.focusRating in 1..5 }
        val avgRating = if (rated.isNotEmpty()) rated.sumOf { it.focusRating }.toFloat() / rated.size else 0f

        // This week vs. last week (rolling 7-day windows)
        val thisWeek = (0..6).sumOf { secondsByDay[todayKey - it] ?: 0 } / 60
        val lastWeek = (7..13).sumOf { secondsByDay[todayKey - it] ?: 0 } / 60
        val wow = if (lastWeek > 0) (((thisWeek - lastWeek).toFloat() / lastWeek) * 100).roundToInt() else null

        return FocusInsights(
            bestWeekdayName = bestWeekdayName,
            bestWeekdaySharePercent = bestShare,
            peakHourLabel = peakHourLabel,
            averageSessionMinutes = avgSession,
            longestSessionMinutes = longest,
            averageRating = avgRating,
            ratedSessionsCount = rated.size,
            partialSessionsCount = focusSessions.size - completedFocus.size,
            thisWeekMinutes = thisWeek,
            lastWeekMinutes = lastWeek,
            weekOverWeekPercent = wow,
            goalDaysHit = goalDaysHit
        )
    }

    private fun formatHourRange(hour: Int): String {
        val fmt = SimpleDateFormat("h a", Locale.getDefault())
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, 0)
        }
        val start = fmt.format(cal.time)
        cal.add(Calendar.HOUR_OF_DAY, 1)
        val end = fmt.format(cal.time)
        return "$start – $end"
    }

    private fun buildAchievements(
        completedCount: Int,
        totalMinutes: Int,
        bestStreak: Int,
        longestSessionMinutes: Int,
        goalDaysHit: Int,
        secondsByHour: IntArray,
        ratedCount: Int
    ): List<Achievement> {
        fun counter(id: String, title: String, description: String, value: Int, target: Int, unit: String) =
            Achievement(
                id = id,
                title = title,
                description = description,
                progress = (value.toFloat() / target).coerceIn(0f, 1f),
                progressText = "${value.coerceAtMost(target)}/$target $unit",
                unlocked = value >= target
            )

        val earlyBird = (5..7).any { secondsByHour[it] > 0 }
        val nightOwl = (22..23).any { secondsByHour[it] > 0 } || (0..3).any { secondsByHour[it] > 0 }

        return listOf(
            counter("first_focus", "First Focus", "Complete your first focus session", completedCount, 1, "session"),
            counter("ten_sessions", "Getting Into It", "Complete 10 focus sessions", completedCount, 10, "sessions"),
            counter("hundred_sessions", "Centurion", "Complete 100 focus sessions", completedCount, 100, "sessions"),
            counter("streak_3", "On a Roll", "Focus 3 days in a row", bestStreak, 3, "days"),
            counter("streak_7", "Week Warrior", "Focus 7 days in a row", bestStreak, 7, "days"),
            counter("streak_30", "Habit Master", "Focus 30 days in a row", bestStreak, 30, "days"),
            counter("hours_10", "10 Hour Club", "Log 10 hours of focus", totalMinutes / 60, 10, "h"),
            counter("hours_100", "Deep Work Pro", "Log 100 hours of focus", totalMinutes / 60, 100, "h"),
            counter("deep_dive", "Deep Dive", "Finish a single session of 50+ minutes", longestSessionMinutes, 50, "min"),
            counter("goal_5", "Goal Getter", "Reach your daily goal on 5 days", goalDaysHit, 5, "days"),
            counter("reflective", "Self-Aware", "Rate the quality of 10 sessions", ratedCount, 10, "ratings"),
            Achievement(
                id = "early_bird",
                title = "Early Bird",
                description = "Start a focus session between 5 and 8 AM",
                progress = if (earlyBird) 1f else 0f,
                progressText = if (earlyBird) "Done" else "Not yet",
                unlocked = earlyBird
            ),
            Achievement(
                id = "night_owl",
                title = "Night Owl",
                description = "Start a focus session after 10 PM",
                progress = if (nightOwl) 1f else 0f,
                progressText = if (nightOwl) "Done" else "Not yet",
                unlocked = nightOwl
            )
        )
    }

    private fun defaultTagColor(tag: String): Long {
        val colors = listOf(
            0xFFFF5722, 0xFF2196F3, 0xFF9C27B0, 0xFF4CAF50,
            0xFFFF9800, 0xFFE91E63, 0xFF00BCD4, 0xFF795548
        )
        return colors[abs(tag.hashCode() % colors.size)]
    }
}
