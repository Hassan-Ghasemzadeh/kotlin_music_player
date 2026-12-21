package com.sftwr.cleandevelopment.musicplayer.library.presentation.home

import android.net.TestUri
import com.sftwr.cleandevelopment.musicplayer.domain.ad.AdManager
import com.sftwr.cleandevelopment.musicplayer.domain.model.Album
import com.sftwr.cleandevelopment.musicplayer.domain.model.Artist
import com.sftwr.cleandevelopment.musicplayer.domain.model.FolderItem
import com.sftwr.cleandevelopment.musicplayer.domain.model.GenreItem
import com.sftwr.cleandevelopment.musicplayer.domain.model.Song
import com.sftwr.cleandevelopment.musicplayer.domain.repository.DeleteResult
import com.sftwr.cleandevelopment.musicplayer.domain.repository.MusicRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.UpdateTagResult
import com.sftwr.cleandevelopment.musicplayer.domain.model.AppLanguage
import com.sftwr.cleandevelopment.musicplayer.domain.model.AppSettings
import com.sftwr.cleandevelopment.musicplayer.domain.model.ColorPalette
import com.sftwr.cleandevelopment.musicplayer.domain.model.EqualizerPreset
import com.sftwr.cleandevelopment.musicplayer.domain.model.ReplayGainMode
import com.sftwr.cleandevelopment.musicplayer.domain.repository.SettingsRepository
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetDeviceSongsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetGenresUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetSettingsUseCase
import com.sftwr.cleandevelopment.musicplayer.library.presentation.home.viewmodel.HomeUiEvent
import com.sftwr.cleandevelopment.musicplayer.library.presentation.home.viewmodel.HomeViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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
class HomeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val songsFlow = MutableStateFlow<List<Song>>(emptyList())
    private val genresFlow = MutableStateFlow<List<GenreItem>>(emptyList())
    private var syncCount = 0

    private val dummyUri = TestUri()

    private val fakeRepository = object : MusicRepository {
        override fun getDeviceSongs(): Flow<List<Song>> = songsFlow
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

    private val fakeAdManager = object : AdManager {
        override val isAdFree: StateFlow<Boolean> = MutableStateFlow(false)
        override val isInitialized: StateFlow<Boolean> = MutableStateFlow(true)
        override fun initialize() {}
        override fun setUserConsent(activityContext: android.content.Context?, userConsent: Boolean) {}
        override fun setAdFree(isAdFree: Boolean) {}
        override fun requestBannerAd(
            zoneId: String,
            activityContext: android.content.Context?,
            onSuccess: (adId: String) -> Unit,
            onFailure: (error: String) -> Unit
        ) {}
        override fun requestNativeAd(
            zoneId: String,
            activityContext: android.content.Context?,
            onSuccess: (adId: String) -> Unit,
            onFailure: (error: String) -> Unit
        ) {}
        override fun requestRewardedAd(
            zoneId: String,
            activityContext: android.content.Context?,
            onSuccess: (adId: String) -> Unit,
            onFailure: (error: String) -> Unit
        ) {}
        override fun showRewardedAd(
            adId: String,
            activityContext: android.content.Context?,
            onRewarded: () -> Unit,
            onError: (error: String) -> Unit,
            onClosed: () -> Unit
        ) {}
        override fun destroyBannerAd(zoneId: String) {}
        override fun destroyNativeAd(zoneId: String) {}
    }

    private val getDeviceSongsUseCase = GetDeviceSongsUseCase(fakeRepository)
    private val getGenresUseCase = GetGenresUseCase(fakeRepository)

    private val fakeSettingsFlow = MutableStateFlow(AppSettings())
    private val fakeSettingsRepo = object : SettingsRepository {
        override fun getSettings(): Flow<AppSettings> = fakeSettingsFlow
        override fun getInitialSettings(): AppSettings = fakeSettingsFlow.value
        override suspend fun updateLanguage(language: AppLanguage) {}
        override suspend fun updateColorPalette(palette: ColorPalette) {}
        override suspend fun updateGlassmorphicStyle(enabled: Boolean) {}
        override suspend fun updateAlbumArtworkEnabled(enabled: Boolean) {}
        override suspend fun updateShowAlbumArt(enabled: Boolean) {}
        override suspend fun updatePlaybackSpeed(speed: Float) {}
        override suspend fun updatePlaybackPitch(pitch: Float) {}
        override suspend fun updateCrossfadeDuration(seconds: Int) {}
        override suspend fun updateSkipSilence(enabled: Boolean) {}
        override suspend fun updateDefaultEqualizerPreset(preset: EqualizerPreset) {}
        override suspend fun updateDefaultEqualizerPreset(preset: String) {}
        override suspend fun updateEqualizerBandCount(bandCount: Int) {}
        override suspend fun updateCircularVisualizerType(typeKey: String) {}
        override suspend fun updateReplayGainMode(mode: ReplayGainMode) {}
        override suspend fun addExcludedFolder(path: String) {}
        override suspend fun removeExcludedFolder(path: String) {}
        override suspend fun updateMinTrackDuration(seconds: Int) {}
        override suspend fun updateLockscreenControls(enabled: Boolean) {}
        override suspend fun updateLockScreenPlayerEnabled(enabled: Boolean) {}
        override suspend fun updateLockScreenTurnScreenOn(enabled: Boolean) {}
        override suspend fun updateBatteryOptimizationPromptDismissed(dismissed: Boolean) {
            fakeSettingsFlow.value = fakeSettingsFlow.value.copy(batteryOptimizationPromptDismissed = dismissed)
        }
        override suspend fun updateScreenOffPlayback(enabled: Boolean) {}
        override suspend fun updateHeadsetControls(enabled: Boolean) {}
        override suspend fun updateAllowExternalDevicePlayback(enabled: Boolean) {}
        override suspend fun updateShakeToSkip(enabled: Boolean) {}
        override suspend fun updateSwipeArtworkToSkip(enabled: Boolean) {}
    }
    private val getSettingsUseCase = GetSettingsUseCase(fakeSettingsRepo)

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
    fun init_triggersDeviceSync() = runTest {
        HomeViewModel(
            getDeviceSongsUseCase = getDeviceSongsUseCase,
            getGenresUseCase = getGenresUseCase,
            getSettingsUseCase = getSettingsUseCase,
            settingsRepository = fakeSettingsRepo,
            musicRepository = fakeRepository,
            adManager = fakeAdManager
        )
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(syncCount >= 1)
    }

    @Test
    fun homeSectionCounts_calculateCorrectlyFromSongsAndGenres() = runTest {
        val sampleSongs = listOf(
            Song(id = 1, title = "Song A", artist = "Artist 1", album = "Album A", albumId = 100, contentUri = "content://test", duration = 180000L, path = "/storage/emulated/0/Music/Pop/songA.mp3", genre = "Pop", isFavorite = true),
            Song(id = 2, title = "Song B", artist = "Artist 1", album = "Album A", albumId = 100, contentUri = "content://test", duration = 180000L, path = "/storage/emulated/0/Music/Pop/songB.mp3", genre = "Pop", isFavorite = false),
            Song(id = 3, title = "Song C", artist = "Artist 2", album = "Album B", albumId = 200, contentUri = "content://test", duration = 180000L, path = "/storage/emulated/0/Music/Rock/songC.mp3", genre = "Rock", isFavorite = true)
        )
        val sampleGenres = listOf(
            GenreItem(name = "Pop", trackCount = 2),
            GenreItem(name = "Rock", trackCount = 1)
        )

        songsFlow.value = sampleSongs
        genresFlow.value = sampleGenres

        val viewModel = HomeViewModel(
            getDeviceSongsUseCase = getDeviceSongsUseCase,
            getGenresUseCase = getGenresUseCase,
            getSettingsUseCase = getSettingsUseCase,
            settingsRepository = fakeSettingsRepo,
            musicRepository = fakeRepository,
            adManager = fakeAdManager
        )

        backgroundScope.launch { viewModel.songsState.collect {} }
        backgroundScope.launch { viewModel.trackCount.collect {} }
        backgroundScope.launch { viewModel.albumCount.collect {} }
        backgroundScope.launch { viewModel.artistCount.collect {} }
        backgroundScope.launch { viewModel.favoriteCount.collect {} }
        backgroundScope.launch { viewModel.folderCount.collect {} }
        backgroundScope.launch { viewModel.genreCount.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(3, viewModel.trackCount.value)
        assertEquals(2, viewModel.albumCount.value)
        assertEquals(2, viewModel.artistCount.value)
        assertEquals(2, viewModel.favoriteCount.value)
        assertEquals(2, viewModel.folderCount.value)
        assertEquals(2, viewModel.genreCount.value)
    }

    @Test
    fun favoriteToggling_updatesFavoriteCountReflectively() = runTest {
        val initialSongs = listOf(
            Song(id = 1, title = "Song 1", artist = "Artist 1", album = "Album 1", albumId = 10, contentUri = "content://test", duration = 180000L, isFavorite = false),
            Song(id = 2, title = "Song 2", artist = "Artist 1", album = "Album 1", albumId = 10, contentUri = "content://test", duration = 180000L, isFavorite = false)
        )
        songsFlow.value = initialSongs

        val viewModel = HomeViewModel(
            getDeviceSongsUseCase = getDeviceSongsUseCase,
            getGenresUseCase = getGenresUseCase,
            getSettingsUseCase = getSettingsUseCase,
            settingsRepository = fakeSettingsRepo,
            musicRepository = fakeRepository,
            adManager = fakeAdManager
        )

        backgroundScope.launch { viewModel.songsState.collect {} }
        backgroundScope.launch { viewModel.favoriteCount.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(0, viewModel.favoriteCount.value)

        // Toggle favorite on Song 1
        val updatedSongs = listOf(
            Song(id = 1, title = "Song 1", artist = "Artist 1", album = "Album 1", albumId = 10, contentUri = "content://test", duration = 180000L, isFavorite = true),
            Song(id = 2, title = "Song 2", artist = "Artist 1", album = "Album 1", albumId = 10, contentUri = "content://test", duration = 180000L, isFavorite = false)
        )
        songsFlow.value = updatedSongs
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, viewModel.favoriteCount.value)
    }

    @Test
    fun uiEvents_emittedCorrectlyOnUserActions() = runTest {
        val viewModel = HomeViewModel(
            getDeviceSongsUseCase = getDeviceSongsUseCase,
            getGenresUseCase = getGenresUseCase,
            getSettingsUseCase = getSettingsUseCase,
            settingsRepository = fakeSettingsRepo,
            musicRepository = fakeRepository,
            adManager = fakeAdManager
        )

        val emittedEvents = mutableListOf<HomeUiEvent>()
        backgroundScope.launch {
            viewModel.uiEvent.collect { emittedEvents.add(it) }
        }

        viewModel.onSearchClicked()
        viewModel.onSongPlayClicked("123")
        viewModel.onPlaylistClicked("Rock Classics")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(3, emittedEvents.size)
        assertTrue(emittedEvents[0] is HomeUiEvent.NavigateToSearch)
        assertEquals("123", (emittedEvents[1] as HomeUiEvent.NavigateToPlayer).songId)
        assertEquals("Rock Classics", (emittedEvents[2] as HomeUiEvent.OpenPlaylist).playlistTitle)
    }

    @Test
    fun dismissBatteryOptimizationPrompt_updatesStateAndPersistsDismissal() = runTest {
        val viewModel = HomeViewModel(
            getDeviceSongsUseCase = getDeviceSongsUseCase,
            getGenresUseCase = getGenresUseCase,
            getSettingsUseCase = getSettingsUseCase,
            settingsRepository = fakeSettingsRepo,
            musicRepository = fakeRepository,
            adManager = fakeAdManager
        )

        viewModel.dismissBatteryOptimizationPrompt(doNotAskAgain = true)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.showBatteryOptimizationPrompt)
        assertTrue(fakeSettingsFlow.value.batteryOptimizationPromptDismissed)
    }
}
