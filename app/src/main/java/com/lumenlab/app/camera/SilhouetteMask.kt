package com.lumenlab.app.camera

import kotlin.math.max
import kotlin.math.min

/**
 * Finds the shape in a photo, such as a person against a bright sky, so a double exposure can fill that shape with the
 * second photo. The split between shape and background comes from the photo itself (Otsu's method), and the smaller
 * of the two sides is taken as the shape.
 */
object SilhouetteMask {
    /** [mask] is 1 inside the shape and 0 outside. [clear] says the photo really has a shape (strong contrast, a sensible size). */
    class Result(val mask: FloatArray, val clear: Boolean, val shapeIsDark: Boolean, val shapeShare: Float)

    private const val SOFT = 14f

    private fun lumaOf(p: Int): Int = (77 * ((p shr 16) and 255) + 150 * ((p shr 8) and 255) + 29 * (p and 255)) shr 8

    /** The brightness that splits dark from bright best. */
    fun otsu(histogram: IntArray): Int {
        val total = histogram.sum().toDouble()
        if (total == 0.0) return 128
        var sumAll = 0.0
        for (i in 0..255) sumAll += i * histogram[i].toDouble()
        var weightLow = 0.0
        var sumLow = 0.0
        val between = DoubleArray(256)
        var best = -1.0
        for (t in 0..255) {
            weightLow += histogram[t]
            sumLow += t * histogram[t].toDouble()
            val weightHigh = total - weightLow
            if (weightLow == 0.0 || weightHigh == 0.0) continue
            val meanLow = sumLow / weightLow
            val meanHigh = (sumAll - sumLow) / weightHigh
            between[t] = weightLow * weightHigh * (meanLow - meanHigh) * (meanLow - meanHigh)
            if (between[t] > best) best = between[t]
        }
        if (best <= 0.0) return 128
        // Two clean peaks make a flat top; the middle of it is the safest split.
        var first = -1
        var last = -1
        for (t in 0..255) {
            if (between[t] >= best * 0.999) {
                if (first < 0) first = t
                last = t
            }
        }
        val threshold = (first + last) / 2
        return threshold
    }

    private fun smooth(x: Float): Float {
        val v = x.coerceIn(0f, 1f)
        return v * v * (3f - 2f * v)
    }

    private fun blur(a: FloatArray, w: Int, h: Int, r: Int): FloatArray {
        if (r <= 0) return a
        val tmp = FloatArray(w * h)
        val out = FloatArray(w * h)
        val size = (2 * r + 1).toFloat()
        for (y in 0 until h) {
            var sum = 0f
            for (x in -r..r) sum += a[y * w + x.coerceIn(0, w - 1)]
            for (x in 0 until w) {
                tmp[y * w + x] = sum / size
                sum += a[y * w + min(w - 1, x + r + 1)] - a[y * w + max(0, x - r)]
            }
        }
        for (x in 0 until w) {
            var sum = 0f
            for (y in -r..r) sum += tmp[y.coerceIn(0, h - 1) * w + x]
            for (y in 0 until h) {
                out[y * w + x] = sum / size
                sum += tmp[min(h - 1, y + r + 1) * w + x] - tmp[max(0, y - r) * w + x]
            }
        }
        return out
    }

    fun of(pixels: IntArray, w: Int, h: Int): Result {
        val histogram = IntArray(256)
        val luma = IntArray(pixels.size)
        for (i in pixels.indices) {
            luma[i] = lumaOf(pixels[i])
            histogram[luma[i]]++
        }
        val t = otsu(histogram)
        var lowCount = 0
        var lowSum = 0L
        var highSum = 0L
        for (v in luma) {
            if (v <= t) { lowCount++; lowSum += v } else highSum += v
        }
        val highCount = pixels.size - lowCount
        val meanLow = if (lowCount == 0) 0.0 else lowSum.toDouble() / lowCount
        val meanHigh = if (highCount == 0) 0.0 else highSum.toDouble() / highCount
        val lowShare = if (pixels.isEmpty()) 0f else lowCount.toFloat() / pixels.size
        // The smaller side is the shape: a dark person on a bright sky, or a bright moon on a dark sky.
        val shapeIsDark = lowShare <= 0.5f
        val share = if (shapeIsDark) lowShare else 1f - lowShare
        val clear = lowCount > 0 && highCount > 0 && meanHigh - meanLow >= 70.0 && share in 0.04f..0.6f

        val raw = FloatArray(pixels.size)
        if (clear) {
            for (i in raw.indices) {
                val x = if (shapeIsDark) (t - luma[i]) / (2f * SOFT) + 0.5f else (luma[i] - t) / (2f * SOFT) + 0.5f
                raw[i] = smooth(x)
            }
        } else {
            // No clear shape: the darker a pixel, the more of the second photo shows.
            for (i in raw.indices) {
                val dark = 1f - luma[i] / 255f
                raw[i] = dark * dark
            }
        }
        // A light blur removes specks and gives the edge a soft fade.
        val mask = blur(raw, w, h, max(1, w / 240))
        for (i in mask.indices) mask[i] = mask[i].coerceIn(0f, 1f)
        return Result(mask, clear, shapeIsDark, share)
    }
}
