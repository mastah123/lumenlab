package com.lumenlab.app.camera

import kotlin.math.abs
import kotlin.math.max

/** The rules that guide a panorama while it is being shot: when to take the next photo, pace, goal and the live strip. */
object PanoGuide {
    /** Fastest comfortable turn, in radians per second (about 30 degrees a second). Faster smears the photos. */
    const val MAX_SPEED = 0.52f

    /**
     * A photo is taken after the phone has turned this fraction of the field of view. It is small on purpose, so a
     * slow or short turn still adds photos while moving, and neighbouring photos overlap a lot, which stitches well.
     */
    const val STEP_FRACTION = 0.3f

    fun captureStep(hFov: Float): Float = hFov * STEP_FRACTION

    /** Most photos kept in one panorama. */
    const val MAX_FRAMES = 40

    /** Goal choices in degrees; 0 means "until the shutter is pressed again". */
    val GOALS = listOf(0, 90, 180, 270, 360)

    fun goalLabel(degrees: Int): String = if (degrees == 0) "Free" else "$degrees°"

    /** Turn speed in radians per second between two samples. */
    fun speed(fromYaw: Float, fromMs: Long, toYaw: Float, toMs: Long): Float {
        val dt = (toMs - fromMs) / 1000f
        return if (dt <= 0f) 0f else abs(toYaw - fromYaw) / dt
    }

    fun tooFast(speed: Float): Boolean = speed > MAX_SPEED

    /**
     * Whether to take the next photo. The first one is taken at once. After that the phone must have turned a full
     * [step] and be turning at a steady speed; if it has turned well past the step the photo is taken anyway, because
     * waiting longer would leave a gap with nothing in common between the photos.
     */
    fun shouldFire(first: Boolean, moved: Float, step: Float, speed: Float): Boolean {
        if (first) return true
        if (moved < step) return false
        return !tooFast(speed) || moved >= step * 1.2f
    }

    /** True once the turn has reached the chosen goal (never for "Free"). */
    fun goalReached(turnedRad: Float, goalDegrees: Int): Boolean =
        goalDegrees > 0 && Math.toDegrees(turnedRad.toDouble()) >= goalDegrees

    /** Fraction of the goal done, 0 to 1, or null for "Free". */
    fun goalFraction(turnedRad: Float, goalDegrees: Int): Float? =
        if (goalDegrees <= 0) null else (Math.toDegrees(turnedRad.toDouble()).toFloat() / goalDegrees).coerceIn(0f, 1f)

    /**
     * Left edges for the live strip. [turned] is how far the phone had turned, in radians, when each photo was taken;
     * a photo is drawn [thumbWidth] wide for every [hFov] of turn, so overlapping photos overlap on the strip too.
     */
    fun stripOffsets(turned: List<Float>, thumbWidth: Float, hFov: Float): List<Float> =
        turned.map { if (hFov <= 0f) 0f else it * thumbWidth / hFov }

    /** Total width of the strip. */
    fun stripWidth(offsets: List<Float>, thumbWidth: Float): Float = (offsets.maxOrNull() ?: 0f) + thumbWidth

    /** How much to shrink the strip so it fits in [available]. Never enlarges it. */
    fun stripScale(total: Float, available: Float): Float = if (total <= 0f) 1f else (available / max(total, 1f)).coerceAtMost(1f)

    /** One piece of a photo drawn on the live strip: [srcX] and [srcW] in the thumbnail, [dstX] on the strip. */
    class Slice(val srcX: Float, val srcW: Float, val dstX: Float)

    /**
     * Cuts each thumbnail so the slices meet edge to edge. Each photo keeps the part of the strip closest to its own
     * centre, so the strip grows without overlaps while the phone turns, like a panorama being painted.
     */
    fun slices(turned: List<Float>, thumbWidth: Float, hFov: Float): List<Slice> {
        if (turned.isEmpty()) return emptyList()
        val k = if (hFov <= 0f) 0f else thumbWidth / hFov
        val centres = turned.map { it * k + thumbWidth / 2f }
        return centres.indices.map { i ->
            val left = if (i == 0) centres[i] - thumbWidth / 2f else (centres[i - 1] + centres[i]) / 2f
            val right = if (i == centres.size - 1) centres[i] + thumbWidth / 2f else (centres[i] + centres[i + 1]) / 2f
            val from = max(left, centres[i] - thumbWidth / 2f)
            val to = minOf(right, centres[i] + thumbWidth / 2f)
            Slice(from - (centres[i] - thumbWidth / 2f), max(0f, to - from), from)
        }
    }
}
