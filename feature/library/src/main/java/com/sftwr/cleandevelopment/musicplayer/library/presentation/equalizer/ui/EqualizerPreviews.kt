package com.sftwr.cleandevelopment.musicplayer.library.presentation.equalizer.ui

import android.content.res.Configuration
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.LocalColorPalette
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.accent
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.primaryBackground
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.surfaceCard
import com.sftwr.cleandevelopment.musicplayer.domain.model.AmplifierConfig
import com.sftwr.cleandevelopment.musicplayer.domain.model.ColorPalette
import com.sftwr.cleandevelopment.musicplayer.domain.model.EqualizerBand
import com.sftwr.cleandevelopment.musicplayer.domain.model.EqualizerPreset
import com.sftwr.cleandevelopment.musicplayer.domain.model.EqualizerState
import com.sftwr.cleandevelopment.musicplayer.domain.model.SoundBalanceConfig
import com.sftwr.cleandevelopment.musicplayer.library.presentation.equalizer.ui.components.AmplifierSection
import com.sftwr.cleandevelopment.musicplayer.library.presentation.equalizer.ui.components.AudioEffectsSection
import com.sftwr.cleandevelopment.musicplayer.library.presentation.equalizer.ui.components.EqualizerHeader
import com.sftwr.cleandevelopment.musicplayer.library.presentation.equalizer.ui.components.FrequencyBandsSection
import com.sftwr.cleandevelopment.musicplayer.library.presentation.equalizer.ui.components.PresetsSection
import com.sftwr.cleandevelopment.musicplayer.library.presentation.equalizer.ui.components.SoundBalanceSection

/**
 * Preview container wrapper providing required [LocalColorPalette] and theme context.
 */
@Composable
private fun EqualizerPreviewTheme(
    palette: ColorPalette = ColorPalette.NEON_DARK,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalColorPalette provides palette,
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = palette.primaryBackground,
        ) {
            content()
        }
    }
}

/**
 * Helper layout rendering all Equalizer sections directly for previews.
 * Self-contained without modifying production layout/sheets.
 */
