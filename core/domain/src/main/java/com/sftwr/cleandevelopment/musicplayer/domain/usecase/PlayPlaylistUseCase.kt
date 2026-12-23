package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import com.sftwr.cleandevelopment.musicplayer.domain.model.Playlist
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistType
import com.sftwr.cleandevelopment.musicplayer.domain.model.Song
import com.sftwr.cleandevelopment.musicplayer.domain.repository.PlaylistRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class PlayPlaylistUseCase @Inject constructor(
    private val playlistRepository: PlaylistRepository
) {
    suspend operator fun invoke(playlistId: Long, playlistType: PlaylistType, trackCount: Int): Result<List<Song>> {
        if (trackCount <= 0) {
            return Result.failure(IllegalStateException("Playlist is empty"))
        }
        return try {
            val songs = playlistRepository.getPlaylistSongs(playlistId, playlistType).first()
            if (songs.isEmpty()) {
                Result.failure(IllegalStateException("No songs found in playlist"))
            } else {
                Result.success(songs)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend operator fun invoke(playlist: Playlist): Result<List<Song>> {
        return invoke(playlist.id, playlist.type, playlist.trackCount)
    }
}
