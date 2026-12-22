package com.sftwr.cleandevelopment.musicplayer.data.repository

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import com.sftwr.cleandevelopment.musicplayer.domain.repository.WaveformExtractor
import com.sftwr.cleandevelopment.musicplayer.model.AudioWaveformData
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sin

/**
 * Robust, background-safe waveform extractor using Android [MediaExtractor] and [MediaCodec]
 * downsampled for smooth 60fps Compose Canvas rendering.
 */
@Singleton
class WaveformExtractorImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : WaveformExtractor {

    override suspend fun extractWaveform(uri: String, sampleCount: Int): AudioWaveformData =
        withContext(Dispatchers.IO) {
            val parsedUri = Uri.parse(uri)
            val extracted = tryExtractWaveform(parsedUri, sampleCount)
            if (extracted.isNotEmpty()) {
                AudioWaveformData(extracted)
            } else {
                AudioWaveformData(generateFallbackWaveform(sampleCount))
            }
        }

    private fun tryExtractWaveform(uri: Uri, sampleCount: Int): List<Float> {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        val rawAmplitudes = mutableListOf<Float>()

        try {
            extractor.setDataSource(context, uri, null)
            val trackIndex = selectAudioTrack(extractor)
            if (trackIndex < 0) return emptyList()

            extractor.selectTrack(trackIndex)
            val format = extractor.getTrackFormat(trackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return emptyList()

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val bufferInfo = MediaCodec.BufferInfo()
            var isEOS = false

            // Process audio buffers to obtain peak amplitudes
            var maxSampleCount = 5000 // Limit decoded buffers for efficiency
            var decodedBuffers = 0

            while (!isEOS && decodedBuffers < maxSampleCount) {
                if (!isEOS) {
                    val inputBufferIndex = codec.dequeueInputBuffer(5000L)
                    if (inputBufferIndex >= 0) {
                        val inputBuffer = codec.getInputBuffer(inputBufferIndex)
                        if (inputBuffer != null) {
                            val sampleSize = extractor.readSampleData(inputBuffer, 0)
                            if (sampleSize < 0) {
                                codec.queueInputBuffer(
                                    inputBufferIndex, 0, 0, 0L,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                isEOS = true
                            } else {
                                val presentationTimeUs = extractor.sampleTime
                                codec.queueInputBuffer(
                                    inputBufferIndex, 0, sampleSize,
                                    presentationTimeUs, 0
                                )
                                extractor.advance()
                            }
                        }
                    }
                }

                val outputBufferIndex = codec.dequeueOutputBuffer(bufferInfo, 5000L)
                if (outputBufferIndex >= 0) {
                    val outputBuffer = codec.getOutputBuffer(outputBufferIndex)
                    if (outputBuffer != null && bufferInfo.size > 0) {
                        val maxAmplitude = calculatePeakAmplitude(outputBuffer, bufferInfo.size)
                        rawAmplitudes.add(maxAmplitude)
                        decodedBuffers++
                    }
                    codec.releaseOutputBuffer(outputBufferIndex, false)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            try {
                codec?.stop()
                codec?.release()
            } catch (ignored: Exception) {
            }
            try {
                extractor.release()
            } catch (ignored: Exception) {
            }
        }

        if (rawAmplitudes.isEmpty()) return emptyList()

        return downsample(rawAmplitudes, sampleCount)
    }

    private fun selectAudioTrack(extractor: MediaExtractor): Int {
        for (i in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(i)
            val mime = format.getString(MediaFormat.KEY_MIME)
            if (mime?.startsWith("audio/") == true) {
                return i
            }
        }
        return -1
    }

    private fun calculatePeakAmplitude(buffer: ByteBuffer, size: Int): Float {
        buffer.order(ByteOrder.LITTLE_ENDIAN)
        var maxPeak = 0
        val shortBuffer = buffer.asShortBuffer()
        val count = size / 2

        var i = 0
        val step = max(1, count / 100) // Sample sub-region for speed
        while (i < count) {
            if (i < shortBuffer.limit()) {
                val sample = abs(shortBuffer.get(i).toInt())
                if (sample > maxPeak) {
                    maxPeak = sample
                }
            }
            i += step
        }
        return (maxPeak / 32768.0f).coerceIn(0.0f, 1.0f)
    }

    private fun downsample(data: List<Float>, targetCount: Int): List<Float> {
        if (data.size <= targetCount) {
            val maxVal = data.maxOrNull() ?: 1.0f
            val scale = if (maxVal > 0f) 1.0f / maxVal else 1.0f
            return data.map { (it * scale).coerceIn(0.1f, 1.0f) }
        }

        val step = data.size.toDouble() / targetCount
        val result = ArrayList<Float>(targetCount)

        for (i in 0 until targetCount) {
            val start = (i * step).toInt()
            val end = max(start + 1, ((i + 1) * step).toInt().coerceAtMost(data.size))
            var maxAmp = 0f
            for (j in start until end) {
                if (data[j] > maxAmp) {
                    maxAmp = data[j]
                }
            }
            result.add(maxAmp)
        }

        val maxVal = result.maxOrNull() ?: 1.0f
        val scale = if (maxVal > 0f) 1.0f / maxVal else 1.0f
        return result.map { (it * scale).coerceIn(0.12f, 1.0f) }
    }

    private fun generateFallbackWaveform(sampleCount: Int): List<Float> {
        return List(sampleCount) { i ->
            val progress = i.toFloat() / sampleCount
            val amp = (0.3f + 0.5f * sin(progress * Math.PI * 6).toFloat() * sin(progress * Math.PI).toFloat())
                .coerceIn(0.15f, 0.95f)
            amp
        }
    }
}