@Composable
private fun EqualizerPreviewContent(
    uiState: EqualizerState,
    scrollState: ScrollState = rememberScrollState(),
) {
    val palette = LocalColorPalette.current
    val accent = palette.accent

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        EqualizerHeader(
            isEnabled = uiState.isEnabled,
            accentColor = accent,
            secondaryColor = palette.surfaceCard,
            onToggleEnabled = {},
            onClose = {},
        )

        Spacer(modifier = Modifier.height(20.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (uiState.isEnabled) 1.0f else 0.45f),
        ) {
            Column {
                PresetsSection(
                    availablePresets = uiState.availablePresets,
                    currentPresetId = uiState.currentPresetId,
                    unlockedPresetId = uiState.unlockedPresetId,
                    isAdFree = true,
                    isEnabled = uiState.isEnabled,
                    accentColor = accent,
                    secondaryColor = palette.surfaceCard,
                    onPresetSelected = {},
                )

                Spacer(modifier = Modifier.height(24.dp))

                FrequencyBandsSection(
                    bands = uiState.bands,
                    activeBandCount = uiState.bandCount,
                    unlockedBandCount = uiState.unlockedBandCount,
                    isAdFree = true,
                    isEnabled = uiState.isEnabled,
                    accentColor = accent,
                    secondaryColor = palette.surfaceCard,
                    onBandCountChanged = {},
                    onBandLevelChanged = { _, _ -> },
                )

                Spacer(modifier = Modifier.height(24.dp))

                AudioEffectsSection(
                    bassBoost = uiState.bassBoostStrength,
                    virtualizer = uiState.virtualizerStrength,
                    isEnabled = uiState.isEnabled,
                    accentColor = accent,
                    onBassBoostChanged = {},
                    onVirtualizerChanged = {},
                )

                Spacer(modifier = Modifier.height(24.dp))

                AmplifierSection(
                    config = uiState.amplifierConfig,
                    isEnabled = uiState.isEnabled,
                    accentColor = accent,
                    onToggle = {},
                    onGainChange = {},
                )

                Spacer(modifier = Modifier.height(24.dp))

                SoundBalanceSection(
                    config = uiState.soundBalanceConfig,
                    isEnabled = uiState.isEnabled,
                    accentColor = accent,
                    onToggle = {},
                    onBalanceChange = {},
                    onReset = {},
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

/**
 * Sample realistic Equalizer states for previews.
 */
private val sampleBands5 = listOf(
    EqualizerBand(0, 60, "60Hz", currentLevelMb = 400),
    EqualizerBand(1, 230, "230Hz", currentLevelMb = 200),
    EqualizerBand(2, 910, "910Hz", currentLevelMb = -100),
    EqualizerBand(3, 3600, "3.6kHz", currentLevelMb = 300),
    EqualizerBand(4, 14000, "14kHz", currentLevelMb = 500),
)

private val activeEqualizerState = EqualizerState(
    isEnabled = true,
    currentPresetId = EqualizerPreset.ROCK.id,
    currentPresetName = EqualizerPreset.ROCK.displayName,
    bandCount = 5,
    bands = sampleBands5,
    bassBoostStrength = 450,
    virtualizerStrength = 300,
    amplifierConfig = AmplifierConfig(
        enabled = true,
        gainPercent = 45f, // Active gain at 45% (within 30%–65% range)
    ),
    soundBalanceConfig = SoundBalanceConfig(
        enabled = true,
        balance = -0.3f, // Non-zero stereo balance (-30% L)
    ),
)

private val disabledEqualizerState = EqualizerState(
    isEnabled = false,
    currentPresetId = EqualizerPreset.FLAT.id,
    currentPresetName = EqualizerPreset.FLAT.displayName,
    bandCount = 5,
    bands = EqualizerPreset.DEFAULT_BANDS_5,
    bassBoostStrength = 0,
    virtualizerStrength = 0,
    amplifierConfig = AmplifierConfig(
        enabled = false,
        gainPercent = 0f,
    ),
    soundBalanceConfig = SoundBalanceConfig(
        enabled = false,
        balance = 0f,
    ),
)

/**
 * Poco F3 hardware profile preview displaying the full Equalizer screen in active state.
 * Viewport: 412dp x 915dp, 440 dpi (2.75x density), Dark Mode, System UI visible.
 */
@Preview(
    name = "Poco F3 - Full Equalizer (Active)",
    widthDp = 412,
    heightDp = 915,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    device = "spec:width=412dp,height=915dp,dpi=440",
)
@Composable
fun EqualizerPocoF3Preview() {
    EqualizerPreviewTheme {
        EqualizerPreviewContent(
            uiState = activeEqualizerState,
        )
    }
}

/**
 * Focused/scrolled preview variant anchored directly to the Amplifier and Sound Balance sections
 * on a Poco F3 hardware profile, ensuring they are immediately visible without manual scrolling.
 */
@Preview(
    name = "Poco F3 - Amplifier & Sound Balance (Focused)",
    widthDp = 412,
    heightDp = 915,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    device = "spec:width=412dp,height=915dp,dpi=440",
)
@Composable
fun EqualizerAmplifierAndBalancePreview() {
    val scrollState = rememberScrollState(1200)

    EqualizerPreviewTheme {
        EqualizerPreviewContent(
            uiState = activeEqualizerState,
            scrollState = scrollState,
        )
    }
}

/**
 * Poco F3 preview displaying the Equalizer screen in disabled / reset state.
 */
@Preview(
    name = "Poco F3 - Full Equalizer (Disabled/Reset)",
    widthDp = 412,
    heightDp = 915,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    device = "spec:width=412dp,height=915dp,dpi=440",
)
@Composable
fun EqualizerDisabledPocoF3Preview() {
    EqualizerPreviewTheme {
        EqualizerPreviewContent(
            uiState = disabledEqualizerState,
        )
    }
}

/**
 * Focused standalone preview of Amplifier and Sound Balance sections in a compact container
 * to verify equal-width Left/Center/Right quick trim buttons and single-line text wrapping.
 */
@Preview(
    name = "Amplifier & Sound Balance Sections Only",
    widthDp = 412,
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
fun EqualizerAmplifierAndBalanceSectionsOnlyPreview() {
    val palette = LocalColorPalette.current
    EqualizerPreviewTheme {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            AmplifierSection(
                config = activeEqualizerState.amplifierConfig,
                isEnabled = true,
                accentColor = palette.accent,
                onToggle = {},
                onGainChange = {},
            )

            Spacer(modifier = Modifier.height(24.dp))

            SoundBalanceSection(
                config = activeEqualizerState.soundBalanceConfig,
                isEnabled = true,
                accentColor = palette.accent,
                onToggle = {},
                onBalanceChange = {},
                onReset = {},
            )
        }
    }
}
