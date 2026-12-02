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
                deviceEntity.copy(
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
            songDao.deleteStaleSongs(mergedEntities.map { it.path })
        }
    }
}
