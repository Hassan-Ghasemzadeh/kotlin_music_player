package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import com.sftwr.cleandevelopment.musicplayer.domain.repository.PlaylistRepository
import javax.inject.Inject

/**
 * Use case for exporting custom playlists to M3U format.
 */
class ExportCustomPlaylistsUseCase @Inject constructor(
    private val playlistRepository: PlaylistRepository,
) {
    suspend operator fun invoke(playlistIds: List<Long>, uri: Any) {
        playlistRepository.exportCustomPlaylists(playlistIds, uri.toString())
    }
}
