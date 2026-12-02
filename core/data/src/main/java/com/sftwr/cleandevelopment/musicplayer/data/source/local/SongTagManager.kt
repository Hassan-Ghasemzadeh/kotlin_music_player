package com.sftwr.cleandevelopment.musicplayer.data.source.local

import android.app.RecoverableSecurityException
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.os.Build
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import com.sftwr.cleandevelopment.musicplayer.data.util.AudioTagEditor
import com.sftwr.cleandevelopment.musicplayer.domain.repository.UpdateTagResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume

/**
 * Handles audio tag metadata updates on local storage files and MediaStore records.
 */
class SongTagManager(
    private val context: Context,
    private val audioTagEditor: AudioTagEditor,
    private val songDao: SongDao,
) {

    @RequiresApi(Build.VERSION_CODES.Q)
    suspend fun updateSongTags(
        songId: Long,
        title: String,
        artist: String,
        album: String,
        year: String,
        genre: String
    ): UpdateTagResult = withContext(Dispatchers.IO) {
        val contentResolver = context.contentResolver
        val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, songId)
        val tempFile = File(context.cacheDir, "temp_audio_${System.currentTimeMillis()}.mp3")

        try {
            contentResolver.openInputStream(uri)?.use { input ->
                tempFile.outputStream().use { output -> input.copyTo(output) }
            } ?: return@withContext UpdateTagResult.Error("Failed to read the audio file")

            audioTagEditor.updateTags(tempFile, title, artist, album, year, genre)

            contentResolver.openOutputStream(uri, "rwt")?.use { output ->
                tempFile.inputStream().use { input -> input.copyTo(output) }
            } ?: return@withContext UpdateTagResult.Error("Failed to write to the audio file")

            val contentValues = ContentValues().apply {
                put(MediaStore.Audio.Media.TITLE, title)
                put(MediaStore.Audio.Media.ARTIST, artist)
                put(MediaStore.Audio.Media.ALBUM, album)
            }
            contentResolver.update(uri, contentValues, null, null)
            contentResolver.notifyChange(uri, null)

            val cachedSongs = songDao.getAllSongsOnce()
            val existingEntity = cachedSongs.find { it.id == songId }
            if (existingEntity != null) {
                val updatedEntity = existingEntity.copy(
                    title = title,
                    artist = artist,
                    album = album,
                    year = year,
                    genre = genre
                )
                // Immediately refresh the local Room database/cache for this specific song
                songDao.upsertSongs(listOf(updatedEntity))

                // Targeted scan specifically for the modified song file instead of full device rescan
                if (existingEntity.path.isNotEmpty()) {
                    suspendCancellableCoroutine { continuation ->
                        MediaScannerConnection.scanFile(
                            context,
                            arrayOf(existingEntity.path),
                            arrayOf("audio/*")
                        ) { _, _ ->
                            if (continuation.isActive) {
                                continuation.resume(Unit)
                            }
                        }
                    }
                }
            }

            UpdateTagResult.Success

        } catch (e: RecoverableSecurityException) {
            UpdateTagResult.RequiresPermission(e.userAction.actionIntent.intentSender)
        } catch (e: SecurityException) {
            val uriTarget = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, songId)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                try {
                    val pendingIntent = MediaStore.createWriteRequest(context.contentResolver, listOf(uriTarget))
                    return@withContext UpdateTagResult.RequiresPermission(pendingIntent.intentSender)
                } catch (ex: Exception) {
                    return@withContext UpdateTagResult.Error(
                        ex.localizedMessage ?: "Permission error"
                    )
                }
            }
            UpdateTagResult.Error(e.localizedMessage ?: "Security access error")
        } catch (e: Exception) {
            UpdateTagResult.Error(e.localizedMessage ?: "An unknown error occurred")
        } finally {
            if (tempFile.exists()) tempFile.delete()
        }
    }
}
