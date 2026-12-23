package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import com.sftwr.cleandevelopment.musicplayer.domain.repository.SongSortPreferencesRepository
import com.sftwr.cleandevelopment.musicplayer.model.SongSortOption
import javax.inject.Inject

/**
 * Use case to persist song sorting preference for a specific screen scope.
 */
class SaveSongSortOptionUseCase @Inject constructor(
    private val repository: SongSortPreferencesRepository
) {
    suspend operator fun invoke(scopeKey: String, option: SongSortOption) {
        repository.saveSortOption(scopeKey, option)
    }
}
