package com.sftwr.cleandevelopment.musicplayer.data.source.local

import android.content.Context
import android.media.MediaMetadataRetriever
import android.provider.MediaStore
import com.sftwr.cleandevelopment.musicplayer.data.model.SongEntity
import com.sftwr.cleandevelopment.musicplayer.data.util.FolderFilterHelper
import com.sftwr.cleandevelopment.musicplayer.domain.repository.SettingsRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import java.io.File

/**
 * Engine responsible for querying MediaStore during a full media scan, parsing audio records,
 * and extracting file metadata while reporting scan progress.
 */
class MediaScannerEngine(
    private val context: Context,
    private val settingsRepository: SettingsRepository,
) {

    /**
     * Queries MediaStore for audio files and updates scanning progress dynamically.
     */
    suspend fun queryAndParseAudioFiles(
        onProgressUpdate: suspend (parentFolder: String, scannedCount: Int) -> Unit,
    ): List<SongEntity> {
        val mediaStoreSongs = mutableListOf<SongEntity>()

        val settings = runCatching { settingsRepository.getSettings().first() }.getOrNull()
        val excludedFolders = settings?.excludedFolders ?: emptySet()
        val minTrackDurationMs = (settings?.minTrackDurationSeconds ?: 30) * 1000L

        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.DATE_ADDED
        )

        context.contentResolver.query(
            collection,
            projection,
            selection,
            null,
            sortOrder
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
            val dateAddedCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)

            var count = 0
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val title = cursor.getString(titleCol) ?: "Unknown"
                val artist = cursor.getString(artistCol) ?: "Unknown Artist"
                val album = cursor.getString(albumCol) ?: "Unknown Album"
                val albumId = cursor.getLong(albumIdCol)
                val duration = cursor.getLong(durationCol)
                val size = cursor.getLong(sizeCol)
                val path = cursor.getString(dataCol) ?: ""

                val parentFolder = if (path.isNotEmpty()) {
                    File(path).parent ?: path
                } else "Storage"

                val isExcluded = FolderFilterHelper.isPathExcluded(path, excludedFolders, context)
                val isTooShort = duration < minTrackDurationMs

                if (isExcluded || isTooShort) {
                    continue
                }

                count++
                val rawDateAdded = if (dateAddedCol != -1) cursor.getLong(dateAddedCol) else 0L
                val dateAdded = if (rawDateAdded > 0) rawDateAdded * 1000L else System.currentTimeMillis()
                val (year, genre) = extractMetadataFromFile(path)

                mediaStoreSongs.add(
                    SongEntity(
                        id = id,
                        title = title,
                        artist = artist,
                        album = album,
                        albumId = albumId,
                        duration = duration,
                        size = size,
                        path = path,
                        year = year,
                        genre = genre,
                        dateAdded = dateAdded
                    )
                )

                onProgressUpdate(parentFolder, count)

                if (count % 3 == 0) {
                    delay(20)
                }
            }
        }
        return mediaStoreSongs
    }

    private fun extractMetadataFromFile(path: String): Pair<String, String> {
        if (path.isEmpty()) return Pair("", "")
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(path)
            val genre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE) ?: ""
            val year = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR) ?: ""
            Pair(year, genre)
        } catch (_: Exception) {
            Pair("", "")
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {}
        }
    }
}
