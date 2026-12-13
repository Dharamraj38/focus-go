package com.example

import com.example.data.model.AmbientMix
import com.example.data.model.AmbientPreset
import com.example.data.model.AmbientSoundType
import com.example.util.BrownNoiseSource
import com.example.util.LoopSource
import com.example.util.SoundSource
import com.example.util.SoundscapeMixer
import java.nio.ShortBuffer
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SoundscapeTest {
    private val rain = AmbientSoundType.RAIN
    private val fire = AmbientSoundType.FIRE

    private fun constant(left: Float, right: Float) = object : SoundSource {
        override fun mixInto(out: FloatArray, frames: Int, gainStart: Float, gainEnd: Float) {
            for (i in 0 until frames) {
                out[2 * i] += left * gainEnd
                out[2 * i + 1] += right * gainEnd
            }
        }
    }

    private fun SoundscapeMixer.settle(fadeOut: Boolean = false): ShortArray {
        val out = ShortArray(2048)
        repeat(100) { render(out, fadeOut) }
        return out
    }

    @Test
    fun `mix survives saving and loading`() {
        val mix = AmbientMix(mapOf(fire to 0.45f, rain to 0.8f))
        assertEquals("RAIN:80,FIRE:45", mix.serialize())
        assertEquals(mix, AmbientMix.parse(mix.serialize()))
        AmbientPreset.entries.forEach { assertEquals(it.mix, AmbientMix.parse(it.mix.serialize())) }
    }

    @Test
    fun `settings from older versions still load`() {
        assertEquals(listOf(rain), AmbientMix.parse("RAIN").sounds)
        assertEquals(listOf(AmbientSoundType.BEACH), AmbientMix.parse("BEACH").sounds)
        assertTrue(AmbientMix.parse("NONE").isEmpty)
        assertTrue(AmbientMix.parse("").isEmpty)
        assertEquals(listOf(fire), AmbientMix.parse("GONE:50,FIRE:30,:").sounds)
        assertEquals("NONE", AmbientMix().serialize())
    }

    @Test
    fun `toggling layers sounds instead of replacing them`() {
        val both = AmbientMix().toggle(rain).toggle(fire)
        assertEquals(listOf(rain, fire), both.sounds)
        assertEquals(listOf(fire), both.toggle(rain).sounds)
    }

    @Test
    fun `mixer plays sounds together at their own levels`() {
        val mixer = SoundscapeMixer(44100)
        mixer.setSource(rain, constant(0.1f, 0f))
        mixer.setSource(fire, constant(0f, 0.1f))
        mixer.masterVolume = 1f
        mixer.mix = AmbientMix(mapOf(rain to 1f, fire to 0.5f))
        val out = mixer.settle()
        assertTrue(out[0] > 0 && out[1] > 0)
        assertEquals(2f, out[0].toFloat() / out[1], 0.01f)
    }

    @Test
    fun `removed sound and stop both fade to silence`() {
        val mixer = SoundscapeMixer(44100)
        mixer.setSource(rain, constant(0.1f, 0.1f))
        mixer.masterVolume = 1f
        mixer.mix = AmbientMix(mapOf(rain to 1f))
        mixer.settle()
        assertFalse(mixer.isSilent)
        mixer.mix = AmbientMix()
        assertTrue(mixer.settle().all { it.toInt() == 0 })
        mixer.mix = AmbientMix(mapOf(rain to 1f))
        mixer.settle()
        mixer.settle(fadeOut = true)
        assertTrue(mixer.isSilent)
    }

    @Test
    fun `stacking loud sounds never clips or wraps`() {
        val mixer = SoundscapeMixer(44100)
        AmbientSoundType.entries.forEach { mixer.setSource(it, constant(0.9f, -0.9f)) }
        mixer.masterVolume = 1f
        mixer.mix = AmbientMix(AmbientSoundType.entries.associateWith { 1f })
        val out = mixer.settle()
        assertTrue(out[0] in 30000..31500)
        assertTrue(out[1] in -31500..-30000)
    }

    @Test
    fun `loop wraps to its first frame without a gap`() {
        val pcm = ShortBuffer.wrap(ShortArray(10) { ((it / 2 + 1) * 1000).toShort() })
        val out = FloatArray(16)
        LoopSource(pcm, loopFrames = 5, startFrame = 3).mixInto(out, 8, 1f, 1f)
        val frames = (0 until 8).map { Math.round(out[2 * it] * 32768) }
        assertEquals(listOf(4000, 5000, 1000, 2000, 3000, 4000, 5000, 1000), frames)
    }

    @Test
    fun `brown noise is audible and bounded`() {
        val out = FloatArray(2 * 44100)
        BrownNoiseSource(kotlin.random.Random(1)).mixInto(out, 44100, 1f, 1f)
        val peak = out.maxOf { abs(it) }
        assertTrue("peak $peak", peak in 0.1f..0.5f)
    }
}
