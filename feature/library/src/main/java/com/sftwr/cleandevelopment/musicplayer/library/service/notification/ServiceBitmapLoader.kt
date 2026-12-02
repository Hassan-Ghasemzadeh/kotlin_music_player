package com.sftwr.cleandevelopment.musicplayer.library.service.notification

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import com.sftwr.cleandevelopment.musicplayer.library.core.util.extractAlbumArt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Custom Media3 [BitmapLoader] responsible for decoding artwork bytes and URI album art
 * while supporting settings-based toggle for album artwork and caching a default placeholder bitmap.
 */
@OptIn(UnstableApi::class)
class ServiceBitmapLoader(
    private val context: Context,
    private val isAlbumArtworkEnabled: () -> Boolean,
) : BitmapLoader {

    private val cachedDefaultBitmap: Bitmap by lazy {
        runCatching {
            BitmapFactory.decodeResource(
                context.resources,
                com.sftwr.cleandevelopment.musicplayer.home.R.drawable.ic_default_album_art
            )
        }.getOrNull() ?: Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
    }

    private fun loadDefaultBitmap(): Bitmap = cachedDefaultBitmap

    override fun supportsMimeType(mimeType: String): Boolean = true

    override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> {
        val settable = SettableFuture.create<Bitmap>()
        try {
            val bitmap = BitmapFactory.decodeByteArray(data, 0, data.size)
            settable.set(bitmap ?: loadDefaultBitmap())
        } catch (_: Exception) {
            settable.set(loadDefaultBitmap())
        }
        return settable
    }

    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> {
        val settableFuture = SettableFuture.create<Bitmap>()
        CoroutineScope(Dispatchers.IO).launch {
            val bitmap = uri.extractAlbumArt(context)
            settableFuture.set(bitmap ?: loadDefaultBitmap())
        }
        return settableFuture
    }

    override fun loadBitmapFromMetadata(metadata: MediaMetadata): ListenableFuture<Bitmap>? {
        if (!isAlbumArtworkEnabled()) {
            return Futures.immediateFuture(loadDefaultBitmap())
        }
        val artworkData = metadata.artworkData
        if (artworkData != null) {
            val settable = SettableFuture.create<Bitmap>()
            CoroutineScope(Dispatchers.IO).launch {
                val bitmap = BitmapFactory.decodeByteArray(artworkData, 0, artworkData.size)
                settable.set(bitmap ?: loadDefaultBitmap())
            }
            return settable
        }

        val artworkUri = metadata.artworkUri
        if (artworkUri != null) {
            return loadBitmap(artworkUri)
        }

        return Futures.immediateFuture(loadDefaultBitmap())
    }
}
