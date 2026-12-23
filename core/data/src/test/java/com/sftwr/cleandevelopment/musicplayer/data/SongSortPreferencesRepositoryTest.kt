package com.sftwr.cleandevelopment.musicplayer.data

import com.sftwr.cleandevelopment.musicplayer.domain.repository.SongSortPreferencesRepository
import com.sftwr.cleandevelopment.musicplayer.model.SongSortField
import com.sftwr.cleandevelopment.musicplayer.model.SongSortOption
import com.sftwr.cleandevelopment.musicplayer.model.SortDirection
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SongSortPreferencesRepositoryTest {

    private lateinit var repository: SongSortPreferencesRepository

    @Before
    fun setUp() {
        repository = FakeSongSortPreferencesRepository()
    }

    @Test
    fun getSortOption_returnsDefaultWhenEmpty() = runTest {
        val option = repository.getSortOption("tracks").first()
        assertEquals(SongSortOption(SongSortField.ALPHABETICAL, SortDirection.ASCENDING), option)
    }

    @Test
    fun saveSortOption_persistsPerScopeOption() = runTest {
        val tracksOption = SongSortOption(SongSortField.DURATION, SortDirection.DESCENDING)
        val favoritesOption = SongSortOption(SongSortField.YEAR, SortDirection.ASCENDING)

        repository.saveSortOption("tracks", tracksOption)
        repository.saveSortOption("favorites", favoritesOption)

        val retrievedTracks = repository.getSortOption("tracks").first()
        val retrievedFavorites = repository.getSortOption("favorites").first()

        assertEquals(tracksOption, retrievedTracks)
        assertEquals(favoritesOption, retrievedFavorites)
    }
}

private class FakeSongSortPreferencesRepository : SongSortPreferencesRepository {
    private val store = MutableStateFlow<Map<String, SongSortOption>>(emptyMap())

    override fun getSortOption(scopeKey: String): Flow<SongSortOption> {
        return store.map { map ->
            map[scopeKey] ?: SongSortOption(SongSortField.ALPHABETICAL, SortDirection.ASCENDING)
        }
    }

    override suspend fun saveSortOption(scopeKey: String, option: SongSortOption) {
        val current = store.value.toMutableMap()
        current[scopeKey] = option
        store.value = current
    }
}
