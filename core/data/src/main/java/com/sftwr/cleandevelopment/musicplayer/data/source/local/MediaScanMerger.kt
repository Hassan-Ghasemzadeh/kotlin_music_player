package com.sftwr.cleandevelopment.musicplayer.data.source.local

import com.sftwr.cleandevelopment.musicplayer.data.model.SongEntity

/**
 * Handles merging scanned device entries with existing local database cache records,
 * preserving user preferences and purging stale records.
 */
class MediaScanMerger(
    private val songDao: SongDao,
) {

    /**
     * Merges scanned MediaStore entries with existing Room DB records and updates database cache.
     */
    suspend fun mergeAndSyncWithDatabase(mediaStoreSongs: List<SongEntity>) {
        val cachedSongs = songDao.getAllSongsOnce()
        val cachedMap = cachedSongs.associateBy { it.id }

        val mergedEntities = mediaStoreSongs.map { deviceEntity ->
            val cached = cachedMap[deviceEntity.id]
            if (cached != null) {
                // Preserve cached metadata when valid to prevent stale MediaStore results
                // from overwriting newly edited tags in Room DB before MediaStore re-indexing finishes.
                deviceEntity.copy(
                    title = if (cached.title.isNotBlank() && deviceEntity.title == "Unknown") cached.title else cached.title.ifBlank { deviceEntity.title },
                    artist = if (cached.artist.isNotBlank() && deviceEntity.artist == "Unknown Artist") cached.artist else cached.artist.ifBlank { deviceEntity.artist },
                    album = if (cached.album.isNotBlank() && deviceEntity.album == "Unknown Album") cached.album else cached.album.ifBlank { deviceEntity.album },
                    year = if (cached.year.isNotBlank()) cached.year else deviceEntity.year,
                    genre = if (cached.genre.isNotBlank()) cached.genre else deviceEntity.genre,
                    isFavorite = cached.isFavorite,
                    playCount = cached.playCount,
                    lastPlayedTimestamp = cached.lastPlayedTimestamp,
                    dateAdded = if (cached.dateAdded > 0) cached.dateAdded else deviceEntity.dateAdded,
                )
            } else {
                deviceEntity
            }
        }

        if (mergedEntities.isNotEmpty()) {
            songDao.upsertSongs(mergedEntities)

            // Safe batch deletion of stale songs in chunks to avoid SQLite parameter limits
            val activePathsSet = mergedEntities.mapTo(HashSet()) { it.path }
            val staleSongIds = cachedSongs.filter { it.path !in activePathsSet }.map { it.id }
            if (staleSongIds.isNotEmpty()) {
                staleSongIds.chunked(500).forEach { chunk ->
                    songDao.deleteSongsByIds(chunk)
                }
            }
        } else if (cachedSongs.isNotEmpty()) {
            val allStaleIds = cachedSongs.map { it.id }
            allStaleIds.chunked(500).forEach { chunk ->
                songDao.deleteSongsByIds(chunk)
            }
        }
    }
}
