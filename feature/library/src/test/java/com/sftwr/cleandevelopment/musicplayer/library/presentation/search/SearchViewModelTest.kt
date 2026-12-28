package com.sftwr.cleandevelopment.musicplayer.library.presentation.search

import android.app.Application
import com.sftwr.cleandevelopment.musicplayer.domain.model.Album
import com.sftwr.cleandevelopment.musicplayer.domain.model.Artist
import com.sftwr.cleandevelopment.musicplayer.domain.model.CustomPlaylistBackupInfo
import com.sftwr.cleandevelopment.musicplayer.domain.model.FolderItem
import com.sftwr.cleandevelopment.musicplayer.domain.model.GenreItem
import com.sftwr.cleandevelopment.musicplayer.domain.model.Playlist
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistImportAnalysis
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistRestoreResult
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistType
import com.sftwr.cleandevelopment.musicplayer.domain.model.RestoreConflictPolicy
import com.sftwr.cleandevelopment.musicplayer.domain.model.SearchCategory
import com.sftwr.cleandevelopment.musicplayer.domain.model.Song
import com.sftwr.cleandevelopment.musicplayer.domain.repository.DeleteResult
import com.sftwr.cleandevelopment.musicplayer.domain.repository.MusicRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.PlaylistRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.UpdateTagResult
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.AddSongToPlaylistUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetAlbumsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetArtistsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetDeviceSongsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetGenresUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetPlaylistsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.SearchMediaUseCase
import com.sftwr.cleandevelopment.musicplayer.library.core.manager.PlayerController
import com.sftwr.cleandevelopment.musicplayer.library.presentation.search.viewmodel.SearchPlayerUiEvent
import com.sftwr.cleandevelopment.musicplayer.library.presentation.search.viewmodel.SearchViewModel
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val songsFlow = MutableStateFlow<List<Song>>(emptyList())
    private val albumsFlow = MutableStateFlow<List<Album>>(emptyList())
    private val artistsFlow = MutableStateFlow<List<Artist>>(emptyList())
    private val genresFlow = MutableStateFlow<List<GenreItem>>(emptyList())
    private val playlistsFlow = MutableStateFlow<List<Playlist>>(emptyList())

    private val fakeMusicRepository = object : MusicRepository {
        override fun getDeviceSongs(): Flow<List<Song>> = songsFlow
        override fun getAlbums(): Flow<List<Album>> = albumsFlow
        override fun getAlbumSongs(albumId: Long): Flow<List<Song>> = error("Not implemented")
        override fun getArtists(): Flow<List<Artist>> = artistsFlow
        override fun getArtistSongs(artistName: String): Flow<List<Song>> = error("Not implemented")
        override fun getArtistAlbums(artistName: String): Flow<List<Album>> = error("Not implemented")
        override fun getGenres(): Flow<List<GenreItem>> = genresFlow
        override fun getGenreSongs(genreName: String): Flow<List<Song>> = error("Not implemented")
        override fun getFolders(): Flow<List<FolderItem>> = error("Not implemented")
        override fun getFolderSongs(folderPath: String): Flow<List<Song>> = error("Not implemented")
        override suspend fun searchSongs(query: String): List<Song> = emptyList()
        override suspend fun deleteSong(songId: Long): DeleteResult = DeleteResult.Success
        override suspend fun updateSongTags(
            songId: Long, title: String, artist: String, album: String, year: String, genre: String
        ): UpdateTagResult = UpdateTagResult.Success

        override suspend fun syncWithDevice() {}
    }

    private val fakePlaylistRepository = object : PlaylistRepository {
        override fun getPlaylists(): Flow<List<Playlist>> = playlistsFlow
        override fun getPlaylistSongs(playlistId: Long, playlistType: PlaylistType): Flow<List<Song>> = error("Not implemented")
        override suspend fun createCustomPlaylist(name: String, songIds: List<Long>): Long = 1L
        override suspend fun renameCustomPlaylist(playlistId: Long, name: String) {}
        override suspend fun deleteCustomPlaylist(playlistId: Long) {}
        override suspend fun addSongToPlaylist(playlistId: Long, songId: Long) {}
        override suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long) {}
        override fun getFavoriteAlbums(): Flow<List<Album>> = error("Not implemented")
        override fun getFavoriteArtists(): Flow<List<Artist>> = error("Not implemented")
        override fun getFavoriteGenres(): Flow<List<GenreItem>> = error("Not implemented")
        override suspend fun toggleFavorite(songId: Long, isFavorite: Boolean) {}
        override suspend fun toggleAlbumFavorite(albumId: Long, isFavorite: Boolean) {}
        override suspend fun toggleArtistFavorite(artistName: String, isFavorite: Boolean) {}
        override suspend fun toggleGenreFavorite(genreName: String, isFavorite: Boolean) {}
        override suspend fun recordSongPlayed(songId: Long) {}
        override fun getCustomPlaylistsForBackup(): Flow<List<CustomPlaylistBackupInfo>> = error("Not implemented")
        override suspend fun exportCustomPlaylists(playlistIds: List<Long>, uri: Any) {}
        override suspend fun analyzeCustomPlaylistsImport(uri: Any): PlaylistImportAnalysis = error("Not implemented")
        override suspend fun importCustomPlaylists(
            uri: Any, defaultPolicy: RestoreConflictPolicy, playlistPolicies: Map<String, RestoreConflictPolicy>, onProgress: ((current: Int, total: Int) -> Unit)?
        ): PlaylistRestoreResult = error("Not implemented")
    }

    private val fakePlayerController = object : PlayerController {
        override val currentSong = MutableStateFlow<SongUiModel?>(null)
        override val isPlaying = MutableStateFlow(false)
        override val hasNext = true
        override val hasPrevious = true
        override fun togglePlayPause() {}
        override fun playNext() {}
        override fun playPrevious() {}
        override fun seekTo(positionMs: Long) {}
        override fun getCurrentPosition(): Long = 0L
        override suspend fun deleteSong(songId: Long): DeleteResult = DeleteResult.Success
        override suspend fun playSongById(songId: String, songsList: List<SongUiModel>?) {}
    }

    private val context = Application()

    private val getDeviceSongsUseCase = GetDeviceSongsUseCase(fakeMusicRepository)
    private val getAlbumsUseCase = GetAlbumsUseCase(fakeMusicRepository)
    private val getArtistsUseCase = GetArtistsUseCase(fakeMusicRepository)
    private val getGenresUseCase = GetGenresUseCase(fakeMusicRepository)
    private val getPlaylistsUseCase = GetPlaylistsUseCase(fakePlaylistRepository)
    private val searchMediaUseCase = SearchMediaUseCase()
    private val addSongToPlaylistUseCase = AddSongToPlaylistUseCase(fakePlaylistRepository)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun queryChanged_filtersMultiCategoryResults() = runTest {
        songsFlow.value = listOf(Song(1L, "Midnight City", "M83", "Hurry Up", 10L, 200000L))
        albumsFlow.value = listOf(Album(10L, "Midnight Memories", "One Direction", 14))
        artistsFlow.value = listOf(Artist("Midnight Oil", 10, 2))
        genresFlow.value = listOf(GenreItem("Pop", 20))
        playlistsFlow.value = listOf(Playlist.Custom(100L, "Midnight Chill", 5))

        val viewModel = SearchViewModel(
            getDeviceSongsUseCase,
            getAlbumsUseCase,
            getArtistsUseCase,
            getGenresUseCase,
            getPlaylistsUseCase,
            searchMediaUseCase,
            addSongToPlaylistUseCase,
            fakePlaylistRepository,
            fakePlayerController,
            context
        )

        backgroundScope.launch { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onQueryChanged("Midnight")
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isSearching)
        assertEquals(1, state.matchingSongs.size)
        assertEquals(1, state.matchingAlbums.size)
        assertEquals(1, state.matchingArtists.size)
        assertEquals(0, state.matchingGenres.size)
        assertEquals(1, state.matchingPlaylists.size)
        assertEquals(4, state.totalResultCount)
    }

    @Test
    fun categorySelected_updatesFilterAndResults() = runTest {
        songsFlow.value = listOf(Song(1L, "Midnight City", "M83", "Hurry Up", 10L, 200000L))
        albumsFlow.value = listOf(Album(10L, "Midnight Memories", "One Direction", 14))

        val viewModel = SearchViewModel(
            getDeviceSongsUseCase,
            getAlbumsUseCase,
            getArtistsUseCase,
            getGenresUseCase,
            getPlaylistsUseCase,
            searchMediaUseCase,
            addSongToPlaylistUseCase,
            fakePlaylistRepository,
            fakePlayerController,
            context
        )

        backgroundScope.launch { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onQueryChanged("Midnight")
        viewModel.onCategorySelected(SearchCategory.ALBUMS)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(SearchCategory.ALBUMS, state.selectedCategory)
        assertEquals(0, state.matchingSongs.size)
        assertEquals(1, state.matchingAlbums.size)
    }

    @Test
    fun onActionButtonClicked_dispatchesEvent() = runTest {
        val viewModel = SearchViewModel(
            getDeviceSongsUseCase,
            getAlbumsUseCase,
            getArtistsUseCase,
            getGenresUseCase,
            getPlaylistsUseCase,
            searchMediaUseCase,
            addSongToPlaylistUseCase,
            fakePlaylistRepository,
            fakePlayerController,
            context
        )

        viewModel.onActionButtonClicked()
        val event = viewModel.deleteEvent.first()
        assertTrue(event is SearchPlayerUiEvent.ActionButtonClicked)
    }

    @Test
    fun openAndCloseAddToPlaylistDialog_updatesTargetSongState() = runTest {
        val viewModel = SearchViewModel(
            getDeviceSongsUseCase,
            getAlbumsUseCase,
            getArtistsUseCase,
            getGenresUseCase,
            getPlaylistsUseCase,
            searchMediaUseCase,
            addSongToPlaylistUseCase,
            fakePlaylistRepository,
            fakePlayerController,
            context
        )

        backgroundScope.launch { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        val sampleSong = SongUiModel(
            id = "1",
            title = "Title",
            artist = "Artist",
            album = "Album",
            year = "2023",
            genre = "Pop",
            duration = "3:00",
            uri = "path"
        )

        viewModel.openAddToPlaylistDialog(sampleSong)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(sampleSong, viewModel.uiState.value.targetSongForPlaylist)

        viewModel.closeAddToPlaylistDialog()
        testDispatcher.scheduler.advanceUntilIdle()
        assertNull(viewModel.uiState.value.targetSongForPlaylist)
    }

    @Test
    fun clearQuery_resetsQueryAndResults() = runTest {
        songsFlow.value = listOf(Song(1L, "Midnight City", "M83", "Hurry Up", 10L, 200000L))
        val viewModel = SearchViewModel(
            getDeviceSongsUseCase,
            getAlbumsUseCase,
            getArtistsUseCase,
            getGenresUseCase,
            getPlaylistsUseCase,
            searchMediaUseCase,
            addSongToPlaylistUseCase,
            fakePlaylistRepository,
            fakePlayerController,
            context
        )

        backgroundScope.launch { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onQueryChanged("Midnight")
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isSearching)

        viewModel.onClearQuery()
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isSearching)
        assertEquals("", state.query)
        assertTrue(state.matchingSongs.isEmpty())
    }
}
