package com.despiertaya.app.challenge.photo

import com.despiertaya.app.challenge.PhotoStrictness
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot
import kotlin.random.Random

class ImageComparatorTest {

    private val w = 120
    private val h = 160

    private fun argb(r: Int, g: Int, b: Int) =
        (0xFF shl 24) or (r.coerceIn(0, 255) shl 16) or (g.coerceIn(0, 255) shl 8) or b.coerceIn(0, 255)

    /** A "sink" like scene: light wall gradient, dark mirror frame, white basin, chrome tap. */
    private fun bathroom(shiftX: Int = 0, brightness: Double = 1.0): IntArray = IntArray(w * h) { i ->
        val x = i % w - shiftX
        val y = i / w
        val (r, g, b) = when {
            x in 20..100 && y in 10..60 && (x < 26 || x > 94 || y < 16 || y > 54) -> Triple(40, 35, 30)
            x in 26..94 && y in 16..54 -> Triple(150, 170, 180)
            hypot((x - 60).toDouble(), (y - 110).toDouble() / 0.6) < 35 -> Triple(235, 235, 230)
            x in 56..64 && y in 64..85 -> Triple(120, 120, 130)
            else -> Triple(200 - y / 4, 190 - y / 4, 160 - y / 5)
        }
        argb((r * brightness).toInt(), (g * brightness).toInt(), (b * brightness).toInt())
    }

    /** A completely different scene: dark sofa, green plant, blue window on the right. */
    private fun livingRoom(): IntArray = IntArray(w * h) { i ->
        val x = i % w
        val y = i / w
        val (r, g, b) = when {
            y > 100 && x < 90 -> Triple(70, 40, 30)
            x > 80 && y in 10..70 -> Triple(90, 140, 220)
            hypot((x - 25).toDouble(), (y - 60).toDouble()) < 20 -> Triple(40, 140, 50)
            else -> Triple(110 + x / 3, 100, 90 + y / 4)
        }
        argb(r, g, b)
    }

    private fun noise(seed: Int): IntArray {
        val random = Random(seed)
        return IntArray(w * h) { argb(random.nextInt(256), random.nextInt(256), random.nextInt(256)) }
    }

    private fun flat(): IntArray = IntArray(w * h) { argb(20, 20, 22) }

    private fun matches(a: IntArray, b: IntArray, s: PhotoStrictness): Boolean =
        ImageComparator.compare(ImageComparator.fingerprint(a, w, h), ImageComparator.fingerprint(b, w, h), s).passed

    @Test
    fun identicalPhotosMatchEvenAtVeryStrict() {
        assertTrue(matches(bathroom(), bathroom(), PhotoStrictness.VERY_STRICT))
    }

    @Test
    fun sameSpotWithDifferentLightMatches() {
        assertTrue(matches(bathroom(), bathroom(brightness = 0.85), PhotoStrictness.NORMAL))
    }

    @Test
    fun muchDarkerMorningPhotoOfTheSameSpotMatches() {
        assertTrue(matches(bathroom(), bathroom(brightness = 0.7), PhotoStrictness.NORMAL))
    }

    @Test
    fun sameSpotSlightlyShiftedMatches() {
        assertTrue(matches(bathroom(), bathroom(shiftX = 3), PhotoStrictness.NORMAL))
    }

    @Test
    fun differentRoomDoesNotMatchEvenWhenLenient() {
        assertFalse(matches(bathroom(), livingRoom(), PhotoStrictness.LENIENT))
    }

    @Test
    fun randomPhotoDoesNotMatch() {
        assertFalse(matches(bathroom(), noise(1), PhotoStrictness.LENIENT))
        assertFalse(matches(noise(1), noise(2), PhotoStrictness.LENIENT))
    }

    @Test
    fun coveredLensOrDarknessHasNoDetail() {
        assertFalse(ImageComparator.hasEnoughDetail(ImageComparator.fingerprint(flat(), w, h)))
        assertTrue(ImageComparator.hasEnoughDetail(ImageComparator.fingerprint(bathroom(), w, h)))
    }

    @Test
    fun flatAttemptNeverPasses() {
        assertFalse(matches(flat(), flat(), PhotoStrictness.LENIENT))
    }

    @Test
    fun stricterLevelsNeverAcceptWhatLooserOnesReject() {
        val ref = ImageComparator.fingerprint(bathroom(), w, h)
        val attempts = listOf(bathroom(shiftX = 6), bathroom(brightness = 0.7), livingRoom(), noise(3))
        attempts.forEach { attempt ->
            val f = ImageComparator.fingerprint(attempt, w, h)
            val results = PhotoStrictness.entries.map { ImageComparator.compare(ref, f, it).passed }
            // Once a level rejects, every stricter level rejects too.
            val firstReject = results.indexOf(false)
            if (firstReject >= 0) assertTrue(results.drop(firstReject).none { it })
        }
    }

    @Test
    fun nonSquareAndTinyImagesAreHandled() {
        val small = IntArray(40 * 30) { argb(it % 255, (it * 7) % 255, (it * 13) % 255) }
        ImageComparator.fingerprint(small, 40, 30)
    }
}
