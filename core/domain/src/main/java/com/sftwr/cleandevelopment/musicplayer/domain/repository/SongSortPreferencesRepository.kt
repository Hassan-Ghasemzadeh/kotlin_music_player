package com.sftwr.cleandevelopment.musicplayer.domain.repository

import com.sftwr.cleandevelopment.musicplayer.model.SongSortOption
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface defining scope-aware song sort preference operations.
 */
interface SongSortPreferencesRepository {
    fun getSortOption(scopeKey: String): Flow<SongSortOption>
    suspend fun saveSortOption(scopeKey: String, option: SongSortOption)
}
