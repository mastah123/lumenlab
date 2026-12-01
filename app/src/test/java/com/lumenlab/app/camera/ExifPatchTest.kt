package com.lumenlab.app.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExifPatchTest {
    private fun jpeg(little: Boolean, orientation: Int?, extraTag: Boolean = true): ByteArray {
        fun u16(v: Int) = if (little) byteArrayOf(v.toByte(), (v shr 8).toByte()) else byteArrayOf((v shr 8).toByte(), v.toByte())
        fun u32(v: Int) = if (little) u16(v and 0xFFFF) + u16(v ushr 16) else u16(v ushr 16) + u16(v and 0xFFFF)
        fun entry(tag: Int, value: Int) = u16(tag) + u16(3) + u32(1) + u16(value) + byteArrayOf(0, 0)
        val entries = mutableListOf<ByteArray>()
        if (extraTag) entries += entry(0x010F, 5)
        if (orientation != null) entries += entry(0x0112, orientation)
        val tiff = (if (little) "II".toByteArray() else "MM".toByteArray()) + u16(42) + u32(8) +
            u16(entries.size) + entries.fold(ByteArray(0)) { a, b -> a + b } + u32(0)
        val exif = "Exif".toByteArray() + byteArrayOf(0, 0) + tiff
        val len = exif.size + 2
        return byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE1.toByte(), (len shr 8).toByte(), len.toByte()) +
            exif + byteArrayOf(0xFF.toByte(), 0xDA.toByte(), 0, 2, 1, 2, 3)
    }

    @Test fun valuesForDegrees() {
        assertEquals(1, ExifPatch.valueFor(0))
        assertEquals(6, ExifPatch.valueFor(90))
        assertEquals(3, ExifPatch.valueFor(180))
        assertEquals(8, ExifPatch.valueFor(270))
        assertEquals(6, ExifPatch.valueFor(450))
    }

    @Test fun rewritesLittleEndianTag() {
        val b = jpeg(true, 1)
        assertEquals(1, ExifPatch.read(b))
        assertTrue(ExifPatch.write(b, 90))
        assertEquals(6, ExifPatch.read(b))
    }

    @Test fun rewritesBigEndianTag() {
        val b = jpeg(false, 6, extraTag = false)
        assertTrue(ExifPatch.write(b, 270))
        assertEquals(8, ExifPatch.read(b))
    }

    @Test fun missingTagOrNotJpegChangesNothing() {
        val b = jpeg(true, null)
        val copy = b.copyOf()
        assertFalse(ExifPatch.write(b, 90))
        assertNull(ExifPatch.read(b))
        assertTrue(b.contentEquals(copy))
        assertFalse(ExifPatch.write(byteArrayOf(1, 2, 3, 4, 5), 90))
    }
}
