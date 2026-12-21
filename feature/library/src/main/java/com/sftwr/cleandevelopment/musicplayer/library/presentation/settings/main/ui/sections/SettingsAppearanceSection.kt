package com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.main.ui.sections

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Style
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.sftwr.cleandevelopment.musicplayer.domain.model.AppSettings
import com.sftwr.cleandevelopment.musicplayer.home.R
import com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.main.ui.components.SettingsCategorySection
import com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.main.ui.components.SettingsDivider
import com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.main.ui.components.SettingsRowItem
import com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.main.ui.components.SettingsSwitchRowItem

@Composable
fun SettingsAppearanceSection(
    settings: AppSettings,
    isGlassmorphicEnabled: Boolean,
    isAlbumArtworkEnabled: Boolean,
    onLanguageClick: () -> Unit,
    onColorPaletteClick: () -> Unit,
    onGlassmorphicToggle: (Boolean) -> Unit,
    onAlbumArtToggle: (Boolean) -> Unit
) {
    SettingsCategorySection(
        title = stringResource(R.string.appearance_and_language),
        icon = Icons.Default.Palette
    ) {
        SettingsRowItem(
            title = stringResource(R.string.app_language),
            subtitle = settings.language.nativeName,
            icon = Icons.Default.Language,
            onClick = onLanguageClick
        )

        SettingsDivider()

        SettingsRowItem(
            title = stringResource(R.string.color_palette_theme),
            subtitle = settings.colorPalette.displayName,
            icon = Icons.Default.Palette,
            onClick = onColorPaletteClick
        )

        SettingsDivider()

        SettingsSwitchRowItem(
            title = stringResource(R.string.glassmorphic_style),
            subtitle = stringResource(R.string.glassmorphic_style_desc),
            icon = Icons.Default.Style,
            checked = isGlassmorphicEnabled,
            onCheckedChange = onGlassmorphicToggle
        )

        SettingsDivider()

        SettingsSwitchRowItem(
            title = stringResource(R.string.album_art_display),
            subtitle = stringResource(R.string.album_art_display_desc),
            icon = Icons.Default.Album,
            checked = isAlbumArtworkEnabled,
            onCheckedChange = onAlbumArtToggle
        )
    }
}
