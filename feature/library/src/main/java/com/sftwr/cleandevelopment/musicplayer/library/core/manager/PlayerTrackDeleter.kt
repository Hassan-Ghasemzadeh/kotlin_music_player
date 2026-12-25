package com.sftwr.cleandevelopment.musicplayer.library.core.manager

import androidx.media3.common.Player
import com.sftwr.cleandevelopment.musicplayer.domain.repository.DeleteResult
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.DeleteSongUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.DeleteSongsUseCase
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel

/**
 * Collaborator managing track deletion operations and cache/queue synchronization for [PlayerManager].
 */
internal class PlayerTrackDeleter(
    private val deleteSongUseCase: DeleteSongUseCase,
    private val deleteSongsUseCase: DeleteSongsUseCase,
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
        return deleteSongs(
            songIds = listOf(songId),
            activeQueue = activeQueue,
            allSongs = allSongs,
            currentSong = currentSong,
            exoPlayer = exoPlayer,
            onQueueUpdated = onQueueUpdated,
            onPlayNext = onPlayNext,
            onStopPlaybackRequested = onStopPlaybackRequested,
            runOnMainThread = runOnMainThread
        )
    }

    suspend fun deleteSongs(
        songIds: List<Long>,
        activeQueue: List<SongUiModel>,
        allSongs: List<SongUiModel>,
        currentSong: SongUiModel?,
        exoPlayer: Player,
        onQueueUpdated: (updatedQueue: List<SongUiModel>, updatedAllSongs: List<SongUiModel>) -> Unit,
        onPlayNext: () -> Unit,
        onStopPlaybackRequested: () -> Unit,
        runOnMainThread: (action: () -> Unit) -> Unit
    ): DeleteResult {
        val result = if (songIds.size == 1) {
            deleteSongUseCase(songIds.first())
        } else {
            deleteSongsUseCase(songIds)
        }

        if (result is DeleteResult.Success) {
            val targetIdStrs = songIds.map { it.toString() }.toSet()

            targetIdStrs.forEach { idStr ->
                artworkCacheManager.removeCache(idStr)
                editedSongsCache.remove(idStr)
            }

            val updatedQueue = activeQueue.filter { song ->
                song.id !in targetIdStrs && (song.id.toLongOrNull()?.let { it !in songIds } ?: true)
            }
            val updatedAllSongs = allSongs.filter { song ->
                song.id !in targetIdStrs && (song.id.toLongOrNull()?.let { it !in songIds } ?: true)
            }

            onQueueUpdated(updatedQueue, updatedAllSongs)

            runOnMainThread {
                val isCurrentSongDeleted = currentSong != null && (
                    currentSong.id in targetIdStrs || (currentSong.id.toLongOrNull()?.let { it in songIds } ?: false)
                )

                val count = exoPlayer.mediaItemCount
                for (i in count - 1 downTo 0) {
                    val mediaItem = exoPlayer.getMediaItemAt(i)
                    if (mediaItem.mediaId in targetIdStrs || (mediaItem.mediaId.toLongOrNull()?.let { it in songIds } ?: false)) {
                        try {
                            exoPlayer.removeMediaItem(i)
                        } catch (_: Exception) {
                        }
                    }
                }

                if (isCurrentSongDeleted) {
                    if (updatedQueue.isNotEmpty()) {
                        onPlayNext()
                    } else {
                        onStopPlaybackRequested()
                    }
                }
            }
        }
        return result
    }
}
