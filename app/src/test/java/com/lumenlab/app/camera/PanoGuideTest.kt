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
}
