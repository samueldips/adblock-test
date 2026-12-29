package com.dips.adblocktest.diag

import android.content.Context
import android.os.Build
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Diagnostic log written to `files/debug/adblock-test-debug.log`.
 * Writes are queued onto a single background thread so logging never blocks
 * the main thread (v1 did synchronous file writes on every call).
 */
object DebugLog {
    private const val TAG = "AdBlockTest"
    private const val MAX_BYTES = 256 * 1024
    private val io = Executors.newSingleThreadExecutor { r -> Thread(r, "debug-log").apply { isDaemon = true } }
    private val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)
    @Volatile private var file: File? = null

    fun init(ctx: Context) {
        if (file != null) return
        val dir = File(ctx.filesDir, "debug").apply { mkdirs() }
        val f = File(dir, "adblock-test-debug.log")
        file = f
        io.execute { if (f.length() > MAX_BYTES) f.delete() }
        log("=== AdBlock Test debug log started ===")
        log("Device: ${Build.MANUFACTURER} ${Build.MODEL} Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
    }

    fun log(msg: String) {
        Log.d(TAG, msg)
        val f = file ?: return
        val line = "${synchronized(fmt) { fmt.format(Date()) }} $msg\n"
        io.execute { runCatching { f.appendText(line) } }
    }

    fun error(tag: String, t: Throwable) = log("[ERROR] $tag: $t")

    /** Reads the log (call off the main thread). */
    fun read(): String = runCatching { file?.readText() }.getOrNull().orEmpty()

    fun clear() { io.execute { runCatching { file?.writeText("") } } }
}
