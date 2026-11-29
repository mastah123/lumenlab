package com.lumenlab.app.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QueuePolicyTest {
    private fun c(capturing: Boolean = false, idle: Long = 60_000, hot: Boolean = false, pct: Int = 80, charging: Boolean = false) =
        QueuePolicy.Conditions(capturing, idle, hot, pct, charging)

    @Test
    fun fastNeverWaits() {
        assertNull(QueuePolicy.waitReason(QueueSpeed.Fast, c(capturing = true, hot = true, pct = 3)))
    }

    @Test
    fun balancedWaitsOnlyWhileShooting() {
        assertNotNull(QueuePolicy.waitReason(QueueSpeed.Balanced, c(capturing = true)))
        assertNull(QueuePolicy.waitReason(QueueSpeed.Balanced, c(hot = true, pct = 5)))
    }

    @Test
    fun saverWaitsForIdleCoolAndCharge() {
        val s = QueueSpeed.Saver
        assertNotNull(QueuePolicy.waitReason(s, c(capturing = true)))
        assertNotNull(QueuePolicy.waitReason(s, c(idle = 2_000)))
        assertNull(QueuePolicy.waitReason(s, c(idle = 5_000)))
        assertNotNull(QueuePolicy.waitReason(s, c(hot = true)))
        assertTrue(QueuePolicy.waitReason(s, c(pct = 15))!!.contains("battery"))
        assertNull(QueuePolicy.waitReason(s, c(pct = 15, charging = true)))
        assertNull(QueuePolicy.waitReason(s, c(pct = -1)))
        assertNull(QueuePolicy.waitReason(s, c(pct = 20)))
    }

    @Test
    fun priorityFallsWithSaving() {
        assertTrue(QueuePolicy.threadPriority(QueueSpeed.Fast) > QueuePolicy.threadPriority(QueueSpeed.Balanced))
        assertTrue(QueuePolicy.threadPriority(QueueSpeed.Balanced) > QueuePolicy.threadPriority(QueueSpeed.Saver))
        assertEquals(Thread.MIN_PRIORITY, QueuePolicy.threadPriority(QueueSpeed.Saver))
    }

    @Test
    fun roomIsLimited() {
        assertTrue(QueuePolicy.hasRoom(0))
        assertTrue(QueuePolicy.hasRoom(QueuePolicy.MAX_PENDING - 1))
        assertFalse(QueuePolicy.hasRoom(QueuePolicy.MAX_PENDING))
    }

    @Test
    fun notificationWords() {
        assertEquals(22, QueuePolicy.percent(0.22f))
        assertEquals(100, QueuePolicy.percent(3f))
        assertEquals(0, QueuePolicy.percent(-1f))
        assertEquals("Queue · Night handheld", QueuePolicy.notificationTitle("Night handheld", 0))
        assertEquals("Queue · 2 waiting", QueuePolicy.notificationTitle(null, 2))
        assertEquals("22% · Merging photo 1 of 12 · 2 waiting", QueuePolicy.notificationText(22, "Merging photo 1 of 12", 2, null))
        assertEquals("Waiting while you shoot · 1 waiting", QueuePolicy.notificationText(0, "Saving", 1, "Waiting while you shoot"))
        assertEquals("40%", QueuePolicy.notificationText(40, "", 0, null))
        assertEquals("Your picture is ready.", QueuePolicy.finishedText(1, 0))
        assertEquals("3 pictures are ready.", QueuePolicy.finishedText(3, 0))
        assertEquals("2 ready, 1 could not be finished.", QueuePolicy.finishedText(2, 1))
        assertEquals("A shot could not be finished.", QueuePolicy.finishedText(0, 1))
    }
}
