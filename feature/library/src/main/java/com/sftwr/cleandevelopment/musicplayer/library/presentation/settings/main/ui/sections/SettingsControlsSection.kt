package com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.main.ui.sections

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ScreenLockPortrait
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sftwr.cleandevelopment.musicplayer.domain.model.AppSettings
import com.sftwr.cleandevelopment.musicplayer.home.R
import com.sftwr.cleandevelopment.musicplayer.library.presentation.lockscreen.helper.LockScreenPermissionHelper
import com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.main.ui.components.SettingsCategorySection
import com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.main.ui.components.SettingsDivider
import com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.main.ui.components.SettingsSwitchRowItem

@Composable
fun SettingsControlsSection(
    settings: AppSettings,
    isLockscreenControlsEnabled: Boolean,
    isLockScreenPlayerEnabled: Boolean,
    isLockScreenTurnScreenOnEnabled: Boolean,
    isScreenOffPlaybackEnabled: Boolean,
    isHeadsetControlsEnabled: Boolean,
    isAllowExternalDevicePlaybackEnabled: Boolean,
    isSwipeArtworkToSkipEnabled: Boolean,
    onLockscreenControlsToggle: (Boolean) -> Unit,
    onLockScreenPlayerToggle: (Boolean, Context) -> Unit,
    onLockScreenTurnScreenOnToggle: (Boolean) -> Unit,
    onScreenOffPlaybackToggle: (Boolean) -> Unit,
    onHeadsetControlsToggle: (Boolean) -> Unit,
    onAllowExternalDeviceToggle: (Boolean) -> Unit,
    onShakeToSkipToggle: (Boolean) -> Unit,
    onSwipeArtworkToSkipToggle: (Boolean) -> Unit
) {
    SettingsCategorySection(
        title = stringResource(R.string.controls_and_services),
        icon = Icons.Default.Tune
    ) {
        val context = LocalContext.current

        // 1. Standard System Lockscreen Music Controls
        SettingsSwitchRowItem(
            title = stringResource(R.string.lockscreen_controls),
            subtitle = stringResource(R.string.lockscreen_controls_desc),
            icon = Icons.Default.ScreenLockPortrait,
            checked = isLockscreenControlsEnabled,
            onCheckedChange = onLockscreenControlsToggle
        )

        SettingsDivider()

        // 2. Dedicated Lock Screen Player
        SettingsSwitchRowItem(
            title = stringResource(R.string.lockscreen_player_enabled),
            subtitle = stringResource(R.string.lockscreen_player_enabled_desc),
            icon = Icons.Default.Lock,
            checked = isLockScreenPlayerEnabled,
            onCheckedChange = { enabled ->
                onLockScreenPlayerToggle(enabled, context)
            }
        )

        if (isLockScreenPlayerEnabled) {
            SettingsDivider()

            // 3. Turn Screen On Toggle
            SettingsSwitchRowItem(
                title = stringResource(R.string.lockscreen_turn_screen_on),
                subtitle = stringResource(R.string.lockscreen_turn_screen_on_desc),
                icon = Icons.Default.WbSunny,
                checked = isLockScreenTurnScreenOnEnabled,
                onCheckedChange = onLockScreenTurnScreenOnToggle
            )

            Spacer(modifier = Modifier.height(4.dp))

            com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.main.ui.components.LockScreenPermissionCard()
        }

        SettingsDivider()

        SettingsSwitchRowItem(
            title = stringResource(R.string.screen_off_playback),
            subtitle = stringResource(R.string.screen_off_playback_desc),
            icon = Icons.AutoMirrored.Filled.VolumeOff,
            checked = isScreenOffPlaybackEnabled,
            onCheckedChange = onScreenOffPlaybackToggle
        )

        SettingsDivider()

        SettingsSwitchRowItem(
            title = stringResource(R.string.headset_controls),
            subtitle = stringResource(R.string.headset_controls_desc),
            icon = Icons.Default.Headset,
            checked = isHeadsetControlsEnabled,
            onCheckedChange = onHeadsetControlsToggle
        )

        SettingsDivider()

        SettingsSwitchRowItem(
            title = stringResource(R.string.allow_external_device),
            subtitle = stringResource(R.string.allow_external_device_desc),
            icon = Icons.Default.Sensors,
            checked = isAllowExternalDevicePlaybackEnabled,
            onCheckedChange = onAllowExternalDeviceToggle
        )

        SettingsDivider()

        SettingsSwitchRowItem(
            title = stringResource(R.string.shake_to_skip),
            subtitle = stringResource(R.string.shake_to_skip_desc),
            icon = Icons.Default.Vibration,
            checked = settings.shakeToSkipEnabled,
            onCheckedChange = onShakeToSkipToggle
        )

        SettingsDivider()

        SettingsSwitchRowItem(
            title = stringResource(R.string.swipe_artwork_to_skip),
            subtitle = stringResource(R.string.swipe_artwork_to_skip_desc),
            icon = Icons.Default.Swipe,
            checked = isSwipeArtworkToSkipEnabled,
            onCheckedChange = onSwipeArtworkToSkipToggle
        )
    }
}
