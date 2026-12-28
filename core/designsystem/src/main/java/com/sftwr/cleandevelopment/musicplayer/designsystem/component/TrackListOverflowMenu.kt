package com.sftwr.cleandevelopment.musicplayer.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sftwr.cleandevelopment.musicplayer.designsystem.R

/**
 * Declarative actions available in the track-list TopAppBar overflow dropdown menu.
 */
enum class TrackListMenuAction {
    SORT_BY,
    SELECT,
    SHUFFLE_ALL
}

/**
 * Shared, stateless overflow dropdown menu for track-list screens.
 * Encapsulates standard menu items: "Sort by", "Select", and "Shuffle All".
 *
 * @param expanded Whether the dropdown menu is visible.
 * @param onDismissRequest Called when the user clicks outside or dismisses the menu.
 * @param onActionClick Callback invoked with the selected [TrackListMenuAction].
 * @param modifier Custom modifier for layout styling.
 * @param isTracksEmpty Flag used to gracefully disable "Select" and "Shuffle All" when there are no tracks.
 */
@Composable
fun TrackListOverflowMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    onActionClick: (TrackListMenuAction) -> Unit,
    modifier: Modifier = Modifier,
    isTracksEmpty: Boolean = false
) {
    val palette = LocalColorPalette.current
    val accent = palette.accent
    val surfaceCard = palette.surfaceCard
    val disabledColor = Color.White.copy(alpha = 0.38f)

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
        // 1. Sort by
        DropdownMenuItem(
            text = {
                Text(
                    text = stringResource(R.string.sort_by),
                    color = Color.White,
                    fontWeight = FontWeight.Medium
                )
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
                onActionClick(TrackListMenuAction.SORT_BY)
            }
        )

        // 2. Select
        DropdownMenuItem(
            text = {
                Text(
                    text = stringResource(R.string.select),
                    color = if (isTracksEmpty) disabledColor else Color.White,
                    fontWeight = FontWeight.Medium
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = if (isTracksEmpty) disabledColor else accent
                )
            },
            enabled = !isTracksEmpty,
            onClick = {
                onDismissRequest()
                onActionClick(TrackListMenuAction.SELECT)
            }
        )

        // 3. Shuffle All
        DropdownMenuItem(
            text = {
                Text(
                    text = stringResource(R.string.shuffle_all),
                    color = if (isTracksEmpty) disabledColor else Color.White,
                    fontWeight = FontWeight.Medium
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Shuffle,
                    contentDescription = null,
                    tint = if (isTracksEmpty) disabledColor else accent
                )
            },
            enabled = !isTracksEmpty,
            onClick = {
                onDismissRequest()
                onActionClick(TrackListMenuAction.SHUFFLE_ALL)
            }
        )
    }
}
