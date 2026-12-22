package com.sftwr.cleandevelopment.musicplayer.data.repository

import android.content.ContentValues
import android.content.Context
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import com.sftwr.cleandevelopment.musicplayer.data.util.AudioSliceTrimmer
import com.sftwr.cleandevelopment.musicplayer.domain.repository.AudioTrimmerRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.MusicRepository
import com.sftwr.cleandevelopment.musicplayer.model.TrackAudioInfo
import com.sftwr.cleandevelopment.musicplayer.model.TrimRange
import com.sftwr.cleandevelopment.musicplayer.model.TrimResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AudioTrimmerRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val musicRepository: MusicRepository
) : AudioTrimmerRepository {

    override suspend fun getTrackAudioInfo(songId: Long): TrackAudioInfo? = withContext(Dispatchers.IO) {
        val songs = musicRepository.getDeviceSongs().firstOrNull() ?: emptyList()
        val song = songs.find { it.id == songId } ?: return@withContext null

        val retriever = MediaMetadataRetriever()
        var sampleRate = 44100
        var bitrate = 320000
        var mimeType = "audio/mpeg"
        var format = "MP3"

        try {
            if (song.contentUri.isNotBlank()) {
                retriever.setDataSource(context, Uri.parse(song.contentUri))
            } else if (song.path.isNotBlank()) {
                retriever.setDataSource(song.path)
            }

            val extractedBitrate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
            if (extractedBitrate != null) {
                bitrate = extractedBitrate.toIntOrNull() ?: 320000
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val extractedSampleRate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)
                if (extractedSampleRate != null) {
                    sampleRate = extractedSampleRate.toIntOrNull() ?: 44100
                }
            }

            val extractedMime = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)
            if (extractedMime != null) {
                mimeType = extractedMime
                format = parseFormatFromMime(mimeType, song.path)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            try {
                retriever.release()
            } catch (ignored: Exception) {
            }
        }

        TrackAudioInfo(
            songId = song.id,
            title = song.title,
            artist = song.artist,
            album = song.album,
            format = format,
            sampleRate = sampleRate,
            bitrate = bitrate,
            durationMs = song.duration,
            uri = song.contentUri.ifBlank { Uri.fromFile(File(song.path)).toString() },
            path = song.path,
            albumArtUri = song.albumArtUri
        )
    }

    override fun trimAudio(
        info: TrackAudioInfo,
        trimRange: TrimRange,
        outputFileName: String,
        setAsRingtone: Boolean
    ): Flow<TrimResult> = flow {
        emit(TrimResult.InProgress(0.1f))

        val startUs = trimRange.startMs * 1000L
        val endUs = trimRange.endMs * 1000L
        val extension = getExtensionForFormat(info.format)
        val sanitizedName = sanitizeFileName(outputFileName)
        val fullFileName = if (sanitizedName.endsWith(".$extension", ignoreCase = true)) {
            sanitizedName
        } else {
            "$sanitizedName.$extension"
        }

        val tempFile = File(context.cacheDir, "trim_temp_${System.currentTimeMillis()}.$extension")

        try {
            emit(TrimResult.InProgress(0.3f))
            AudioSliceTrimmer.trimAudioFile(
                context = context,
                sourceUriString = info.uri,
                tempOutputFile = tempFile,
                startUs = startUs,
                endUs = endUs,
                format = info.format
            )
            emit(TrimResult.InProgress(0.7f))

            val (savedUri, savedPath) = saveToMediaStore(tempFile, fullFileName, info, setAsRingtone)
            emit(TrimResult.InProgress(0.9f))

            if (setAsRingtone && savedUri != null) {
                applyRingtone(context, savedUri)
            }

            emit(TrimResult.Success(
                outputUri = savedUri?.toString() ?: Uri.fromFile(File(savedPath)).toString(),
                filePath = savedPath,
                isRingtone = setAsRingtone
            ))
        } catch (e: Exception) {
            e.printStackTrace()
            if (tempFile.exists()) {
                tempFile.delete()
            }
            emit(TrimResult.Error(e.message ?: "Failed to trim audio track", e))
        } finally {
            if (tempFile.exists()) {
                tempFile.delete()
            }
        }
    }.flowOn(Dispatchers.IO)

    private fun saveToMediaStore(
        tempFile: File,
        fileName: String,
        info: TrackAudioInfo,
        isRingtone: Boolean
    ): Pair<Uri?, String> {
        val resolver = context.contentResolver

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val relativePath = if (isRingtone) {
                Environment.DIRECTORY_RINGTONES
            } else {
                Environment.DIRECTORY_MUSIC + "/Trimmed"
            }

            val contentValues = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Audio.Media.TITLE, fileName.substringBeforeLast("."))
                put(MediaStore.Audio.Media.ARTIST, info.artist)
                put(MediaStore.Audio.Media.ALBUM, info.album)
                put(MediaStore.Audio.Media.MIME_TYPE, getMimeTypeForFormat(info.format))
                put(MediaStore.Audio.Media.RELATIVE_PATH, relativePath)
                put(MediaStore.Audio.Media.IS_PENDING, 1)
                if (isRingtone) {
                    put(MediaStore.Audio.Media.IS_RINGTONE, 1)
                    put(MediaStore.Audio.Media.IS_MUSIC, 0)
                } else {
                    put(MediaStore.Audio.Media.IS_MUSIC, 1)
                }
            }

            val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, contentValues)
                ?: throw IllegalStateException("Failed to insert MediaStore record")

            resolver.openOutputStream(uri)?.use { outputStream ->
                FileInputStream(tempFile).use { inputStream ->
                    inputStream.copyTo(outputStream)
                }
            }

            contentValues.clear()
            contentValues.put(MediaStore.Audio.Media.IS_PENDING, 0)
            resolver.update(uri, contentValues, null, null)

            return Pair(uri, uri.toString())
        } else {
            val targetDir = if (isRingtone) {
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_RINGTONES)
            } else {
                File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), "Trimmed")
            }

            if (!targetDir.exists()) {
                targetDir.mkdirs()
            }

            val destFile = File(targetDir, fileName)
            FileInputStream(tempFile).use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }

            MediaScannerConnection.scanFile(
                context,
                arrayOf(destFile.absolutePath),
                arrayOf(getMimeTypeForFormat(info.format)),
                null
            )

            val fileUri = Uri.fromFile(destFile)
            return Pair(fileUri, destFile.absolutePath)
        }
    }

    private fun applyRingtone(context: Context, uri: Uri) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (!Settings.System.canWrite(context)) {
                throw SecurityException("Write System Settings permission is required to set ringtone")
            }
        }

        RingtoneManager.setActualDefaultRingtoneUri(
            context,
            RingtoneManager.TYPE_RINGTONE,
            uri
        )

        val assignedUri = RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_RINGTONE)
        if (assignedUri == null) {
            throw IllegalStateException("Failed to set ringtone: system ringtone was not updated")
        }
    }

    private fun parseFormatFromMime(mimeType: String, path: String): String {
        return when {
            mimeType.contains("mp3", ignoreCase = true) || path.endsWith(".mp3", ignoreCase = true) -> "MP3"
            mimeType.contains("aac", ignoreCase = true) || path.endsWith(".aac", ignoreCase = true) -> "AAC"
            mimeType.contains("flac", ignoreCase = true) || path.endsWith(".flac", ignoreCase = true) -> "FLAC"
            mimeType.contains("wav", ignoreCase = true) || path.endsWith(".wav", ignoreCase = true) -> "WAV"
            mimeType.contains("ogg", ignoreCase = true) || path.endsWith(".ogg", ignoreCase = true) -> "OGG"
            mimeType.contains("m4a", ignoreCase = true) || path.endsWith(".m4a", ignoreCase = true) -> "M4A"
            else -> "MP3"
        }
    }

    private fun getExtensionForFormat(format: String): String {
        return when (format.uppercase()) {
            "AAC" -> "aac"
            "FLAC" -> "flac"
            "WAV" -> "wav"
            "OGG" -> "ogg"
            "M4A" -> "m4a"
            else -> "mp3"
        }
    }

    private fun getMimeTypeForFormat(format: String): String {
        return when (format.uppercase()) {
            "AAC" -> "audio/aac"
            "FLAC" -> "audio/flac"
            "WAV" -> "audio/wav"
            "OGG" -> "audio/ogg"
            "M4A" -> "audio/mp4"
            else -> "audio/mpeg"
        }
    }

    private fun sanitizeFileName(name: String): String {
        return name.trim().replace(Regex("[\\\\/:*?\"<>|]"), "_")
    }
}
