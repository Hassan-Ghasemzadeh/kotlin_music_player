package com.sftwr.cleandevelopment.musicplayer.library.presentation.equalizer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sftwr.cleandevelopment.musicplayer.domain.model.isBandCountUnlocked
import com.sftwr.cleandevelopment.musicplayer.domain.model.isPresetUnlocked
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ad.showRewardedAdToUnlockFeature
import com.sftwr.cleandevelopment.musicplayer.library.presentation.equalizer.ui.components.AudioEffectsSection
import com.sftwr.cleandevelopment.musicplayer.library.presentation.equalizer.ui.components.EqualizerHeader
import com.sftwr.cleandevelopment.musicplayer.library.presentation.equalizer.ui.components.FrequencyBandsSection
import com.sftwr.cleandevelopment.musicplayer.library.presentation.equalizer.ui.components.PresetsSection
import com.sftwr.cleandevelopment.musicplayer.library.presentation.equalizer.viewmodel.EqualizerViewModel
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.LocalColorPalette
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.accent
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.primaryBackground
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.surfaceCard
import com.sftwr.cleandevelopment.musicplayer.domain.model.ColorPalette

/**
 * Custom Bottom Sheet Dialog providing a dark glassmorphic UI for tuning audio equalizer bands,
 * sound presets, Bass Boost, and Virtualizer effects.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerBottomSheet(
    viewModel: EqualizerViewModel = hiltViewModel(),
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    onDismissRequest: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalColorPalette.current
    val accent = palette.accent

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = palette.primaryBackground,
        scrimColor = Color.Black.copy(alpha = 0.6f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 10.dp)
                    .width(48.dp)
                    .height(4.dp)
                    .background(Color.White.copy(alpha = 0.3f), CircleShape)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.primaryBackground)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            EqualizerHeader(
                isEnabled = uiState.isEnabled,
                accentColor = accent,
                secondaryColor = palette.surfaceCard,
                onToggleEnabled = { viewModel.toggleEnabled(it) },
                onClose = onDismissRequest
            )

            Spacer(modifier = Modifier.height(20.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (uiState.isEnabled) 1.0f else 0.45f)
            ) {
                Column {
                    val context = LocalContext.current
                    val isAdFree by viewModel.adManager.isAdFree.collectAsStateWithLifecycle()

                    PresetsSection(
                        availablePresets = uiState.availablePresets,
                        currentPresetId = uiState.currentPresetId,
                        unlockedPresetId = uiState.unlockedPresetId,
                        isAdFree = isAdFree,
                        isEnabled = uiState.isEnabled,
                        accentColor = accent,
                        secondaryColor = palette.surfaceCard,
                        onPresetSelected = { preset ->
                            val isUnlocked = uiState.isPresetUnlocked(preset, isAdFree)

                            if (isUnlocked) {
                                viewModel.selectPreset(preset)
                            } else {
                                val wasPlaying = viewModel.pausePlaybackIfPlaying()
                                showRewardedAdToUnlockFeature(
                                    context = context,
                                    adManager = viewModel.adManager,
                                    featureName = "Equalizer Preset: ${preset.displayName}",
                                    onRewardUnlocked = {
                                        viewModel.unlockAndSelectPreset(preset)
                                        viewModel.resumePlaybackIfWasPlaying(wasPlaying)
                                    },
                                    onAdDismissOrError = {
                                        viewModel.resumePlaybackIfWasPlaying(wasPlaying)
                                    }
                                )
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    FrequencyBandsSection(
                        bands = uiState.bands,
                        activeBandCount = uiState.bandCount,
                        unlockedBandCount = uiState.unlockedBandCount,
                        isAdFree = isAdFree,
                        isEnabled = uiState.isEnabled,
                        accentColor = accent,
                        secondaryColor = palette.surfaceCard,
                        onBandCountChanged = { count ->
                            val isUnlocked = uiState.isBandCountUnlocked(count, isAdFree)
                            if (isUnlocked) {
                                viewModel.setBandCount(count)
                            } else {
                                val wasPlaying = viewModel.pausePlaybackIfPlaying()
                                showRewardedAdToUnlockFeature(
                                    context = context,
                                    adManager = viewModel.adManager,
                                    featureName = "Equalizer Band Count: $count",
                                    onRewardUnlocked = {
                                        viewModel.unlockAndSetEqualizerBandCount(count)
                                        viewModel.resumePlaybackIfWasPlaying(wasPlaying)
                                    },
                                    onAdDismissOrError = {
                                        viewModel.resumePlaybackIfWasPlaying(wasPlaying)
                                    }
                                )
                            }
                        },
                        onBandLevelChanged = { index, levelMb ->
                            viewModel.setBandLevel(index, levelMb)
                        }
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    AudioEffectsSection(
                        bassBoost = uiState.bassBoostStrength,
                        virtualizer = uiState.virtualizerStrength,
                        isEnabled = uiState.isEnabled,
                        accentColor = accent,
                        onBassBoostChanged = { viewModel.setBassBoostStrength(it) },
                        onVirtualizerChanged = { viewModel.setVirtualizerStrength(it) }
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    com.sftwr.cleandevelopment.musicplayer.library.presentation.equalizer.ui.components.AmplifierSection(
                        config = uiState.amplifierConfig,
                        isEnabled = uiState.isEnabled,
                        accentColor = accent,
                        onToggle = { viewModel.setAmplifierEnabled(it) },
                        onGainChange = { viewModel.setAmplifierGainPercent(it) }
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    com.sftwr.cleandevelopment.musicplayer.library.presentation.equalizer.ui.components.SoundBalanceSection(
                        config = uiState.soundBalanceConfig,
                        isEnabled = uiState.isEnabled,
                        accentColor = accent,
                        onToggle = { viewModel.setSoundBalanceEnabled(it) },
                        onBalanceChange = { viewModel.setSoundBalance(it) },
                        onReset = { viewModel.resetSoundBalance() }
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
