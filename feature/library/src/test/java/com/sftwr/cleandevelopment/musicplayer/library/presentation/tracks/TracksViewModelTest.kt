package com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks

import android.app.Application
import android.content.Context
import androidx.lifecycle.SavedStateHandle
import com.sftwr.cleandevelopment.musicplayer.domain.ad.AdManager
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
import com.sftwr.cleandevelopment.musicplayer.domain.model.Song
import com.sftwr.cleandevelopment.musicplayer.domain.repository.DeleteResult
import com.sftwr.cleandevelopment.musicplayer.domain.repository.MusicRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.PlaylistRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.SongSortPreferencesRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.UpdateTagResult
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.AddSongToPlaylistUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetPlaylistsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetSongSortOptionUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.SaveSongSortOptionUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.ShuffleTracksUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.SortSongsUseCase
import com.sftwr.cleandevelopment.musicplayer.library.core.manager.PlayerController
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.viewmodel.TracksViewModel
import com.sftwr.cleandevelopment.musicplayer.model.SongSortOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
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
class TracksViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val context: Context = Application()

    private val sampleSongs = listOf(
        Song(id = 1L, title = "Song 1", artist = "Artist A", album = "Album 1", duration = 180000L, path = "/path/1", albumId = 1L),
        Song(id = 2L, title = "Song 2", artist = "Artist B", album = "Album 2", duration = 200000L, path = "/path/2", albumId = 2L)
    )

    private val songsFlow = MutableStateFlow(sampleSongs)

    private val fakeMusicRepository = object : MusicRepository {
        override fun getDeviceSongs(): Flow<List<Song>> = songsFlow
        override fun getAlbums(): Flow<List<Album>> = flowOf(emptyList())
        override fun getAlbumSongs(albumId: Long): Flow<List<Song>> = flowOf(emptyList())
        override fun getArtists(): Flow<List<Artist>> = flowOf(emptyList())
        override fun getArtistSongs(artistName: String): Flow<List<Song>> = flowOf(emptyList())
        override fun getArtistAlbums(artistName: String): Flow<List<Album>> = flowOf(emptyList())
        override fun getGenres(): Flow<List<GenreItem>> = flowOf(emptyList())
        override fun getGenreSongs(genreName: String): Flow<List<Song>> = flowOf(emptyList())
        override fun getFolders(): Flow<List<FolderItem>> = flowOf(emptyList())
        override fun getFolderSongs(folderPath: String): Flow<List<Song>> = flowOf(emptyList())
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

        override suspend fun syncWithDevice() {}
    }

    private val fakePlaylistRepository = object : PlaylistRepository {
        override fun getPlaylists(): Flow<List<Playlist>> = flowOf(emptyList())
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

    private val fakeSortRepo = object : SongSortPreferencesRepository {
        private val sortFlow = MutableStateFlow(SongSortOption())
        override fun getSortOption(scopeKey: String): Flow<SongSortOption> = sortFlow
        override suspend fun saveSortOption(scopeKey: String, option: SongSortOption) {
            sortFlow.value = option
        }
    }

    private val fakePlayerController = object : PlayerController {
        private val _isSelectionMode = MutableStateFlow(false)
        override val currentSong = MutableStateFlow<SongUiModel?>(null)
        override val isPlaying = MutableStateFlow(false)
        override val isSelectionModeActive: StateFlow<Boolean> = _isSelectionMode
        override fun setSelectionModeActive(active: Boolean) {
            _isSelectionMode.value = active
        }
        override fun togglePlayPause() {}
        override fun playNext() {}
        override fun playPrevious() {}
    }

    private val fakeAdManager = object : AdManager {
        override val isAdFree: StateFlow<Boolean> = MutableStateFlow(false)
        override val isInitialized: StateFlow<Boolean> = MutableStateFlow(true)
        override fun initialize() {}
        override fun setUserConsent(activityContext: Context?, userConsent: Boolean) {}
        override fun setAdFree(isAdFree: Boolean) {}
        override fun requestBannerAd(zoneId: String, activityContext: Context?, onSuccess: (String) -> Unit, onFailure: (String) -> Unit) {}
        override fun requestNativeAd(zoneId: String, activityContext: Context?, onSuccess: (String) -> Unit, onFailure: (String) -> Unit) {}
        override fun requestRewardedAd(zoneId: String, activityContext: Context?, onSuccess: (String) -> Unit, onFailure: (String) -> Unit) {}
        override fun showRewardedAd(adId: String, activityContext: Context?, onRewarded: () -> Unit, onError: (String) -> Unit, onClosed: () -> Unit) {}
        override fun destroyBannerAd(zoneId: String) {}
        override fun destroyNativeAd(zoneId: String) {}
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): TracksViewModel {
        return TracksViewModel(
            context = context,
            musicRepository = fakeMusicRepository,
            playlistRepository = fakePlaylistRepository,
            getPlaylistsUseCase = GetPlaylistsUseCase(fakePlaylistRepository),
            addSongToPlaylistUseCase = AddSongToPlaylistUseCase(fakePlaylistRepository),
            getSongSortOptionUseCase = GetSongSortOptionUseCase(fakeSortRepo),
            saveSongSortOptionUseCase = SaveSongSortOptionUseCase(fakeSortRepo),
            sortSongsUseCase = SortSongsUseCase(),
            shuffleTracksUseCase = ShuffleTracksUseCase(),
            playerManager = fakePlayerController,
            savedStateHandle = SavedStateHandle(),
            adManager = fakeAdManager
        )
    }

    @Test
    fun `deselecting last selected item keeps selection mode true and toggles bottom bar state to false`() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        // 1. Long-press song "1" to enter selection mode
        viewModel.onSongLongClick("1")
        testDispatcher.scheduler.advanceUntilIdle()

        var state = viewModel.uiState.value.multiSelectState
        assertTrue(state.isSelectionMode)
        assertTrue(state.isSelected("1"))
        assertEquals(1, state.selectedCount)

        // Bottom bar visible when isSelectionMode == true && selectedIds.isNotEmpty()
        var isBottomBarVisible = state.isSelectionMode && state.selectedIds.isNotEmpty()
        assertTrue(isBottomBarVisible)

        // 2. Toggle song "1" off (deselecting the last selected item)
        viewModel.onSongSelectToggle("1")
        testDispatcher.scheduler.advanceUntilIdle()

        state = viewModel.uiState.value.multiSelectState
        assertTrue(state.isSelectionMode) // Selection mode MUST remain true
        assertFalse(state.isSelected("1"))
        assertEquals(0, state.selectedCount)
        assertTrue(state.selectedIds.isEmpty())

        // Bottom bar visibility state toggles to false when selectedIds is empty
        isBottomBarVisible = state.isSelectionMode && state.selectedIds.isNotEmpty()
        assertFalse(isBottomBarVisible)

        // 3. Select song "2" while still in selection mode
        viewModel.onSongSelectToggle("2")
        testDispatcher.scheduler.advanceUntilIdle()

        state = viewModel.uiState.value.multiSelectState
        assertTrue(state.isSelectionMode)
        assertTrue(state.isSelected("2"))
        assertEquals(1, state.selectedCount)

        isBottomBarVisible = state.isSelectionMode && state.selectedIds.isNotEmpty()
        assertTrue(isBottomBarVisible)

        // 4. Explicit clear selection
        viewModel.onClearSelection()
        testDispatcher.scheduler.advanceUntilIdle()

        state = viewModel.uiState.value.multiSelectState
        assertFalse(state.isSelectionMode)
        assertEquals(0, state.selectedCount)
        isBottomBarVisible = state.isSelectionMode && state.selectedIds.isNotEmpty()
        assertFalse(isBottomBarVisible)
    }
}
