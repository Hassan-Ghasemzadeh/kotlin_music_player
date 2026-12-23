package com.sftwr.cleandevelopment.musicplayer.library.presentation.home.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.GlassCard
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.LocalColorPalette
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistActionPolicy
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistCapabilities
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistMenuAction
import com.sftwr.cleandevelopment.musicplayer.domain.model.secondaryBackground
import com.sftwr.cleandevelopment.musicplayer.domain.model.accent
import com.sftwr.cleandevelopment.musicplayer.home.R

/**
 * Playlist card component representing specific track collections or categories
 * with explicit capability-driven overflow context menu themed with active ColorPalette.
 */
@Composable
fun PlaylistCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    capabilities: PlaylistCapabilities = PlaylistCapabilities(canPlay = true, canRename = false, canDelete = false, canShare = true),
    availableActions: List<PlaylistMenuAction> = listOf(PlaylistMenuAction.PLAY, PlaylistMenuAction.SHARE),
    isMenuExpanded: Boolean = false,
    onMenuToggle: () -> Unit = {},
    onDismissMenu: () -> Unit = {},
    onActionSelect: (PlaylistMenuAction) -> Unit = {},
    onCardClick: () -> Unit = {}
) {
    val palette = LocalColorPalette.current

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = onCardClick)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 13.sp
                )
            }
            Box {
                IconButton(
                    onClick = onMenuToggle,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(R.string.more_options),
                        tint = Color.White
                    )
                }
                DropdownMenu(
                    expanded = isMenuExpanded,
                    onDismissRequest = onDismissMenu,
                    containerColor = palette.secondaryBackground,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .border(
                            width = 1.dp,
                            color = palette.accent.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(16.dp)
                        )
                ) {
                    availableActions.forEachIndexed { index, action ->
                        if (index > 0) {
                            HorizontalDivider(
                                color = Color.White.copy(alpha = 0.1f),
                                thickness = 0.5.dp
                            )
                        }
                        val isEnabled = when (action) {
                            PlaylistMenuAction.PLAY -> capabilities.canPlay
                            PlaylistMenuAction.RENAME -> capabilities.canRename
                            PlaylistMenuAction.DELETE -> capabilities.canDelete
                            PlaylistMenuAction.SHARE -> capabilities.canShare
                        }
                        val labelRes = when (action) {
                            PlaylistMenuAction.PLAY -> R.string.play
                            PlaylistMenuAction.RENAME -> R.string.rename_playlist
                            PlaylistMenuAction.DELETE -> R.string.delete_playlist
                            PlaylistMenuAction.SHARE -> R.string.share_playlist
                        }
                        val actionIcon = when (action) {
                            PlaylistMenuAction.PLAY -> Icons.Default.PlayArrow
                            PlaylistMenuAction.RENAME -> Icons.Default.Edit
                            PlaylistMenuAction.DELETE -> Icons.Default.Delete
                            PlaylistMenuAction.SHARE -> Icons.Default.Share
                        }
                        val label = stringResource(labelRes)
                        val isDestructive = action == PlaylistMenuAction.DELETE
                        val itemColor = when {
                            !isEnabled -> Color.White.copy(alpha = 0.38f)
                            isDestructive -> MaterialTheme.colorScheme.error
                            else -> Color.White
                        }

                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = itemColor
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = actionIcon,
                                    contentDescription = label,
                                    tint = itemColor
                                )
                            },
                            enabled = isEnabled,
                            onClick = {
                                onDismissMenu()
                                onActionSelect(action)
                            },
                            colors = MenuDefaults.itemColors(
                                textColor = Color.White,
                                leadingIconColor = Color.White,
                                disabledTextColor = Color.White.copy(alpha = 0.38f),
                                disabledLeadingIconColor = Color.White.copy(alpha = 0.38f)
                            )
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "Smart Playlist Menu Open")
@Composable
fun SmartPlaylistCardPreview() {
    MaterialTheme {
        PlaylistCard(
            title = "Recently Added",
            subtitle = "12 Tracks",
            icon = Icons.Default.LibraryAdd,
            capabilities = PlaylistActionPolicy.getCapabilities(isCustom = false, trackCount = 12),
            availableActions = PlaylistActionPolicy.getAvailableActions(isCustom = false),
            isMenuExpanded = true
        )
    }
}

@Preview(name = "Custom Playlist Menu Open")
@Composable
fun CustomPlaylistCardPreview() {
    MaterialTheme {
        PlaylistCard(
            title = "Chill Beats",
            subtitle = "8 Tracks",
            icon = Icons.AutoMirrored.Filled.QueueMusic,
            capabilities = PlaylistActionPolicy.getCapabilities(isCustom = true, trackCount = 8),
            availableActions = PlaylistActionPolicy.getAvailableActions(isCustom = true),
            isMenuExpanded = true
        )
    }
}
