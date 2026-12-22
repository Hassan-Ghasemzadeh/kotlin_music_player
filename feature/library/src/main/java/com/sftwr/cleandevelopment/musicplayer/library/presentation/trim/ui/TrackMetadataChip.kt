package com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.LocalColorPalette
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.accent
import com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.util.TimeFormatter
import com.sftwr.cleandevelopment.musicplayer.model.TrackAudioInfo

@Composable
fun TrackMetadataChip(
    info: TrackAudioInfo?,
    modifier: Modifier = Modifier
) {
    val subtitleText = TimeFormatter.formatCompactMetadata(info)
    if (subtitleText.isBlank()) return

    val palette = LocalColorPalette.current

    Box(
        modifier = modifier
            .background(
                color = Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape(12.dp)
            )
            .border(
                width = 1.dp,
                color = palette.accent.copy(alpha = 0.25f),
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = subtitleText,
            style = MaterialTheme.typography.labelMedium.copy(
                letterSpacing = 0.3.sp,
                fontWeight = FontWeight.Medium
            ),
            color = Color.White.copy(alpha = 0.9f)
        )
    }
}
