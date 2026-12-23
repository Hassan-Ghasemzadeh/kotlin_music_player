package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import com.sftwr.cleandevelopment.musicplayer.domain.model.Playlist
import com.sftwr.cleandevelopment.musicplayer.domain.repository.PlaylistRepository
import javax.inject.Inject

class DeletePlaylistUseCase @Inject constructor(
    private val playlistRepository: PlaylistRepository
) {
    suspend operator fun invoke(playlistId: Long, isCustom: Boolean): Result<Unit> {
        if (!isCustom) {
            return Result.failure(IllegalArgumentException("Cannot delete system or smart playlists"))
        }
        return try {
            playlistRepository.deleteCustomPlaylist(playlistId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend operator fun invoke(playlist: Playlist): Result<Unit> {
        return invoke(playlist.id, playlist.isCustom)
    }
}
