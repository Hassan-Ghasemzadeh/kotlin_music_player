package com.sftwr.cleandevelopment.musicplayer.data.source.local

import android.content.Context
import android.database.Cursor
import android.media.MediaMetadataRetriever
import android.provider.MediaStore
import com.sftwr.cleandevelopment.musicplayer.data.model.SongEntity
import com.sftwr.cleandevelopment.musicplayer.data.util.FolderFilterHelper
import com.sftwr.cleandevelopment.musicplayer.domain.repository.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Data source responsible for querying device MediaStore for audio files,
 * applying exclusion and duration filters, and extracting audio metadata.
 */
class MediaStoreDataSource @Inject constructor(
    private val context: Context,
    private val settingsRepository: SettingsRepository?,
) {

    /**
     * Scans MediaStore directly from device storage and populates SongEntity list with metadata.
     */
    suspend fun fetchSongsFromMediaStore(): List<SongEntity> = withContext(Dispatchers.IO) {
        val settings = runCatching { settingsRepository?.getSettings()?.first() }.getOrNull()
        val excludedFolders = settings?.excludedFolders ?: emptySet()
        val minTrackDurationMs = (settings?.minTrackDurationSeconds ?: 30) * 1000L

        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        val songEntities = mutableListOf<SongEntity>()
        context.contentResolver.query(
            collection,
            getProjection(),
            selection,
            null,
            sortOrder
        )?.use { cursor ->
            songEntities.addAll(parseSongEntitiesFromCursor(cursor, excludedFolders, minTrackDurationMs))
        }
        songEntities
    }

    /**
     * Performs a filtered search on MediaStore based on title or artist query matching.
     */
    suspend fun searchSongsFromMediaStore(query: String): List<SongEntity> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()

        val settings = runCatching { settingsRepository?.getSettings()?.first() }.getOrNull()
        val excludedFolders = settings?.excludedFolders ?: emptySet()
        val minTrackDurationMs = (settings?.minTrackDurationSeconds ?: 30) * 1000L

        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val selection =
            "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND (${MediaStore.Audio.Media.TITLE} LIKE ? OR ${MediaStore.Audio.Media.ARTIST} LIKE ?)"
        val selectionArgs = arrayOf("%$query%", "%$query%")
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        val songEntities = mutableListOf<SongEntity>()
        try {
            context.contentResolver.query(
                collection,
                getProjection(),
                selection,
                selectionArgs,
                sortOrder
            )?.use { cursor ->
                songEntities.addAll(parseSongEntitiesFromCursor(cursor, excludedFolders, minTrackDurationMs))
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        songEntities
    }

    private fun getProjection() = arrayOf(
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

    private fun parseSongEntitiesFromCursor(
        cursor: Cursor,
        excludedFolders: Set<String>,
        minTrackDurationMs: Long
    ): List<SongEntity> {
        val songEntities = mutableListOf<SongEntity>()
        val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
        val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
        val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
        val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
        val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
        val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
        val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
        val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
        val dateAddedCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)

        while (cursor.moveToNext()) {
            val id = cursor.getLong(idCol)
            val title = cursor.getString(titleCol) ?: "Unknown"
            val artist = cursor.getString(artistCol) ?: "Unknown Artist"
            val album = cursor.getString(albumCol) ?: "Unknown Album"
            val albumId = cursor.getLong(albumIdCol)
            val duration = cursor.getLong(durationCol)
            val size = cursor.getLong(sizeCol)
            val path = cursor.getString(dataCol) ?: ""

            val isExcluded = FolderFilterHelper.isPathExcluded(path, excludedFolders, context)
            val isTooShort = duration < minTrackDurationMs

            if (isExcluded || isTooShort) {
                continue
            }

            val rawDateAdded = if (dateAddedCol != -1) cursor.getLong(dateAddedCol) else 0L
            val dateAdded = if (rawDateAdded > 0) rawDateAdded * 1000L else System.currentTimeMillis()

            val (year, genre) = extractMetadataFromFile(path)

            songEntities.add(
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
        }
        return songEntities
    }

    private fun extractMetadataFromFile(path: String): Pair<String, String> {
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
