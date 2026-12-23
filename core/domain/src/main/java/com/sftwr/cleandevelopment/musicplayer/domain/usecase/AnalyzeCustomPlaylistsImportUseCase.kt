package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistImportAnalysis
import com.sftwr.cleandevelopment.musicplayer.domain.repository.PlaylistRepository
import javax.inject.Inject

/**
 * Use case for analyzing custom playlist backups before import/restore to detect conflicts.
 */
class AnalyzeCustomPlaylistsImportUseCase @Inject constructor(
    private val playlistRepository: PlaylistRepository,
) {
    suspend operator fun invoke(uri: Any): PlaylistImportAnalysis {
        return playlistRepository.analyzeCustomPlaylistsImport(uri)
    }
}
