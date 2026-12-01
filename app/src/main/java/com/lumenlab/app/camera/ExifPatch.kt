package com.lumenlab.app.camera

/**
 * Sets the orientation tag inside a JPEG's EXIF data without decoding or re-encoding it. The camera is asked for an
 * unrotated photo and this writes the real rotation, so every phone ends up with the same, known result instead of
 * depending on what its camera software does with the rotation request.
 */
object ExifPatch {
    private const val TAG_ORIENTATION = 0x0112

    /** EXIF orientation value for a clockwise rotation in degrees (0, 90, 180, 270). */
    fun valueFor(degrees: Int): Int = when (((degrees % 360) + 360) % 360) {
        90 -> 6
        180 -> 3
        270 -> 8
        else -> 1
    }

    /** Orientation value found in the JPEG, or null when there is no EXIF orientation tag. */
    fun read(jpeg: ByteArray): Int? = locate(jpeg)?.let { (pos, little) -> u16(jpeg, pos, little) }

    /** Writes [degrees] into the existing orientation tag, in place. Returns false if the tag could not be found. */
    fun write(jpeg: ByteArray, degrees: Int): Boolean {
        val (pos, little) = locate(jpeg) ?: return false
        val v = valueFor(degrees)
        if (little) {
            jpeg[pos] = (v and 0xFF).toByte(); jpeg[pos + 1] = (v shr 8).toByte()
        } else {
            jpeg[pos] = (v shr 8).toByte(); jpeg[pos + 1] = (v and 0xFF).toByte()
        }
        return true
    }

    private fun u16(b: ByteArray, p: Int, little: Boolean): Int =
        if (little) (b[p].toInt() and 0xFF) or ((b[p + 1].toInt() and 0xFF) shl 8)
        else ((b[p].toInt() and 0xFF) shl 8) or (b[p + 1].toInt() and 0xFF)

    private fun u32(b: ByteArray, p: Int, little: Boolean): Int =
        if (little) u16(b, p, true) or (u16(b, p + 2, true) shl 16)
        else (u16(b, p, false) shl 16) or u16(b, p + 2, false)

    /** Position of the two value bytes of the orientation tag, and whether the EXIF block is little-endian. */
    private fun locate(b: ByteArray): Pair<Int, Boolean>? {
        if (b.size < 4 || b[0] != 0xFF.toByte() || b[1] != 0xD8.toByte()) return null
        var p = 2
        while (p + 4 <= b.size) {
            if (b[p] != 0xFF.toByte()) return null
            val marker = b[p + 1].toInt() and 0xFF
            if (marker == 0xDA || marker == 0xD9) return null
            if (marker == 0xFF) { p++; continue }
            val len = u16(b, p + 2, false)
            if (len < 2) return null
            if (marker == 0xE1 && p + 10 <= b.size && b[p + 4] == 'E'.code.toByte() && b[p + 5] == 'x'.code.toByte() &&
                b[p + 6] == 'i'.code.toByte() && b[p + 7] == 'f'.code.toByte()
            ) {
                val tiff = p + 10
                val end = minOf(b.size, p + 2 + len)
                if (tiff + 8 > end) return null
                val little = when {
                    b[tiff] == 'I'.code.toByte() && b[tiff + 1] == 'I'.code.toByte() -> true
                    b[tiff] == 'M'.code.toByte() && b[tiff + 1] == 'M'.code.toByte() -> false
                    else -> return null
                }
                val ifd = tiff + u32(b, tiff + 4, little)
                if (ifd < tiff || ifd + 2 > end) return null
                val count = u16(b, ifd, little)
                for (i in 0 until count) {
                    val e = ifd + 2 + i * 12
                    if (e + 12 > end) return null
                    if (u16(b, e, little) == TAG_ORIENTATION) return Pair(e + 8, little)
                }
                return null
            }
            p += 2 + len
        }
        return null
    }
}
