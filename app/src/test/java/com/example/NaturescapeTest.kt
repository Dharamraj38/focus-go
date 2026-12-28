package com.example

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import com.example.data.model.AmbientMix
import com.example.data.model.AmbientSoundType
import com.example.data.model.AmbientSoundType.BEACH
import com.example.data.model.AmbientSoundType.FIRE
import com.example.data.model.AmbientSoundType.NIGHT
import com.example.data.model.AmbientSoundType.RAIN
import com.example.data.model.AmbientSoundType.STREAM
import com.example.data.model.AmbientSoundType.THUNDER
import com.example.data.model.SessionType
import com.example.ui.scenery.Place
import com.example.ui.scenery.Scenery
import com.example.ui.theme.AmbientBackdrop
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

class SceneryTest {
    private fun mix(vararg levels: Pair<AmbientSoundType, Float>) = AmbientMix(mapOf(*levels))

    @Test
    fun everySoundHasItsOwnPlace() {
        val places = AmbientSoundType.entries.map { Scenery.of(mix(it to 0.7f)).place }
        assertEquals(places.size, places.toSet().size)
        assertTrue(Place.HILLS !in places)
        assertEquals(Scenery(), Scenery.of(AmbientMix()))
    }

    @Test
    fun loudestPlaceWinsAndEverySoundKeepsItsEffect() {
        val beach = Scenery.of(mix(BEACH to 0.8f, STREAM to 0.4f, FIRE to 1f, RAIN to 0.3f))
        assertEquals(Place.SHORE, beach.place)
        assertEquals(1f, beach.fire)
        assertEquals(0.3f, beach.rain)
        assertEquals(Place.CREEK, Scenery.of(mix(BEACH to 0.3f, STREAM to 0.4f)).place)
        assertEquals(Place.CLEARING, Scenery.of(mix(RAIN to 1f, FIRE to 0.2f)).place)
    }

    @Test
    fun thunderBringsRain() {
        val storm = Scenery.of(mix(THUNDER to 0.6f))
        assertEquals(0.6f, storm.rain)
        assertEquals(0.6f, storm.storm)
        assertEquals(0f, Scenery.of(mix(RAIN to 0.6f)).storm)
    }
}

/** Draws every landscape by day and by night (build/outputs/roborazzi/scene_*.png). */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-mdpi", sdk = [36])
class NaturescapeTest(private val name: String, private val sounds: List<AmbientSoundType>) {
    @get:Rule val rule = createComposeRule()

    private fun draw(mode: AppThemeMode) {
        rule.mainClock.autoAdvance = false
        val mix = AmbientMix(sounds.associateWith { 0.8f })
        rule.setContent {
            MyApplicationTheme(themeMode = mode) {
                AmbientBackdrop(SessionType.FOCUS, 0.3f, bright = true, Modifier.fillMaxSize(), sounds = mix, soundPlaying = true, vivid = true) {}
            }
        }
        rule.mainClock.advanceTimeBy(3000)
        rule.onNodeWithTag("naturescape_${Scenery.of(mix).place.name.lowercase()}").assertExists()
        rule.onRoot().captureRoboImage(filePath = "build/outputs/roborazzi/scene_${name}_${mode.name.lowercase()}.png")
    }

    @Test fun byDay() = draw(AppThemeMode.LIGHT)
    @Test fun byNight() = draw(AppThemeMode.DARK)

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun scenes(): List<Array<Any>> =
            AmbientSoundType.entries.map { arrayOf(it.name.lowercase(), listOf(it)) } +
                listOf(arrayOf("silence", emptyList<AmbientSoundType>()), arrayOf("beach_fire_night", listOf(BEACH, FIRE, NIGHT)))
    }
}
