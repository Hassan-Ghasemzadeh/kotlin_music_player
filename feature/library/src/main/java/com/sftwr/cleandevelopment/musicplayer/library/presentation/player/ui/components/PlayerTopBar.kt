package com.sftwr.cleandevelopment.musicplayer.library.presentation.player.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sftwr.cleandevelopment.musicplayer.home.R
import com.sftwr.cleandevelopment.musicplayer.designsystem.icon.CaptionSearch
import com.sftwr.cleandevelopment.musicplayer.model.Lyric

@Composable
fun PlayerTopBar(
    sheetProgress: Float,
    currentLyric: Lyric?,
    accentColor: Color,
    onBackClick: () -> Unit,
    onLyricClick: () -> Unit,
    onQueueClick: () -> Unit,
    onEqualizerClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .graphicsLayer {
                alpha = ((sheetProgress - 0.2f) / 0.8f).coerceIn(0f, 1f)
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBackClick) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = "Back",
                tint = Color.White.copy(alpha = 0.8f),
                modifier = Modifier.size(28.dp)
            )
        }
        Text(
            text = stringResource(R.string.now_playing),
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.9f)
            ),
            textAlign = TextAlign.Start,
            modifier = Modifier.weight(1f)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (currentLyric != null) {
                IconButton(onClick = onLyricClick) {
                    Icon(
                        imageVector = CaptionSearch,
                        contentDescription = stringResource(R.string.lyric_title),
                        tint = accentColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            IconButton(onClick = onQueueClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                    contentDescription = "Playing Queue",
                    tint = accentColor,
                    modifier = Modifier.size(24.dp)
                )
            }
            IconButton(onClick = onEqualizerClick) {
                Icon(
                    imageVector = Icons.Default.Equalizer,
                    contentDescription = "Equalizer",
                    tint = accentColor,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}
