package com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.GlassCard
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.LocalColorPalette
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.accent
import com.sftwr.cleandevelopment.musicplayer.home.R
import kotlinx.coroutines.delay

@Composable
fun TrimTransportControls(
    isPlaying: Boolean,
    isLooping: Boolean,
    onTogglePlayPause: () -> Unit,
    onStepBack1s: () -> Unit,
    onStepForward1s: () -> Unit,
    onToggleLooping: () -> Unit,
    modifier: Modifier = Modifier
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        val palette = LocalColorPalette.current
        val accentColor = palette.accent

        GlassCard(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp, horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Loop Toggle Button
                IconButton(
                    onClick = onToggleLooping,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Repeat,
                        contentDescription = stringResource(R.string.loop_selection),
                        tint = if (isLooping) accentColor else Color.White.copy(alpha = 0.4f),
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Repeating 1-Second Step Back (-1s)
                RepeatingTransportStepButton(
                    icon = Icons.Default.FastRewind,
                    label = "1s",
                    contentDescription = "-1s",
                    labelBeforeIcon = false,
                    onStep = onStepBack1s
                )

                // Play / Pause Main Preview Button
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier
                        .size(60.dp)
                        .background(accentColor, CircleShape),
                    colors = IconButtonDefaults.iconButtonColors(containerColor = accentColor)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Color.Black,
                        modifier = Modifier.size(34.dp)
                    )
                }

                // Repeating 1-Second Step Forward (+1s)
                RepeatingTransportStepButton(
                    icon = Icons.Default.FastForward,
                    label = "1s",
                    contentDescription = "+1s",
                    labelBeforeIcon = true,
                    onStep = onStepForward1s
                )
            }
        }
    }
}

@Composable
private fun RepeatingTransportStepButton(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    labelBeforeIcon: Boolean,
    onStep: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val currentOnStep by rememberUpdatedState(onStep)
    var isPressed by remember { mutableStateOf(false) }

    LaunchedEffect(isPressed) {
        if (!isPressed) return@LaunchedEffect

        currentOnStep()
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)

        delay(280L)
        var stepCount = 0
        while (isPressed) {
            currentOnStep()
            stepCount++
            val nextDelay = if (stepCount > 12) 90L else 160L
            delay(nextDelay)
        }
    }

    Box(
        modifier = Modifier
            .size(48.dp)
            .background(
                color = if (isPressed) Color.White.copy(alpha = 0.16f) else Color.Transparent,
                shape = CircleShape
            )
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        try {
                            tryAwaitRelease()
                        } finally {
                            isPressed = false
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (labelBeforeIcon) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    ),
                    color = Color.White
                )
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    ),
                    color = Color.White
                )
            }
        }
    }
}
