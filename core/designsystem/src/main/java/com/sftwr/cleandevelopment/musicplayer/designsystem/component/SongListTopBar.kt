package com.sftwr.cleandevelopment.musicplayer.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sftwr.cleandevelopment.musicplayer.designsystem.R

/**
 * Reusable top bar for song list screens featuring a guaranteed centered title slot,
 * optional back button, optional search action, and a unified [TrackListOverflowMenu]
 * containing "Sort by", "Select", and "Shuffle All".
 */
@Composable
fun SongListTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBackClick: (() -> Unit)? = null,
    onSearchClick: (() -> Unit)? = null,
    onSortByClick: (() -> Unit)? = null,
    onSelectClick: (() -> Unit)? = null,
    onShuffleAllClick: (() -> Unit)? = null,
    onMenuActionClick: ((TrackListMenuAction) -> Unit)? = null,
    isTracksEmpty: Boolean = false,
    isCentered: Boolean = true,
) {
    var showOverflowMenu by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isCentered) {
            // Centered title slot guaranteed never to be shifted by side actions
            Text(
                text = title,
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth(0.58f)
                    .align(Alignment.Center)
            )
        }

        // Leading actions (Back button) + Title if not centered
        Row(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .let { if (!isCentered) it.padding(end = 100.dp) else it },
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBackClick != null) {
                IconButton(onClick = onBackClick) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.back),
                        tint = Color.White
                    )
                }
            }
            if (!isCentered) {
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Trailing actions (Search + MoreVert dropdown trigger)
        Row(
            modifier = Modifier.align(Alignment.CenterEnd),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onSearchClick != null) {
                IconButton(onClick = onSearchClick) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = stringResource(R.string.search),
                        tint = Color.White
                    )
                }
            }

            Box(modifier = Modifier.wrapContentSize(Alignment.TopEnd)) {
                IconButton(onClick = { showOverflowMenu = true }) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(R.string.more_options),
                        tint = Color.White
                    )
                }

                TrackListOverflowMenu(
                    expanded = showOverflowMenu,
                    onDismissRequest = { showOverflowMenu = false },
                    isTracksEmpty = isTracksEmpty,
                    onActionClick = { action ->
                        if (onMenuActionClick != null) {
                            onMenuActionClick(action)
                        } else {
                            when (action) {
                                TrackListMenuAction.SORT_BY -> onSortByClick?.invoke()
                                TrackListMenuAction.SELECT -> onSelectClick?.invoke()
                                TrackListMenuAction.SHUFFLE_ALL -> onShuffleAllClick?.invoke()
                            }
                        }
                    }
                )
            }
        }
    }
}
