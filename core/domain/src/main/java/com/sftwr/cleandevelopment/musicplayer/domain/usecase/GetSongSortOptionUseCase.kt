package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import com.sftwr.cleandevelopment.musicplayer.domain.repository.SongSortPreferencesRepository
import com.sftwr.cleandevelopment.musicplayer.model.SongSortOption
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Use case to observe persisted song sorting preference for a specific screen scope.
 */
class GetSongSortOptionUseCase @Inject constructor(
    private val repository: SongSortPreferencesRepository
) {
    operator fun invoke(scopeKey: String): Flow<SongSortOption> {
        return repository.getSortOption(scopeKey)
    }
}
