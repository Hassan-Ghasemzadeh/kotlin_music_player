package com.sftwr.cleandevelopment.musicplayer.music_player.shortcut

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.os.Build
import android.util.Log
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.sftwr.cleandevelopment.musicplayer.domain.model.ColorPalette
import com.sftwr.cleandevelopment.musicplayer.music_player.MainActivity
import com.sftwr.cleandevelopment.musicplayer.music_player.R
import com.sftwr.cleandevelopment.musicplayer.music_player.navigation.MainViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import androidx.core.graphics.createBitmap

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
        Log.d(
            "AppShortcutManager",
            "Updating app shortcuts with palette: ${palette.id}, accent: #%08X".format(tintColor)
        )

        val density = context.resources.displayMetrics.density
        val sizePx = (108 * density).toInt().coerceAtLeast(216)
        val paddingPx = (sizePx * 0.18f).toInt()
        val iconSize = sizePx - (paddingPx * 2)

        fun createTintedIcon(resId: Int): IconCompat {
            val drawable = AppCompatResources.getDrawable(context, resId)?.mutate()
                ?: return IconCompat.createWithResource(context, resId)

            drawable.colorFilter = PorterDuffColorFilter(tintColor, PorterDuff.Mode.SRC_IN)

            val bitmap = createBitmap(sizePx, sizePx)
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE)
            drawable.setBounds(paddingPx, paddingPx, paddingPx + iconSize, paddingPx + iconSize)
            drawable.draw(canvas)

            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                IconCompat.createWithAdaptiveBitmap(bitmap)
            } else {
                IconCompat.createWithBitmap(bitmap)
            }
        }

        try {
            // Remove any existing shortcuts across all possible palette IDs to prevent launcher icon caching
            val oldIds = ColorPalette.entries.flatMap { p ->
                listOf(
                    "resume_playback_${p.id}",
                    "shuffle_all_${p.id}",
                    "favorites_${p.id}",
                    "search_${p.id}",
                    "resume_playback_${p.id}_v2",
                    "shuffle_all_${p.id}_v2",
                    "favorites_${p.id}_v2",
                    "search_${p.id}_v2",
                    "resume_playback_${p.id}_v3",
                    "shuffle_all_${p.id}_v3",
                    "favorites_${p.id}_v3",
                    "search_${p.id}_v3"
                )
            } + listOf("resume_playback", "shuffle_all", "favorites", "search")

            try {
                ShortcutManagerCompat.removeDynamicShortcuts(context, oldIds)
            } catch (_: Exception) {
                // ignore
            }
            ShortcutManagerCompat.removeAllDynamicShortcuts(context)

            val resumeId = "resume_playback_${palette.id}_v3"
            val shuffleId = "shuffle_all_${palette.id}_v3"
            val favoritesId = "favorites_${palette.id}_v3"
            val searchId = "search_${palette.id}_v3"

            val resumeShortcut = ShortcutInfoCompat.Builder(context, resumeId)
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

            val shuffleShortcut = ShortcutInfoCompat.Builder(context, shuffleId)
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

            val favoritesShortcut = ShortcutInfoCompat.Builder(context, favoritesId)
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

            val searchShortcut = ShortcutInfoCompat.Builder(context, searchId)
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

            val shortcuts =
                listOf(resumeShortcut, shuffleShortcut, favoritesShortcut, searchShortcut)
            ShortcutManagerCompat.addDynamicShortcuts(context, shortcuts)
        } catch (e: Exception) {
            Log.e("AppShortcutManager", "Failed to update app shortcuts", e)
        }
    }
}
