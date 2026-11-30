package com.lumenlab.app.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CaptureFixesTest {
    @Test
    fun snapsToQuarterTurns() {
        assertEquals(0, DeviceOrientation.snap(0))
        assertEquals(0, DeviceOrientation.snap(44))
        assertEquals(90, DeviceOrientation.snap(46))
        assertEquals(180, DeviceOrientation.snap(200))
        assertEquals(270, DeviceOrientation.snap(300))
        assertEquals(0, DeviceOrientation.snap(350))
        assertEquals(0, DeviceOrientation.snap(359))
        assertNull(DeviceOrientation.snap(-1))
    }

    @Test
    fun jpegOrientationAddsSensorAndHold() {
        assertEquals(90, DeviceOrientation.jpegOrientation(90, 0))
        assertEquals(180, DeviceOrientation.jpegOrientation(90, 90))
        assertEquals(0, DeviceOrientation.jpegOrientation(90, 270))
        assertEquals(270, DeviceOrientation.jpegOrientation(270, 0))
        assertEquals(90, DeviceOrientation.jpegOrientation(270, 180))
    }

    private val sizes = listOf(
        8000 to 6000, 4000 to 3000, 4608 to 3456, 4000 to 2250, 1920 to 1080, 640 to 480,
    )

    @Test
    fun standardSizeAvoidsTheNoisyFullSensorMode() {
        assertEquals(4608 to 3456, PictureSize.pick(sizes, 4f / 3f, full = false))
    }

    @Test
    fun fullSizeTakesTheBiggest() {
        assertEquals(8000 to 6000, PictureSize.pick(sizes, 4f / 3f, full = true))
    }

    @Test
    fun smallestIsUsedWhenEverySizeIsBig() {
        assertEquals(6000 to 4500, PictureSize.pick(listOf(8000 to 6000, 6000 to 4500), 4f / 3f, full = false))
        assertNull(PictureSize.pick(emptyList(), 4f / 3f, full = false))
    }

    @Test
    fun shapeOtherThanSensorIsIgnoredUnlessNothingMatches() {
        assertEquals(4000 to 2250, PictureSize.pick(listOf(4000 to 2250, 1920 to 1080), 4f / 3f, full = false))
    }
}
