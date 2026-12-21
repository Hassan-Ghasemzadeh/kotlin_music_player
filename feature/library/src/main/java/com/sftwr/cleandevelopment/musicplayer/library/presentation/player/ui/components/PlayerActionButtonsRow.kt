package com.sftwr.cleandevelopment.musicplayer.library.presentation.player.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import com.sftwr.cleandevelopment.musicplayer.home.R

@Composable
fun PlayerActionButtonsRow(
    isFavorite: Boolean,
    sheetProgress: Float,
    accentColor: Color,
    onToggleFavorite: () -> Unit,
    onOpenAddToPlaylistDialog: () -> Unit,
    onNavigateToSoundEffect: () -> Unit,
    onOpenSleepTimerDialog: () -> Unit,
    onNavigateToVisualizerSelection: () -> Unit,
    onOpenAudioControlsSheet: () -> Unit,
    onShareSong: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .graphicsLayer {
                alpha = ((sheetProgress - 0.35f) / 0.65f).coerceIn(0f, 1f)
            },
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onToggleFavorite) {
            Icon(
                imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = if (isFavorite) "Remove from Favorites" else "Add to Favorites",
                tint = accentColor,
                modifier = Modifier.size(24.dp)
            )
        }

        IconButton(onClick = onOpenAddToPlaylistDialog) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                contentDescription = "Add to Playlist",
                tint = accentColor,
                modifier = Modifier.size(24.dp)
            )
        }

        IconButton(onClick = onNavigateToSoundEffect) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = stringResource(R.string.sound_effects),
                tint = accentColor,
                modifier = Modifier.size(24.dp)
            )
        }

        IconButton(onClick = onOpenSleepTimerDialog) {
            Icon(
                imageVector = Icons.Default.Timer,
                contentDescription = "Sleep Timer",
                tint = accentColor,
                modifier = Modifier.size(24.dp)
            )
        }

        IconButton(onClick = onNavigateToVisualizerSelection) {
            Icon(
                imageVector = Icons.Default.GraphicEq,
                contentDescription = "Visualizer Style",
                tint = accentColor,
                modifier = Modifier.size(24.dp)
            )
        }

        IconButton(onClick = onOpenAudioControlsSheet) {
            Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = "Audio Controls",
                tint = accentColor,
                modifier = Modifier.size(24.dp)
            )
        }

        IconButton(onClick = onShareSong) {
            Icon(
                imageVector = Icons.Default.Share,
                contentDescription = "Share",
                tint = accentColor,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
