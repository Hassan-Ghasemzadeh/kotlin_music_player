package com.sftwr.cleandevelopment.musicplayer.library.presentation.lockscreen.ui

import android.util.Log
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.LocalColorPalette
import com.sftwr.cleandevelopment.musicplayer.designsystem.icon.CaptionSearch
import com.sftwr.cleandevelopment.musicplayer.home.R
import com.sftwr.cleandevelopment.musicplayer.library.core.util.formatTime
import com.sftwr.cleandevelopment.musicplayer.library.presentation.lockscreen.viewmodel.LockScreenViewModel
import com.sftwr.cleandevelopment.musicplayer.library.presentation.lyrics.ui.SynchronizedLyricView
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

/**
 * Dedicated Jetpack Compose full-screen Lock Screen Player UI.
 * Features circular artwork, in-place lyrics display behind/over artwork area matching Now Playing screen,
 * top-left time and date header, top-right playing queue trigger & sheet, interactive slide-to-unlock gesture bar,
 * and user-selected gradient background theme.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LockScreenPlayerScreen(
    viewModel: LockScreenViewModel,
    onUnlockClick: () -> Unit,
    modifier: Modifier = Modifier,
    onCloseClick: () -> Unit = {}
) {
    val currentSong by viewModel.currentSong.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val isShuffleEnabled by viewModel.isShuffleEnabled.collectAsStateWithLifecycle()
    val currentPosition by viewModel.currentPosition.collectAsStateWithLifecycle()
    val lyric by viewModel.currentLyric.collectAsStateWithLifecycle()
    val artworkModel by viewModel.artworkModel.collectAsStateWithLifecycle()
    val queue by viewModel.queue.collectAsStateWithLifecycle()

    val accentColor = LocalColorPalette.current.accent
    val gradientBrush = LocalColorPalette.current.gradientBrush
    val surfaceCardColor = LocalColorPalette.current.surfaceCard

    val songDuration = currentSong?.durationInMs ?: 0L

    var isDraggingSlider by remember { mutableStateOf(false) }
    var dragPosition by remember { mutableFloatStateOf(0f) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var isLyricOverlayActive by remember { mutableStateOf(false) }

    val activePosition = if (isDraggingSlider) dragPosition.toLong() else currentPosition

    val context = LocalContext.current

    // Header Time & Date state
    var currentTimeString by remember { mutableStateOf("") }
    var currentDateString by remember { mutableStateOf("") }

    val layoutDirection = LocalLayoutDirection.current

    LaunchedEffect(layoutDirection) {
        val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
        val timeFormat = SimpleDateFormat("hh:mm", locale)
        val dateFormat = SimpleDateFormat("EEEE, dd MMMM", locale)
        while (true) {
            val now = Date()
            currentTimeString = timeFormat.format(now)
            currentDateString = dateFormat.format(now)
            delay(1000L.milliseconds)
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(brush = gradientBrush)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header Area: Top-Left Time & Date + Top-Right Playing Queue Trigger
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            text = currentTimeString.ifEmpty { "12:00" },
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            fontSize = 45.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = currentDateString.ifEmpty { "Monday, 1 January" },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Normal,
                            color = Color.White.copy(alpha = 0.75f),
                            fontSize = 18.sp
                        )
                    }

                    IconButton(onClick = { showQueueSheet = true }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                            contentDescription = stringResource(R.string.playing_queue),
                            tint = accentColor,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Middle Content Region: Bounded Circular Artwork or In-Place Lyrics Layer
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f),
                    contentAlignment = Alignment.Center
                ) {
                    if (isLyricOverlayActive) {
                        val activeLyric = lyric
                        if (activeLyric != null && activeLyric.content.isNotBlank()) {
                            SynchronizedLyricView(
                                lyric = activeLyric,
                                currentPositionMs = currentPosition,
                                onSeekTo = { seekMs -> viewModel.seekTo(seekMs) },
                                onEditClick = {},
                                onCloseClick = { isLyricOverlayActive = false },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(24.dp)),
                                shouldShowEdit = false,
                            )
                        } else {
                            LockScreenNoLyricView(
                                onCloseClick = { isLyricOverlayActive = false },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(24.dp))
                            )
                        }
                    } else {
                        Card(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .border(
                                    width = 2.dp,
                                    color = accentColor.copy(alpha = 0.4f),
                                    shape = CircleShape
                                )
                                .clickable {
                                    isLyricOverlayActive = !isLyricOverlayActive
                                },
                            shape = CircleShape,
                            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
                            colors = CardDefaults.cardColors(containerColor = surfaceCardColor)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                if (artworkModel != null) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(artworkModel)
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = currentSong?.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_default_album_art),
                                        contentDescription = null,
                                        modifier = Modifier.matchParentSize(),
                                        contentScale = ContentScale.Crop,
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Track & Artist Metadata
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = currentSong?.title ?: stringResource(R.string.unknown_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = currentSong?.artist ?: stringResource(R.string.unknown_artist),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }

                // Progress Bar / Seek Slider
                Column(modifier = Modifier.fillMaxWidth()) {
                    val safeDuration = if (songDuration > 0L) songDuration.toFloat() else 1f
                    val safePosition =
                        activePosition.coerceIn(0L, songDuration.coerceAtLeast(0L)).toFloat()
                    Slider(
                        value = safePosition, onValueChange = {
                            isDraggingSlider = true
                            dragPosition = it
                        }, onValueChangeFinished = {
                            isDraggingSlider = false
                            viewModel.seekTo(dragPosition.toLong())
                        }, valueRange = 0f..safeDuration, colors = SliderDefaults.colors(
                            thumbColor = accentColor,
                            activeTrackColor = accentColor,
                            inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                        ), modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = activePosition.formatTime(),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                        Text(
                            text = songDuration.formatTime(),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    }
                }

                // Transport Controls Row
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Shuffle
                        IconButton(onClick = { viewModel.toggleShuffle() }) {
                            Icon(
                                imageVector = Icons.Default.Shuffle,
                                contentDescription = null,
                                tint = if (isShuffleEnabled) accentColor else Color.White.copy(alpha = 0.5f)
                            )
                        }

                        // Skip Previous
                        IconButton(
                            onClick = { viewModel.skipPrevious() }, modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipPrevious,
                                contentDescription = stringResource(R.string.previous_track),
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        // Play/Pause Large FAB
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(accentColor)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { viewModel.togglePlayPause() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) stringResource(R.string.pause) else stringResource(
                                    R.string.play
                                ),
                                tint = Color.Black,
                                modifier = Modifier.size(40.dp)
                            )
                        }

                        // Skip Next
                        IconButton(
                            onClick = { viewModel.skipNext() }, modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipNext,
                                contentDescription = stringResource(R.string.next),
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        // Favorite Toggle
                        IconButton(onClick = { viewModel.toggleFavorite() }) {
                            Icon(
                                imageVector = if (currentSong?.isFavorite == true) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = stringResource(R.string.favorites),
                                tint = if (currentSong?.isFavorite == true) MaterialTheme.colorScheme.error else Color.White.copy(
                                    alpha = 0.7f
                                )
                            )
                        }
                    }
                }
                // Bottom Draggable "Slide to Unlock" Control Bar
                SlideToUnlockBar(
                    onUnlock = onUnlockClick, modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        // Playing Queue Modal Bottom Sheet (Matching Now Playing screen)
        if (showQueueSheet) {
            ModalBottomSheet(
                onDismissRequest = { showQueueSheet = false },
                sheetState = rememberModalBottomSheetState(),
                containerColor = Color.Transparent,
                dragHandle = { BottomSheetDefaults.DragHandle(color = Color.White.copy(alpha = 0.4f)) }) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.7f)
                        .background(brush = gradientBrush)
                        .padding(16.dp)
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.playing_queue),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold, color = Color.White
                                )
                            )
                            Text(
                                text = "${queue.size} tracks",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = Color.White.copy(alpha = 0.7f)
                                )
                            )
                        }

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(queue) { index, song ->
                                val isCurrentSong = song.id == currentSong?.id
                                Card(
                                    onClick = {
                                        viewModel.playQueueItem(index)
                                    },
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isCurrentSong) accentColor.copy(
                                            alpha = 0.3f
                                        ) else Color(0x11FFFFFF)
                                    ),
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .background(
                                                    color = if (isCurrentSong) accentColor.copy(
                                                        alpha = 0.3f
                                                    ) else Color(
                                                        0x22FFFFFF
                                                    ), shape = MaterialTheme.shapes.small
                                                ), contentAlignment = Alignment.Center
                                        ) {
                                            if (isCurrentSong && isPlaying) {
                                                Icon(
                                                    imageVector = Icons.Default.PlayArrow,
                                                    contentDescription = "Playing",
                                                    tint = accentColor,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            } else {
                                                Text(
                                                    text = "${index + 1}",
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        color = Color.White.copy(alpha = 0.7f),
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(12.dp))

                                        Column(
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = song.title,
                                                style = MaterialTheme.typography.bodyLarge.copy(
                                                    fontWeight = if (isCurrentSong) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isCurrentSong) accentColor else Color.White
                                                ),
                                                maxLines = 1
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = song.artist,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    color = Color.White.copy(alpha = 0.6f)
                                                ),
                                                maxLines = 1
                                            )
                                        }

                                        IconButton(
                                            onClick = { viewModel.removeFromQueue(index) }) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Remove from Queue",
                                                tint = Color.White.copy(alpha = 0.6f),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Direct display view for when no lyrics exist.
 * Matches the Now Playing screen layout without circular clipping, showing behind/over artwork area.
 */
