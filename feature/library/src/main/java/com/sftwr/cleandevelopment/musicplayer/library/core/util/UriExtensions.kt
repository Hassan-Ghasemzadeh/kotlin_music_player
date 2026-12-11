package com.sftwr.cleandevelopment.musicplayer.library.core.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build


/**
 * Extension function on Uri to extract embedded or URI album art as a downsampled Bitmap using Context.
 * Uses bounds-first decoding (inJustDecodeBounds = true) to prevent OutOfMemoryErrors.
 */
fun Uri.extractAlbumArt(context: Context, targetSize: Int = 512): Bitmap? {
    val retriever = MediaMetadataRetriever()
    val artBytes = try {
        retriever.setDataSource(context, this)
        retriever.embeddedPicture
    } catch (_: Exception) {
        null
    } finally {
        try {
            retriever.release()
        } catch (_: Exception) {
        }
    }

    if (artBytes != null) {
        return decodeSampledBitmapFromByteArray(artBytes, targetSize, targetSize)
    }

    return try {
        context.contentResolver.openInputStream(this)?.use { stream ->
            val bytes = stream.readBytes()
            decodeSampledBitmapFromByteArray(bytes, targetSize, targetSize)
        }
    } catch (_: Exception) {
        null
    }
}

/**
 * Bounds-first bitmap decoder that calculates inSampleSize for target dimensions.
 */
fun decodeSampledBitmapFromByteArray(
    data: ByteArray,
    reqWidth: Int = 512,
    reqHeight: Int = 512
): Bitmap? {
    if (data.isEmpty()) return null
    return try {
        val options = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeByteArray(data, 0, data.size, options)
        options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight)
        options.inJustDecodeBounds = false
        BitmapFactory.decodeByteArray(data, 0, data.size, options)
    } catch (e: Exception) {
        null
    }
}

/**
 * Calculates inSampleSize power-of-two factor based on raw bitmap options and target bounds.
 */
fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
    val (height: Int, width: Int) = options.outHeight to options.outWidth
    var inSampleSize = 1

    if (height > reqHeight || width > reqWidth) {
        val halfHeight: Int = height / 2
        val halfWidth: Int = width / 2

        while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
            inSampleSize *= 2
        }
    }
    return inSampleSize
}

fun String.extractAlbumArt(): ByteArray? {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(this)
        retriever.embeddedPicture
    } catch (e: Exception) {
        e.printStackTrace()
        null
    } finally {
        try {
            retriever.release()
        } catch (ignored: Exception) {
            ignored.printStackTrace()
        }
    }
}


data class SongExtraMetadata(
    val genre: String?,
    val year: String?,
    val bitrate: String?,
    val sampleRate: String?,
    val mimeType: String?
)

fun String.extractExtraMetadata(): SongExtraMetadata {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(this)
        val sampleRate = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)
        } else null
        SongExtraMetadata(
            genre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE),
            year = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR),
            bitrate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE),
            sampleRate = sampleRate,
            mimeType = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)
        )
    } catch (e: Exception) {
        e.printStackTrace()
        SongExtraMetadata(null, null, null, null, null)
    } finally {
        try {
            retriever.release()
        } catch (_: Exception) {
        }
    }
}