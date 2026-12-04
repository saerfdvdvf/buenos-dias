package com.despiertaya.app.challenge.qr

import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.NotFoundException
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer

/**
 * QR / barcode challenge: the user registers a code (for example a sticker in the bathroom) and must
 * scan the same code to stop the alarm. Decoding is done on the device with ZXing (Apache 2.0).
 */
object CodeScanner {
    private val hints = mapOf(
        DecodeHintType.POSSIBLE_FORMATS to listOf(
            BarcodeFormat.QR_CODE, BarcodeFormat.DATA_MATRIX, BarcodeFormat.EAN_13, BarcodeFormat.EAN_8,
            BarcodeFormat.UPC_A, BarcodeFormat.CODE_128, BarcodeFormat.CODE_39,
        ),
        DecodeHintType.TRY_HARDER to true,
    )

    /** Decodes a code from an 8-bit luminance frame (the camera's Y plane), or returns null. */
    fun decode(luminance: ByteArray, width: Int, height: Int): String? {
        val source = PlanarYUVLuminanceSource(luminance, width, height, 0, 0, width, height, false)
        val reader = MultiFormatReader().apply { setHints(hints) }
        return try {
            reader.decodeWithState(BinaryBitmap(HybridBinarizer(source))).text
        } catch (_: NotFoundException) {
            null
        } catch (_: Exception) {
            null
        } finally {
            reader.reset()
        }
    }

    fun matches(registered: String?, scanned: String?): Boolean =
        registered != null && scanned != null && registered.trim().isNotEmpty() && registered.trim() == scanned.trim()
}
