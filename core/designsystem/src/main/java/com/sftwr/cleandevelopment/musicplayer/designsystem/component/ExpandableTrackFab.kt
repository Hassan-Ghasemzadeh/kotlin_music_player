package com.sftwr.cleandevelopment.musicplayer.designsystem.component

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.sftwr.cleandevelopment.musicplayer.designsystem.R

/**
 * Actions available in the Expandable Track FAB (Speed Dial).
 */
enum class TrackFabAction {
    NOW_PLAYING,
    SHUFFLE_ALL
}

/**
 * Shared, stateless Expandable FAB (Speed Dial) component for track-list screens.
 * Supports expanding into secondary mini-FAB actions (Now Playing, Shuffle All) along a
 * radial quarter-circle arc / horizontal-left expansion in front of the primary FAB,
 * ensuring zero overlap with the AlphabetIndexBar on the right edge.
 */
@Composable
fun ExpandableTrackFab(
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onAction: (TrackFabAction) -> Unit,
    onDismiss: () -> Unit,
    hasActiveTrack: Boolean,
    canShuffle: Boolean,
    modifier: Modifier = Modifier,
    containerColor: Color = LocalColorPalette.current.accent
) {
    val palette = LocalColorPalette.current
    val surfaceCard = palette.surfaceCard
    val density = LocalDensity.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val xSign = if (isRtl) 1f else -1f

    BackHandler(enabled = isExpanded) {
        onDismiss()
    }

    val expansionProgress by animateFloatAsState(
        targetValue = if (isExpanded) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "fab_expansion"
    )

    Box(
        modifier = modifier.wrapContentSize(),
        contentAlignment = Alignment.BottomEnd
    ) {
        // Action 1: Now Playing (Lower radial arc / horizontal left toward screen center)
        if (expansionProgress > 0.01f) {
            val dx1 = with(density) { (84.dp * xSign).toPx() } * expansionProgress
            val dy1 = with(density) { (-6.dp).toPx() } * expansionProgress

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .graphicsLayer {
                        translationX = dx1
                        translationY = dy1
                        alpha = expansionProgress
                        scaleX = expansionProgress
                        scaleY = expansionProgress
                    }
            ) {
                if (!isRtl) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = surfaceCard,
                        tonalElevation = 4.dp,
                        modifier = Modifier.border(
                            1.dp,
                            containerColor.copy(alpha = 0.3f),
                            RoundedCornerShape(8.dp)
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.now_playing),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (hasActiveTrack) Color.White else Color.White.copy(alpha = 0.38f),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                SmallFloatingActionButton(
                    onClick = {
                        if (hasActiveTrack) {
                            onAction(TrackFabAction.NOW_PLAYING)
                            onDismiss()
                        }
                    },
                    containerColor = if (hasActiveTrack) containerColor else containerColor.copy(
                        alpha = 0.38f
                    ),
                    contentColor = Color.Black,
                    shape = CircleShape,
                    modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = stringResource(R.string.now_playing)
                    )
                }
                if (isRtl) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = surfaceCard,
                        tonalElevation = 4.dp,
                        modifier = Modifier.border(
                            1.dp,
                            containerColor.copy(alpha = 0.3f),
                            RoundedCornerShape(8.dp)
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.now_playing),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (hasActiveTrack) Color.White else Color.White.copy(alpha = 0.38f),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Action 2: Shuffle All (Upper radial arc / diagonal up-left toward screen center)
        if (expansionProgress > 0.01f) {
            val dx2 = with(density) { (54.dp * xSign).toPx() } * expansionProgress
            val dy2 = with(density) { (-76.dp).toPx() } * expansionProgress

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .graphicsLayer {
                        translationX = dx2
                        translationY = dy2
                        alpha = expansionProgress
                        scaleX = expansionProgress
                        scaleY = expansionProgress
                    }
            ) {
                if (!isRtl) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = surfaceCard,
                        tonalElevation = 4.dp,
                        modifier = Modifier.border(
                            1.dp,
                            containerColor.copy(alpha = 0.3f),
                            RoundedCornerShape(8.dp)
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.shuffle_all),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (canShuffle) Color.White else Color.White.copy(alpha = 0.38f),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                SmallFloatingActionButton(
                    onClick = {
                        if (canShuffle) {
                            onAction(TrackFabAction.SHUFFLE_ALL)
                            onDismiss()
                        }
                    },
                    containerColor = if (canShuffle) containerColor else containerColor.copy(alpha = 0.38f),
                    contentColor = Color.Black,
                    shape = CircleShape,
                    modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Shuffle,
                        contentDescription = stringResource(R.string.shuffle_all)
                    )
                }
                if (isRtl) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = surfaceCard,
                        tonalElevation = 4.dp,
                        modifier = Modifier.border(
                            1.dp,
                            containerColor.copy(alpha = 0.3f),
                            RoundedCornerShape(8.dp)
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.shuffle_all),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (canShuffle) Color.White else Color.White.copy(alpha = 0.38f),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onToggleExpand,
            containerColor = containerColor,
            contentColor = Color.Black,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .border(2.dp, Color.White.copy(alpha = 0.5f), CircleShape)
        ) {
            Icon(
                imageVector = if (isExpanded) Icons.Default.Close else Icons.AutoMirrored.Filled.QueueMusic,
                contentDescription = if (isExpanded) stringResource(R.string.close_menu) else stringResource(R.string.expand_menu)
            )
        }
    }
}
