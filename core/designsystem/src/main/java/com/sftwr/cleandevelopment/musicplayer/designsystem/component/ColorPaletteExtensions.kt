package com.sftwr.cleandevelopment.musicplayer.designsystem.component

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.sftwr.cleandevelopment.musicplayer.domain.model.ColorPalette

val ColorPalette.primaryBackground: Color
    get() = Color(primaryBackgroundHex)

val ColorPalette.secondaryBackground: Color
    get() = Color(secondaryBackgroundHex)

val ColorPalette.surfaceCard: Color
    get() = Color(surfaceCardHex)

val ColorPalette.accent: Color
    get() = Color(accentHex)

val ColorPalette.gradientBrush: Brush
    get() = Brush.verticalGradient(
        colors = listOf(
            primaryBackground,
            secondaryBackground,
            surfaceCard
        )
    )
