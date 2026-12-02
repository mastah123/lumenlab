package com.lumenlab.app.camera

import android.content.Context
import android.os.Environment
import java.io.File

/** Removes folders left empty after photos are deleted, so the Lumenlab folders do not fill up with empty session folders. */
object FolderCleanup {
    /** Deletes every empty folder under [root], deepest first, and [root] itself if it ends up empty. Returns how many were removed. */
    fun sweep(root: File): Int {
        if (!root.isDirectory) return 0
        var removed = 0
        for (dir in root.walkBottomUp()) {
            if (!dir.isDirectory) continue
            if (dir.list()?.isEmpty() == true && dir.delete()) removed++
        }
        return removed
    }

    /** Sweeps every place the app saves to. Failures are ignored: Android may refuse, and that is harmless. */
    @Suppress("DEPRECATION")
    fun sweepAll(context: Context) {
        val roots = listOfNotNull(
            File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Lumenlab"),
            File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "Lumenlab"),
            context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)?.let { File(it, "Lumenlab") },
            context.getExternalFilesDir(Environment.DIRECTORY_MOVIES)?.let { File(it, "Lumenlab") },
        )
        for (root in roots) runCatching { sweep(root) }
    }
}
