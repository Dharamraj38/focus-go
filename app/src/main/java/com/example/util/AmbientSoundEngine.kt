package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Process
import android.util.Log
import com.example.data.model.AmbientMix
import com.example.data.model.AmbientSoundType
import java.util.concurrent.Executors

/**
 * Plays a soundscape: any combination of bundled nature recordings and generated brown noise,
 * mixed live on one audio thread. Sounds fade in and out as the mix changes.
 */
class AmbientSoundEngine(context: Context) {

    private val store = SoundLoopStore(context.applicationContext)
    private val mixer = SoundscapeMixer(SAMPLE_RATE)
    private val loader = Executors.newSingleThreadExecutor { task ->
        Thread(task, "SoundscapeLoader").apply { isDaemon = true }
    }

    private val lock = Any()
    private var wanted = false // guarded by lock
    private var audioThread: Thread? = null // guarded by lock

    /** Starts playing [mix], or cross-fades to it when already playing. */
    fun play(mix: AmbientMix, volume: Float) {
        if (mix.isEmpty) {
            stop()
            return
        }
        setVolume(volume)
        mixer.mix = mix
        mix.sounds.filterNot(mixer::hasSource).forEach { type -> loader.execute { loadSource(type) } }
        synchronized(lock) {
            wanted = true
            if (audioThread == null) {
                audioThread = Thread(::runAudio, "AmbientSoundEngine").also { it.start() }
            }
        }
    }

    fun setVolume(volume: Float) {
        mixer.masterVolume = volume.coerceIn(0f, 1f)
    }

    /** Fades out, then the audio thread releases the audio output by itself. */
    fun stop() {
        synchronized(lock) { wanted = false }
    }

    private fun loadSource(type: AmbientSoundType) {
        if (mixer.hasSource(type)) return
        try {
            mixer.setSource(type, store.load(type))
        } catch (e: Exception) {
            // Never let one sound break the others, or the app.
            Log.e(TAG, "Could not load $type", e)
        }
    }

    private fun runAudio() {
        Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
        var track: AudioTrack? = null
        try {
            track = createTrack()
            track.play()
            val buffer = ShortArray(BUFFER_FRAMES * 2)
            var silentBuffers = 0
            while (true) {
                val fadeOut = synchronized(lock) {
                    silentBuffers = if (!wanted && mixer.isSilent) silentBuffers + 1 else 0
                    // Push the end of the fade out of the output buffer before closing it.
                    if (silentBuffers > OUTPUT_BUFFERS + 1) {
                        audioThread = null
                        return
                    }
                    !wanted
                }
                mixer.render(buffer, fadeOut)
                if (track.write(buffer, 0, buffer.size) < 0) break
            }
        } catch (e: Exception) {
            Log.e(TAG, "Audio output failed", e)
        } finally {
            synchronized(lock) {
                if (audioThread === Thread.currentThread()) audioThread = null
            }
            try {
                track?.release()
            } catch (e: Exception) {
                Log.w(TAG, "Error releasing audio", e)
            }
        }
    }

    private fun createTrack(): AudioTrack {
        val minBytes = AudioTrack.getMinBufferSize(
            SAMPLE_RATE, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT
        )
        return AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .build()
            )
            .setBufferSizeInBytes(maxOf(minBytes, BUFFER_FRAMES * BYTES_PER_FRAME * OUTPUT_BUFFERS))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
    }

    private companion object {
        const val TAG = "AmbientSoundEngine"
        const val SAMPLE_RATE = 44100
        const val BUFFER_FRAMES = 2048
        const val BYTES_PER_FRAME = 4
        const val OUTPUT_BUFFERS = 4
    }
}
