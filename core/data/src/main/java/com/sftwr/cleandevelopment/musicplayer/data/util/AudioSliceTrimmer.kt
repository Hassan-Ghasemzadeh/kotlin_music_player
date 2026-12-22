package com.sftwr.cleandevelopment.musicplayer.data.util

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer

/**
 * Robust format-aware audio slice trimmer supporting raw MP3 elementary streams
 * as well as containerized AAC/MP4/M4A/FLAC/WAV formats via MediaMuxer with safe fallback.
 */
object AudioSliceTrimmer {

    fun trimAudioFile(
        context: Context,
        sourceUriString: String,
        tempOutputFile: File,
        startUs: Long,
        endUs: Long,
        format: String
    ) {
        val isMp3 = format.equals("MP3", ignoreCase = true)

        if (isMp3) {
            trimDirectStream(context, sourceUriString, tempOutputFile, startUs, endUs)
        } else {
            try {
                trimMuxerContainer(context, sourceUriString, tempOutputFile, startUs, endUs)
            } catch (e: Exception) {
                // Fallback to direct stream slicing if container muxer fails
                trimDirectStream(context, sourceUriString, tempOutputFile, startUs, endUs)
            }
        }
    }

    private fun trimDirectStream(
        context: Context,
        sourceUriString: String,
        tempOutputFile: File,
        startUs: Long,
        endUs: Long
    ) {
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(context, Uri.parse(sourceUriString), null)
            var audioTrackIndex = -1
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME)
                if (mime?.startsWith("audio/") == true) {
                    audioTrackIndex = i
                    break
                }
            }
            if (audioTrackIndex < 0) {
                throw IllegalArgumentException("No audio track found in source file")
            }

            extractor.selectTrack(audioTrackIndex)
            extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)

            val bufferSize = 512 * 1024
            val buffer = ByteBuffer.allocate(bufferSize)

            FileOutputStream(tempOutputFile).use { outputStream ->
                while (true) {
                    val sampleSize = extractor.readSampleData(buffer, 0)
                    if (sampleSize < 0) break

                    val sampleTime = extractor.sampleTime
                    if (sampleTime > endUs) break

                    if (sampleTime >= startUs) {
                        buffer.limit(sampleSize)
                        buffer.position(0)
                        val bytes = ByteArray(sampleSize)
                        buffer.get(bytes)
                        outputStream.write(bytes)
                    }

                    extractor.advance()
                }
            }
        } finally {
            try {
                extractor.release()
            } catch (ignored: Exception) {
            }
        }
    }

    private fun trimMuxerContainer(
        context: Context,
        sourceUriString: String,
        tempOutputFile: File,
        startUs: Long,
        endUs: Long
    ) {
        val extractor = MediaExtractor()
        extractor.setDataSource(context, Uri.parse(sourceUriString), null)

        var audioTrackIndex = -1
        for (i in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(i)
            val mime = format.getString(MediaFormat.KEY_MIME)
            if (mime?.startsWith("audio/") == true) {
                audioTrackIndex = i
                break
            }
        }

        if (audioTrackIndex < 0) {
            extractor.release()
            throw IllegalArgumentException("No audio track found in source file")
        }

        extractor.selectTrack(audioTrackIndex)
        val format = extractor.getTrackFormat(audioTrackIndex)

        val muxer = MediaMuxer(tempOutputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        val muxerTrackIndex = muxer.addTrack(format)
        muxer.start()

        val bufferSize = 256 * 1024
        val buffer = ByteBuffer.allocate(bufferSize)
        val bufferInfo = MediaCodec.BufferInfo()

        try {
            extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)

            while (true) {
                bufferInfo.offset = 0
                bufferInfo.size = extractor.readSampleData(buffer, 0)

                if (bufferInfo.size < 0) {
                    break
                }

                val sampleTime = extractor.sampleTime
                if (sampleTime > endUs) {
                    break
                }

                if (sampleTime >= startUs) {
                    bufferInfo.presentationTimeUs = sampleTime - startUs
                    val flags = if ((extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                        MediaCodec.BUFFER_FLAG_KEY_FRAME
                    } else {
                        0
                    }
                    bufferInfo.flags = flags
                    muxer.writeSampleData(muxerTrackIndex, buffer, bufferInfo)
                }

                extractor.advance()
            }
        } finally {
            try {
                muxer.stop()
                muxer.release()
            } catch (ignored: Exception) {
            }
            try {
                extractor.release()
            } catch (ignored: Exception) {
            }
        }
    }
}
