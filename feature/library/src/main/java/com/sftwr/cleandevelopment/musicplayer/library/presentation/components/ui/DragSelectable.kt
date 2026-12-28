package com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ui

import android.util.Log
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Mode of drag selection operation.
 * SELECT: Adds items passed over during drag to the selection.
 * DESELECT: Removes items passed over during drag from the selection.
 */
enum class DragMode {
    SELECT,
    DESELECT
}

/**
 * Coordinated state machine holder for active drag selection sessions.
 * Enforces re-arming on long-press so plain swipes/scrolls inside selection mode do not trigger extra selections.
 */
class DragSelectSession(
    val listState: LazyListState
) {
    var isDragActive by mutableStateOf(false)
        internal set
    var anchorIndex by mutableStateOf<Int?>(null)
        internal set
    var lastIndex by mutableStateOf<Int?>(null)
        internal set
    var dragMode by mutableStateOf(DragMode.SELECT)
        internal set
    var initialSelectionSnapshot by mutableStateOf<Set<String>>(emptySet())
        internal set

    /**
     * Arms the drag session when a long-press occurs on track `anchorIdx`.
     */
    fun arm(
        anchorIdx: Int,
        anchorTrackId: String,
        currentSelectedIds: Set<String>,
        isLongPressInsideSelectionMode: Boolean = false,
        onLongPressToggle: ((String) -> Unit)? = null
    ) {
        if (isLongPressInsideSelectionMode && onLongPressToggle != null) {
            onLongPressToggle(anchorTrackId)
            // Determine if anchor is selected after toggle
            val isNowSelected = anchorTrackId !in currentSelectedIds
            dragMode = if (isNowSelected) DragMode.SELECT else DragMode.DESELECT
            initialSelectionSnapshot = if (isNowSelected) {
                currentSelectedIds + anchorTrackId
            } else {
                currentSelectedIds - anchorTrackId
            }
        } else {
            // Initial long-press entering selection mode
            dragMode = DragMode.SELECT
            initialSelectionSnapshot = currentSelectedIds + anchorTrackId
        }

        anchorIndex = anchorIdx
        lastIndex = anchorIdx
        isDragActive = true
        Log.d("DragSelectSession", "armed: anchorIndex=$anchorIdx, trackId=$anchorTrackId, mode=$dragMode")
    }

    /**
     * Disarms the drag session immediately on release, cancellation, or disposal.
     */
    fun disarm() {
        if (isDragActive) {
            Log.d("DragSelectSession", "disarmed: anchorIndex=$anchorIndex, lastIndex=$lastIndex")
        }
        isDragActive = false
        anchorIndex = null
        lastIndex = null
        initialSelectionSnapshot = emptySet()
    }
}

@Composable
fun rememberDragSelectSession(listState: LazyListState): DragSelectSession {
    return remember(listState) { DragSelectSession(listState) }
}

/**
 * Hit-tests pointer position `(x, y)` against `LazyListState.layoutInfo.visibleItemsInfo`
 * to identify the list item index currently under or closest to the pointer.
 */
fun findItemIndexAtPosition(
    listState: LazyListState,
    position: Offset
): Int? {
    val visibleItems = listState.layoutInfo.visibleItemsInfo
    if (visibleItems.isEmpty()) return null

    val pointerY = position.y.toInt()

    // 1. Direct hit: Pointer Y falls within item layout bounds [offset, offset + size]
    val directMatch = visibleItems.firstOrNull { item ->
        pointerY >= item.offset && pointerY <= (item.offset + item.size)
    }
    if (directMatch != null) {
        return directMatch.index
    }

    // 2. Nearest item fallback: Handle edge padding, item spacing, or drag scrolling beyond visible items
    val nearestItem = visibleItems.minByOrNull { item ->
        val itemTop = item.offset
        val itemBottom = item.offset + item.size
        if (pointerY < itemTop) {
            itemTop - pointerY
        } else {
            pointerY - itemBottom
        }
    }

    return nearestItem?.index
}

/**
 * Calculates auto-scroll delta (pixels per frame step) based on pointer proximity to top/bottom edges.
 */
private fun calculateScrollDelta(
    pointerY: Float,
    viewportHeight: Float,
    thresholdPx: Float,
    maxSpeedPx: Float
): Float {
    return when {
        pointerY < thresholdPx -> {
            val dist = (thresholdPx - pointerY).coerceAtLeast(0f)
            val ratio = (dist / thresholdPx).coerceIn(0f, 1f)
            -maxSpeedPx * ratio
        }
        pointerY > (viewportHeight - thresholdPx) -> {
            val dist = (pointerY - (viewportHeight - thresholdPx)).coerceAtLeast(0f)
            val ratio = (dist / thresholdPx).coerceIn(0f, 1f)
            maxSpeedPx * ratio
        }
        else -> 0f
    }
}

/**
 * Adds drag-to-select (swipe selection) functionality to a `LazyColumn`.
 *
 * Enforces re-arming on every long-press so that a user MUST perform a long-press
 * to start a drag selection, both when entering selection mode and inside selection mode.
 */
