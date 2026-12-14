package com.sftwr.cleandevelopment.musicplayer.domain.model

/**
 * Replay Gain volume normalization modes.
 */
enum class ReplayGainMode(val key: String) {
    OFF("off"),
    TRACK("track"),
    ALBUM("album");

    companion object {
        fun fromKey(key: String): ReplayGainMode {
            return entries.find { it.key.equals(key, ignoreCase = true) } ?: OFF
        }
    }
}

/**
 * Domain model representing the full application settings state.
 */
data class AppSettings(
    // Appearance & Language
    val language: AppLanguage = AppLanguage.ENGLISH,
    val colorPalette: ColorPalette = ColorPalette.NEON_DARK,
    val glassmorphicStyleEnabled: Boolean = true,
    val isAlbumArtworkEnabled: Boolean = true,

    // Audio & Playback Effects
    val playbackSpeed: Float = 1.0f,
    val playbackPitch: Float = 1.0f,
    val crossfadeDurationSeconds: Int = 0,
    val skipSilenceEnabled: Boolean = false,
    val defaultEqualizerPreset: EqualizerPreset = EqualizerPreset.FLAT,
    val equalizerBandCount: Int = 5,
    val selectedVisualizer: String = "fantasy_planet",
    val circularVisualizerType: String = "FANTASY_PLANET",
    val replayGainMode: ReplayGainMode = ReplayGainMode.OFF,

    // Library & Storage Management
    val excludedFolders: Set<String> = emptySet(),
    val minTrackDurationSeconds: Int = 30,
    val isScanMinDurationFilterEnabled: Boolean = true,
    val scanMinDurationSeconds: Int = 60,
    val isScanMinSizeFilterEnabled: Boolean = true,
    val scanMinSizeKb: Int = 50,
    val scanExcludeRingtones: Boolean = true,
    val scanTargetFolderPath: String? = null,

    // Controls & Background Services
    val lockscreenControlsEnabled: Boolean = true,
    val lockScreenPlayerEnabled: Boolean = false,
    val lockScreenTurnScreenOnEnabled: Boolean = false,
    val batteryOptimizationPromptDismissed: Boolean = false,
    val screenOffPlaybackEnabled: Boolean = true,
    val headsetControlsEnabled: Boolean = true,
    val allowExternalDevicePlayback: Boolean = true,
    val shakeToSkipEnabled: Boolean = false,
    val swipeArtworkToSkipEnabled: Boolean = true
) {
    val isGlassmorphicEnabled: Boolean
        get() = glassmorphicStyleEnabled

    val showAlbumArt: Boolean
        get() = isAlbumArtworkEnabled
}
