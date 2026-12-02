package com.lumenlab.app.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PanoGuideTest {
    @Test fun speedIsTurnPerSecond() {
        assertEquals(0.5f, PanoGuide.speed(0f, 1000, 0.075f, 1150), 1e-4f)
        assertEquals(0f, PanoGuide.speed(0f, 1000, 1f, 1000), 0f)
        assertTrue(PanoGuide.tooFast(0.6f))
        assertFalse(PanoGuide.tooFast(0.3f))
    }

    @Test fun firstPhotoIsImmediate() {
        assertTrue(PanoGuide.shouldFire(true, 0f, 0.6f, 5f))
    }

    @Test fun nextPhotoNeedsTheStepAndASteadyTurn() {
        assertFalse(PanoGuide.shouldFire(false, 0.5f, 0.6f, 0.1f))
        assertTrue(PanoGuide.shouldFire(false, 0.6f, 0.6f, 0.3f))
        assertFalse(PanoGuide.shouldFire(false, 0.65f, 0.6f, 1.0f))
    }

    @Test fun tooFarMeansTakeItAnyway() {
        assertTrue(PanoGuide.shouldFire(false, 0.73f, 0.6f, 1.0f))
    }

    @Test fun goalIsReachedInDegrees() {
        assertFalse(PanoGuide.goalReached(Math.toRadians(100.0).toFloat(), 0))
        assertFalse(PanoGuide.goalReached(Math.toRadians(170.0).toFloat(), 180))
        assertTrue(PanoGuide.goalReached(Math.toRadians(181.0).toFloat(), 180))
        assertNull(PanoGuide.goalFraction(1f, 0))
        assertEquals(0.5f, PanoGuide.goalFraction(Math.toRadians(90.0).toFloat(), 180)!!, 1e-3f)
        assertEquals("Free", PanoGuide.goalLabel(0))
        assertEquals("360°", PanoGuide.goalLabel(360))
    }

    @Test fun stripPlacesOverlappingPhotos() {
        val offsets = PanoGuide.stripOffsets(listOf(0f, 0.6f, 1.2f), 100f, 1.0f)
        assertEquals(0f, offsets[0], 1e-3f)
        assertEquals(60f, offsets[1], 1e-3f)
        assertEquals(120f, offsets[2], 1e-3f)
        assertEquals(220f, PanoGuide.stripWidth(offsets, 100f), 1e-3f)
        assertEquals(0.5f, PanoGuide.stripScale(220f, 110f), 1e-4f)
        assertEquals(1f, PanoGuide.stripScale(220f, 400f), 0f)
    }

    @Test
    fun slicesMeetEdgeToEdgeWithoutGapsOrOverlap() {
        val turned = listOf(0f, 0.1f, 0.25f, 0.3f)
        val slices = PanoGuide.slices(turned, 100f, 1f)
        assertEquals(4, slices.size)
        for (i in 1 until slices.size) {
            assertEquals(slices[i - 1].dstX + slices[i - 1].srcW, slices[i].dstX, 0.001f)
        }
        // The strip starts at the first photo's left edge and ends at the last photo's right edge.
        assertEquals(0f, slices.first().dstX, 0.001f)
        val last = slices.last()
        assertEquals(0.3f * 100f + 100f, last.dstX + last.srcW, 0.001f)
    }

    @Test
    fun aSinglePhotoShowsWhole() {
        val s = PanoGuide.slices(listOf(0f), 80f, 1f).single()
        assertEquals(0f, s.srcX, 0.001f)
        assertEquals(80f, s.srcW, 0.001f)
    }

    @Test
    fun slicesStayInsideTheirThumbnail() {
        val turned = listOf(0f, 0.02f, 0.9f, 1.5f)
        for (s in PanoGuide.slices(turned, 60f, 1f)) {
            assertTrue(s.srcX >= 0f && s.srcX + s.srcW <= 60.001f)
        }
    }

    @Test
    fun smallTurnsAreEnoughToTakeAPhoto() {
        val hFov = 1.0f
        val step = PanoGuide.captureStep(hFov)
        assertTrue(step < 0.35f)
        assertTrue(PanoGuide.shouldFire(false, step, step, 0.1f))
    }
}