@Composable
fun Modifier.dragToSelect(
    listState: LazyListState,
    isSelectionMode: Boolean,
    selectedIds: Set<String>,
    getTrackIdAtIndex: (Int) -> String?,
    onUpdateSelection: (Set<String>) -> Unit,
    onLongPressStart: ((String) -> Unit)? = null,
    onToggleSelect: ((String) -> Unit)? = null,
    autoScrollThreshold: Dp = 80.dp,
    session: DragSelectSession = rememberDragSelectSession(listState)
): Modifier {
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val thresholdPx = with(density) { autoScrollThreshold.toPx() }
    val maxScrollSpeedPx = with(density) { 20.dp.toPx() }

    val currentSelectedIds by rememberUpdatedState(selectedIds)
    val currentIsSelectionMode by rememberUpdatedState(isSelectionMode)
    val currentGetTrackIdAtIndex by rememberUpdatedState(getTrackIdAtIndex)
    val currentOnUpdateSelection by rememberUpdatedState(onUpdateSelection)
    val currentOnLongPressStart by rememberUpdatedState(onLongPressStart)
    val currentOnToggleSelect by rememberUpdatedState(onToggleSelect)

    var autoScrollJob by remember { mutableStateOf<Job?>(null) }
    var activePointerY by remember { mutableStateOf<Float?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            autoScrollJob?.cancel()
            autoScrollJob = null
            session.disarm()
        }
    }

    return this.pointerInput(Unit) {
        val updateSelectionForPosition = { position: Offset ->
            val anchorIdx = session.anchorIndex
            if (session.isDragActive && anchorIdx != null) {
                val currentIdx = findItemIndexAtPosition(listState, position) ?: anchorIdx
                session.lastIndex = currentIdx

                val minIdx = minOf(anchorIdx, currentIdx)
                val maxIdx = maxOf(anchorIdx, currentIdx)
                val rangeIds = (minIdx..maxIdx).mapNotNull { currentGetTrackIdAtIndex(it) }.toSet()

                val newSelection = when (session.dragMode) {
                    DragMode.SELECT -> session.initialSelectionSnapshot + rangeIds
                    DragMode.DESELECT -> session.initialSelectionSnapshot - rangeIds
                }

                if (newSelection != currentSelectedIds) {
                    currentOnUpdateSelection(newSelection)
                }
            }
        }

        awaitPointerEventScope {
            while (coroutineScope.isActive) {
                val downEvent = awaitPointerEvent(pass = PointerEventPass.Initial)
                val downChange = downEvent.changes.firstOrNull() ?: continue
                if (!downChange.pressed) continue

                val initialPosition = downChange.position
                val initialIndex = findItemIndexAtPosition(listState, initialPosition) ?: continue
                val initialTrackId = currentGetTrackIdAtIndex(initialIndex) ?: continue

                val inSelectionMode = currentIsSelectionMode
                var longPressFired = false
                val pointerId = downChange.id

                val longPressJob = coroutineScope.launch {
                    delay(viewConfiguration.longPressTimeoutMillis)
                    if (isActive) {
                        longPressFired = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)

                        if (!inSelectionMode) {
                            currentOnLongPressStart?.invoke(initialTrackId)
                            session.arm(
                                anchorIdx = initialIndex,
                                anchorTrackId = initialTrackId,
                                currentSelectedIds = currentSelectedIds,
                                isLongPressInsideSelectionMode = false
                            )
                        } else {
                            session.arm(
                                anchorIdx = initialIndex,
                                anchorTrackId = initialTrackId,
                                currentSelectedIds = currentSelectedIds,
                                isLongPressInsideSelectionMode = true,
                                onLongPressToggle = currentOnToggleSelect
                            )
                        }
                        updateSelectionForPosition(initialPosition)
                    }
                }

                val touchSlop = viewConfiguration.touchSlop
                var isPointerDown = true

                while (coroutineScope.isActive && isPointerDown) {
                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == pointerId } ?: break

                    if (change.pressed) {
                        val currentPosition = change.position
                        val dragDistance = (currentPosition - initialPosition).getDistance()

                        if (longPressFired && session.isDragActive) {
                            change.consume()
                            activePointerY = currentPosition.y
                            updateSelectionForPosition(currentPosition)

                            val viewportHeight = listState.layoutInfo.viewportSize.height.toFloat()
                            val isNearTop = currentPosition.y < thresholdPx
                            val isNearBottom = currentPosition.y > (viewportHeight - thresholdPx)
                            if (isNearTop || isNearBottom) {
                                if (autoScrollJob?.isActive != true) {
                                    autoScrollJob = coroutineScope.launch {
                                        while (isActive && session.isDragActive) {
                                            val y = activePointerY ?: break
                                            val delta = calculateScrollDelta(y, viewportHeight, thresholdPx, maxScrollSpeedPx)
                                            if (delta != 0f) {
                                                listState.scrollBy(delta)
                                                activePointerY?.let { latestY ->
                                                    updateSelectionForPosition(Offset(currentPosition.x, latestY))
                                                }
                                            }
                                            delay(16)
                                        }
                                    }
                                }
                            } else {
                                autoScrollJob?.cancel()
                                autoScrollJob = null
                            }
                        } else if (dragDistance > touchSlop) {
                            longPressJob.cancel()
                            break
                        }
                    } else {
                        isPointerDown = false
                        longPressJob.cancel()
                        autoScrollJob?.cancel()
                        autoScrollJob = null
                        session.disarm()
                        activePointerY = null
                    }
                }
            }
        }
    }
}
