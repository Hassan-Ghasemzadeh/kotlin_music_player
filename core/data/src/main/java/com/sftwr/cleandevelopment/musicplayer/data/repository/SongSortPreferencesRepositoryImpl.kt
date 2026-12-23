package com.sftwr.cleandevelopment.musicplayer.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sftwr.cleandevelopment.musicplayer.domain.repository.SongSortPreferencesRepository
import com.sftwr.cleandevelopment.musicplayer.model.SongSortField
import com.sftwr.cleandevelopment.musicplayer.model.SongSortOption
import com.sftwr.cleandevelopment.musicplayer.model.SortDirection
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.songSortDataStore: DataStore<Preferences> by preferencesDataStore(name = "song_sort_preferences")

/**
 * DataStore-backed implementation of [SongSortPreferencesRepository] providing persistent,
 * per-screen scope song sorting options isolated from general settings repository.
 */
@Singleton
class SongSortPreferencesRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : SongSortPreferencesRepository {

    override fun getSortOption(scopeKey: String): Flow<SongSortOption> {
        val prefKey = stringPreferencesKey("sort_option_$scopeKey")
        return context.songSortDataStore.data.map { preferences ->
            val rawValue = preferences[prefKey]
            parseSortOption(rawValue)
        }
    }

    override suspend fun saveSortOption(scopeKey: String, option: SongSortOption) {
        val prefKey = stringPreferencesKey("sort_option_$scopeKey")
        val rawValue = "${option.field.name}:${option.direction.name}"
        context.songSortDataStore.edit { preferences ->
            preferences[prefKey] = rawValue
        }
    }

    private fun parseSortOption(rawValue: String?): SongSortOption {
        if (rawValue == null || rawValue.isBlank()) {
            return SongSortOption()
        }
        val parts = rawValue.split(":")
        if (parts.size != 2) {
            return SongSortOption()
        }
        val field = try {
            SongSortField.valueOf(parts[0])
        } catch (_: Exception) {
            SongSortField.ALPHABETICAL
        }
        val direction = try {
            SortDirection.valueOf(parts[1])
        } catch (_: Exception) {
            SortDirection.ASCENDING
        }
        return SongSortOption(field, direction)
    }
}
