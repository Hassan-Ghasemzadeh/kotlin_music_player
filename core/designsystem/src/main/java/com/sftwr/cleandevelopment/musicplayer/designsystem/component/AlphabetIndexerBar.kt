package com.sftwr.cleandevelopment.musicplayer.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex


/**
 * A production-ready, customizable Alphabet Indexer Bar component that enables users
 * to fast-scroll through sorted lists via touch down or vertical drag gestures.
 *
 * Dynamically supports LTR and RTL layout directions with symmetric edge offsets to ensure
 * the selection bubble maintains an identical gap from the track column in both language directions.
 */
@Composable
fun AlphabetIndexerBar(
    letters: List<String>,
    onLetterSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    neonColor: Color = LocalColorPalette.current.accent,
    glassColor: Color = Color.White.copy(alpha = 0.08f)
) {
    // Detect active layout direction
    val layoutDirection = LocalLayoutDirection.current
    val isRtl = layoutDirection == LayoutDirection.Rtl
    val haptic = LocalHapticFeedback.current

    // Remember updated state references to prevent pointer input cancellation on recomposition
    val currentLetters by rememberUpdatedState(letters)
    val currentOnLetterSelected by rememberUpdatedState(onLetterSelected)

    // Touch interaction states
    var selectedLetter by remember { mutableStateOf<String?>(null) }
    var isDragging by remember { mutableStateOf(false) }
    var totalHeight by remember { mutableFloatStateOf(0f) }

    val density = LocalDensity.current
    val verticalPaddingPx = remember(density) { with(density) { 4.dp.toPx() } }

    /**
     * Safely maps vertical touch position (posY) to the corresponding letter in the list.
     * Accounts for vertical insets/padding inside the track column so top-to-bottom drag
     * aligns accurately with visual letter items.
     */
    fun updateSelectedLetter(posY: Float) {
        if (totalHeight > 0f && currentLetters.isNotEmpty()) {
            val contentHeight = (totalHeight - (verticalPaddingPx * 2)).coerceAtLeast(1f)
            val clampedY = (posY - verticalPaddingPx).coerceIn(0f, contentHeight - 0.0001f)
            val fraction = clampedY / contentHeight
            val index = (fraction * currentLetters.size).toInt().coerceIn(0, currentLetters.size - 1)

            val letter = currentLetters[index]
            if (selectedLetter != letter) {
                selectedLetter = letter
                currentOnLetterSelected(letter)
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }

    // Offset to position the bar perfectly centered in the margin between the screen edge and track cards
    val barEdgeOffset = if (isRtl) (-9).dp else 9.dp

    // Symmetric bubble horizontal offset relative to the fixed container:
    // In RTL (bar on left screen edge): +52.dp matches LTR spacing exactly
    // In LTR (bar on right screen edge): -52.dp matches RTL spacing exactly
    val bubbleAlignment = if (isRtl) Alignment.CenterEnd else Alignment.CenterStart
    val bubbleXOffset = if (isRtl) 52.dp else (-52).dp

    Box(
        modifier = modifier
            .fillMaxHeight()
            .absoluteOffset(x = barEdgeOffset)
            .width(26.dp)
            .padding(vertical = 4.dp)
            .zIndex(10f),
        contentAlignment = Alignment.Center
    ) {
        // 1. Fast Scroller Interactive Track Container (Fixed width 22.dp)
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(22.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(glassColor)
                .onSizeChanged { size ->
                    totalHeight = size.height.toFloat()
                }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        isDragging = true
                        updateSelectedLetter(down.position.y)

                        drag(down.id) { change ->
                            change.consume()
                            updateSelectedLetter(change.position.y)
                        }

                        isDragging = false
                        selectedLetter = null
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            // Inner Column rendering letters with equal weight distribution
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                letters.forEach { letter ->
                    val isSelected = letter == selectedLetter
                    Box(
                        modifier = Modifier
                            .weight(1f, fill = true)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = letter,
                            color = if (isSelected) neonColor else Color.White.copy(alpha = 0.7f),
                            fontSize = if (letters.size > 25) 9.sp else 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // 2. Floating Letter Selection Popup Indicator (Positioned independently with absoluteOffset)
        AnimatedVisibility(
            visible = isDragging && selectedLetter != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(bubbleAlignment)
                .absoluteOffset(x = bubbleXOffset)
                .zIndex(20f)
        ) {
            Box(
                modifier = Modifier
                    .requiredSize(50.dp)
                    .clip(CircleShape)
                    .background(neonColor.copy(alpha = 0.95f))
                    .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = selectedLetter ?: "",
                    color = Color.Black,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
