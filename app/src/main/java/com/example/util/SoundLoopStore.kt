package com.example.util

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import com.example.R
import com.example.data.model.AmbientSoundType
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.ByteOrder
import java.nio.ShortBuffer
import java.nio.channels.FileChannel
import kotlin.random.Random

/**
 * Loads the bundled field recordings (see SOUND_CREDITS.md).
 *
 * Each recording is decoded once to raw audio in the cache folder and then memory-mapped, so
 * several can play at once without using app heap and they loop without a gap.
 */
class SoundLoopStore(private val context: Context) {

    /**
     * [loopFrames] is the exact length of the seamless loop. Each file continues 1.5 s past it,
     * so samples a decoder drops at the start or end never shorten the loop.
     */
    private class Recording(val resId: Int, val loopFrames: Int)

    private val recordings = mapOf(
        AmbientSoundType.RAIN to Recording(R.raw.ambient_rain, 2_866_500),
        AmbientSoundType.THUNDER to Recording(R.raw.ambient_thunder, 3_880_800),
        AmbientSoundType.FIRE to Recording(R.raw.ambient_fire, 2_954_700),
        AmbientSoundType.FOREST to Recording(R.raw.ambient_forest, 2_293_200),
        AmbientSoundType.STREAM to Recording(R.raw.ambient_stream, 2_469_600),
        AmbientSoundType.BEACH to Recording(R.raw.ambient_waves, 3_660_300),
        AmbientSoundType.NIGHT to Recording(R.raw.ambient_night, 2_469_600)
    )

    /** Blocking: call from a background thread. */
    fun load(type: AmbientSoundType): SoundSource {
        val recording = recordings[type] ?: return BrownNoiseSource()
        val dir = File(context.cacheDir, "soundscapes-v$CACHE_VERSION").apply { mkdirs() }
        val file = File(dir, "${type.name.lowercase()}.pcm")
        val loopBytes = recording.loopFrames.toLong() * BYTES_PER_FRAME
        if (file.length() < loopBytes) {
            val temp = File(dir, "${file.name}.tmp")
            try {
                decode(recording.resId, temp)
                if (temp.length() < loopBytes) throw IOException("Decoded audio too short: ${temp.length()}")
                if (!temp.renameTo(file)) throw IOException("Could not store decoded audio")
            } finally {
                temp.delete()
            }
        }
        val pcm: ShortBuffer = RandomAccessFile(file, "r").use { raf ->
            raf.channel.map(FileChannel.MapMode.READ_ONLY, 0, loopBytes)
                .order(ByteOrder.LITTLE_ENDIAN)
                .asShortBuffer()
        }
        return LoopSource(pcm, recording.loopFrames, Random.nextInt(recording.loopFrames))
    }

    private fun decode(resId: Int, target: File) {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            context.resources.openRawResourceFd(resId).use { fd ->
                extractor.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
            }
            val format = extractor.getTrackFormat(0)
            extractor.selectTrack(0)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: throw IOException("Unknown audio type")
            val decoder = MediaCodec.createDecoderByType(mime)
            codec = decoder
            decoder.configure(format, null, null, 0)
            decoder.start()

            BufferedOutputStream(FileOutputStream(target), 1 shl 16).use { out ->
                val info = MediaCodec.BufferInfo()
                var inputDone = false
                var bytes = ByteArray(0)
                var idlePolls = 0
                while (true) {
                    if (!inputDone) {
                        val index = decoder.dequeueInputBuffer(TIMEOUT_US)
                        if (index >= 0) {
                            val size = extractor.readSampleData(decoder.getInputBuffer(index)!!, 0)
                            if (size < 0) {
                                decoder.queueInputBuffer(index, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                decoder.queueInputBuffer(index, 0, size, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }
                    val index = decoder.dequeueOutputBuffer(info, TIMEOUT_US)
                    if (index >= 0) {
                        idlePolls = 0
                        if (info.size > 0) {
                            val buffer = decoder.getOutputBuffer(index)!!
                            buffer.position(info.offset)
                            buffer.limit(info.offset + info.size)
                            if (bytes.size < info.size) bytes = ByteArray(info.size)
                            buffer.get(bytes, 0, info.size)
                            out.write(bytes, 0, info.size)
                        }
                        decoder.releaseOutputBuffer(index, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
                    } else if (index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        requireStereo16Bit(decoder.outputFormat)
                    } else if (++idlePolls > MAX_IDLE_POLLS) {
                        throw IOException("Audio decoder stalled")
                    }
                }
            }
        } finally {
            try {
                codec?.release()
            } finally {
                extractor.release()
            }
        }
    }

    private fun requireStereo16Bit(format: MediaFormat) {
        val channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        val encoding = if (format.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
            format.getInteger(MediaFormat.KEY_PCM_ENCODING)
        } else {
            AudioFormat.ENCODING_PCM_16BIT
        }
        if (channels != 2 || encoding != AudioFormat.ENCODING_PCM_16BIT) {
            throw IOException("Unexpected decoder output: $format")
        }
    }

    private companion object {
        /** Increase when the bundled recordings change. */
        const val CACHE_VERSION = 1
        const val BYTES_PER_FRAME = 4
        const val TIMEOUT_US = 10_000L
        const val MAX_IDLE_POLLS = 500
    }
}
