package com.lumenlab.app.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

class HdrDenoiseTest {
    private fun grey(v: Int) = (0xFF shl 24) or (v shl 16) or (v shl 8) or v

    private fun noisy(w: Int, h: Int, seed: Long): IntArray {
        val rnd = Random(seed)
        return IntArray(w * h) { i ->
            val base = if (i % w < w / 2) 60 else 190
            grey((base + rnd.nextGaussian() * 9).toInt().coerceIn(0, 255))
        }
    }

    private fun spread(px: IntArray, w: Int, x0: Int, x1: Int, rows: IntRange): Double {
        val v = ArrayList<Double>()
        for (y in rows) for (x in x0 until x1) v.add(((px[y * w + x] shr 8) and 0xFF).toDouble())
        val m = v.average()
        return Math.sqrt(v.sumOf { (it - m) * (it - m) } / v.size)
    }

    @Test fun grainIsReducedInFlatAreas() {
        val w = 64
        val h = 64
        val px = noisy(w, h, 1)
        val before = spread(px, w, 4, 24, 10..50)
        HdrDenoise.apply(px, w, h, 14f)
        val after = spread(px, w, 4, 24, 10..50)
        assertTrue("before $before after $after", after < before * 0.6)
    }

    @Test fun edgeStaysSharp() {
        val w = 64
        val h = 64
        val px = noisy(w, h, 2)
        HdrDenoise.apply(px, w, h, 14f)
        val dark = (px[32 * w + 28] shr 8) and 0xFF
        val bright = (px[32 * w + 36] shr 8) and 0xFF
        assertTrue("dark $dark bright $bright", bright - dark > 100)
    }

    @Test fun offLeavesPhotoUnchanged() {
        val w = 32
        val h = 32
        val px = noisy(w, h, 3)
        val copy = px.copyOf()
        HdrDenoise.apply(px, w, h, 0f)
        assertTrue(px.contentEquals(copy))
    }

    @Test fun colourStaysNeutralAndLevelKept() {
        val w = 32
        val h = 32
        val px = IntArray(w * h) { grey(120) }
        HdrDenoise.apply(px, w, h, 14f)
        assertEquals(120.0, ((px[500] shr 8) and 0xFF).toDouble(), 1.0)
        assertEquals(((px[500] shr 16) and 0xFF).toDouble(), (px[500] and 0xFF).toDouble(), 1.0)
    }
}
