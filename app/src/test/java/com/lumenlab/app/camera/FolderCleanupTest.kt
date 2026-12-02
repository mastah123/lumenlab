package com.lumenlab.app.camera

import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderCleanupTest {
    private fun temp(): File = Files.createTempDirectory("lumen").toFile()

    @Test fun removesNestedEmptyFoldersAndKeepsFilledOnes() {
        val root = temp()
        File(root, "a/b/c").mkdirs()
        File(root, "keep/deep").mkdirs()
        File(root, "keep/photo.jpg").writeText("x")
        File(root, "SESSION_1").mkdirs()
        val removed = FolderCleanup.sweep(root)
        assertEquals(5, removed)
        assertFalse(File(root, "a").exists())
        assertFalse(File(root, "SESSION_1").exists())
        assertTrue(File(root, "keep/photo.jpg").exists())
        assertFalse(File(root, "keep/deep").exists())
        assertTrue(root.exists())
        root.deleteRecursively()
    }

    @Test fun emptyRootIsRemovedToo() {
        val root = temp()
        File(root, "x").mkdirs()
        assertEquals(2, FolderCleanup.sweep(root))
        assertFalse(root.exists())
    }

    @Test fun missingRootIsFine() {
        assertEquals(0, FolderCleanup.sweep(File("/nonexistent/lumen")))
    }
}
