package com.sftwr.cleandevelopment.musicplayer.library.presentation.permissions

import com.sftwr.cleandevelopment.musicplayer.domain.model.AppLanguage
import com.sftwr.cleandevelopment.musicplayer.domain.model.AppSettings
import com.sftwr.cleandevelopment.musicplayer.domain.model.ColorPalette
import com.sftwr.cleandevelopment.musicplayer.domain.model.EqualizerPreset
import com.sftwr.cleandevelopment.musicplayer.domain.model.PermissionItem
import com.sftwr.cleandevelopment.musicplayer.domain.model.PermissionStatus
import com.sftwr.cleandevelopment.musicplayer.domain.model.ReplayGainMode
import com.sftwr.cleandevelopment.musicplayer.domain.repository.PermissionRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.SettingsRepository
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.CheckPermissionsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetSettingsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.UpdateControlsSettingsUseCase
import com.sftwr.cleandevelopment.musicplayer.library.presentation.permissions.viewmodel.PermissionsViewModel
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
class PermissionsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeRepository: FakePermissionRepositoryForViewModel
    private lateinit var checkPermissionsUseCase: CheckPermissionsUseCase
    private lateinit var getSettingsUseCase: GetSettingsUseCase
    private lateinit var updateControlsSettingsUseCase: UpdateControlsSettingsUseCase

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeRepository = FakePermissionRepositoryForViewModel()
        checkPermissionsUseCase = CheckPermissionsUseCase(fakeRepository)
        val fakeSettingsRepo = FakeSettingsRepositoryForPermissions()
        getSettingsUseCase = GetSettingsUseCase(fakeSettingsRepo)
        updateControlsSettingsUseCase = UpdateControlsSettingsUseCase(fakeSettingsRepo)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun uiState_initialStateReflectsPermissionStatuses() = runTest {
        val viewModel = PermissionsViewModel(checkPermissionsUseCase, getSettingsUseCase, updateControlsSettingsUseCase)
        backgroundScope.launch { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.permissions.size)
        assertFalse(viewModel.uiState.value.allGranted)
    }

    @Test
    fun refreshPermissions_whenAllGranted_updatesAllGrantedToTrue() = runTest {
        val viewModel = PermissionsViewModel(checkPermissionsUseCase, getSettingsUseCase, updateControlsSettingsUseCase)
        backgroundScope.launch { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        fakeRepository.grantAll()
        viewModel.refreshPermissions()
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.allGranted)
    }
}

class FakePermissionRepositoryForViewModel : PermissionRepository {
    private var allGrantedState = false

    fun grantAll() {
        allGrantedState = true
    }

    override fun getRequiredPermissions(): List<PermissionItem> {
        val status = if (allGrantedState) PermissionStatus.GRANTED else PermissionStatus.DENIED
        return listOf(
            PermissionItem(
                permission = "android.permission.READ_MEDIA_AUDIO",
                title = "Audio Access",
                description = "Scan audio files",
                status = PermissionStatus.GRANTED
            ),
            PermissionItem(
                permission = "android.permission.POST_NOTIFICATIONS",
                title = "Notifications",
                description = "Playback controls",
                status = status
            )
        )
    }

    override fun checkPermissionStatus(permission: String): PermissionStatus {
        return if (allGrantedState || permission == "android.permission.READ_MEDIA_AUDIO") {
            PermissionStatus.GRANTED
        } else {
            PermissionStatus.DENIED
        }
    }
}

private class FakeSettingsRepositoryForPermissions : SettingsRepository {
    private val settingsFlow = MutableStateFlow(AppSettings())
    override fun getSettings(): Flow<AppSettings> = settingsFlow
    override fun getInitialSettings(): AppSettings = settingsFlow.value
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
    override suspend fun updateLockScreenPlayerEnabled(enabled: Boolean) {
        settingsFlow.value = settingsFlow.value.copy(lockScreenPlayerEnabled = enabled)
    }
    override suspend fun updateLockScreenTurnScreenOn(enabled: Boolean) {
        settingsFlow.value = settingsFlow.value.copy(lockScreenTurnScreenOnEnabled = enabled)
    }
    override suspend fun updateScreenOffPlayback(enabled: Boolean) {}
    override suspend fun updateHeadsetControls(enabled: Boolean) {}
    override suspend fun updateAllowExternalDevicePlayback(enabled: Boolean) {}
    override suspend fun updateShakeToSkip(enabled: Boolean) {}
    override suspend fun updateSwipeArtworkToSkip(enabled: Boolean) {}
}
