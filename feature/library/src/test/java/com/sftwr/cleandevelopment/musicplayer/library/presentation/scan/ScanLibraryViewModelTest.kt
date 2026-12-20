package com.sftwr.cleandevelopment.musicplayer.library.presentation.scan

import com.sftwr.cleandevelopment.musicplayer.domain.model.Album
import com.sftwr.cleandevelopment.musicplayer.domain.model.AppLanguage
import com.sftwr.cleandevelopment.musicplayer.domain.model.AppSettings
import com.sftwr.cleandevelopment.musicplayer.domain.model.Artist
import com.sftwr.cleandevelopment.musicplayer.domain.model.ColorPalette
import com.sftwr.cleandevelopment.musicplayer.domain.model.EqualizerPreset
import com.sftwr.cleandevelopment.musicplayer.domain.model.FolderItem
import com.sftwr.cleandevelopment.musicplayer.domain.model.GenreItem
import com.sftwr.cleandevelopment.musicplayer.domain.model.ReplayGainMode
import com.sftwr.cleandevelopment.musicplayer.domain.model.ScanProgress
import com.sftwr.cleandevelopment.musicplayer.domain.model.Song
import com.sftwr.cleandevelopment.musicplayer.domain.repository.DeleteResult
import com.sftwr.cleandevelopment.musicplayer.domain.repository.MediaScanRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.MusicRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.SettingsRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.UpdateTagResult
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetScanningProgressUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.ScanMediaUseCase
import com.sftwr.cleandevelopment.musicplayer.library.presentation.scan.viewmodel.ScanLibraryEvent
import com.sftwr.cleandevelopment.musicplayer.library.presentation.scan.viewmodel.ScanLibraryViewModel
import com.sftwr.cleandevelopment.musicplayer.library.presentation.scan.viewmodel.ScanState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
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
class ScanLibraryViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeScanRepository: FakeMediaScanRepositoryForLibrary
    private lateinit var fakeMusicRepository: FakeMusicRepositoryForLibrary
    private lateinit var fakeSettingsRepository: FakeSettingsRepositoryForLibrary
    private lateinit var scanMediaUseCase: ScanMediaUseCase
    private lateinit var getScanningProgressUseCase: GetScanningProgressUseCase

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeScanRepository = FakeMediaScanRepositoryForLibrary()
        fakeMusicRepository = FakeMusicRepositoryForLibrary()
        fakeSettingsRepository = FakeSettingsRepositoryForLibrary()
        scanMediaUseCase = ScanMediaUseCase(fakeScanRepository)
        getScanningProgressUseCase = GetScanningProgressUseCase(fakeScanRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun uiState_initialization_populatesLibraryStatsAndSettings() = runTest {
        val viewModel = ScanLibraryViewModel(
            scanMediaUseCase = scanMediaUseCase,
            getScanningProgressUseCase = getScanningProgressUseCase,
            musicRepository = fakeMusicRepository,
            mediaScanRepository = fakeScanRepository,
            settingsRepository = fakeSettingsRepository
        )

        backgroundScope.launch { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(ScanState.IDLE, viewModel.uiState.value.scanState)
        assertEquals(3, viewModel.uiState.value.songCount)
        assertEquals(2, viewModel.uiState.value.albumCount)
        assertEquals(1, viewModel.uiState.value.artistCount)
        assertEquals(60, viewModel.uiState.value.minDurationSeconds)
        assertEquals(50, viewModel.uiState.value.minSizeKb)
        assertTrue(viewModel.uiState.value.excludeRingtones)
    }

    @Test
    fun onEvent_StartScan_triggersScanProgressState() = runTest {
        val viewModel = ScanLibraryViewModel(
            scanMediaUseCase = scanMediaUseCase,
            getScanningProgressUseCase = getScanningProgressUseCase,
            musicRepository = fakeMusicRepository,
            mediaScanRepository = fakeScanRepository,
            settingsRepository = fakeSettingsRepository
        )

        backgroundScope.launch { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onEvent(ScanLibraryEvent.StartScan)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(ScanState.COMPLETED, viewModel.uiState.value.scanState)
        assertEquals(25, viewModel.uiState.value.totalScanned)
        assertEquals(5, viewModel.uiState.value.addedCount)
        assertEquals(2, viewModel.uiState.value.filteredCount)
    }

    @Test
    fun onEvent_StopScan_cancelsScanAndResetsToIdle() = runTest {
        val viewModel = ScanLibraryViewModel(
            scanMediaUseCase = scanMediaUseCase,
            getScanningProgressUseCase = getScanningProgressUseCase,
            musicRepository = fakeMusicRepository,
            mediaScanRepository = fakeScanRepository,
            settingsRepository = fakeSettingsRepository
        )

        backgroundScope.launch { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onEvent(ScanLibraryEvent.StopScan)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(ScanState.IDLE, viewModel.uiState.value.scanState)
    }

    @Test
    fun onEvent_SetFilters_updatesUiStateAndSettings() = runTest {
        val viewModel = ScanLibraryViewModel(
            scanMediaUseCase = scanMediaUseCase,
            getScanningProgressUseCase = getScanningProgressUseCase,
            musicRepository = fakeMusicRepository,
            mediaScanRepository = fakeScanRepository,
            settingsRepository = fakeSettingsRepository
        )

        backgroundScope.launch { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onEvent(ScanLibraryEvent.SetMinDurationSeconds(90))
        viewModel.onEvent(ScanLibraryEvent.SetMinSizeKb(100))
        viewModel.onEvent(ScanLibraryEvent.SetExcludeRingtones(false))
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(90, viewModel.uiState.value.minDurationSeconds)
        assertEquals(100, viewModel.uiState.value.minSizeKb)
        assertFalse(viewModel.uiState.value.excludeRingtones)
    }

    @Test
    fun onEvent_TargetFolder_updatesSelectedFolderPath() = runTest {
        val viewModel = ScanLibraryViewModel(
            scanMediaUseCase = scanMediaUseCase,
            getScanningProgressUseCase = getScanningProgressUseCase,
            musicRepository = fakeMusicRepository,
            mediaScanRepository = fakeScanRepository,
            settingsRepository = fakeSettingsRepository
        )

        backgroundScope.launch { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onEvent(ScanLibraryEvent.OnFolderSelected("/storage/emulated/0/Music/Custom"))
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("/storage/emulated/0/Music/Custom", viewModel.uiState.value.selectedFolderPath)

        viewModel.onEvent(ScanLibraryEvent.OnClearFolderSelected)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.selectedFolderPath)
    }
}

class FakeMediaScanRepositoryForLibrary : MediaScanRepository {
    private val _progress = MutableStateFlow(ScanProgress())

    override fun getScanningProgress(): Flow<ScanProgress> = _progress

    override suspend fun startScan(
        targetFolderPath: String?,
        isMinDurationFilterEnabled: Boolean,
        minDurationSeconds: Int,
        isMinSizeFilterEnabled: Boolean,
        minSizeKb: Int,
        excludeRingtones: Boolean
    ) {
        _progress.value = ScanProgress(isScanning = true, currentPath = "/storage/emulated/0/Music", scannedCount = 10, totalScanned = 10)
        _progress.value = ScanProgress(isScanning = false, isCompleted = true, currentPath = "", scannedCount = 20, totalScanned = 25, addedCount = 5, filteredCount = 2)
    }

    override fun cancelScan() {
        _progress.value = ScanProgress()
    }

    override fun resetScanState() {
        _progress.value = ScanProgress()
    }
}

class FakeMusicRepositoryForLibrary : MusicRepository {
    private val mockUri: android.net.Uri = android.net.TestUri()
    private val dummySongs = listOf(
        Song(id = 1L, title = "Track 1", artist = "Artist 1", album = "Album 1", albumId = 1L, contentUri = "content://test", duration = 180000L, size = 5000000L, path = "/path/1.mp3", year = "2023", genre = "Rock"),
        Song(id = 2L, title = "Track 2", artist = "Artist 1", album = "Album 1", albumId = 1L, contentUri = "content://test", duration = 200000L, size = 6000000L, path = "/path/2.mp3", year = "2023", genre = "Rock"),
        Song(id = 3L, title = "Track 3", artist = "Artist 1", album = "Album 2", albumId = 2L, contentUri = "content://test", duration = 220000L, size = 7000000L, path = "/path/3.mp3", year = "2023", genre = "Pop")
    )

    private val dummyAlbums = listOf(
        Album(albumId = 1L, title = "Album 1", artist = "Artist 1", trackCount = 2),
        Album(albumId = 2L, title = "Album 2", artist = "Artist 1", trackCount = 1)
    )

    private val dummyArtists = listOf(
        Artist(name = "Artist 1", trackCount = 3, albumCount = 2)
    )

    override fun getDeviceSongs(): Flow<List<Song>> = flowOf(dummySongs)
    override fun getAlbums(): Flow<List<Album>> = flowOf(dummyAlbums)
    override fun getAlbumSongs(albumId: Long): Flow<List<Song>> = flowOf(dummySongs)
    override fun getArtists(): Flow<List<Artist>> = flowOf(dummyArtists)
    override fun getArtistSongs(artistName: String): Flow<List<Song>> = flowOf(dummySongs)
    override fun getArtistAlbums(artistName: String): Flow<List<Album>> = flowOf(dummyAlbums)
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

class FakeSettingsRepositoryForLibrary : SettingsRepository {
    private val _settings = MutableStateFlow(
        AppSettings(
            scanMinDurationSeconds = 60,
            scanMinSizeKb = 50,
            scanExcludeRingtones = true,
            scanTargetFolderPath = null
        )
    )

    override fun getSettings(): Flow<AppSettings> = _settings
    override fun getInitialSettings(): AppSettings = _settings.value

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

    override suspend fun updateScanMinDurationSeconds(seconds: Int) {
        _settings.value = _settings.value.copy(scanMinDurationSeconds = seconds)
    }

    override suspend fun updateScanMinSizeKb(kb: Int) {
        _settings.value = _settings.value.copy(scanMinSizeKb = kb)
    }

    override suspend fun updateScanExcludeRingtones(exclude: Boolean) {
        _settings.value = _settings.value.copy(scanExcludeRingtones = exclude)
    }

    override suspend fun updateScanTargetFolderPath(path: String?) {
        _settings.value = _settings.value.copy(scanTargetFolderPath = path)
    }

    override suspend fun updateLockscreenControls(enabled: Boolean) {}
    override suspend fun updateScreenOffPlayback(enabled: Boolean) {}
    override suspend fun updateHeadsetControls(enabled: Boolean) {}
    override suspend fun updateAllowExternalDevicePlayback(enabled: Boolean) {}
    override suspend fun updateShakeToSkip(enabled: Boolean) {}
    override suspend fun updateSwipeArtworkToSkip(enabled: Boolean) {}
}
