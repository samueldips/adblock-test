package com.dips.adblocktest.diag

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.os.Process
import android.util.Log
import java.io.File
import kotlin.system.exitProcess

/**
 * Diagnostic-only provider with the highest initOrder so it runs before any
 * ad SDK's own provider. Installs a global uncaught-exception handler that
 * saves the stack trace and opens [CrashActivity] in the separate `:crash`
 * process, so a startup crash can be read without logcat.
 */
class CrashCatcherProvider : ContentProvider() {
    override fun onCreate(): Boolean {
        val ctx = context?.applicationContext ?: return false
        Thread.setDefaultUncaughtExceptionHandler { _, throwable ->
            try {
                val trace = Log.getStackTraceString(throwable)
                Log.e("CrashCatcher", "CRASH CAPTURED\n$trace")
                runCatching { File(ctx.filesDir, CrashActivity.CRASH_FILE).writeText(trace) }
                ctx.startActivity(Intent(ctx, CrashActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    .putExtra(CrashActivity.EXTRA_TRACE, trace))
                Thread.sleep(1500)
            } catch (_: Throwable) {
            } finally {
                Process.killProcess(Process.myPid())
                exitProcess(10)
            }
        }
        return true
    }

    override fun query(u: Uri, p: Array<out String>?, s: String?, sa: Array<out String>?, so: String?): Cursor? = null
    override fun getType(u: Uri): String? = null
    override fun insert(u: Uri, v: ContentValues?): Uri? = null
    override fun delete(u: Uri, s: String?, sa: Array<out String>?) = 0
    override fun update(u: Uri, v: ContentValues?, s: String?, sa: Array<out String>?) = 0
}
