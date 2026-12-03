package com.lumenlab.app.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SilhouetteMaskTest {
    private fun gray(v: Int) = (0xFF shl 24) or (v shl 16) or (v shl 8) or v

    /** A bright sky with a dark square in the middle. */
    private fun personOnSky(w: Int = 120, h: Int = 120): IntArray = IntArray(w * h) { i ->
        val x = i % w
        val y = i / w
        if (x in 40..79 && y in 30..99) gray(25) else gray(220)
    }

    @Test
    fun otsuSplitsTwoPeaks() {
        val histogram = IntArray(256)
        histogram[30] = 500
        histogram[200] = 500
        val t = SilhouetteMask.otsu(histogram)
        assertTrue(t in 30..199)
    }

    @Test
    fun darkShapeOnBrightSkyIsClear() {
        val r = SilhouetteMask.of(personOnSky(), 120, 120)
        assertTrue(r.clear)
        assertTrue(r.shapeIsDark)
        // Inside the shape the second photo shows fully, far outside it not at all.
        assertTrue(r.mask[60 * 120 + 60] > 0.95f)
        assertTrue(r.mask[5 * 120 + 5] < 0.05f)
    }

    @Test
    fun brightShapeOnDarkSkyFollowsTheBrightShape() {
        val px = personOnSky().map { if ((it and 255) < 100) gray(230) else gray(15) }.toIntArray()
        val r = SilhouetteMask.of(px, 120, 120)
        assertTrue(r.clear)
        assertFalse(r.shapeIsDark)
        assertTrue(r.mask[60 * 120 + 60] > 0.95f)
        assertTrue(r.mask[5 * 120 + 5] < 0.05f)
    }

    @Test
    fun aFlatPhotoHasNoShape() {
        val r = SilhouetteMask.of(IntArray(100 * 100) { gray(128) }, 100, 100)
        assertFalse(r.clear)
    }

    @Test
    fun aTinySpeckIsNotAShape() {
        val px = IntArray(100 * 100) { i -> if (i == 5050) gray(0) else gray(230) }
        assertFalse(SilhouetteMask.of(px, 100, 100).clear)
    }

    @Test
    fun maskStaysBetweenZeroAndOne() {
        val r = SilhouetteMask.of(personOnSky(), 120, 120)
        for (v in r.mask) assertTrue(v in 0f..1f)
        assertEquals(120 * 120, r.mask.size)
    }
}
