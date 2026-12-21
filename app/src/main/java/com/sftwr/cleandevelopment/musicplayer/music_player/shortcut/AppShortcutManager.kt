package com.sftwr.cleandevelopment.musicplayer.music_player.shortcut

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.PorterDuff
import android.os.Build
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.DrawableCompat
import androidx.core.graphics.drawable.IconCompat
import com.sftwr.cleandevelopment.musicplayer.domain.model.ColorPalette
import com.sftwr.cleandevelopment.musicplayer.music_player.MainActivity
import com.sftwr.cleandevelopment.musicplayer.music_player.R
import com.sftwr.cleandevelopment.musicplayer.music_player.navigation.MainViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Helper responsible for managing native launcher App Shortcuts (Quick Actions)
 * and updating shortcut icon tinting dynamically to match the active [ColorPalette] theme accent color.
 */
@Singleton
class AppShortcutManager @Inject constructor(
    @param:ApplicationContext private val context: Context
) {

    fun updateAppShortcuts(palette: ColorPalette) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return

        val tintColor = palette.accentHex.toInt()
        val density = context.resources.displayMetrics.density
        val sizePx = (48 * density).toInt().coerceAtLeast(96)

        fun createTintedIcon(resId: Int): IconCompat {
            val drawable = AppCompatResources.getDrawable(context, resId)?.mutate()
                ?: return IconCompat.createWithResource(context, resId)

            DrawableCompat.setTint(drawable, tintColor)
            DrawableCompat.setTintMode(drawable, PorterDuff.Mode.SRC_IN)

            val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, sizePx, sizePx)
            drawable.draw(canvas)

            return IconCompat.createWithBitmap(bitmap)
        }

        try {
            val resumeShortcut = ShortcutInfoCompat.Builder(context, "resume_playback")
                .setShortLabel(context.getString(R.string.shortcut_resume_playback))
                .setLongLabel(context.getString(R.string.shortcut_resume_playback_long))
                .setIcon(createTintedIcon(R.drawable.ic_shortcut_play))
                .setIntent(
                    Intent(context, MainActivity::class.java).apply {
                        action = MainViewModel.ACTION_RESUME_PLAYBACK
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                )
                .build()

            val shuffleShortcut = ShortcutInfoCompat.Builder(context, "shuffle_all")
                .setShortLabel(context.getString(R.string.shortcut_shuffle_all))
                .setLongLabel(context.getString(R.string.shortcut_shuffle_all_long))
                .setIcon(createTintedIcon(R.drawable.ic_shortcut_shuffle))
                .setIntent(
                    Intent(context, MainActivity::class.java).apply {
                        action = MainViewModel.ACTION_SHUFFLE_ALL
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                )
                .build()

            val favoritesShortcut = ShortcutInfoCompat.Builder(context, "favorites")
                .setShortLabel(context.getString(R.string.shortcut_favorites))
                .setLongLabel(context.getString(R.string.shortcut_favorites_long))
                .setIcon(createTintedIcon(R.drawable.ic_shortcut_favorite))
                .setIntent(
                    Intent(context, MainActivity::class.java).apply {
                        action = MainViewModel.ACTION_OPEN_FAVORITES
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                )
                .build()

            val searchShortcut = ShortcutInfoCompat.Builder(context, "search")
                .setShortLabel(context.getString(R.string.shortcut_search))
                .setLongLabel(context.getString(R.string.shortcut_search_long))
                .setIcon(createTintedIcon(R.drawable.ic_shortcut_search))
                .setIntent(
                    Intent(context, MainActivity::class.java).apply {
                        action = MainViewModel.ACTION_OPEN_SEARCH
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                )
                .build()

            val shortcuts = listOf(resumeShortcut, shuffleShortcut, favoritesShortcut, searchShortcut)
            ShortcutManagerCompat.removeAllDynamicShortcuts(context)
            ShortcutManagerCompat.addDynamicShortcuts(context, shortcuts)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
