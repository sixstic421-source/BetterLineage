package com.betterlineage.core

import android.content.Context
import de.robv.android.xposed.XposedBridge
import java.io.File

object CrashGuard {

    private const val MAX_CRASHES = 3
    private const val WINDOW_MS = 30_000L

    fun isSafeToRun(context: Context): Boolean {
        return try {
            val stateFile = File(context.noBackupFilesDir, "bl_boot_guard.txt")
            val now = System.currentTimeMillis()

            if (!stateFile.exists()) {
                stateFile.writeText("$now:1")
                return true
            }

            val parts = stateFile.readText().trim().split(":")
            val firstTimestamp = parts.getOrNull(0)?.toLongOrNull() ?: now
            val count = parts.getOrNull(1)?.toIntOrNull() ?: 0

            if (now - firstTimestamp > WINDOW_MS) {
                stateFile.writeText("$now:1")
                true
            } else {
                val nextCount = count + 1
                stateFile.writeText("$firstTimestamp:$nextCount")

                if (nextCount >= MAX_CRASHES) {
                    XposedBridge.log("BetterLineage [CrashGuard] EMERGENCY STOP: SystemUI crashed $nextCount times in 30s!")
                    false
                } else {
                    true
                }
            }
        } catch (t: Throwable) {
            XposedBridge.log("BetterLineage [CrashGuard] error: ${t.message}")
            true
        }
    }

    fun reset(context: Context) {
        try {
            val stateFile = File(context.noBackupFilesDir, "bl_boot_guard.txt")
            if (stateFile.exists()) stateFile.delete()
        } catch (_: Throwable) {
        }
    }
}
