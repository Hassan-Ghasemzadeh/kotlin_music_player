package com.sftwr.cleandevelopment.musicplayer.data.source.local

import com.sftwr.cleandevelopment.musicplayer.data.model.SongEntity

/**
 * Result data class holding counts of newly added and updated audio records.
 *
 * @property addedCount Total number of newly discovered songs inserted into DB.
 * @property updatedCount Total number of existing cached songs updated in DB.
 * @property mergedSongs Full list of merged [SongEntity] objects.
 */
data class ScanMergeResult(
    val addedCount: Int,
    val updatedCount: Int,
    val mergedSongs: List<SongEntity>
)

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
    suspend fun mergeAndSyncWithDatabase(mediaStoreSongs: List<SongEntity>): ScanMergeResult {
        val cachedSongs = songDao.getAllSongsOnce()
        val cachedMap = cachedSongs.associateBy { it.id }

        var newAddedCount = 0
        var existingUpdatedCount = 0

        val mergedEntities = mediaStoreSongs.map { deviceEntity ->
            val cached = cachedMap[deviceEntity.id]
            if (cached != null) {
                existingUpdatedCount++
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
                newAddedCount++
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

        return ScanMergeResult(
            addedCount = newAddedCount,
            updatedCount = existingUpdatedCount,
            mergedSongs = mergedEntities
        )
    }
}
