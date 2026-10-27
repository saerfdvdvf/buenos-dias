package com.despiertaya.app.challenge.photo

import android.graphics.Bitmap
import android.graphics.Matrix

/** Android glue between camera bitmaps and the pure [ImageComparator]. */
object BitmapFingerprints {
    private const val ANALYSIS_SIZE = 256
    const val STORED_SIZE = 640

    fun fingerprint(bitmap: Bitmap): Fingerprint {
        val small = scaleDown(bitmap, ANALYSIS_SIZE)
        val pixels = IntArray(small.width * small.height)
        small.getPixels(pixels, 0, small.width, 0, 0, small.width, small.height)
        val result = ImageComparator.fingerprint(pixels, small.width, small.height)
        if (small !== bitmap) small.recycle()
        return result
    }

    /** Rotates a camera frame upright and limits its size. */
    fun upright(bitmap: Bitmap, rotationDegrees: Int, maxSize: Int = STORED_SIZE): Bitmap {
        val scaled = scaleDown(bitmap, maxSize)
        if (rotationDegrees == 0) return scaled
        val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
        val rotated = Bitmap.createBitmap(scaled, 0, 0, scaled.width, scaled.height, matrix, true)
        if (scaled !== bitmap && scaled !== rotated) scaled.recycle()
        return rotated
    }

    private fun scaleDown(bitmap: Bitmap, maxSize: Int): Bitmap {
        val largest = maxOf(bitmap.width, bitmap.height)
        if (largest <= maxSize) return bitmap
        val factor = maxSize.toFloat() / largest
        return Bitmap.createScaledBitmap(bitmap, (bitmap.width * factor).toInt().coerceAtLeast(1), (bitmap.height * factor).toInt().coerceAtLeast(1), true)
    }
}
