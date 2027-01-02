package com.xmithu16.syncyy.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.MediaMetadataRetriever
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The most vivid common colour of the track's embedded cover, or null. */
object AlbumColor {
    suspend fun extract(context: Context, uri: Uri): Int? = withContext(Dispatchers.IO) {
        runCatching {
            val retriever = MediaMetadataRetriever()
            val bytes = try {
                retriever.setDataSource(context, uri)
                retriever.embeddedPicture
            } finally {
                retriever.release()
            } ?: return@runCatching null
            val options = BitmapFactory.Options().apply { inSampleSize = 4 }
            val full = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) ?: return@runCatching null
            val small = Bitmap.createScaledBitmap(full, 32, 32, true)
            val weights = FloatArray(12)
            val colors = IntArray(12)
            val hsv = FloatArray(3)
            for (x in 0 until 32) for (y in 0 until 32) {
                val pixel = small.getPixel(x, y)
                Color.colorToHSV(pixel, hsv)
                val weight = hsv[1] * hsv[2]
                val bucket = (hsv[0] / 30f).toInt().coerceIn(0, 11)
                weights[bucket] += weight
                colors[bucket] = pixel
            }
            val best = weights.indices.maxByOrNull { weights[it] }!!
            colors[best].takeIf { weights[best] > 8f }
        }.getOrNull()
    }

    /** The cover shrunk to a few pixels: stretched over the screen it reads as a soft blur. */
    suspend fun cover(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val retriever = MediaMetadataRetriever()
            val bytes = try {
                retriever.setDataSource(context, uri)
                retriever.embeddedPicture
            } finally {
                retriever.release()
            } ?: return@runCatching null
            val options = BitmapFactory.Options().apply { inSampleSize = 4 }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
                ?.let { Bitmap.createScaledBitmap(it, 24, 24, true) }
        }.getOrNull()
    }
}
