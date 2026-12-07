package com.sftwr.cleandevelopment.musicplayer.library.presentation.genres

import com.sftwr.cleandevelopment.musicplayer.domain.model.Album
import com.sftwr.cleandevelopment.musicplayer.domain.model.Artist
import com.sftwr.cleandevelopment.musicplayer.domain.model.FolderItem
import com.sftwr.cleandevelopment.musicplayer.domain.model.GenreItem
import com.sftwr.cleandevelopment.musicplayer.domain.model.Song
import com.sftwr.cleandevelopment.musicplayer.domain.repository.DeleteResult
import com.sftwr.cleandevelopment.musicplayer.domain.repository.MusicRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.UpdateTagResult
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetGenresUseCase
import com.sftwr.cleandevelopment.musicplayer.library.presentation.genres.viewmodel.GenresViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GenresViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val genresFlow = MutableStateFlow<List<GenreItem>>(emptyList())
    private var syncCount = 0

    private val fakeRepository = object : MusicRepository {
        override fun getDeviceSongs(): Flow<List<Song>> = error("Not implemented")
        override fun getAlbums(): Flow<List<Album>> = error("Not implemented")
        override fun getAlbumSongs(albumId: Long): Flow<List<Song>> = error("Not implemented")
        override fun getArtists(): Flow<List<Artist>> = error("Not implemented")
        override fun getArtistSongs(artistName: String): Flow<List<Song>> = error("Not implemented")
        override fun getArtistAlbums(artistName: String): Flow<List<Album>> = error("Not implemented")
        override fun getGenres(): Flow<List<GenreItem>> = genresFlow
        override fun getGenreSongs(genreName: String): Flow<List<Song>> = error("Not implemented")
        override fun getFolders(): Flow<List<FolderItem>> = error("Not implemented")
        override fun getFolderSongs(folderPath: String): Flow<List<Song>> = error("Not implemented")
        override suspend fun searchSongs(query: String): List<Song> = emptyList()
        override suspend fun deleteSong(songId: Long): DeleteResult = DeleteResult.Success
        override suspend fun updateSongTags(
            songId: Long,
            title: String,
            artist: String,
            album: String,
            year: String,
            genre: String
        ): UpdateTagResult = UpdateTagResult.Success

        override suspend fun syncWithDevice() {
            syncCount++
        }
    }

    private val getGenresUseCase = GetGenresUseCase(fakeRepository)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        syncCount = 0
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun uiState_initialState_triggersDeviceSyncAndEmitsGenres() = runTest {
        val sampleGenres = listOf(
            GenreItem(name = "Pop", trackCount = 15),
            GenreItem(name = "Jazz", trackCount = 7)
        )
        genresFlow.value = sampleGenres

        val viewModel = GenresViewModel(getGenresUseCase, fakeRepository)
        backgroundScope.launch { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(2, state.genres.size)
        assertEquals("Pop", state.genres[0].name)
        assertFalse(state.isLoading)
        assertTrue(syncCount >= 1)
    }

    @Test
    fun loadGenres_initiallyEmptyThenPopulatedOnPermissionGrantOrRetry() = runTest {
        genresFlow.value = emptyList()

        val viewModel = GenresViewModel(getGenresUseCase, fakeRepository)
        backgroundScope.launch { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        var state = viewModel.uiState.value
        assertTrue(state.genres.isEmpty())
        assertFalse(state.isLoading)

        // Simulate permission granted & MediaStore populated with genres
        val sampleGenres = listOf(
            GenreItem(name = "Rock", trackCount = 20),
            GenreItem(name = "Hip-Hop", trackCount = 12)
        )
        genresFlow.value = sampleGenres

        // Trigger retry / re-sync
        viewModel.loadGenres()
        testDispatcher.scheduler.advanceUntilIdle()

        state = viewModel.uiState.value
        assertEquals(2, state.genres.size)
        assertEquals("Rock", state.genres[0].name)
        assertFalse(state.isLoading)
        assertTrue(syncCount >= 2)
    }

    @Test
    fun searchQuery_filtersGenresCorrectly() = runTest {
        val sampleGenres = listOf(
            GenreItem(name = "Pop", trackCount = 15),
            GenreItem(name = "Jazz", trackCount = 7),
            GenreItem(name = "Rock", trackCount = 10)
        )
        genresFlow.value = sampleGenres

        val viewModel = GenresViewModel(getGenresUseCase, fakeRepository)
        backgroundScope.launch { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onSearchQueryChanged("Jazz")
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.genres.size)
        assertEquals("Jazz", state.genres[0].name)
    }

    @Test
    fun searchQuery_caseInsensitiveFiltering() = runTest {
        val sampleGenres = listOf(
            GenreItem(name = "Classical", trackCount = 5),
            GenreItem(name = "Electronic", trackCount = 8)
        )
        genresFlow.value = sampleGenres

        val viewModel = GenresViewModel(getGenresUseCase, fakeRepository)
        backgroundScope.launch { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onSearchQueryChanged("CLASSICAL")
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.genres.size)
        assertEquals("Classical", state.genres[0].name)
    }
}
