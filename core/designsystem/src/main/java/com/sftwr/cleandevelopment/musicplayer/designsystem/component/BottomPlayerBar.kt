package com.sftwr.cleandevelopment.musicplayer.designsystem.component

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import coil.compose.AsyncImage
import com.sftwr.cleandevelopment.musicplayer.designsystem.R
import kotlin.math.roundToInt

/**
 * Compact and sleek bottom mini player bar displaying track metadata, controls, and an interactive seek slider.
 */
@Composable
fun BottomPlayerBar(
    modifier: Modifier = Modifier,
    hasNext: Boolean = true,
    hasPrevious: Boolean = true,
    canSkipNext: Boolean = true,
    canSkipPrevious: Boolean = true,
    artUri: Bitmap?,
    songTitle: String,
    artistName: String,
    isPlaying: Boolean,
    progress: Float = 0f,
    currentPositionMs: Long = 0L,
    durationMs: Long = 0L,
    accentColor: Color = Color.Cyan,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onPlayerClick: () -> Unit,
    onSeekTo: ((Long) -> Unit)? = null,
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(0f) }

    val effectiveHasNext = hasNext && canSkipNext
    val effectiveHasPrevious = hasPrevious && canSkipPrevious

    val calculatedProgress = if (durationMs > 0L) {
        (currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        progress.coerceIn(0f, 1f)
    }

    val activeProgress = if (isDragging) dragProgress else calculatedProgress

    GlassCard(
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(68.dp)
            .clickable(onClick = onPlayerClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val layoutDirection = LocalLayoutDirection.current
            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.Gray)
                        ) {
                            val isAlbumArtworkEnabled = LocalAlbumArtworkEnabled.current
                            if (isAlbumArtworkEnabled && artUri != null) {
                                AsyncImage(
                                    model = artUri,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.DarkGray),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_default_album_art),
                                        contentDescription = null,
                                        modifier = Modifier.matchParentSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = songTitle,
                                color = Color.White,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = artistName,
                                color = Color.White.copy(alpha = 0.75f),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Normal,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            IconButton(
                                enabled = effectiveHasPrevious,
                                onClick = onPreviousClick,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipPrevious,
                                    contentDescription = "Previous",
                                    tint = Color.White.copy(alpha = if (effectiveHasPrevious) 1f else 0.3f),
                                    modifier = Modifier
                                        .size(22.dp)
                                        .semantics { if (!effectiveHasPrevious) disabled() }
                                )
                            }

                            IconButton(
                                onClick = onPlayPauseClick,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "Play/Pause",
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            IconButton(
                                enabled = effectiveHasNext,
                                onClick = onNextClick,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipNext,
                                    contentDescription = "Next",
                                    tint = Color.White.copy(alpha = if (effectiveHasNext) 1f else 0.3f),
                                    modifier = Modifier
                                        .size(22.dp)
                                        .semantics { if (!effectiveHasNext) disabled() }
                                )
                            }
                        }
                    }
                }
            }

            // Interactive seek slider / progress bar along the bottom of the Mini Player
            val density = LocalDensity.current
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .align(Alignment.BottomCenter)
                    .pointerInput(durationMs, onSeekTo) {
                        if (onSeekTo != null && durationMs > 0L) {
                            detectTapGestures(
                                onPress = { offset ->
                                    if (size.width > 0) {
                                        val newProgress = (offset.x / size.width).coerceIn(0f, 1f)
                                        isDragging = true
                                        dragProgress = newProgress
                                        val released = tryAwaitRelease()
                                        if (released) {
                                            onSeekTo((dragProgress * durationMs).toLong())
                                        }
                                        isDragging = false
                                    }
                                }
                            )
                        }
                    }
                    .pointerInput(durationMs, onSeekTo) {
                        if (onSeekTo != null && durationMs > 0L) {
                            detectHorizontalDragGestures(
                                onDragStart = { offset ->
                                    if (size.width > 0) {
                                        isDragging = true
                                        dragProgress = (offset.x / size.width).coerceIn(0f, 1f)
                                    }
                                },
                                onDragEnd = {
                                    onSeekTo((dragProgress * durationMs).toLong())
                                    isDragging = false
                                },
                                onDragCancel = {
                                    isDragging = false
                                },
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    if (size.width > 0) {
                                        dragProgress = (change.position.x / size.width).coerceIn(0f, 1f)
                                    }
                                }
                            )
                        }
                    }
            ) {
                val totalWidthPx = this.constraints.maxWidth.toFloat()
                // Background track
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .align(Alignment.BottomCenter)
                        .background(Color.White.copy(alpha = 0.2f))
                ) {
                    // Filled active track
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(activeProgress)
                            .height(3.dp)
                            .background(accentColor)
                    )
                }

                // Interactive thumb indicator when dragging
                if (isDragging && totalWidthPx > 0f) {
                    val thumbSizePx = with(density) { 6.dp.toPx() }
                    val thumbX = (activeProgress * totalWidthPx - thumbSizePx / 2f).coerceIn(0f, (totalWidthPx - thumbSizePx).coerceAtLeast(0f))
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .offset {
                                IntOffset(
                                    x = thumbX.roundToInt(),
                                    y = 0
                                )
                            }
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                }
            }
        }
    }
}
