package com.example

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.analytics.FocusAnalyticsCalculator
import com.example.data.model.AmbientMix
import com.example.data.model.AmbientSoundType
import com.example.data.model.DailyGoalType
import com.example.data.model.FocusSession
import com.example.data.model.FocusTask
import com.example.data.model.PomodoroConfig
import com.example.data.model.SessionType
import com.example.ui.theme.AmbientBackdrop
import com.example.ui.components.elapsedShare
import com.example.ui.components.EditDailyGoalDialog
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.TimerScreen
import com.example.ui.screens.ZenModeScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.AppThemePalette
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.PomodoroUiState
import com.example.ui.viewmodel.TimerStatus
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Draws whole screens on a common phone width (360dp), with normal and enlarged text.
 * Images go to app/build/outputs/roborazzi when run with -Proborazzi.test.record=true.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h6000dp-xhdpi", sdk = [36])
class ScreenLayoutTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val state: PomodoroUiState by lazy {
        val now = System.currentTimeMillis()
        val tags = listOf("Deep Work", "Study", "Coding", "Reading")
        val sessions = (0 until 40).map {
            FocusSession(
                id = it + 1L,
                sessionType = "FOCUS",
                durationSeconds = if (it % 5 == 4) 600 else 3000,
                targetDurationSeconds = 3000,
                tag = tags[it % tags.size],
                taskTitle = if (it % 2 == 0) "Write the quarterly planning report for the team" else "",
                timestamp = now - it * 11 * 3_600_000L,
                isCompleted = it % 5 != 4,
                focusRating = it % 6
            )
        }
        val config = PomodoroConfig(dailyGoalMinutes = 240, dailyReminderEnabled = true)
        val tasks = listOf(
            FocusTask(1, "Write the quarterly planning report for the team", "Deep Work", 6, 2),
            FocusTask(2, "Read chapter 4", "Reading", 2),
            FocusTask(3, "Old task", "Study", 1, 1, isDone = true, completedAt = now)
        )
        PomodoroUiState(
            timerStatus = TimerStatus.PAUSED,
            config = config,
            allSessions = sessions,
            analytics = FocusAnalyticsCalculator.calculate(sessions, config, com.example.data.model.FocusTag.DEFAULT_TAGS),
            tasks = tasks,
            activeTaskId = 1,
            ambientMix = AmbientMix(mapOf(AmbientSoundType.RAIN to 0.7f, AmbientSoundType.NIGHT to 1f)),
            isDataLoaded = true
        )
    }

    private fun show(name: String, fontScale: Float, mode: AppThemeMode = AppThemeMode.LIGHT, palette: AppThemePalette = AppThemePalette.CRIMSON_FOCUS, shown: PomodoroUiState = state, content: @Composable () -> Unit) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                MyApplicationTheme(palette, mode) {
                    // The same background as in the app
                    AmbientBackdrop(shown.currentPhase, elapsedShare(shown.remainingSeconds, shown.totalPhaseDurationSeconds), bright = false) { content() }
                }
            }
        }
        rule.mainClock.advanceTimeBy(2000)
        rule.onRoot().captureRoboImage(filePath = "build/outputs/roborazzi/${name}_${(fontScale * 100).toInt()}.png")
    }

    private fun settings(fontScale: Float) {
        show("settings", fontScale) {
            SettingsScreen(state, onUpdateConfig = {}, onAddTag = { _, _ -> }, onDeleteTag = {}, onClearAllData = {})
        }
        listOf("stepper_focus", "stepper_short_break", "stepper_long_break", "stepper_interval").forEach { prefix ->
            val value = rule.onNodeWithTag("${prefix}_value", useUnmergedTree = true).getUnclippedBoundsInRoot()
            assertTrue("$prefix value is squashed", value.right - value.left > value.bottom - value.top)
            val plus = rule.onNodeWithTag("${prefix}_plus").assertIsDisplayed().getUnclippedBoundsInRoot()
            assertTrue("$prefix plus button is squashed", plus.right - plus.left >= 36.dp)
        }
    }

    private fun timer(
        fontScale: Float, name: String = "timer", shown: PomodoroUiState = state,
        mode: AppThemeMode = AppThemeMode.LIGHT, palette: AppThemePalette = AppThemePalette.CRIMSON_FOCUS
    ) = show(name, fontScale, mode, palette, shown) {
        TimerScreen(
            shown, onStartTimer = {}, onPauseTimer = {}, onResetTimer = {}, onSkipPhase = {},
            onAddExtraMinutes = {}, onSwitchPhase = {}, onSelectTag = {}, onSetTaskNote = {},
            onDismissCompletionDialog = {}
        )
    }

    private fun tasks(fontScale: Float) = show("tasks", fontScale) {
        TasksScreen(state, { _, _, _ -> }, {}, { _, _ -> }, {}, {}, {})
    }

    @Test
    fun goalDialog() {
        rule.setContent {
            MyApplicationTheme {
                EditDailyGoalDialog(
                    currentGoalType = DailyGoalType.MINUTES, currentMinutes = 240, currentSessions = 12,
                    onDismiss = {}, onSave = { _, _ -> }
                )
            }
        }
        rule.onNode(isDialog()).captureRoboImage(filePath = "build/outputs/roborazzi/goal_dialog_100.png")
    }

    // A 360x640 phone leaves about 530dp between the status bar and the bottom navigation.
    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun startIsVisibleWithoutScrollingOnSmallPhone() {
        timer(1f, "phone_small")
        val button = rule.onNodeWithTag("timer_play_pause_button").getUnclippedBoundsInRoot()
        assertTrue("Start is below the fold: $button", button.bottom <= 530.dp)
    }

    @Test @Config(qualifiers = "w363dp-h700dp-xhdpi")
    fun timerOnPhone() = timer(1f, "phone", state.copy(activeTaskId = -1, timerStatus = TimerStatus.RUNNING, totalPhaseDurationSeconds = 1500, remainingSeconds = 1104))

    @Test @Config(qualifiers = "w363dp-h700dp-xhdpi")
    fun timerDark() = timer(1f, "phone_dark", state.copy(totalPhaseDurationSeconds = 1500, remainingSeconds = 1104), AppThemeMode.DARK)

    @Test @Config(qualifiers = "w363dp-h700dp-xhdpi")
    fun timerBreak() = timer(1f, "phone_break", state.copy(currentPhase = SessionType.SHORT_BREAK, totalPhaseDurationSeconds = 300, remainingSeconds = 200))

    @Test @Config(qualifiers = "w363dp-h700dp-xhdpi")
    fun timerForest() = timer(1f, "phone_forest", palette = AppThemePalette.NORDIC_FOREST)

    @Test @Config(qualifiers = "w363dp-h700dp-xhdpi")
    fun zen() = show("phone_zen", 1f) { ZenModeScreen(state, {}, {}, {}) }

    @Test fun settingsDark() = show("settingsdark", 1f, AppThemeMode.DARK) {
        SettingsScreen(state, onUpdateConfig = {}, onAddTag = { _, _ -> }, onDeleteTag = {}, onClearAllData = {})
    }
    @Test fun analyticsDark() = show("analyticsdark", 1f, AppThemeMode.DARK) { AnalyticsScreen(state, {}) }
    @Test fun tasksDark() = show("tasksdark", 1f, AppThemeMode.DARK) { TasksScreen(state, { _, _, _ -> }, {}, { _, _ -> }, {}, {}, {}) }

    @Test fun settingsNormalText() = settings(1f)
    @Test fun settingsLargeText() = settings(1.3f)
    @Test fun timerNormalText() = timer(1f)
    @Test fun timerLargeText() = timer(1.3f)
    @Test fun tasksNormalText() = tasks(1f)
    @Test fun tasksLargeText() = tasks(1.3f)
    @Test fun analyticsNormalText() = show("analytics", 1f) { AnalyticsScreen(state, {}) }
    @Test fun analyticsLargeText() = show("analytics", 1.3f) { AnalyticsScreen(state, {}) }
}