@Composable
private fun LockScreenNoLyricView(
    onCloseClick: () -> Unit, modifier: Modifier = Modifier
) {
    val accentColor = LocalColorPalette.current.accent

    Surface(
        modifier = modifier.fillMaxSize(), color = Color.Black.copy(alpha = 0.5f),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp), contentAlignment = Alignment.Center
        ) {
            IconButton(
                onClick = onCloseClick,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 4.dp, end = 4.dp)
                    .size(36.dp)
                    .background(Color.White.copy(alpha = 0.2f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.close),
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Icon(
                    imageVector = CaptionSearch,
                    contentDescription = null,
                    tint = accentColor.copy(alpha = 0.7f),
                    modifier = Modifier.size(44.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.lyric_not_found),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                )
            }
        }
    }
}

/**
 * Interactive draggable "Slide to unlock" gesture control bar.
 * In LTR mode (e.g., English / چپ به راست): handle starts at physical LEFT, user drags RIGHT (--->),
 * fill expands from Left to Right, arrow points RIGHT.
 * In RTL mode (e.g., Persian / راست به چپ): handle starts at physical RIGHT, user drags LEFT (<---),
 * fill expands from Right to Left, arrow points LEFT.
 */
@Composable
private fun SlideToUnlockBar(
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        val accentColor = LocalColorPalette.current.accent

        var offsetX by remember { mutableFloatStateOf(0f) }
        var widthPx by remember { mutableFloatStateOf(0f) }

        val barHeight = 56.dp
        val paddingDp = 4.dp
        val thumbSizeDp = 48.dp

        val density = LocalDensity.current
        val paddingPx = with(density) { paddingDp.toPx() }
        val thumbSizePx = with(density) { thumbSizeDp.toPx() }

        // Total horizontal drag distance available for the thumb handle
        val maxDragPx = (widthPx - thumbSizePx - (2f * paddingPx)).coerceAtLeast(1f)
        val dragFraction = (offsetX / maxDragPx).coerceIn(0f, 1f)

        val animatedOffsetX by animateFloatAsState(
            targetValue = offsetX,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "SlideOffset"
        )

        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(barHeight)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.15f))
                .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(50))
                .onGloballyPositioned { coordinates ->
                    widthPx = coordinates.size.width.toFloat()
                },
            contentAlignment = if (isRtl) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            // Active progress fill expanding behind the handle in the direction of drag
            val animatedFillWidthDp = with(density) {
                (paddingPx + thumbSizePx + animatedOffsetX).toDp()
            }
            Box(
                modifier = Modifier
                    .align(if (isRtl) Alignment.CenterEnd else Alignment.CenterStart)
                    .width(animatedFillWidthDp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(accentColor.copy(alpha = 0.25f))
            )

            // Center Prompt Text (localized, fades out as handle is dragged)
            Text(
                text = stringResource(R.string.slide_to_unlock),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = (1f - dragFraction * 1.5f).coerceIn(0f, 1f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 60.dp),
                textAlign = TextAlign.Center
            )

            // Draggable Thumb Handle
            // In LTR: starts at Left, offset +animatedOffsetX shifts it Right (--->)
            // In RTL: starts at Right, offset -animatedOffsetX shifts it Left (<---)
            val thumbOffsetPx = if (isRtl) -animatedOffsetX else animatedOffsetX

            Box(
                modifier = Modifier
                    .offset { IntOffset(thumbOffsetPx.roundToInt(), 0) }
                    .padding(paddingDp)
                    .size(thumbSizeDp)
                    .clip(CircleShape)
                    .background(accentColor)
                    .pointerInput(maxDragPx, isRtl) {
                        detectHorizontalDragGestures(
                            onDragStart = { },
                            onDragEnd = {
                                if (offsetX >= maxDragPx * 0.65f) {
                                    Log.d(
                                        "SlideToUnlockBar",
                                        "Unlock threshold reached (65%). Triggering onUnlock()."
                                    )
                                    onUnlock()
                                }
                                offsetX = 0f
                            },
                            onDragCancel = {
                                offsetX = 0f
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                // In LTR, user swipes RIGHT (dragAmount > 0) -> delta = +dragAmount
                                // In RTL, user swipes LEFT (dragAmount < 0) -> delta = -dragAmount
                                val delta = if (isRtl) -dragAmount else dragAmount
                                offsetX = (offsetX + delta).coerceIn(0f, maxDragPx)
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isRtl) Icons.AutoMirrored.Filled.KeyboardArrowLeft else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = Color.Black,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}
