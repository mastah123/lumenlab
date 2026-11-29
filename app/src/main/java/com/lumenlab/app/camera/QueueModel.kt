package com.lumenlab.app.camera

import kotlin.math.roundToInt

/** How hard the queue works on finished shots in the background. */
enum class QueueSpeed(val label: String, val detail: String) {
    Fast("Fast", "Starts at once, even while you shoot. Quickest, but uses the most battery and makes the phone warmer"),
    Balanced("Balanced", "Works at a lower priority and waits while a photo is being taken, so shooting stays smooth"),
    Saver(
        "Battery saver",
        "Waits until you have stopped shooting for a few seconds, pauses when the phone is hot or the battery is low, " +
            "and works at the lowest priority",
    ),
}

/** The rules for when queued work may run. Pure, so they can be tested without a phone. */
object QueuePolicy {
    /** Shots waiting or running at once. Each holds its photos in memory, so this is kept small. */
    const val MAX_PENDING = 3
    const val LOW_BATTERY_PERCENT = 20
    const val SAVER_IDLE_MS = 5_000L

    class Conditions(
        val capturing: Boolean,
        val idleMs: Long,
        val hot: Boolean,
        val batteryPercent: Int,
        val charging: Boolean,
    )

    /** Why work should wait right now, or null when it may go on. */
    fun waitReason(speed: QueueSpeed, c: Conditions): String? = when (speed) {
        QueueSpeed.Fast -> null
        QueueSpeed.Balanced -> if (c.capturing) "Waiting for the photo to finish" else null
        QueueSpeed.Saver -> when {
            c.capturing -> "Waiting while you shoot"
            c.idleMs < SAVER_IDLE_MS -> "Waiting for you to stop shooting"
            c.hot -> "Waiting for the phone to cool down"
            !c.charging && c.batteryPercent in 0 until LOW_BATTERY_PERCENT -> "Paused: battery is low. Plug in, or choose Fast"
            else -> null
        }
    }

    fun threadPriority(speed: QueueSpeed): Int = when (speed) {
        QueueSpeed.Fast -> Thread.NORM_PRIORITY
        QueueSpeed.Balanced -> Thread.NORM_PRIORITY - 1
        QueueSpeed.Saver -> Thread.MIN_PRIORITY
    }

    fun hasRoom(pending: Int): Boolean = pending < MAX_PENDING

    fun percent(progress: Float): Int = (progress * 100f).roundToInt().coerceIn(0, 100)

    fun notificationTitle(runningTitle: String?, waiting: Int): String = when {
        runningTitle != null -> "Queue · $runningTitle"
        waiting > 0 -> "Queue · $waiting waiting"
        else -> "Queue"
    }

    fun notificationText(percent: Int, label: String, waiting: Int, reason: String?): String {
        val parts = ArrayList<String>()
        if (reason != null) parts.add(reason) else parts.add("$percent%")
        if (reason == null && label.isNotBlank()) parts.add(label)
        if (waiting > 0) parts.add("$waiting waiting")
        return parts.joinToString(" · ")
    }

    fun finishedText(done: Int, failed: Int): String = when {
        failed == 0 && done == 1 -> "Your picture is ready."
        failed == 0 -> "$done pictures are ready."
        done == 0 -> if (failed == 1) "A shot could not be finished." else "$failed shots could not be finished."
        else -> "$done ready, $failed could not be finished."
    }
}
