package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import com.sftwr.cleandevelopment.musicplayer.domain.repository.PlaylistRepository
import javax.inject.Inject

/**
 * Use case for importing custom playlists from M3U or JSON format.
 */
class ImportCustomPlaylistsUseCase @Inject constructor(
    private val playlistRepository: PlaylistRepository,
) {
    suspend operator fun invoke(uri: Any) {
        playlistRepository.importCustomPlaylists(uri.toString())
    }
}
