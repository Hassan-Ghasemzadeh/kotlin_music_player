package com.sftwr.cleandevelopment.musicplayer.library.core.manager

import androidx.media3.common.Player
import com.sftwr.cleandevelopment.musicplayer.domain.repository.DeleteResult
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.DeleteSongUseCase
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel

/**
 * Collaborator managing track deletion operations and cache/queue synchronization for [PlayerManager].
 */
internal class PlayerTrackDeleter(
    private val deleteSongUseCase: DeleteSongUseCase,
    private val artworkCacheManager: ArtworkCacheManager,
    private val editedSongsCache: MutableMap<String, SongUiModel>
) {
    suspend fun deleteSong(
        songId: Long,
        activeQueue: List<SongUiModel>,
        allSongs: List<SongUiModel>,
        currentSong: SongUiModel?,
        exoPlayer: Player,
        onQueueUpdated: (updatedQueue: List<SongUiModel>, updatedAllSongs: List<SongUiModel>) -> Unit,
        onPlayNext: () -> Unit,
        onStopPlaybackRequested: () -> Unit,
        runOnMainThread: (action: () -> Unit) -> Unit
    ): DeleteResult {
        val result = deleteSongUseCase(songId)
        if (result is DeleteResult.Success) {
            val targetIdStr = songId.toString()

            artworkCacheManager.removeCache(targetIdStr)
            editedSongsCache.remove(targetIdStr)

            val updatedQueue = activeQueue.filter { it.id.toLongOrNull() != songId && it.id != targetIdStr }
            val updatedAllSongs = allSongs.filter { it.id.toLongOrNull() != songId && it.id != targetIdStr }

            onQueueUpdated(updatedQueue, updatedAllSongs)

            runOnMainThread {
                val isCurrentSongDeleted = currentSong?.id?.toLongOrNull() == songId || currentSong?.id == targetIdStr

                val count = exoPlayer.mediaItemCount
                var deletedIndex = -1
                for (i in 0 until count) {
                    val mediaItem = exoPlayer.getMediaItemAt(i)
                    if (mediaItem.mediaId == targetIdStr) {
                        deletedIndex = i
                        break
                    }
                }

                if (isCurrentSongDeleted) {
                    if (updatedQueue.isNotEmpty()) {
                        onPlayNext()
                    } else {
                        onStopPlaybackRequested()
                    }
                } else if (deletedIndex != -1) {
                    try {
                        exoPlayer.removeMediaItem(deletedIndex)
                    } catch (_: Exception) {
                    }
                }
            }
        }
        return result
    }
}
