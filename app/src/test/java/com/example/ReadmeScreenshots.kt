package com.example

import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AmbientMix
import com.example.data.model.AmbientSoundType
import com.example.data.model.FocusSession
import com.example.data.model.FocusTask
import com.example.timer.TimerState
import com.example.timer.TimerStateStore
import com.example.ui.navigation.NavDestination
import com.example.ui.theme.AppThemeMode
import com.example.ui.viewmodel.PomodoroViewModel
import com.example.ui.viewmodel.TimerStatus
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration
import java.util.Calendar

/** Runs the real app with example data and takes the pictures shown in the README (docs/screenshots). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-xhdpi", sdk = [36])
class ReadmeScreenshots {
    @get:Rule val rule = createEmptyComposeRule()

    private fun shot(name: String) {
        rule.waitForIdle()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2)) // let tap ripples fade out
        rule.waitForIdle()
        rule.onRoot().captureRoboImage(filePath = "build/outputs/roborazzi/readme_$name.png")
    }

    /** Database work runs on other threads, so let the paused main thread catch up in between. */
    private fun waitFor(condition: () -> Boolean) {
        val end = System.currentTimeMillis() + 20_000
        while (true) {
            shadowOf(Looper.getMainLooper()).idle()
            rule.waitForIdle()
            if (condition()) return
            check(System.currentTimeMillis() < end) { "The example data did not arrive" }
            Thread.sleep(50)
        }
    }

    private fun open(tab: NavDestination) = rule.onNodeWithTag(tab.testTag).performClick()

    @Test
    fun takeScreenshots() {
        val app = ApplicationProvider.getApplicationContext<Context>()
        TimerStateStore.save(
            app.getSharedPreferences("focus_timer_state", Context.MODE_PRIVATE),
            TimerState(
                status = TimerStatus.PAUSED,
                pausedRemainingMs = (18 * 60 + 24) * 1000L,
                completedCycles = 2,
                phaseStartedAtMs = System.currentTimeMillis() - 400_000L,
                selectedTag = "Deep Work"
            )
        )
        val tasks = listOf(
            FocusTask(1, "Write project report", "Deep Work", 4, 2),
            FocusTask(2, "Read chapter 4", "Reading", 2),
            FocusTask(3, "Practice Kotlin", "Coding", 3, 1),
            FocusTask(4, "Review lecture notes", "Study", 2)
        )
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            lateinit var model: PomodoroViewModel
            scenario.onActivity { activity ->
                model = ViewModelProvider(activity)[PomodoroViewModel::class.java]
                tasks.forEach(model::restoreTask)
                exampleSessions().forEach(model::restoreSession)
                model.setActiveTask(tasks[0])
                model.setAmbientMix(AmbientMix(mapOf(AmbientSoundType.RAIN to 0.7f, AmbientSoundType.FIRE to 0.45f)))
            }
            waitFor { model.uiState.value.let { it.allSessions.size >= 40 && it.tasks.size == 4 && it.activeTask != null } }

            shot("timer")
            open(NavDestination.TASKS); shot("tasks")
            open(NavDestination.ANALYTICS); shot("analytics")
            open(NavDestination.SETTINGS)
            rule.onNode(hasTestTag("stepper_interval_plus")).performScrollTo()
            shot("settings")
            open(NavDestination.TIMER)
            scenario.onActivity { model.setThemeMode(AppThemeMode.DARK) }
            waitFor { model.uiState.value.selectedThemeMode == AppThemeMode.DARK }
            shot("dark")
            open(NavDestination.ANALYTICS); shot("analytics_dark")
            open(NavDestination.TIMER)
            // All the way down, so that the button is not under the floating navigation
            rule.onRoot().performTouchInput { swipeUp() }
            rule.onNodeWithTag("zen_mode_button").performClick()
            rule.onNodeWithTag("zen_mode_screen").assertIsDisplayed()
            shot("zen")
        }
    }

    /** Four weeks of made-up sessions, the same on every run. */
    private fun exampleSessions(): List<FocusSession> {
        val tags = listOf("Deep Work", "Coding", "Deep Work", "Study", "Reading")
        val perDay = listOf(3, 4, 2, 5, 3, 2, 4)
        var id = 0L
        return (0 until 28).flatMap { daysAgo ->
            (0 until perDay[daysAgo % 7]).map { n ->
                val time = Calendar.getInstance().apply {
                    add(Calendar.DAY_OF_YEAR, -daysAgo)
                    set(Calendar.HOUR_OF_DAY, listOf(9, 10, 14, 16, 20)[n])
                    set(Calendar.MINUTE, 0)
                }
                FocusSession(
                    id = ++id, sessionType = "FOCUS", durationSeconds = 1500, targetDurationSeconds = 1500,
                    tag = tags[(daysAgo + n) % tags.size], timestamp = time.timeInMillis, focusRating = 3 + (daysAgo + n) % 3
                )
            }
        }
    }
}
