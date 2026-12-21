package com.sftwr.cleandevelopment.musicplayer.music_player.shortcut

import android.content.Context
import com.sftwr.cleandevelopment.musicplayer.domain.model.ColorPalette

/**
 * Abstraction for dynamic App Shortcuts updates based on system theme / palette changes.
 */
interface ShortcutController {
    fun updateAppShortcuts(context: Context, palette: ColorPalette)
    fun updateAppShortcuts(palette: ColorPalette)
}
