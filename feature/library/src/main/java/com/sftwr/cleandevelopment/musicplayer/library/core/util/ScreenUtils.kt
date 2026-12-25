package com.sftwr.cleandevelopment.musicplayer.library.core.util

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Calculates the standard bottom padding required to prevent content
 * from being obscured by the floating mini-player/selection bottom action bar and system navigation bar.
 */
@Composable
fun rememberPlayerAwareBottomPadding(
    isSelectionMode: Boolean = false,
    miniPlayerHeight: Dp = 92.dp,
    selectionBarHeight: Dp = 64.dp
): Dp {
    val navigationBarBottomPadding =
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return if (isSelectionMode) {
        selectionBarHeight + navigationBarBottomPadding + 16.dp
    } else {
        miniPlayerHeight + navigationBarBottomPadding + 16.dp
    }
}
