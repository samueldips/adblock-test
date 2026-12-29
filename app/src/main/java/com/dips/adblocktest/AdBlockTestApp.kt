package com.dips.adblocktest

import android.app.Application
import com.dips.adblocktest.data.HistoryStore
import com.dips.adblocktest.data.Prefs
import com.dips.adblocktest.diag.DebugLog
import com.dips.adblocktest.probe.AdPreviewRegistry
import com.dips.adblocktest.probe.AuditEngine
import com.dips.adblocktest.probe.ProbeCatalog

/**
 * Lightweight dependency container initialized once per process.
 * Ad SDKs are intentionally NOT initialized at startup — they are initialized
 * lazily only when the user runs an audit, keeping cold start fast and avoiding
 * background ad-server traffic before the user taps Run.
 */
class AdBlockTestApp : Application() {
    lateinit var prefs: Prefs
        private set
    lateinit var history: HistoryStore
        private set
    lateinit var previews: AdPreviewRegistry
        private set
    lateinit var engine: AuditEngine
        private set

    override fun onCreate() {
        super.onCreate()
        DebugLog.init(this)
        prefs = Prefs(this, ProbeCatalog.formatsByNetwork)
        history = HistoryStore(this, prefs)
        previews = AdPreviewRegistry()
        engine = AuditEngine(previews)
    }
}
