package com.sftwr.cleandevelopment.musicplayer.library.presentation.playlists.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sftwr.cleandevelopment.musicplayer.designsystem.R
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.LocalColorPalette
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.accent
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.surfaceCard

/**
 * Reusable, stateless dropdown menu for the Playlists screen containing ONLY:
 * 1. Sort by (with a trailing chevron indicator)
 * 2. Backup
 * 3. Restore
 *
 * Explicitly excludes "Select" and "Delete empty".
 */
@Composable
fun PlaylistsOverflowMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    onSortClick: () -> Unit,
    onBackupClick: () -> Unit,
    onRestoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalColorPalette.current
    val accent = palette.accent
    val surfaceCard = palette.surfaceCard

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        containerColor = Color.Transparent,
        modifier = modifier
            .background(
                color = surfaceCard,
                shape = RoundedCornerShape(16.dp)
            )
            .border(
                width = 1.dp,
                color = accent.copy(alpha = 0.3f),
                shape = RoundedCornerShape(16.dp)
            )
    ) {
        // 1. Sort by with trailing submenu/chevron indicator
        DropdownMenuItem(
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(com.sftwr.cleandevelopment.musicplayer.designsystem.R.string.sort_by),
                        color = Color.White,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.7f)
                    )
                }
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Sort,
                    contentDescription = null,
                    tint = accent
                )
            },
            onClick = {
                onDismissRequest()
                onSortClick()
            }
        )

        // 2. Backup action
        DropdownMenuItem(
            text = {
                Text(
                    text = stringResource(R.string.playlist_backup_menu_backup),
                    color = Color.White,
                    fontWeight = FontWeight.Medium
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Backup,
                    contentDescription = null,
                    tint = accent
                )
            },
            onClick = {
                onDismissRequest()
                onBackupClick()
            }
        )

        // 3. Restore action
        DropdownMenuItem(
            text = {
                Text(
                    text = stringResource(R.string.playlist_backup_menu_restore),
                    color = Color.White,
                    fontWeight = FontWeight.Medium
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Restore,
                    contentDescription = null,
                    tint = accent
                )
            },
            onClick = {
                onDismissRequest()
                onRestoreClick()
            }
        )
    }
}
