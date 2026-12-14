package com.sftwr.cleandevelopment.musicplayer.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sftwr.cleandevelopment.musicplayer.domain.model.AppLanguage
import com.sftwr.cleandevelopment.musicplayer.domain.model.AppSettings
import com.sftwr.cleandevelopment.musicplayer.domain.model.ColorPalette
import com.sftwr.cleandevelopment.musicplayer.domain.model.ReplayGainMode
import com.sftwr.cleandevelopment.musicplayer.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

import com.sftwr.cleandevelopment.musicplayer.domain.model.EqualizerPreset

private val Context.appSettingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "music_player_app_settings")

/**
 * Production implementation of [SettingsRepository] backed by Jetpack DataStore Preferences.
 */
@Singleton
class SettingsRepositoryImpl @Inject constructor(
    @param:ApplicationContext private val context: Context
) : SettingsRepository {

    private object PreferencesKeys {
        val LANGUAGE = stringPreferencesKey("app_language")
        val COLOR_PALETTE = stringPreferencesKey("color_palette")
        val GLASSMORPHIC_ENABLED = booleanPreferencesKey("glassmorphic_enabled")
        val ALBUM_ARTWORK_ENABLED = booleanPreferencesKey("album_artwork_enabled")
        val SHOW_ALBUM_ART = booleanPreferencesKey("show_album_art")

        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val PLAYBACK_PITCH = floatPreferencesKey("playback_pitch")
        val CROSSFADE_SECONDS = intPreferencesKey("crossfade_seconds")
        val CROSSFADE_DURATION = intPreferencesKey("crossfade_duration")
        val SKIP_SILENCE = booleanPreferencesKey("skip_silence")
        val DEFAULT_EQUALIZER_PRESET = stringPreferencesKey("default_eq_preset")
        val DEFAULT_EQ_PRESET = DEFAULT_EQUALIZER_PRESET
        val EQUALIZER_BAND_COUNT = intPreferencesKey("equalizer_band_count")
        val SELECTED_VISUALIZER = stringPreferencesKey("selected_visualizer")
        val CIRCULAR_VISUALIZER_TYPE = stringPreferencesKey("circular_visualizer_type")
        val REPLAY_GAIN_MODE = stringPreferencesKey("replay_gain_mode")

        val EXCLUDED_FOLDERS = stringSetPreferencesKey("excluded_folders")
        val MIN_TRACK_DURATION = intPreferencesKey("min_track_duration")
        val SCAN_MIN_DURATION_ENABLED = booleanPreferencesKey("scan_min_duration_enabled")
        val SCAN_MIN_DURATION = intPreferencesKey("scan_min_duration")
        val SCAN_MIN_SIZE_ENABLED = booleanPreferencesKey("scan_min_size_enabled")
        val SCAN_MIN_SIZE_KB = intPreferencesKey("scan_min_size_kb")
        val SCAN_EXCLUDE_RINGTONES = booleanPreferencesKey("scan_exclude_ringtones")
        val SCAN_TARGET_FOLDER_PATH = stringPreferencesKey("scan_target_folder_path")

        val LOCKSCREEN_CONTROLS = booleanPreferencesKey("lockscreen_controls")
        val LOCKSCREEN_CONTROLS_ENABLED = booleanPreferencesKey("lockscreen_controls_enabled")
        val LOCK_SCREEN_PLAYER_ENABLED = booleanPreferencesKey("lock_screen_player_enabled")
        val LOCK_SCREEN_TURN_SCREEN_ON_ENABLED = booleanPreferencesKey("lock_screen_turn_screen_on_enabled")
        val LOCK_SCREEN_TURN_SCREEN_ON = booleanPreferencesKey("lock_screen_turn_screen_on")
        val BATTERY_OPTIMIZATION_PROMPT_DISMISSED = booleanPreferencesKey("battery_optimization_prompt_dismissed")
        val SCREEN_OFF_PLAYBACK = booleanPreferencesKey("screen_off_playback")
        val SCREEN_OFF_PLAYBACK_ENABLED = booleanPreferencesKey("screen_off_playback_enabled")
        val HEADSET_CONTROLS = booleanPreferencesKey("headset_controls")
        val HEADSET_CONTROLS_ENABLED = booleanPreferencesKey("headset_controls_enabled")
        val ALLOW_EXTERNAL_DEVICE_PLAYBACK = booleanPreferencesKey("allow_external_device_playback")
        val EXTERNAL_DEVICE_PLAYBACK_ENABLED = booleanPreferencesKey("external_device_playback_enabled")
        val SHAKE_TO_SKIP = booleanPreferencesKey("shake_to_skip")
        val SWIPE_ARTWORK_TO_SKIP_ENABLED = booleanPreferencesKey("swipe_artwork_to_skip_enabled")
    }

    private val quickCachePrefs by lazy {
        context.getSharedPreferences("music_player_quick_cache", Context.MODE_PRIVATE)
    }

    override fun getInitialSettings(): AppSettings {
        val cachedLangCode = quickCachePrefs.getString("app_language", null)
        val cachedPaletteId = quickCachePrefs.getString("color_palette", null)
        val cachedVisualizer = quickCachePrefs.getString("selected_visualizer", null)
        val language = if (cachedLangCode != null) AppLanguage.fromCode(cachedLangCode) else AppLanguage.ENGLISH
        val palette = if (cachedPaletteId != null) ColorPalette.fromId(cachedPaletteId) else ColorPalette.NEON_DARK
        val selectedViz = cachedVisualizer ?: "fantasy_planet"
        return AppSettings(
            language = language,
            colorPalette = palette,
            selectedVisualizer = selectedViz
        )
    }

    override fun getSettings(): Flow<AppSettings> {
        return context.appSettingsDataStore.data.map { preferences ->
            val langCode = preferences[PreferencesKeys.LANGUAGE] ?: "en"
            val paletteId = preferences[PreferencesKeys.COLOR_PALETTE] ?: ColorPalette.NEON_DARK.id
            val selectedViz = preferences[PreferencesKeys.SELECTED_VISUALIZER]
                ?: preferences[PreferencesKeys.CIRCULAR_VISUALIZER_TYPE]
                ?: "fantasy_planet"
            quickCachePrefs.edit()
                .putString("app_language", langCode)
                .putString("color_palette", paletteId)
                .putString("selected_visualizer", selectedViz)
                .apply()

            val albumArtEnabled = preferences[PreferencesKeys.ALBUM_ARTWORK_ENABLED]
                ?: preferences[PreferencesKeys.SHOW_ALBUM_ART]
                ?: true
            val rawPreset = preferences[PreferencesKeys.DEFAULT_EQUALIZER_PRESET]
                ?: preferences[PreferencesKeys.DEFAULT_EQ_PRESET]
                ?: EqualizerPreset.FLAT.name
            val lockscreenEnabled = preferences[PreferencesKeys.LOCKSCREEN_CONTROLS_ENABLED]
                ?: preferences[PreferencesKeys.LOCKSCREEN_CONTROLS]
                ?: true
            val screenOffEnabled = preferences[PreferencesKeys.SCREEN_OFF_PLAYBACK_ENABLED]
                ?: preferences[PreferencesKeys.SCREEN_OFF_PLAYBACK]
                ?: true
            val headsetEnabled = preferences[PreferencesKeys.HEADSET_CONTROLS_ENABLED]
                ?: preferences[PreferencesKeys.HEADSET_CONTROLS]
                ?: true
            val externalDeviceEnabled = preferences[PreferencesKeys.EXTERNAL_DEVICE_PLAYBACK_ENABLED]
                ?: preferences[PreferencesKeys.ALLOW_EXTERNAL_DEVICE_PLAYBACK]
                ?: true
            AppSettings(
                language = AppLanguage.fromCode(langCode),
                colorPalette = ColorPalette.fromId(paletteId),
                glassmorphicStyleEnabled = preferences[PreferencesKeys.GLASSMORPHIC_ENABLED] ?: true,
                isAlbumArtworkEnabled = albumArtEnabled,
                playbackSpeed = preferences[PreferencesKeys.PLAYBACK_SPEED] ?: 1.0f,
                playbackPitch = preferences[PreferencesKeys.PLAYBACK_PITCH] ?: 1.0f,
                crossfadeDurationSeconds = preferences[PreferencesKeys.CROSSFADE_DURATION] 
                    ?: preferences[PreferencesKeys.CROSSFADE_SECONDS] 
                    ?: 0,
                skipSilenceEnabled = preferences[PreferencesKeys.SKIP_SILENCE] ?: false,
                defaultEqualizerPreset = EqualizerPreset.fromName(rawPreset),
                equalizerBandCount = preferences[PreferencesKeys.EQUALIZER_BAND_COUNT] ?: 5,
                selectedVisualizer = selectedViz,
                circularVisualizerType = preferences[PreferencesKeys.CIRCULAR_VISUALIZER_TYPE] ?: "FANTASY_PLANET",
                replayGainMode = ReplayGainMode.fromKey(preferences[PreferencesKeys.REPLAY_GAIN_MODE] ?: "off"),
                excludedFolders = preferences[PreferencesKeys.EXCLUDED_FOLDERS] ?: emptySet(),
                minTrackDurationSeconds = preferences[PreferencesKeys.MIN_TRACK_DURATION] ?: 30,
                isScanMinDurationFilterEnabled = preferences[PreferencesKeys.SCAN_MIN_DURATION_ENABLED] ?: true,
                scanMinDurationSeconds = preferences[PreferencesKeys.SCAN_MIN_DURATION] ?: 60,
                isScanMinSizeFilterEnabled = preferences[PreferencesKeys.SCAN_MIN_SIZE_ENABLED] ?: true,
                scanMinSizeKb = preferences[PreferencesKeys.SCAN_MIN_SIZE_KB] ?: 50,
                scanExcludeRingtones = preferences[PreferencesKeys.SCAN_EXCLUDE_RINGTONES] ?: true,
                scanTargetFolderPath = preferences[PreferencesKeys.SCAN_TARGET_FOLDER_PATH],
                lockscreenControlsEnabled = lockscreenEnabled,
                lockScreenPlayerEnabled = preferences[PreferencesKeys.LOCK_SCREEN_PLAYER_ENABLED] ?: false,
                lockScreenTurnScreenOnEnabled = preferences[PreferencesKeys.LOCK_SCREEN_TURN_SCREEN_ON_ENABLED]
                    ?: preferences[PreferencesKeys.LOCK_SCREEN_TURN_SCREEN_ON]
                    ?: false,
                batteryOptimizationPromptDismissed = preferences[PreferencesKeys.BATTERY_OPTIMIZATION_PROMPT_DISMISSED] ?: false,
                screenOffPlaybackEnabled = screenOffEnabled,
                headsetControlsEnabled = headsetEnabled,
                allowExternalDevicePlayback = externalDeviceEnabled,
                shakeToSkipEnabled = preferences[PreferencesKeys.SHAKE_TO_SKIP] ?: false,
                swipeArtworkToSkipEnabled = preferences[PreferencesKeys.SWIPE_ARTWORK_TO_SKIP_ENABLED] ?: true
            )
        }.flowOn(Dispatchers.IO)
    }

    override suspend fun updateLanguage(language: AppLanguage) {
        quickCachePrefs.edit().putString("app_language", language.code).apply()
        context.appSettingsDataStore.edit { preferences ->
            preferences[PreferencesKeys.LANGUAGE] = language.code
        }
    }

    override suspend fun updateColorPalette(palette: ColorPalette) {
        quickCachePrefs.edit().putString("color_palette", palette.id).apply()
        context.appSettingsDataStore.edit { preferences ->
            preferences[PreferencesKeys.COLOR_PALETTE] = palette.id
        }
    }

    override suspend fun updateGlassmorphicStyle(enabled: Boolean) {
        context.appSettingsDataStore.edit { preferences ->
            preferences[PreferencesKeys.GLASSMORPHIC_ENABLED] = enabled
        }
    }

    override suspend fun updateAlbumArtworkEnabled(enabled: Boolean) {
        context.appSettingsDataStore.edit { preferences ->
            preferences[PreferencesKeys.ALBUM_ARTWORK_ENABLED] = enabled
            preferences[PreferencesKeys.SHOW_ALBUM_ART] = enabled
        }
    }

    override suspend fun updateShowAlbumArt(enabled: Boolean) {
        updateAlbumArtworkEnabled(enabled)
    }

    override suspend fun updatePlaybackSpeed(speed: Float) {
        context.appSettingsDataStore.edit { preferences ->
            preferences[PreferencesKeys.PLAYBACK_SPEED] = speed
        }
    }

    override suspend fun updatePlaybackPitch(pitch: Float) {
        context.appSettingsDataStore.edit { preferences ->
            preferences[PreferencesKeys.PLAYBACK_PITCH] = pitch
        }
    }

    override suspend fun updateCrossfadeDuration(seconds: Int) {
        context.appSettingsDataStore.edit { preferences ->
            preferences[PreferencesKeys.CROSSFADE_DURATION] = seconds
            preferences[PreferencesKeys.CROSSFADE_SECONDS] = seconds
        }
    }

    override suspend fun updateSkipSilence(enabled: Boolean) {
        context.appSettingsDataStore.edit { preferences ->
            preferences[PreferencesKeys.SKIP_SILENCE] = enabled
        }
    }

    override suspend fun updateDefaultEqualizerPreset(preset: EqualizerPreset) {
        context.appSettingsDataStore.edit { preferences ->
            preferences[PreferencesKeys.DEFAULT_EQUALIZER_PRESET] = preset.name
        }
    }

    override suspend fun updateDefaultEqualizerPreset(preset: String) {
        updateDefaultEqualizerPreset(EqualizerPreset.fromName(preset))
    }

    override suspend fun updateEqualizerBandCount(bandCount: Int) {
        context.appSettingsDataStore.edit { preferences ->
            preferences[PreferencesKeys.EQUALIZER_BAND_COUNT] = bandCount
        }
    }

    override suspend fun updateCircularVisualizerType(typeKey: String) {
        quickCachePrefs.edit().putString("selected_visualizer", typeKey).apply()
        context.appSettingsDataStore.edit { preferences ->
            preferences[PreferencesKeys.SELECTED_VISUALIZER] = typeKey
            preferences[PreferencesKeys.CIRCULAR_VISUALIZER_TYPE] = typeKey
        }
    }

    override suspend fun updateReplayGainMode(mode: ReplayGainMode) {
        context.appSettingsDataStore.edit { preferences ->
            preferences[PreferencesKeys.REPLAY_GAIN_MODE] = mode.key
        }
    }

    override suspend fun addExcludedFolder(path: String) {
        context.appSettingsDataStore.edit { preferences ->
            val current = preferences[PreferencesKeys.EXCLUDED_FOLDERS] ?: emptySet()
            preferences[PreferencesKeys.EXCLUDED_FOLDERS] = current + path
        }
    }

    override suspend fun removeExcludedFolder(path: String) {
        context.appSettingsDataStore.edit { preferences ->
            val current = preferences[PreferencesKeys.EXCLUDED_FOLDERS] ?: emptySet()
            preferences[PreferencesKeys.EXCLUDED_FOLDERS] = current - path
        }
    }

    override suspend fun updateMinTrackDuration(seconds: Int) {
        context.appSettingsDataStore.edit { preferences ->
            preferences[PreferencesKeys.MIN_TRACK_DURATION] = seconds
        }
    }

    override suspend fun updateScanMinDurationFilterEnabled(enabled: Boolean) {
        context.appSettingsDataStore.edit { preferences ->
            preferences[PreferencesKeys.SCAN_MIN_DURATION_ENABLED] = enabled
        }
    }

    override suspend fun updateScanMinDurationSeconds(seconds: Int) {
        context.appSettingsDataStore.edit { preferences ->
            preferences[PreferencesKeys.SCAN_MIN_DURATION] = seconds
        }
    }

    override suspend fun updateScanMinSizeFilterEnabled(enabled: Boolean) {
        context.appSettingsDataStore.edit { preferences ->
            preferences[PreferencesKeys.SCAN_MIN_SIZE_ENABLED] = enabled
        }
    }

    override suspend fun updateScanMinSizeKb(kb: Int) {
        context.appSettingsDataStore.edit { preferences ->
            preferences[PreferencesKeys.SCAN_MIN_SIZE_KB] = kb
        }
    }

    override suspend fun updateScanExcludeRingtones(exclude: Boolean) {
        context.appSettingsDataStore.edit { preferences ->
            preferences[PreferencesKeys.SCAN_EXCLUDE_RINGTONES] = exclude
        }
    }

    override suspend fun updateScanTargetFolderPath(path: String?) {
        context.appSettingsDataStore.edit { preferences ->
            if (path == null) {
                preferences.remove(PreferencesKeys.SCAN_TARGET_FOLDER_PATH)
            } else {
                preferences[PreferencesKeys.SCAN_TARGET_FOLDER_PATH] = path
            }
        }
    }

    override suspend fun updateLockscreenControls(enabled: Boolean) {
        context.appSettingsDataStore.edit { preferences ->
            preferences[PreferencesKeys.LOCKSCREEN_CONTROLS_ENABLED] = enabled
            preferences[PreferencesKeys.LOCKSCREEN_CONTROLS] = enabled
        }
    }

    override suspend fun updateLockScreenPlayerEnabled(enabled: Boolean) {
        context.appSettingsDataStore.edit { preferences ->
            preferences[PreferencesKeys.LOCK_SCREEN_PLAYER_ENABLED] = enabled
        }
    }

    override suspend fun updateLockScreenTurnScreenOn(enabled: Boolean) {
        context.appSettingsDataStore.edit { preferences ->
            preferences[PreferencesKeys.LOCK_SCREEN_TURN_SCREEN_ON_ENABLED] = enabled
            preferences[PreferencesKeys.LOCK_SCREEN_TURN_SCREEN_ON] = enabled
        }
    }

    override suspend fun updateBatteryOptimizationPromptDismissed(dismissed: Boolean) {
        context.appSettingsDataStore.edit { preferences ->
            preferences[PreferencesKeys.BATTERY_OPTIMIZATION_PROMPT_DISMISSED] = dismissed
        }
    }

    override suspend fun updateScreenOffPlayback(enabled: Boolean) {
        context.appSettingsDataStore.edit { preferences ->
            preferences[PreferencesKeys.SCREEN_OFF_PLAYBACK_ENABLED] = enabled
            preferences[PreferencesKeys.SCREEN_OFF_PLAYBACK] = enabled
        }
    }

    override suspend fun updateHeadsetControls(enabled: Boolean) {
        context.appSettingsDataStore.edit { preferences ->
            preferences[PreferencesKeys.HEADSET_CONTROLS_ENABLED] = enabled
            preferences[PreferencesKeys.HEADSET_CONTROLS] = enabled
        }
    }

    override suspend fun updateAllowExternalDevicePlayback(enabled: Boolean) {
        context.appSettingsDataStore.edit { preferences ->
            preferences[PreferencesKeys.EXTERNAL_DEVICE_PLAYBACK_ENABLED] = enabled
            preferences[PreferencesKeys.ALLOW_EXTERNAL_DEVICE_PLAYBACK] = enabled
        }
    }

    override suspend fun updateShakeToSkip(enabled: Boolean) {
        context.appSettingsDataStore.edit { preferences ->
            preferences[PreferencesKeys.SHAKE_TO_SKIP] = enabled
        }
    }

    override suspend fun updateSwipeArtworkToSkip(enabled: Boolean) {
        context.appSettingsDataStore.edit { preferences ->
            preferences[PreferencesKeys.SWIPE_ARTWORK_TO_SKIP_ENABLED] = enabled
        }
    }
}
