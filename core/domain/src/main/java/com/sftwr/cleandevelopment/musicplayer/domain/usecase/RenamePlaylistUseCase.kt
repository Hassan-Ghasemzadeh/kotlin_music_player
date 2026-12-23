package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import com.sftwr.cleandevelopment.musicplayer.domain.model.Playlist
import com.sftwr.cleandevelopment.musicplayer.domain.repository.PlaylistRepository
import javax.inject.Inject

class RenamePlaylistUseCase @Inject constructor(
    private val playlistRepository: PlaylistRepository
) {
    suspend operator fun invoke(playlistId: Long, isCustom: Boolean, newName: String): Result<Unit> {
        if (!isCustom) {
            return Result.failure(IllegalArgumentException("Cannot rename system or smart playlists"))
        }
        val trimmedName = newName.trim()
        if (trimmedName.isBlank()) {
            return Result.failure(IllegalArgumentException("Playlist name cannot be empty"))
        }
        if (trimmedName.length > 50) {
            return Result.failure(IllegalArgumentException("Playlist name must be under 50 characters"))
        }
        return try {
            playlistRepository.renameCustomPlaylist(playlistId, trimmedName)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend operator fun invoke(playlist: Playlist, newName: String): Result<Unit> {
        return invoke(playlist.id, playlist.isCustom, newName)
    }
}
