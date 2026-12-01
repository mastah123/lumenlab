package com.lumenlab.app.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettleCheckTest {
    @Test fun manualNeedsTheAskedExposureAndIso() {
        assertTrue(SettleCheck.manualMatches(33_333_333L, 800, 33_333_333L, 800))
        assertTrue(SettleCheck.manualMatches(33_333_333L, 800, 33_500_000L, 801))
        assertFalse(SettleCheck.manualMatches(33_333_333L, 800, 16_666_666L, 800))
        assertFalse(SettleCheck.manualMatches(33_333_333L, 800, 33_333_333L, 400))
        assertFalse(SettleCheck.manualMatches(33_333_333L, 800, null, 800))
    }

    @Test fun focusScanStates() {
        assertTrue(SettleCheck.focusScanning(1))
        assertTrue(SettleCheck.focusScanning(3))
        assertFalse(SettleCheck.focusScanning(2))
        assertFalse(SettleCheck.focusScanning(4))
        assertFalse(SettleCheck.focusScanning(null))
    }

    @Test fun autoExposureSearching() {
        assertTrue(SettleCheck.autoExposureSearching(1))
        assertFalse(SettleCheck.autoExposureSearching(2))
        assertFalse(SettleCheck.autoExposureSearching(null))
    }

    @Test fun longExposuresNeedOneFrameAndWaitLonger() {
        assertEquals(3, SettleCheck.framesNeeded(33_000_000L))
        assertEquals(1, SettleCheck.framesNeeded(2_000_000_000L))
        assertEquals(4_000L + 66L, SettleCheck.timeoutMs(33_000_000L))
        assertEquals(70_000L, SettleCheck.timeoutMs(60_000_000_000L))
    }
}
