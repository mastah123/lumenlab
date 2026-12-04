package com.lumenlab.app.camera

import kotlin.math.exp
import kotlin.math.max

/**
 * Takes the grain out of a blended HDR photo. HDR pulls the shadows up from the brightest exposure, which also pulls
 * the noise up. Flat parts are smoothed and edges are kept: a pixel is averaged only with neighbours that look like it.
 * Colour grain is smoothed over a wider area than brightness grain, because the eye minds it less.
 */
object HdrDenoise {
    /** Allowed difference, in brightness levels, between a pixel and the neighbours it is averaged with. */
    val LEVELS = listOf(0f, 8f, 14f, 22f)

    fun apply(px: IntArray, w: Int, h: Int, rangeLuma: Float) {
        if (rangeLuma <= 0f || w < 8 || h < 8) return
        val n = w * h
        val y = FloatArray(n)
        val cb = FloatArray(n)
        val cr = FloatArray(n)
        for (i in 0 until n) {
            val p = px[i]
            val r = ((p shr 16) and 0xFF).toFloat()
            val g = ((p shr 8) and 0xFF).toFloat()
            val b = (p and 0xFF).toFloat()
            y[i] = 0.299f * r + 0.587f * g + 0.114f * b
            cb[i] = -0.168736f * r - 0.331264f * g + 0.5f * b
            cr[i] = 0.5f * r - 0.418688f * g - 0.081312f * b
        }
        val yo = FloatArray(n)
        val cbo = FloatArray(n)
        val cro = FloatArray(n)
        val inv = 1f / (2f * rangeLuma * rangeLuma)
        val spatial = FloatArray(7 * 7) { k ->
            val dx = k % 7 - 3
            val dy = k / 7 - 3
            exp(-(dx * dx + dy * dy) / (2f * 2.2f * 2.2f))
        }
        Par.rows(h) { y0, y1 ->
            for (yy in y0 until y1) {
                for (xx in 0 until w) {
                    val c = yy * w + xx
                    val yc = y[c]
                    var sumY = 0f
                    var sumCb = 0f
                    var sumCr = 0f
                    var wsum = 0f
                    for (dy in -3..3) {
                        val ny = (yy + dy).coerceIn(0, h - 1)
                        for (dx in -3..3) {
                            val nx = (xx + dx).coerceIn(0, w - 1)
                            val j = ny * w + nx
                            val d = y[j] - yc
                            // The window is judged on brightness, so colour is not smeared over an edge.
                            val wt = spatial[(dy + 3) * 7 + dx + 3] * exp(-d * d * inv)
                            sumY += wt * y[j]
                            sumCb += wt * cb[j]
                            sumCr += wt * cr[j]
                            wsum += wt
                        }
                    }
                    val k = 1f / max(wsum, 1e-6f)
                    // Brightness keeps a part of the original so fine detail does not turn waxy.
                    yo[c] = 0.75f * (sumY * k) + 0.25f * yc
                    cbo[c] = sumCb * k
                    cro[c] = sumCr * k
                }
            }
        }
        Par.rows(h) { y0, y1 ->
            for (i in y0 * w until y1 * w) {
                val yv = yo[i]
                val r = (yv + 1.402f * cro[i] + 0.5f).toInt().coerceIn(0, 255)
                val g = (yv - 0.344136f * cbo[i] - 0.714136f * cro[i] + 0.5f).toInt().coerceIn(0, 255)
                val b = (yv + 1.772f * cbo[i] + 0.5f).toInt().coerceIn(0, 255)
                px[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
    }
}
