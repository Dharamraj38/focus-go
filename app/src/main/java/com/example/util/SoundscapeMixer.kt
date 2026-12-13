package com.example.util

import com.example.data.model.AmbientMix
import com.example.data.model.AmbientSoundType
import java.nio.ShortBuffer
import java.util.concurrent.atomic.AtomicReferenceArray
import kotlin.math.abs
import kotlin.random.Random

/** One endless stereo sound. Only the audio thread calls [mixInto]. */
interface SoundSource {
    /** Adds the next [frames] stereo frames, scaled from [gainStart] to [gainEnd], into [out]. */
    fun mixInto(out: FloatArray, frames: Int, gainStart: Float, gainEnd: Float)
}

/** Loops interleaved 16-bit stereo PCM. The first and last frame must join seamlessly. */
class LoopSource(private val pcm: ShortBuffer, private val loopFrames: Int, startFrame: Int = 0) : SoundSource {
    private var position = startFrame.mod(loopFrames)

    override fun mixInto(out: FloatArray, frames: Int, gainStart: Float, gainEnd: Float) {
        val step = (gainEnd - gainStart) / frames
        var gain = gainStart
        for (i in 0 until frames) {
            gain += step
            out[2 * i] += pcm.get(2 * position) * SCALE * gain
            out[2 * i + 1] += pcm.get(2 * position + 1) * SCALE * gain
            if (++position == loopFrames) position = 0
        }
    }

    private companion object {
        const val SCALE = 1f / 32768f
    }
}

/** Generated brown noise: real noise needs no recording. Slightly different in each ear. */
class BrownNoiseSource(private val random: Random = Random.Default) : SoundSource {
    private var left = 0f
    private var right = 0f

    override fun mixInto(out: FloatArray, frames: Int, gainStart: Float, gainEnd: Float) {
        val step = (gainEnd - gainStart) / frames
        var gain = gainStart
        for (i in 0 until frames) {
            gain += step
            val shared = random.nextFloat() - 0.5f
            left = left * LEAK + (shared + random.nextFloat() - 0.5f) * DRIVE
            right = right * LEAK + (shared + random.nextFloat() - 0.5f) * DRIVE
            out[2 * i] += left * gain
            out[2 * i + 1] += right * gain
        }
    }

    private companion object {
        const val LEAK = 0.985f
        const val DRIVE = 0.022f
    }
}

/**
 * Adds any number of [SoundSource]s together with smooth fades, then limits the result so
 * stacking loud sounds never clips. Has no Android dependencies so it can be unit tested.
 */
class SoundscapeMixer(sampleRate: Int) {
    private val types = AmbientSoundType.entries
    private val sources = AtomicReferenceArray<SoundSource?>(types.size)
    private val gains = FloatArray(types.size) // audio thread only
    private val maxStepPerFrame = 1f / (sampleRate * FADE_SECONDS)
    private val limiterRelease = 1f - 1f / (sampleRate * LIMITER_RELEASE_SECONDS)
    private var limiterEnvelope = 0f
    private var scratch = FloatArray(0)

    @Volatile var mix: AmbientMix = AmbientMix()
    @Volatile var masterVolume: Float = 0f

    /** True once every sound has faded out completely. Audio thread only. */
    val isSilent: Boolean get() = gains.all { it == 0f }

    fun hasSource(type: AmbientSoundType): Boolean = sources.get(type.ordinal) != null

    fun setSource(type: AmbientSoundType, source: SoundSource?) = sources.set(type.ordinal, source)

    /** Fills [out] with interleaved stereo. When [fadeOut] is set, everything fades to silence. */
    fun render(out: ShortArray, fadeOut: Boolean = false) {
        if (scratch.size != out.size) scratch = FloatArray(out.size)
        scratch.fill(0f)
        val frames = out.size / 2
        val maxStep = maxStepPerFrame * frames
        val current = mix
        val master = masterVolume

        for (type in types) {
            val i = type.ordinal
            val source = sources.get(i)
            if (source == null) {
                gains[i] = 0f
                continue
            }
            val target = if (fadeOut) 0f else (current.levels[type] ?: 0f) * master
            val start = gains[i]
            val end = start + (target - start).coerceIn(-maxStep, maxStep)
            if (start != 0f || end != 0f) source.mixInto(scratch, frames, start, end)
            gains[i] = end
        }

        for (f in 0 until frames) {
            val l = scratch[2 * f] * MAKEUP_GAIN
            val r = scratch[2 * f + 1] * MAKEUP_GAIN
            limiterEnvelope = maxOf(abs(l), abs(r), limiterEnvelope * limiterRelease)
            val g = if (limiterEnvelope > CEILING) CEILING / limiterEnvelope else 1f
            out[2 * f] = (l * g * Short.MAX_VALUE).toInt().toShort()
            out[2 * f + 1] = (r * g * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private companion object {
        const val FADE_SECONDS = 0.8f
        const val LIMITER_RELEASE_SECONDS = 0.15f
        const val CEILING = 0.95f

        /** The recordings are mastered quietly to leave headroom for layering. */
        const val MAKEUP_GAIN = 2.5f
    }
}
