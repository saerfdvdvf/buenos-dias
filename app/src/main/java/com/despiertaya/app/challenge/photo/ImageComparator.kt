package com.despiertaya.app.challenge.photo

import com.despiertaya.app.challenge.PhotoStrictness
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sqrt

/** Compact description of a photo: perceptual hash, colour histogram and amount of detail. */
class Fingerprint(
    val hash: Long,
    val histogram: FloatArray,
    /** Standard deviation of the grey levels (0..255). */
    val contrast: Double,
    /** Mean absolute neighbour difference of the grey levels. */
    val texture: Double,
)

data class PhotoMatch(val hashSimilarity: Double, val histogramSimilarity: Double, val passed: Boolean)

/**
 * Fully on-device photo comparison. Two photos match when BOTH the DCT perceptual hash and the
 * colour histogram are similar enough for the chosen strictness, and both photos have enough
 * detail (a covered lens or a dark room never passes). Pure Kotlin: works on ARGB pixel arrays.
 */
object ImageComparator {
    private const val HASH_SIZE = 32
    private const val LOW = 8
    private const val HIST_SIZE = 64
    private const val HUE_BINS = 12
    private const val GREY_BINS = 3

    private const val MIN_CONTRAST = 12.0
    private const val MIN_TEXTURE = 1.5

    /** Minimum (hash, histogram) similarity per strictness level. */
    private fun thresholds(s: PhotoStrictness): Pair<Double, Double> = when (s) {
        PhotoStrictness.LENIENT -> 0.68 to 0.50
        PhotoStrictness.NORMAL -> 0.73 to 0.58
        PhotoStrictness.STRICT -> 0.78 to 0.66
        PhotoStrictness.VERY_STRICT -> 0.83 to 0.74
    }

    private val cosTable: Array<DoubleArray> = Array(LOW) { u ->
        DoubleArray(HASH_SIZE) { x -> cos((2 * x + 1) * u * PI / (2 * HASH_SIZE)) }
    }

    fun fingerprint(argb: IntArray, width: Int, height: Int): Fingerprint {
        require(width > 0 && height > 0 && argb.size >= width * height) { "Invalid image" }
        val grey = downscaleGrey(argb, width, height, HASH_SIZE)
        return Fingerprint(
            hash = perceptualHash(grey),
            histogram = colourHistogram(argb, width, height),
            contrast = standardDeviation(grey),
            texture = texture(grey),
        )
    }

    fun hasEnoughDetail(f: Fingerprint): Boolean = f.contrast >= MIN_CONTRAST && f.texture >= MIN_TEXTURE

    fun compare(reference: Fingerprint, attempt: Fingerprint, strictness: PhotoStrictness): PhotoMatch {
        val hashSimilarity = 1.0 - java.lang.Long.bitCount(reference.hash xor attempt.hash) / 64.0
        var intersection = 0.0
        for (i in reference.histogram.indices) intersection += minOf(reference.histogram[i], attempt.histogram[i])
        val (minHash, minHistogram) = thresholds(strictness)
        val passed = hasEnoughDetail(reference) && hasEnoughDetail(attempt) &&
            hashSimilarity >= minHash && intersection >= minHistogram
        return PhotoMatch(hashSimilarity, intersection, passed)
    }

    /** Box-filter downscale to size×size grey levels (0..255). */
    private fun downscaleGrey(argb: IntArray, width: Int, height: Int, size: Int): DoubleArray {
        val sums = DoubleArray(size * size)
        val counts = IntArray(size * size)
        for (y in 0 until height) {
            val ty = y * size / height
            for (x in 0 until width) {
                val p = argb[y * width + x]
                val grey = 0.299 * (p shr 16 and 0xFF) + 0.587 * (p shr 8 and 0xFF) + 0.114 * (p and 0xFF)
                val index = ty * size + x * size / width
                sums[index] += grey
                counts[index]++
            }
        }
        // Tiny images can leave cells empty: fill them from the nearest previous cell.
        for (i in sums.indices) sums[i] = if (counts[i] > 0) sums[i] / counts[i] else if (i > 0) sums[i - 1] else 0.0
        return sums
    }

    private fun perceptualHash(grey: DoubleArray): Long {
        val coefficients = DoubleArray(LOW * LOW)
        for (u in 0 until LOW) {
            for (v in 0 until LOW) {
                var sum = 0.0
                for (y in 0 until HASH_SIZE) {
                    val cy = cosTable[v][y]
                    for (x in 0 until HASH_SIZE) sum += grey[y * HASH_SIZE + x] * cosTable[u][x] * cy
                }
                coefficients[u * LOW + v] = sum
            }
        }
        // Median of the AC coefficients (skip DC, which only encodes overall brightness).
        val median = coefficients.drop(1).sorted().let { (it[it.size / 2 - 1] + it[it.size / 2]) / 2 }
        var hash = 0L
        for (i in 1 until coefficients.size) if (coefficients[i] > median) hash = hash or (1L shl i)
        return hash
    }

    private fun colourHistogram(argb: IntArray, width: Int, height: Int): FloatArray {
        val samples = IntArray(HIST_SIZE * HIST_SIZE)
        var brightnessSum = 0.0
        for (ty in 0 until HIST_SIZE) {
            val y = (ty * height / HIST_SIZE).coerceIn(0, height - 1)
            for (tx in 0 until HIST_SIZE) {
                val x = (tx * width / HIST_SIZE).coerceIn(0, width - 1)
                val p = argb[y * width + x]
                samples[ty * HIST_SIZE + tx] = p
                brightnessSum += value(p)
            }
        }
        // Grey levels are binned relative to the photo's mean brightness, so a darker morning
        // photo of the same spot still lands in the same bins.
        val meanBrightness = (brightnessSum / samples.size).coerceAtLeast(1e-3)
        val bins = FloatArray(HUE_BINS * 2 + GREY_BINS)
        for (p in samples) bins[binOf(p, meanBrightness)] += 1f
        for (i in bins.indices) bins[i] /= samples.size
        return bins
    }

    private fun value(p: Int): Double = maxOf(p shr 16 and 0xFF, p shr 8 and 0xFF, p and 0xFF) / 255.0

    private fun binOf(p: Int, meanBrightness: Double): Int {
        val r = (p shr 16 and 0xFF) / 255.0
        val g = (p shr 8 and 0xFF) / 255.0
        val b = (p and 0xFF) / 255.0
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val saturation = if (max == 0.0) 0.0 else (max - min) / max
        if (saturation < 0.2 || max < 0.08) {
            val relative = max / meanBrightness
            val grey = when {
                relative < 0.6 -> 0
                relative < 1.25 -> 1
                else -> 2
            }
            return HUE_BINS * 2 + grey
        }
        val delta = max - min
        val hue = when (max) {
            r -> ((g - b) / delta).mod(6.0)
            g -> (b - r) / delta + 2
            else -> (r - g) / delta + 4
        } / 6.0
        val hueBin = (hue * HUE_BINS).toInt().coerceIn(0, HUE_BINS - 1)
        return hueBin * 2 + if (saturation < 0.55) 0 else 1
    }

    private fun standardDeviation(values: DoubleArray): Double {
        val mean = values.average()
        return sqrt(values.sumOf { (it - mean) * (it - mean) } / values.size)
    }

    private fun texture(grey: DoubleArray): Double {
        var sum = 0.0
        var n = 0
        for (y in 0 until HASH_SIZE) {
            for (x in 0 until HASH_SIZE - 1) {
                sum += abs(grey[y * HASH_SIZE + x] - grey[y * HASH_SIZE + x + 1])
                n++
            }
        }
        return sum / n
    }
}
