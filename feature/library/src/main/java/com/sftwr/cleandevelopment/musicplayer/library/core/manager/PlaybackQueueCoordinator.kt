package com.sftwr.cleandevelopment.musicplayer.library.core.manager

import androidx.media3.common.Player
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel
import javax.inject.Inject

internal sealed interface QueueNavigationTarget {
    object None : QueueNavigationTarget
    object SeekToBeginning : QueueNavigationTarget
    object SeekNextMediaItem : QueueNavigationTarget
    object SeekPreviousMediaItem : QueueNavigationTarget
    data class RebuildQueue(val songs: List<SongUiModel>, val startIndex: Int) : QueueNavigationTarget
}

/**
 * Delegate responsible for managing queue state transformations, metadata caching,
 * and next/previous track availability calculations for repeat and shuffle modes.
 */
internal class PlaybackQueueCoordinator @Inject constructor() {

    val editedSongsCache = mutableMapOf<String, SongUiModel>()

    fun mergeSongsWithCache(songs: List<SongUiModel>): List<SongUiModel> {
        return songs.map { song -> editedSongsCache[song.id] ?: song }
    }

    fun hasNextTrack(
        activeQueue: List<SongUiModel>,
        allSongs: List<SongUiModel>,
        currentSong: SongUiModel?,
        repeatMode: Int,
        isShuffleEnabled: Boolean,
        exoPlayerHasNext: Boolean,
        isMainThread: Boolean,
    ): Boolean {
        if (isMainThread) {
            if (repeatMode == Player.REPEAT_MODE_ONE || repeatMode == Player.REPEAT_MODE_ALL) {
                val songs = if (activeQueue.isNotEmpty()) activeQueue else allSongs
                return songs.isNotEmpty()
            }
            if (exoPlayerHasNext) return true
        }
        val songs = if (activeQueue.isNotEmpty()) activeQueue else allSongs
        val current = currentSong ?: return false
        val index = songs.indexOfFirst { it.id == current.id }
        if (repeatMode == Player.REPEAT_MODE_ALL || repeatMode == Player.REPEAT_MODE_ONE) {
            return songs.isNotEmpty()
        }
        if (isShuffleEnabled && songs.size > 1) return true
        return index != -1 && index < songs.size - 1
    }

    fun hasPreviousTrack(
        activeQueue: List<SongUiModel>,
        allSongs: List<SongUiModel>,
        currentSong: SongUiModel?,
        repeatMode: Int,
        isShuffleEnabled: Boolean,
        exoPlayerHasPrevious: Boolean,
        isMainThread: Boolean,
    ): Boolean {
        if (isMainThread) {
            if (repeatMode == Player.REPEAT_MODE_ONE || repeatMode == Player.REPEAT_MODE_ALL) {
                val songs = if (activeQueue.isNotEmpty()) activeQueue else allSongs
                return songs.isNotEmpty()
            }
            if (exoPlayerHasPrevious) return true
        }
        val songs = if (activeQueue.isNotEmpty()) activeQueue else allSongs
        val current = currentSong ?: return false
        val index = songs.indexOfFirst { it.id == current.id }
        if (repeatMode == Player.REPEAT_MODE_ALL || repeatMode == Player.REPEAT_MODE_ONE) {
            return songs.isNotEmpty()
        }
        if (isShuffleEnabled && songs.size > 1) return true
        return index > 0
    }

    fun resolveNextNavigationTarget(
        activeQueue: List<SongUiModel>,
        allSongs: List<SongUiModel>,
        currentSong: SongUiModel?,
        repeatMode: Int,
        exoPlayerHasNext: Boolean,
    ): QueueNavigationTarget {
        if (exoPlayerHasNext) {
            return QueueNavigationTarget.SeekNextMediaItem
        }
        val songs = if (activeQueue.isNotEmpty()) activeQueue else allSongs
        val current = currentSong ?: return QueueNavigationTarget.None
        if (songs.isEmpty()) return QueueNavigationTarget.None

        val currentIndex = songs.indexOfFirst { it.id == current.id }
        if (currentIndex != -1 && currentIndex + 1 in songs.indices) {
            return QueueNavigationTarget.RebuildQueue(songs, currentIndex + 1)
        } else if (repeatMode == Player.REPEAT_MODE_ALL) {
            return QueueNavigationTarget.RebuildQueue(songs, 0)
        }
        return QueueNavigationTarget.None
    }

