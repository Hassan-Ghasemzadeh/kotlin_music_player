package com.sftwr.cleandevelopment.musicplayer.data.source.local

import android.content.Context
import android.database.Cursor
import android.media.MediaMetadataRetriever
import android.os.Build
import android.provider.MediaStore
import com.sftwr.cleandevelopment.musicplayer.data.model.SongEntity
import com.sftwr.cleandevelopment.musicplayer.data.util.FolderFilterHelper
import com.sftwr.cleandevelopment.musicplayer.domain.repository.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/**
 * Data source responsible for querying device MediaStore for audio files,
 * applying exclusion and duration filters, and extracting audio metadata including genres.
 */
class MediaStoreDataSource @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository?,
) {

    /**
     * Scans MediaStore directly from device storage and populates SongEntity list with metadata.
     */
    suspend fun fetchSongsFromMediaStore(): List<SongEntity> = withContext(Dispatchers.IO) {
        val settings = runCatching { settingsRepository?.getSettings()?.first() }.getOrNull()
        val excludedFolders = settings?.excludedFolders ?: emptySet()
        val minTrackDurationMs = (settings?.minTrackDurationSeconds ?: 30) * 1000L

        val genreMap = fetchGenreMapFromMediaStore()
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
            songEntities.addAll(parseSongEntitiesFromCursor(cursor, excludedFolders, minTrackDurationMs, genreMap))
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

        val genreMap = fetchGenreMapFromMediaStore()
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
                songEntities.addAll(parseSongEntitiesFromCursor(cursor, excludedFolders, minTrackDurationMs, genreMap))
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        songEntities
    }

    private fun getProjection(): Array<String> {
        val projectionList = mutableListOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.YEAR
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            projectionList.add(MediaStore.Audio.Media.GENRE)
        }
        return projectionList.toTypedArray()
    }

    private fun fetchGenreMapFromMediaStore(): Map<Long, String> {
        val genreMap = mutableMapOf<Long, String>()
        try {
            val genresUri = MediaStore.Audio.Genres.EXTERNAL_CONTENT_URI
            val genresProjection = arrayOf(
                MediaStore.Audio.Genres._ID,
                MediaStore.Audio.Genres.NAME
            )
            context.contentResolver.query(genresUri, genresProjection, null, null, null)?.use { genreCursor ->
                val genreIdCol = genreCursor.getColumnIndex(MediaStore.Audio.Genres._ID)
                val genreNameCol = genreCursor.getColumnIndex(MediaStore.Audio.Genres.NAME)
                if (genreIdCol != -1 && genreNameCol != -1) {
                    while (genreCursor.moveToNext()) {
                        val genreId = genreCursor.getLong(genreIdCol)
                        val genreName = genreCursor.getString(genreNameCol) ?: continue
                        if (genreName.isBlank()) continue

                        val membersUri = MediaStore.Audio.Genres.Members.getContentUri("external", genreId)
                        val membersProjection = arrayOf(MediaStore.Audio.Genres.Members.AUDIO_ID)
                        context.contentResolver.query(membersUri, membersProjection, null, null, null)?.use { memberCursor ->
                            val audioIdCol = memberCursor.getColumnIndex(MediaStore.Audio.Genres.Members.AUDIO_ID)
                            if (audioIdCol != -1) {
                                while (memberCursor.moveToNext()) {
                                    val audioId = memberCursor.getLong(audioIdCol)
                                    genreMap[audioId] = genreName
                                }
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return genreMap
    }

    private fun extractGenreFromFile(path: String): String {
        if (path.isBlank()) return ""
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(path)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE) ?: ""
        } catch (_: Exception) {
            ""
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {}
        }
    }

    private fun parseSongEntitiesFromCursor(
        cursor: Cursor,
        excludedFolders: Set<String>,
        minTrackDurationMs: Long,
        genreMap: Map<Long, String> = emptyMap()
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
        val yearCol = cursor.getColumnIndex(MediaStore.Audio.Media.YEAR)
        val genreCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            cursor.getColumnIndex(MediaStore.Audio.Media.GENRE)
        } else -1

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
            val year = if (yearCol != -1) cursor.getString(yearCol) ?: "" else ""

            var genre = if (genreCol != -1) cursor.getString(genreCol) ?: "" else ""
            if (genre.isBlank()) {
                genre = genreMap[id] ?: ""
            }
            if (genre.isBlank() && path.isNotBlank()) {
                genre = extractGenreFromFile(path)
            }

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
}



