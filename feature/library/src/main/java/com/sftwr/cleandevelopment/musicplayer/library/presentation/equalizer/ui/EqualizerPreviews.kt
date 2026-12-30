package com.sftwr.cleandevelopment.musicplayer.library.presentation.equalizer.ui

import android.content.res.Configuration
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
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
        gainPercent = 45f,
    ),
    soundBalanceConfig = SoundBalanceConfig(
        enabled = true,
        balance = -0.3f,
    ),
)

/**
 * State matching screenshot 1000050277.jpg:
 * 3D Virtualizer = 0%, Amplifier Gain = 0%, Sound Balance = Center (0.0f balance).
 */
private val centerEqualizerState = EqualizerState(
    isEnabled = true,
    currentPresetId = EqualizerPreset.FLAT.id,
    currentPresetName = EqualizerPreset.FLAT.displayName,
    bandCount = 5,
    bands = EqualizerPreset.DEFAULT_BANDS_5,
    bassBoostStrength = 0,
    virtualizerStrength = 0,
    amplifierConfig = AmplifierConfig(
        enabled = true,
        gainPercent = 0f,
    ),
    soundBalanceConfig = SoundBalanceConfig(
        enabled = true,
        balance = 0f, // Center readout text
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
 * Focused Sound Balance & Amplifier Preview matching screenshot 1000050277.jpg.
 * Renders 3D Virtualizer, AMPLIFIER (Amplifier Gain + switch + slider), and SOUND BALANCE
 * (SOUND BALANCE + switch + slider + Left / Reset / Right trim row) directly in view with 'Center' readout.
 */
@Preview(
    name = "Poco F3 - Focused Sound Balance & Amplifier (Center Readout)",
    widthDp = 412,
    heightDp = 915,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    device = "spec:width=412dp,height=915dp,dpi=440",
)
@Composable
fun EqualizerFocusedSoundBalancePreview() {
    val scrollState = rememberScrollState(1200)

    EqualizerPreviewTheme {
        EqualizerPreviewContent(
            uiState = centerEqualizerState,
            scrollState = scrollState,
        )
    }
}

/**
 * State & Locale Variant: Large Font Scale (fontScale = 1.3f).
 * Verifies that 'Center' readout text stays on a single line (maxLines = 1, softWrap = false)
 * without wrapping character-by-character into 'C / e / n / t / e / r' under scaled system fonts.
 */
@Preview(
    name = "Poco F3 - Font Scale 1.3x (Center Text Verification)",
    fontScale = 1.3f,
    widthDp = 412,
    heightDp = 915,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    device = "spec:width=412dp,height=915dp,dpi=440",
)
@Composable
fun EqualizerFontScale130Preview() {
    val scrollState = rememberScrollState(1200)

    EqualizerPreviewTheme {
        EqualizerPreviewContent(
            uiState = centerEqualizerState,
            scrollState = scrollState,
        )
    }
}

/**
 * State & Locale Variant: Persian locale (fa).
 * Confirms RTL layout, single-line labels, and equal-width quick trim buttons under Persian localization.
 */
@Preview(
    name = "Poco F3 - Persian Locale (fa)",
    locale = "fa",
    widthDp = 412,
    heightDp = 915,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    device = "spec:width=412dp,height=915dp,dpi=440",
)
@Composable
fun EqualizerPersianLocalePreview() {
    val scrollState = rememberScrollState(1200)

    EqualizerPreviewTheme {
        EqualizerPreviewContent(
            uiState = centerEqualizerState,
            scrollState = scrollState,
        )
    }
}

/**
 * State & Locale Variant: English locale (en).
 * Confirms LTR layout, single-line labels, and equal-width quick trim buttons under English localization.
 */
@Preview(
    name = "Poco F3 - English Locale (en)",
    locale = "en",
    widthDp = 412,
    heightDp = 915,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    device = "spec:width=412dp,height=915dp,dpi=440",
)
@Composable
fun EqualizerEnglishLocalePreview() {
    val scrollState = rememberScrollState(1200)

    EqualizerPreviewTheme {
        EqualizerPreviewContent(
            uiState = centerEqualizerState,
            scrollState = scrollState,
        )
    }
}

/**
 * State & Locale Variant: German locale (de).
 * Confirms LTR layout, single-line labels, and equal-width quick trim buttons under German localization.
 */
@Preview(
    name = "Poco F3 - German Locale (de)",
    locale = "de",
    widthDp = 412,
    heightDp = 915,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    device = "spec:width=412dp,height=915dp,dpi=440",
)
@Composable
fun EqualizerGermanLocalePreview() {
    val scrollState = rememberScrollState(1200)

    EqualizerPreviewTheme {
        EqualizerPreviewContent(
            uiState = centerEqualizerState,
            scrollState = scrollState,
        )
    }
}

/**
 * Opaque Root Check Preview.
 * Renders mock background list items underneath an opaque Surface (color = palette.primaryBackground)
 * to verify 0% ghosting or background bleed-through.
 */
@Preview(
    name = "Poco F3 - Opaque Root & Bleed-Through Check",
    widthDp = 412,
    heightDp = 915,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    device = "spec:width=412dp,height=915dp,dpi=440",
)
@Composable
fun EqualizerOpaqueRootCheckPreview() {
    val palette = LocalColorPalette.current

    Box(modifier = Modifier.fillMaxSize()) {
        // Mock background screen content (list of tracks / drawer items)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF1E1E2C))
                .padding(24.dp)
        ) {
            Text("TRACKS", style = MaterialTheme.typography.titleLarge.copy(color = Color.White))
            Spacer(modifier = Modifier.height(16.dp))
            Text("Recently Added", style = MaterialTheme.typography.bodyLarge.copy(color = Color.Yellow))
            Text("14 Tracks", style = MaterialTheme.typography.bodyMedium.copy(color = Color.Cyan))
            Spacer(modifier = Modifier.height(16.dp))
            Text("Recently Played", style = MaterialTheme.typography.bodyLarge.copy(color = Color.Green))
            Text("Most Played", style = MaterialTheme.typography.bodyLarge.copy(color = Color.Magenta))
            Text("Favorite Tracks", style = MaterialTheme.typography.bodyLarge.copy(color = Color.Red))
        }

        // Equalizer root container wrapped in opaque Surface matching palette.primaryBackground
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = palette.primaryBackground,
        ) {
            EqualizerPreviewContent(
                uiState = centerEqualizerState,
                scrollState = rememberScrollState(1200),
            )
        }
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
