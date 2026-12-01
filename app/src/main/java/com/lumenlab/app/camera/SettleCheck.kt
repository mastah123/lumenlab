package com.lumenlab.app.camera

import kotlin.math.abs

/** Decides whether the camera has caught up with the settings that were just asked for. */
object SettleCheck {
    // Values of CaptureResult.CONTROL_AF_STATE and CONTROL_AE_STATE that matter here.
    private const val AF_PASSIVE_SCAN = 1
    private const val AF_ACTIVE_SCAN = 3
    private const val AE_SEARCHING = 1

    /** Manual exposure: the frame must show the exposure time and ISO that were asked for (small rounding allowed). */
    fun manualMatches(wantNs: Long, wantIso: Int, gotNs: Long?, gotIso: Int?): Boolean {
        if (gotNs == null || gotIso == null) return false
        val nsOk = abs(gotNs - wantNs) <= wantNs / 33 + 100_000L
        val isoOk = abs(gotIso - wantIso) <= wantIso / 50 + 1
        return nsOk && isoOk
    }

    fun focusScanning(afState: Int?): Boolean = afState == AF_PASSIVE_SCAN || afState == AF_ACTIVE_SCAN

    fun autoExposureSearching(aeState: Int?): Boolean = aeState == AE_SEARCHING

    /** Frames that must agree in a row: long exposures give few frames, so one is enough. */
    fun framesNeeded(exposureNs: Long): Int = if (exposureNs > 500_000_000L) 1 else 3

    /** How long to wait at most, in milliseconds. */
    fun timeoutMs(exposureNs: Long): Long = (4_000L + exposureNs / 500_000L).coerceAtMost(70_000L)
}
