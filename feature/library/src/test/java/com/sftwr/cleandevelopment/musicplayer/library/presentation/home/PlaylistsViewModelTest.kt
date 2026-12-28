package com.sftwr.cleandevelopment.musicplayer.library.presentation.home

import android.net.TestUri
import com.sftwr.cleandevelopment.musicplayer.domain.model.Album
import com.sftwr.cleandevelopment.musicplayer.domain.model.Artist
import com.sftwr.cleandevelopment.musicplayer.domain.model.CustomPlaylistBackupInfo
import com.sftwr.cleandevelopment.musicplayer.domain.model.FolderItem
import com.sftwr.cleandevelopment.musicplayer.domain.model.GenreItem
import com.sftwr.cleandevelopment.musicplayer.domain.model.Playlist
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistMenuAction
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistType
import com.sftwr.cleandevelopment.musicplayer.domain.model.Song
import com.sftwr.cleandevelopment.musicplayer.domain.repository.DeleteResult
import com.sftwr.cleandevelopment.musicplayer.domain.repository.MusicRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.PlaylistRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.UpdateTagResult
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.CreateCustomPlaylistUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetDeviceSongsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetPlaylistsUseCase
import com.sftwr.cleandevelopment.musicplayer.library.presentation.home.viewmodel.PlaylistsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlaylistsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val playlistsFlow = MutableStateFlow<List<Playlist>>(emptyList())
    private val songsFlow = MutableStateFlow<List<Song>>(emptyList())

    private var createdPlaylistName: String? = null
    private var createdSongIds: List<Long>? = null

    private val dummyUri = TestUri()

    private val fakePlaylistRepository = object : PlaylistRepository {
        override fun getPlaylists(): Flow<List<Playlist>> = playlistsFlow
        override fun getPlaylistSongs(playlistId: Long, playlistType: PlaylistType): Flow<List<Song>> = emptyFlow()
        override fun getFavoriteAlbums(): Flow<List<Album>> = emptyFlow()
        override fun getFavoriteArtists(): Flow<List<Artist>> = emptyFlow()
        override fun getFavoriteGenres(): Flow<List<GenreItem>> = emptyFlow()
        override suspend fun createCustomPlaylist(name: String, songIds: List<Long>): Long {
            createdPlaylistName = name
            createdSongIds = songIds
            return 10L
        }
        override suspend fun renameCustomPlaylist(playlistId: Long, name: String) {}
        override suspend fun deleteCustomPlaylist(playlistId: Long) {}
        override suspend fun addSongToPlaylist(playlistId: Long, songId: Long) {}
        override suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long) {}
        override suspend fun toggleFavorite(songId: Long, isFavorite: Boolean) {}
        override suspend fun toggleAlbumFavorite(albumId: Long, isFavorite: Boolean) {}
        override suspend fun toggleArtistFavorite(artistName: String, isFavorite: Boolean) {}
        override suspend fun toggleGenreFavorite(genreName: String, isFavorite: Boolean) {}
        override suspend fun recordSongPlayed(songId: Long) {}
        override fun getCustomPlaylistsForBackup(): Flow<List<CustomPlaylistBackupInfo>> = emptyFlow()
        override suspend fun exportCustomPlaylists(playlistIds: List<Long>, uri: Any) {}
        override suspend fun analyzeCustomPlaylistsImport(uri: Any): com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistImportAnalysis = error("Not implemented")
        override suspend fun importCustomPlaylists(
            uri: Any,
            defaultPolicy: com.sftwr.cleandevelopment.musicplayer.domain.model.RestoreConflictPolicy,
            playlistPolicies: Map<String, com.sftwr.cleandevelopment.musicplayer.domain.model.RestoreConflictPolicy>,
            onProgress: ((current: Int, total: Int) -> Unit)?
        ): com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistRestoreResult = com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistRestoreResult(importedCount = 0, mergedCount = 0, skippedCount = 0, replacedCount = 0, totalTracksAdded = 0)
    }

    private val fakeMusicRepository = object : MusicRepository {
        override fun getDeviceSongs(): Flow<List<Song>> = songsFlow
        override fun getAlbums(): Flow<List<Album>> = emptyFlow()
        override fun getAlbumSongs(albumId: Long): Flow<List<Song>> = emptyFlow()
        override fun getArtists(): Flow<List<Artist>> = emptyFlow()
        override fun getArtistSongs(artistName: String): Flow<List<Song>> = emptyFlow()
        override fun getArtistAlbums(artistName: String): Flow<List<Album>> = emptyFlow()
        override fun getGenres(): Flow<List<GenreItem>> = emptyFlow()
        override fun getGenreSongs(genreName: String): Flow<List<Song>> = emptyFlow()
        override fun getFolders(): Flow<List<FolderItem>> = emptyFlow()
        override fun getFolderSongs(folderPath: String): Flow<List<Song>> = emptyFlow()
        override suspend fun searchSongs(query: String): List<Song> = emptyList()
        override suspend fun deleteSong(songId: Long): DeleteResult = DeleteResult.Success
        override suspend fun updateSongTags(songId: Long, title: String, artist: String, album: String, year: String, genre: String): UpdateTagResult = UpdateTagResult.Success
        override suspend fun syncWithDevice() {}
    }

    private val getPlaylistsUseCase = GetPlaylistsUseCase(fakePlaylistRepository)
    private val getDeviceSongsUseCase = GetDeviceSongsUseCase(fakeMusicRepository)
    private val createCustomPlaylistUseCase = CreateCustomPlaylistUseCase(fakePlaylistRepository)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        createdPlaylistName = null
        createdSongIds = null
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun playlists_mapsDefaultAndCustomPlaylistsCorrectly() = runTest {
        val samplePlaylists = listOf(
            Playlist.Default(id = -1L, name = "Recently Added", trackCount = 10, type = PlaylistType.RECENTLY_ADDED),
            Playlist.Default(id = -4L, name = "Favorites", trackCount = 5, type = PlaylistType.FAVORITES),
            Playlist.Custom(id = 100L, name = "My Workout", trackCount = 15)
        )
        playlistsFlow.value = samplePlaylists
        songsFlow.value = emptyList()

        val viewModel = PlaylistsViewModel(
            getPlaylistsUseCase = getPlaylistsUseCase,
            getDeviceSongsUseCase = getDeviceSongsUseCase,
            createCustomPlaylistUseCase = createCustomPlaylistUseCase
        )

        backgroundScope.launch { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(3, state.playlists.size)
        // System playlists stay pinned at top ("Recently Added", "Favorites"), custom playlists sorted below ("My Workout")
        assertEquals("Recently Added", state.playlists[0].title)
        assertTrue(state.playlists[0].isDefault)
        assertEquals("Favorites", state.playlists[1].title)
        assertTrue(state.playlists[1].isDefault)
        assertEquals("My Workout", state.playlists[2].title)
        assertFalse(state.playlists[2].isDefault)
    }

    @Test
    fun playlistCreationFlow_validatesNameAndTransitionsToTrackSelection() = runTest {
        val viewModel = PlaylistsViewModel(
            getPlaylistsUseCase = getPlaylistsUseCase,
            getDeviceSongsUseCase = getDeviceSongsUseCase,
            createCustomPlaylistUseCase = createCustomPlaylistUseCase
        )

        backgroundScope.launch { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        // Open dialog
        viewModel.onAddPlaylistClick()
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isNameDialogVisible)

        // Enter empty name and attempt proceed -> error
        viewModel.onPlaylistNameChanged("   ")
        viewModel.onProceedToTrackSelection()
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.nameError)
        assertFalse(viewModel.uiState.value.isTrackSelectionVisible)

        // Enter valid name and proceed -> success transition
        viewModel.onPlaylistNameChanged("Chill Beats")
        viewModel.onProceedToTrackSelection()
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.nameError)
        assertFalse(viewModel.uiState.value.isNameDialogVisible)
        assertTrue(viewModel.uiState.value.isTrackSelectionVisible)
    }

    @Test
    fun trackSelection_togglesSelectionAndSelectAll() = runTest {
        val sampleSongs = listOf(
            Song(id = 101L, title = "Track 1", artist = "Artist 1", album = "Album 1", albumId = 1L, contentUri = "content://test", duration = 180000L),
            Song(id = 102L, title = "Track 2", artist = "Artist 2", album = "Album 2", albumId = 2L, contentUri = "content://test", duration = 180000L)
        )
        songsFlow.value = sampleSongs

        val viewModel = PlaylistsViewModel(
            getPlaylistsUseCase = getPlaylistsUseCase,
            getDeviceSongsUseCase = getDeviceSongsUseCase,
            createCustomPlaylistUseCase = createCustomPlaylistUseCase
        )

        backgroundScope.launch { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        // Toggle single song selection
        viewModel.onToggleSongSelection(101L)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(setOf(101L), viewModel.uiState.value.selectedSongIds)

        // Toggle select all
        viewModel.onToggleSelectAll(listOf(101L, 102L))
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(setOf(101L, 102L), viewModel.uiState.value.selectedSongIds)
    }

    @Test
    fun confirmCreatePlaylist_executesUseCaseAndDismissesDialog() = runTest {
        val viewModel = PlaylistsViewModel(
            getPlaylistsUseCase = getPlaylistsUseCase,
            getDeviceSongsUseCase = getDeviceSongsUseCase,
            createCustomPlaylistUseCase = createCustomPlaylistUseCase
        )

        backgroundScope.launch { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onAddPlaylistClick()
        viewModel.onPlaylistNameChanged("Road Trip")
        viewModel.onProceedToTrackSelection()
        viewModel.onToggleSongSelection(101L)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.confirmCreatePlaylist()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Road Trip", createdPlaylistName)
        assertEquals(listOf(101L), createdSongIds)
        assertFalse(viewModel.uiState.value.isNameDialogVisible)
        assertFalse(viewModel.uiState.value.isTrackSelectionVisible)
    }

    @Test
    fun playlistMenu_opensAndClosesCorrectly() = runTest {
        val viewModel = PlaylistsViewModel(
            getPlaylistsUseCase = getPlaylistsUseCase,
            getDeviceSongsUseCase = getDeviceSongsUseCase,
            createCustomPlaylistUseCase = createCustomPlaylistUseCase
        )

        backgroundScope.launch { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onOpenPlaylistMenu(100L)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(100L, viewModel.uiState.value.activeMenuPlaylistId)

        viewModel.onDismissPlaylistMenu()
        testDispatcher.scheduler.advanceUntilIdle()
        assertNull(viewModel.uiState.value.activeMenuPlaylistId)
    }

    @Test
    fun renameAction_setsRenameTargetPlaylist() = runTest {
        val customPlaylist = Playlist.Custom(id = 100L, name = "My List", trackCount = 2)
        playlistsFlow.value = listOf(customPlaylist)

        val viewModel = PlaylistsViewModel(
            getPlaylistsUseCase = getPlaylistsUseCase,
            getDeviceSongsUseCase = getDeviceSongsUseCase,
            createCustomPlaylistUseCase = createCustomPlaylistUseCase
        )

        backgroundScope.launch { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        val item = viewModel.uiState.value.playlists.first()
        viewModel.onPlaylistActionSelected(item, PlaylistMenuAction.RENAME)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("My List", viewModel.uiState.value.renameInputName)
        assertEquals(item, viewModel.uiState.value.renameTargetPlaylist)
    }

    @Test
    fun deleteAction_setsDeleteTargetPlaylist() = runTest {
        val customPlaylist = Playlist.Custom(id = 100L, name = "My List", trackCount = 2)
        playlistsFlow.value = listOf(customPlaylist)

        val viewModel = PlaylistsViewModel(
            getPlaylistsUseCase = getPlaylistsUseCase,
            getDeviceSongsUseCase = getDeviceSongsUseCase,
            createCustomPlaylistUseCase = createCustomPlaylistUseCase
        )

        backgroundScope.launch { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        val item = viewModel.uiState.value.playlists.first()
        viewModel.onPlaylistActionSelected(item, PlaylistMenuAction.DELETE)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(item, viewModel.uiState.value.deleteTargetPlaylist)
    }

    @Test
    fun sortOption_defaultsToAlphabeticalAscending() = runTest {
        val viewModel = PlaylistsViewModel(
            getPlaylistsUseCase = getPlaylistsUseCase,
            getDeviceSongsUseCase = getDeviceSongsUseCase,
            createCustomPlaylistUseCase = createCustomPlaylistUseCase
        )

        backgroundScope.launch { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(com.sftwr.cleandevelopment.musicplayer.model.PlaylistSortOption.Field.ALPHABETICAL, state.sortOption.field)
        assertEquals(com.sftwr.cleandevelopment.musicplayer.model.SortDirection.ASCENDING, state.sortOption.direction)
        assertTrue(state.showAlphabetIndex)
    }

    @Test
    fun onSortOptionSelected_updatesSortOptionAndDirection() = runTest {
        val viewModel = PlaylistsViewModel(
            getPlaylistsUseCase = getPlaylistsUseCase,
            getDeviceSongsUseCase = getDeviceSongsUseCase,
            createCustomPlaylistUseCase = createCustomPlaylistUseCase
        )

        backgroundScope.launch { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        // Change to DATE_ADDED -> Alphabet index hides
        viewModel.onSortOptionSelected(com.sftwr.cleandevelopment.musicplayer.model.PlaylistSortOption.Field.DATE_ADDED)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(com.sftwr.cleandevelopment.musicplayer.model.PlaylistSortOption.Field.DATE_ADDED, viewModel.uiState.value.sortOption.field)
        assertFalse(viewModel.uiState.value.showAlphabetIndex)

        // Select DATE_ADDED again -> toggles direction to DESCENDING
        viewModel.onSortOptionSelected(com.sftwr.cleandevelopment.musicplayer.model.PlaylistSortOption.Field.DATE_ADDED)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(com.sftwr.cleandevelopment.musicplayer.model.SortDirection.DESCENDING, viewModel.uiState.value.sortOption.direction)
    }

    @Test
    fun backupAndRestore_togglesBackupRestoreDialog() = runTest {
        val viewModel = PlaylistsViewModel(
            getPlaylistsUseCase = getPlaylistsUseCase,
            getDeviceSongsUseCase = getDeviceSongsUseCase,
            createCustomPlaylistUseCase = createCustomPlaylistUseCase
        )

        backgroundScope.launch { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.showBackupRestoreDialog)

        viewModel.onBackupClick()
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value.showBackupRestoreDialog)

        viewModel.onDismissBackupRestoreDialog()
        testDispatcher.scheduler.advanceUntilIdle()
        assertFalse(viewModel.uiState.value.showBackupRestoreDialog)
    }
}