    fun resolvePreviousNavigationTarget(
        activeQueue: List<SongUiModel>,
        allSongs: List<SongUiModel>,
        currentSong: SongUiModel?,
        repeatMode: Int,
        exoPlayerHasPrevious: Boolean,
        currentPositionMs: Long,
        forceToPreviousTrack: Boolean,
    ): QueueNavigationTarget {
        if (!forceToPreviousTrack && currentPositionMs > 3000L) {
            return QueueNavigationTarget.SeekToBeginning
        }
        if (exoPlayerHasPrevious) {
            return QueueNavigationTarget.SeekPreviousMediaItem
        }
        val songs = if (activeQueue.isNotEmpty()) activeQueue else allSongs
        val current = currentSong ?: return QueueNavigationTarget.None
        if (songs.isEmpty()) return QueueNavigationTarget.None

        val currentIndex = songs.indexOfFirst { it.id == current.id }
        if (currentIndex != -1 && currentIndex - 1 in songs.indices) {
            return QueueNavigationTarget.RebuildQueue(songs, currentIndex - 1)
        } else if (repeatMode == Player.REPEAT_MODE_ALL) {
            return QueueNavigationTarget.RebuildQueue(songs, songs.size - 1)
        }
        return QueueNavigationTarget.None
    }

    fun updateFavoriteState(
        songIdLong: Long,
        isFavorite: Boolean,
        currentSong: SongUiModel?,
        activeQueue: List<SongUiModel>,
        allSongs: List<SongUiModel>,
    ): FavoriteUpdateResult {
        val songIdStr = songIdLong.toString()
        val updatedCurrent = if (currentSong != null && (currentSong.id == songIdStr || currentSong.id.toLongOrNull() == songIdLong)) {
            currentSong.copy(isFavorite = isFavorite)
        } else {
            currentSong
        }

        val updatedQueue = activeQueue.map { song ->
            if (song.id == songIdStr || song.id.toLongOrNull() == songIdLong) {
                song.copy(isFavorite = isFavorite)
            } else song
        }

        val updatedAllSongs = allSongs.map { song ->
            if (song.id == songIdStr || song.id.toLongOrNull() == songIdLong) {
                song.copy(isFavorite = isFavorite)
            } else song
        }

        return FavoriteUpdateResult(
            updatedCurrentSong = updatedCurrent,
            updatedQueue = updatedQueue,
            updatedAllSongs = updatedAllSongs,
        )
    }

    fun updateSongMetadata(
        songIdLong: Long,
        newTitle: String,
        newArtist: String,
        newAlbum: String,
        newYear: String,
        newGenre: String,
        currentSong: SongUiModel?,
        activeQueue: List<SongUiModel>,
        allSongs: List<SongUiModel>,
    ): MetadataUpdateResult {
        val targetIdStr = songIdLong.toString()
        val updatedSong = (allSongs.find { it.id == targetIdStr } ?: currentSong)?.copy(
            title = newTitle,
            artist = newArtist,
            album = newAlbum,
            year = newYear,
            genre = newGenre,
        ) ?: SongUiModel(
            id = targetIdStr,
            title = newTitle,
            artist = newArtist,
            album = newAlbum,
            duration = "",
            uri = "",
            year = newYear,
            genre = newGenre,
        )

        editedSongsCache[targetIdStr] = updatedSong

        var found = false
        var updatedAllSongs = allSongs.map { song ->
            if (song.id.toLongOrNull() == songIdLong || song.id == targetIdStr) {
                found = true
                updatedSong
            } else {
                song
            }
        }
        if (!found) {
            updatedAllSongs = updatedAllSongs + updatedSong
        }

        val updatedQueue = activeQueue.map { song ->
            if (song.id.toLongOrNull() == songIdLong || song.id == targetIdStr) updatedSong else song
        }

        val updatedCurrent = if (currentSong?.id?.toLongOrNull() == songIdLong || currentSong?.id == targetIdStr) {
            updatedSong
        } else {
            currentSong
        }

        return MetadataUpdateResult(
            updatedSong = updatedSong,
            updatedCurrentSong = updatedCurrent,
            updatedQueue = updatedQueue,
            updatedAllSongs = updatedAllSongs,
        )
    }
}

internal data class FavoriteUpdateResult(
    val updatedCurrentSong: SongUiModel?,
    val updatedQueue: List<SongUiModel>,
    val updatedAllSongs: List<SongUiModel>,
)

internal data class MetadataUpdateResult(
    val updatedSong: SongUiModel,
    val updatedCurrentSong: SongUiModel?,
    val updatedQueue: List<SongUiModel>,
    val updatedAllSongs: List<SongUiModel>,
)
