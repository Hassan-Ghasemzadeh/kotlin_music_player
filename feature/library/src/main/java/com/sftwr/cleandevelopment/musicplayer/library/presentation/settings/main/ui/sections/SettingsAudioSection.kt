package com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.main.ui.sections

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.LocalColorPalette
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.accent
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.gradientBrush
import com.sftwr.cleandevelopment.musicplayer.domain.ad.AdManager
import com.sftwr.cleandevelopment.musicplayer.domain.model.AppSettings
import com.sftwr.cleandevelopment.musicplayer.domain.model.EqualizerPreset
import com.sftwr.cleandevelopment.musicplayer.domain.model.EqualizerState
import com.sftwr.cleandevelopment.musicplayer.domain.model.ReplayGainMode
import com.sftwr.cleandevelopment.musicplayer.domain.model.isBandCountUnlocked
import com.sftwr.cleandevelopment.musicplayer.domain.model.isPresetUnlocked
import com.sftwr.cleandevelopment.musicplayer.home.R
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ad.showRewardedAdToUnlockFeature
import com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.main.ui.components.SettingsCategorySection
import com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.main.ui.components.SettingsChipSelectorRow
import com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.main.ui.components.SettingsDivider
import com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.main.ui.components.SettingsRowItem
import com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.main.ui.components.SettingsSliderRowItem
import com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.main.ui.components.SettingsSwitchRowItem
import com.sftwr.cleandevelopment.musicplayer.model.VisualizerStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsAudioSection(
    settings: AppSettings,
    defaultEqualizerPreset: EqualizerPreset,
    crossfadeDuration: Int,
    equalizerState: EqualizerState,
    replayGainMode: ReplayGainMode,
    isAdFree: Boolean = false,
    adManager: AdManager? = null,
    onPlaybackSpeedChange: (Float) -> Unit,
    onPlaybackPitchChange: (Float) -> Unit,
    onCrossfadeDurationChange: (Int) -> Unit,
    onSkipSilenceToggle: (Boolean) -> Unit,
    onEqualizerPresetSelected: (EqualizerPreset) -> Unit,
    onEqualizerBandCountSelected: (Int) -> Unit,
    onUnlockAndSetEqualizerPreset: (EqualizerPreset) -> Unit = {},
    onUnlockAndSetEqualizerBandCount: (Int) -> Unit = {},
    onPausePlaybackIfPlaying: () -> Boolean = { false },
    onResumePlaybackIfWasPlaying: (Boolean) -> Unit = {},
    onReplayGainModeSelected: (ReplayGainMode) -> Unit,
    onVisualizerClick: () -> Unit
) {
    val accent = LocalColorPalette.current.accent
    val gradientBrush = LocalColorPalette.current.gradientBrush
    val context = LocalContext.current

    SettingsCategorySection(
        title = stringResource(R.string.sound_effects),
        icon = Icons.Default.Tune
    ) {
        SettingsSliderRowItem(
            title = stringResource(R.string.playback_speed),
            valueText = String.format(java.util.Locale.US, "%.2fx", settings.playbackSpeed),
            icon = Icons.Default.Speed,
            value = settings.playbackSpeed,
            valueRange = 0.5f..2.0f,
            onValueChange = onPlaybackSpeedChange
        )

        SettingsDivider()

        SettingsSliderRowItem(
            title = stringResource(R.string.playback_pitch),
            valueText = String.format(java.util.Locale.US, "%.2fx", settings.playbackPitch),
            icon = Icons.Default.Tune,
            value = settings.playbackPitch,
            valueRange = 0.5f..2.0f,
            onValueChange = onPlaybackPitchChange
        )

        SettingsDivider()

        SettingsSliderRowItem(
            title = stringResource(R.string.crossfade),
            valueText = if (crossfadeDuration > 0) "${crossfadeDuration}s" else stringResource(R.string.timer_preset_off),
            icon = Icons.Default.HourglassBottom,
            value = crossfadeDuration.toFloat(),
            valueRange = 0f..12f,
            steps = 11,
            onValueChange = { onCrossfadeDurationChange(it.toInt()) }
        )

        SettingsDivider()

        SettingsSwitchRowItem(
            title = stringResource(R.string.skip_silence),
            subtitle = stringResource(R.string.skip_silence_desc),
            icon = Icons.AutoMirrored.Filled.VolumeUp,
            checked = settings.skipSilenceEnabled,
            onCheckedChange = onSkipSilenceToggle
        )

        SettingsDivider()

        // Equalizer Preset Selector with Ad Gating
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            Text(
                text = stringResource(R.string.default_eq_preset),
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EqualizerPreset.entries.forEach { preset ->
                    val isSelected = defaultEqualizerPreset == preset
                    val isUnlocked = equalizerState.isPresetUnlocked(preset, isAdFree)
                    val shape = RoundedCornerShape(20.dp)

                    Box(
                        modifier = Modifier
                            .clip(shape)
                            .background(
                                if (isSelected) gradientBrush else Brush.linearGradient(
                                    listOf(Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.03f))
                                )
                            )
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) accent else Color.White.copy(alpha = 0.15f),
                                shape = shape
                            )
                            .clickable {
                                if (isUnlocked) {
                                    onEqualizerPresetSelected(preset)
                                } else if (adManager != null) {
                                    val wasPlaying = onPausePlaybackIfPlaying()
                                    showRewardedAdToUnlockFeature(
                                        context = context,
                                        adManager = adManager,
                                        featureName = "Equalizer Preset: ${preset.displayName}",
                                        onRewardUnlocked = {
                                            onUnlockAndSetEqualizerPreset(preset)
                                            onResumePlaybackIfWasPlaying(wasPlaying)
                                        },
                                        onAdDismissOrError = {
                                            onResumePlaybackIfWasPlaying(wasPlaying)
                                        }
                                    )
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!isUnlocked) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Locked",
                                    tint = Color(0xFFFFD54F),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Text(
                                text = preset.displayName,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) accent else Color.White.copy(alpha = 0.8f)
                                )
                            )
                        }
                    }
                }
            }
        }

        SettingsDivider()

        // Equalizer Band Count Selector with Ad Gating
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            Text(
                text = stringResource(R.string.presets),
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EqualizerPreset.SUPPORTED_BAND_COUNTS.forEach { count ->
                    val isSelected = count == equalizerState.bandCount
                    val isUnlocked = equalizerState.isBandCountUnlocked(count, isAdFree)
                    val shape = RoundedCornerShape(20.dp)

                    Box(
                        modifier = Modifier
                            .clip(shape)
                            .background(
                                if (isSelected) gradientBrush else Brush.linearGradient(
                                    listOf(Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.03f))
                                )
                            )
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) accent else Color.White.copy(alpha = 0.15f),
                                shape = shape
                            )
                            .clickable {
                                if (isUnlocked) {
                                    onEqualizerBandCountSelected(count)
                                } else if (adManager != null) {
                                    val wasPlaying = onPausePlaybackIfPlaying()
                                    showRewardedAdToUnlockFeature(
                                        context = context,
                                        adManager = adManager,
                                        featureName = "Equalizer Band Count: $count",
                                        onRewardUnlocked = {
                                            onUnlockAndSetEqualizerBandCount(count)
                                            onResumePlaybackIfWasPlaying(wasPlaying)
                                        },
                                        onAdDismissOrError = {
                                            onResumePlaybackIfWasPlaying(wasPlaying)
                                        }
                                    )
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!isUnlocked) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Locked",
                                    tint = Color(0xFFFFD54F),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Text(
                                text = "$count Bands",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) accent else Color.White.copy(alpha = 0.8f)
                                )
                            )
                        }
                    }
                }
            }
        }

        SettingsDivider()

        SettingsChipSelectorRow(
            title = stringResource(R.string.replay_gain),
            options = ReplayGainMode.entries.map { it.name },
            selectedOption = replayGainMode.name,
            onOptionSelected = { modeName ->
                val mode = ReplayGainMode.entries.find { it.name == modeName }
                    ?: ReplayGainMode.OFF
                onReplayGainModeSelected(mode)
            }
        )

        SettingsDivider()

        SettingsRowItem(
            title = stringResource(R.string.visualizer_style),
            subtitle = VisualizerStyle.fromId(settings.selectedVisualizer.ifEmpty { settings.circularVisualizerType }).title,
            icon = Icons.Default.GraphicEq,
            onClick = onVisualizerClick
        )
    }
}
