package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistRestoreResult
import com.sftwr.cleandevelopment.musicplayer.domain.model.RestoreConflictPolicy
import com.sftwr.cleandevelopment.musicplayer.domain.repository.PlaylistRepository
import javax.inject.Inject

/**
 * Use case for importing custom playlists from M3U or JSON format with explicit conflict policies.
 */
class ImportCustomPlaylistsUseCase @Inject constructor(
    private val playlistRepository: PlaylistRepository,
) {
    suspend operator fun invoke(
        uri: Any,
        defaultPolicy: RestoreConflictPolicy = RestoreConflictPolicy.MERGE,
        playlistPolicies: Map<String, RestoreConflictPolicy> = emptyMap(),
        onProgress: ((current: Int, total: Int) -> Unit)? = null
    ): PlaylistRestoreResult {
        return playlistRepository.importCustomPlaylists(uri, defaultPolicy, playlistPolicies, onProgress)
    }
}
