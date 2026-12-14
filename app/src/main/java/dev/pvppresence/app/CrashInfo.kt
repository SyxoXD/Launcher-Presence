package dev.pvppresence.app

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import java.io.File

/** Remembers why the app last closed, so a crash can be read on the next start. */
object CrashInfo {
    fun install(ctx: Context) {
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            try {
                File(ctx.filesDir, "last_crash.txt")
                    .writeText("Java crash in thread ${t.name}:\n" + e.stackTraceToString().take(1500))
            } catch (_: Throwable) {
            }
            prev?.uncaughtException(t, e)
        }
    }

    fun clear(ctx: Context) {
        File(ctx.filesDir, "last_crash.txt").delete()
    }

    fun lastReport(ctx: Context): String {
        val sb = StringBuilder()
        val f = File(ctx.filesDir, "last_crash.txt")
        if (f.exists()) sb.append(f.readText()).append('\n')
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                val am = ctx.getSystemService(ActivityManager::class.java)
                for (i in am.getHistoricalProcessExitReasons(null, 0, 2)) {
                    val why = when (i.reason) {
                        4 -> "Java crash"
                        5 -> "NATIVE crash"
                        6 -> "not responding"
                        10 -> "killed by user"
                        13 -> "other"
                        else -> "code ${i.reason}"
                    }
                    sb.append("Last exit: ").append(why).append(" - ").append(i.description ?: "").append('\n')
                }
            } catch (_: Throwable) {
            }
        }
        return sb.toString().trim()
    }
}
