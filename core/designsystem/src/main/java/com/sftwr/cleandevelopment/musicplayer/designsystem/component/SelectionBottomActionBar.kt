package com.sftwr.cleandevelopment.musicplayer.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sftwr.cleandevelopment.musicplayer.designsystem.R

/**
 * SelectionBottomActionBar renders 4 batch action buttons (Play, Add, Share, Delete)
 * at the bottom of the screen when multi-select mode is active.
 * Incorporates navigation bar window insets padding and active selection styling.
 */
@Composable
fun SelectionBottomActionBar(
    selectedCount: Int,
    onPlay: () -> Unit,
    onAdd: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalColorPalette.current
    val accent = palette.accent
    val isEnabled = selectedCount > 0

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .background(palette.secondaryBackground.copy(alpha = 0.95f))
            .border(
                width = 1.dp,
                color = accent.copy(alpha = 0.25f),
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
            )
            .navigationBarsPadding()
            .padding(vertical = 10.dp, horizontal = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SelectionActionButton(
                icon = Icons.Default.PlayArrow,
                label = stringResource(R.string.play_selected),
                onClick = onPlay,
                enabled = isEnabled,
                accentColor = accent,
                modifier = Modifier.weight(1f)
            )

            SelectionActionButton(
                icon = Icons.Default.Add,
                label = stringResource(R.string.add_selected),
                onClick = onAdd,
                enabled = isEnabled,
                accentColor = accent,
                modifier = Modifier.weight(1f)
            )

            SelectionActionButton(
                icon = Icons.Default.Share,
                label = stringResource(R.string.share_selected),
                onClick = onShare,
                enabled = isEnabled,
                accentColor = accent,
                modifier = Modifier.weight(1f)
            )

            SelectionActionButton(
                icon = Icons.Default.Delete,
                label = stringResource(R.string.delete_selected),
                onClick = onDelete,
                enabled = isEnabled,
                accentColor = accent,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SelectionActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .alpha(if (enabled) 1f else 0.4f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
