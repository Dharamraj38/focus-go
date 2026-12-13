package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.example.ui.navigation.NavDestination
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Starts the real activity with an empty database and opens every tab. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w363dp-h790dp-xhdpi", sdk = [36])
class AppLaunchTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun opensEveryTab() {
        rule.onNodeWithTag("timer_play_pause_button").assertIsDisplayed()
        NavDestination.entries.forEach { tab ->
            rule.onNodeWithTag(tab.testTag).performClick()
            rule.waitForIdle()
            rule.onRoot().captureRoboImage(filePath = "build/outputs/roborazzi/app_${tab.name.lowercase()}.png")
        }
    }
}
