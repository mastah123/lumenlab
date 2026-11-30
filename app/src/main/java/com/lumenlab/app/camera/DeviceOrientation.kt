package com.lumenlab.app.camera

import android.content.Context
import android.view.OrientationEventListener

/**
 * How the phone is held right now, in steps of 90 degrees. The app stays upright on screen, but a photo taken with the
 * phone on its side has to be turned to match, as the phone's own camera does.
 */
object DeviceOrientation {
    @Volatile
    var degrees: Int = 0
        private set

    private var listener: OrientationEventListener? = null

    /** 0, 90, 180 or 270 for a reading from the sensor, or null when it cannot tell (phone lying flat). */
    fun snap(reading: Int): Int? = if (reading < 0) null else ((reading + 45) / 90 * 90) % 360

    /** The rotation to store in a back camera's photo so it shows upright. */
    fun jpegOrientation(sensorOrientation: Int, device: Int = degrees): Int =
        (((sensorOrientation + device) % 360) + 360) % 360

    fun start(context: Context) {
        if (listener != null) return
        val l = object : OrientationEventListener(context.applicationContext) {
            override fun onOrientationChanged(orientation: Int) {
                snap(orientation)?.let { degrees = it }
            }
        }
        if (l.canDetectOrientation()) {
            l.enable()
            listener = l
        }
    }

    fun stop() {
        listener?.disable()
        listener = null
    }
}

/** Choosing the photo size. The biggest size many phones list is a noisy full-sensor mode, so the default avoids it. */
object PictureSize {
    /** Largest size the standard choice accepts: about 16 megapixels. */
    const val STANDARD_MAX_PIXELS = 17_000_000L

    /**
     * Picks a width and height from [sizes] with the shape of the sensor. [full] takes the biggest. Otherwise the biggest
     * at or under about 16 megapixels is used, which on a 50 or 108 megapixel phone is the pixel-binned size: much less
     * grain, and faster to save and merge. If every size is bigger than that, the smallest one is used.
     */
    fun pick(sizes: List<Pair<Int, Int>>, sensorAspect: Float, full: Boolean): Pair<Int, Int>? {
        if (sizes.isEmpty()) return null
        val matching = sizes.filter { kotlin.math.abs(it.first.toFloat() / it.second - sensorAspect) < 0.03f }
        val pool = matching.ifEmpty { sizes }
        fun area(s: Pair<Int, Int>) = s.first.toLong() * s.second
        if (full) return pool.maxByOrNull { area(it) }
        val under = pool.filter { area(it) <= STANDARD_MAX_PIXELS }
        return if (under.isNotEmpty()) under.maxByOrNull { area(it) } else pool.minByOrNull { area(it) }
    }
}
