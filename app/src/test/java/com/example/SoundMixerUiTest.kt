package com.example

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.data.model.AmbientMix
import com.example.data.model.AmbientSoundType
import com.example.ui.components.AmbientActions
import com.example.ui.components.AmbientSoundQuickBar
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class SoundMixerUiTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun `sounds can be layered, preset and cleared`() {
        var mix by mutableStateOf(AmbientMix())
        rule.setContent {
            MyApplicationTheme {
                Surface {
                    AmbientSoundQuickBar(
                        mix = mix,
                        isPlaying = false,
                        volume = 0.65f,
                        actions = AmbientActions(
                            onToggleSound = { mix = mix.toggle(it) },
                            onSoundLevelChange = { sound, level -> mix = mix.withLevel(sound, level) },
                            onMixChange = { mix = it }
                        ),
                        modifier = Modifier.padding(16.dp),
                        initiallyExpanded = true
                    )
                }
            }
        }
        rule.onNodeWithTag("ambient_chip_rain").performClick().assertIsOn()
        rule.onNodeWithTag("ambient_chip_fire").performClick().assertIsOn()
        rule.onNodeWithTag("ambient_chip_night").performClick().assertIsOn()
        rule.onNodeWithTag("ambient_chip_rain").assertIsOn()
        assertEquals(3, mix.levels.size)
        rule.onNodeWithTag("ambient_level_fire").assertExists()
        rule.onRoot().captureRoboImage(filePath = "build/outputs/roborazzi/sound_mixer.png")

        rule.onNodeWithTag("ambient_chip_fire").performClick().assertIsOff()
        rule.onNodeWithTag("ambient_preset_forest_stream").performClick()
        assertEquals(listOf(AmbientSoundType.FOREST, AmbientSoundType.STREAM), mix.sounds)
        rule.onNodeWithTag("ambient_clear_button").performClick()
        assertTrue(mix.isEmpty)
    }
}
