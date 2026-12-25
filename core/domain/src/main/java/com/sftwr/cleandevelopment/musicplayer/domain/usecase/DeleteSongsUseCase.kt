package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import com.sftwr.cleandevelopment.musicplayer.domain.repository.DeleteResult
import com.sftwr.cleandevelopment.musicplayer.domain.repository.MusicRepository
import javax.inject.Inject

/**
 * Use case responsible for deleting multiple songs from the music repository.
 */
class DeleteSongsUseCase @Inject constructor(
    private val musicRepository: MusicRepository
) {
    suspend operator fun invoke(songIds: List<Long>): List<Pair<Long, DeleteResult>> {
        return songIds.map { id ->
            id to musicRepository.deleteSong(id)
        }
    }
}
