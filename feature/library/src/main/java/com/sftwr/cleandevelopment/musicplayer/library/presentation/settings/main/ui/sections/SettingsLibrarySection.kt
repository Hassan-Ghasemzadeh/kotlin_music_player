package com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.main.ui.sections

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.sftwr.cleandevelopment.musicplayer.domain.model.AppSettings
import com.sftwr.cleandevelopment.musicplayer.home.R
import com.sftwr.cleandevelopment.musicplayer.library.core.util.formatTime
import com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.main.ui.components.SettingsActionRowItem
import com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.main.ui.components.SettingsCategorySection
import com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.main.ui.components.SettingsDivider
import com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.main.ui.components.SettingsRowItem
import com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.main.ui.components.SettingsSliderRowItem

@Composable
fun SettingsLibrarySection(
    settings: AppSettings,
    onExcludedFoldersClick: () -> Unit,
    onMinTrackDurationChange: (Int) -> Unit,
    onRescanMediaClick: () -> Unit,
    onPlaylistBackupClick: () -> Unit
) {
    SettingsCategorySection(
        title = stringResource(R.string.library_and_storage),
        icon = Icons.Default.AudioFile
    ) {
        SettingsRowItem(
            title = stringResource(R.string.excluded_folders),
            subtitle = stringResource(R.string.excluded_folders_desc),
            icon = Icons.Default.FolderOff,
            onClick = onExcludedFoldersClick
        )

        SettingsDivider()

        SettingsSliderRowItem(
            title = stringResource(R.string.min_track_duration),
            valueText = (settings.minTrackDurationSeconds * 1000L).formatTime(),
            icon = Icons.Default.HourglassBottom,
            value = settings.minTrackDurationSeconds.toFloat(),
            valueRange = 0f..60f,
            steps = 59,
            onValueChange = { onMinTrackDurationChange(it.toInt()) }
        )

        SettingsDivider()

        SettingsActionRowItem(
            title = stringResource(R.string.rescan_media),
            subtitle = stringResource(R.string.rescan_media_desc),
            icon = Icons.Default.FolderOpen,
            actionText = stringResource(R.string.scan_media),
            onClick = onRescanMediaClick
        )

        SettingsDivider()

        SettingsRowItem(
            title = stringResource(R.string.playlist_backup_restore),
            subtitle = stringResource(R.string.playlist_backup_restore_desc),
            icon = Icons.Default.Backup,
            onClick = onPlaylistBackupClick
        )
    }
}
