package com.sftwr.cleandevelopment.musicplayer.library.service.notification

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import com.sftwr.cleandevelopment.musicplayer.library.core.util.decodeSampledBitmapFromByteArray
import com.sftwr.cleandevelopment.musicplayer.library.core.util.extractAlbumArt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Custom Media3 [BitmapLoader] responsible for decoding artwork bytes and URI album art
 * with bounds-first downsampling (~512px target size) on Dispatchers.IO to prevent excessive memory spikes or OOM errors.
 */
@OptIn(UnstableApi::class)
class ServiceBitmapLoader(
    private val context: Context,
    private val isAlbumArtworkEnabled: () -> Boolean,
) : BitmapLoader {

    companion object {
        private const val TARGET_ARTWORK_SIZE_PX = 512
    }

    @Volatile
    private var defaultBitmap: Bitmap? = null

    init {
        CoroutineScope(Dispatchers.IO).launch {
            loadDefaultBitmap()
        }
    }

    private fun loadDefaultBitmap(): Bitmap {
        return defaultBitmap ?: synchronized(this) {
            defaultBitmap ?: runCatching {
                BitmapFactory.decodeResource(
                    context.resources,
                    com.sftwr.cleandevelopment.musicplayer.home.R.drawable.ic_default_album_art
                )
            }.getOrNull() ?: Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888).also { defaultBitmap = it }
        }
    }

    override fun supportsMimeType(mimeType: String): Boolean = true

    override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> {
        val settable = SettableFuture.create<Bitmap>()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val bitmap = decodeSampledBitmapFromByteArray(data, TARGET_ARTWORK_SIZE_PX, TARGET_ARTWORK_SIZE_PX)
                settable.set(bitmap ?: loadDefaultBitmap())
            } catch (_: Exception) {
                settable.set(loadDefaultBitmap())
            }
        }
        return settable
    }

    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> {
        val settableFuture = SettableFuture.create<Bitmap>()
        CoroutineScope(Dispatchers.IO).launch {
            val bitmap = uri.extractAlbumArt(context, TARGET_ARTWORK_SIZE_PX)
            settableFuture.set(bitmap ?: loadDefaultBitmap())
        }
        return settableFuture
    }

    override fun loadBitmapFromMetadata(metadata: MediaMetadata): ListenableFuture<Bitmap>? {
        if (!isAlbumArtworkEnabled()) {
            val settable = SettableFuture.create<Bitmap>()
            CoroutineScope(Dispatchers.IO).launch {
                settable.set(loadDefaultBitmap())
            }
            return settable
        }
        val artworkData = metadata.artworkData
        if (artworkData != null) {
            val settable = SettableFuture.create<Bitmap>()
            CoroutineScope(Dispatchers.IO).launch {
                val bitmap = decodeSampledBitmapFromByteArray(artworkData, TARGET_ARTWORK_SIZE_PX, TARGET_ARTWORK_SIZE_PX)
                settable.set(bitmap ?: loadDefaultBitmap())
            }
            return settable
        }

        val artworkUri = metadata.artworkUri
        if (artworkUri != null) {
            return loadBitmap(artworkUri)
        }

        val settable = SettableFuture.create<Bitmap>()
        CoroutineScope(Dispatchers.IO).launch {
            settable.set(loadDefaultBitmap())
        }
        return settable
    }
}
