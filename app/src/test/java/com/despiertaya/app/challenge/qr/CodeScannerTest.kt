package com.despiertaya.app.challenge.qr

import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CodeScannerTest {

    /** Renders a QR code as an 8-bit grey frame, like the camera's luminance plane. */
    private fun frame(text: String, size: Int = 240): ByteArray {
        val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size)
        return ByteArray(size * size) { i -> if (matrix[i % size, i / size]) 0 else 255.toByte() }
    }

    @Test
    fun decodesAQrCodeFromALuminanceFrame() {
        assertEquals("buenos-dias:lavabo", CodeScanner.decode(frame("buenos-dias:lavabo"), 240, 240))
    }

    @Test
    fun framesWithoutACodeDecodeToNothing() {
        val random = Random(4)
        assertNull(CodeScanner.decode(ByteArray(240 * 240) { random.nextInt(256).toByte() }, 240, 240))
    }

    @Test
    fun onlyTheRegisteredCodeStopsTheAlarm() {
        assertTrue(CodeScanner.matches("ABC-123", " ABC-123\n"))
        assertFalse(CodeScanner.matches("ABC-123", "ABC-124"))
        assertFalse(CodeScanner.matches(null, "ABC-123"))
    }
}
