package com.dips.adblocktest.ui

import android.app.Activity
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dips.adblocktest.AdBlockTestApp
import com.dips.adblocktest.data.Scope
import com.dips.adblocktest.data.Settings
import com.dips.adblocktest.data.ThemeMode
import com.dips.adblocktest.diag.DebugLog
import com.dips.adblocktest.model.AdFormat
import com.dips.adblocktest.model.RunReport
import com.dips.adblocktest.net.NetworkEnvironment
import com.dips.adblocktest.net.NetworkInspector
import com.dips.adblocktest.play.PlayReviewHelper
import com.dips.adblocktest.probe.AdPreview
import com.dips.adblocktest.probe.BannerSlotHost
import com.dips.adblocktest.probe.LiveAuditState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AuditViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as AdBlockTestApp

    val scope: StateFlow<Scope> = app.prefs.scope
    val settings: StateFlow<Settings> = app.prefs.settings
    val runs: StateFlow<List<RunReport>> = app.history.runs
    val live: StateFlow<LiveAuditState> = app.engine.live
    val previewKeys: StateFlow<Set<String>> = app.previews.availableKeys

    private val _environment = MutableStateFlow(NetworkInspector.snapshot(app))
    val environment: StateFlow<NetworkEnvironment> = _environment.asStateFlow()

    private val _activeBannerPreview = MutableStateFlow<AdPreview.Banner?>(null)
    val activeBannerPreview: StateFlow<AdPreview.Banner?> = _activeBannerPreview.asStateFlow()

    private val _selectedNetworkId = MutableStateFlow<String?>(null)
    val selectedNetworkId: StateFlow<String?> = _selectedNetworkId.asStateFlow()

    private val _debugLogText = MutableStateFlow("")
    val debugLogText: StateFlow<String> = _debugLogText.asStateFlow()

    private val _runCount = MutableStateFlow(app.prefs.runCount)
    val runCount: StateFlow<Int> = _runCount.asStateFlow()

    private var auditJob: Job? = null

    init {
        viewModelScope.launch {
            app.history.load()
            refreshEnvironment()
        }
    }

    fun refreshEnvironment() {
        _environment.value = NetworkInspector.snapshot(app, _environment.value.internetReachable)
        viewModelScope.launch {
            _environment.value = NetworkInspector.checkConnectivity(app)
        }
    }

    fun startFullAudit(activity: Activity, slotHost: BannerSlotHost) {
        if (live.value.running) return
        if (scope.value.activeCount == 0) return
        launchAudit(activity, slotHost, onlyNetworkId = null)
    }

    fun retestSingleNetwork(activity: Activity, slotHost: BannerSlotHost, networkId: String) {
        if (live.value.running) return
        launchAudit(activity, slotHost, onlyNetworkId = networkId)
    }

    private fun launchAudit(activity: Activity, slotHost: BannerSlotHost, onlyNetworkId: String?) {
        auditJob = viewModelScope.launch {
            val previous = runs.value.firstOrNull()?.results.orEmpty()
            val report = app.engine.runAudit(
                activity = activity,
                slotHost = slotHost,
                scope = scope.value,
                settings = settings.value,
                onlyNetworkId = onlyNetworkId,
                existingResults = previous,
            )
            app.engine.live.value.environment?.let { _environment.value = it }
            app.history.add(report)
            val nextCount = app.prefs.runCount + 1
            app.prefs.runCount = nextCount
            _runCount.value = nextCount
            if (!report.cancelled) {
                PlayReviewHelper.maybePrompt(activity, app.prefs, report.results)
            }
        }
    }

    fun cancelAudit() {
        auditJob?.cancel()
    }

    fun triggerPreview(activity: Activity, networkId: String, format: AdFormat) {
        when (val p = app.previews.get(networkId, format)) {
            is AdPreview.Banner -> _activeBannerPreview.value = p
            is AdPreview.Fullscreen -> runCatching { p.launch(activity) }
                .onFailure { DebugLog.error("preview/$networkId/$format", it) }
            null -> Unit
        }
    }

    fun dismissBannerPreview() {
        _activeBannerPreview.value = null
    }

    fun openNetworkDetail(networkId: String?) {
        _selectedNetworkId.value = networkId
    }

    fun setNetworkEnabled(networkId: String, enabled: Boolean) = app.prefs.setNetwork(networkId, enabled)
    fun setFormatEnabled(networkId: String, format: AdFormat, enabled: Boolean) =
        app.prefs.setFormat(networkId, format, enabled)
    fun applyScopePreset(formats: Set<AdFormat>) = app.prefs.applyPreset(formats)

    fun setParallel(parallel: Boolean) = app.prefs.updateSettings { it.copy(parallel = parallel) }
    fun setTimeoutSec(sec: Int) = app.prefs.updateSettings { it.copy(probeTimeoutSec = sec) }
    fun setThemeMode(mode: ThemeMode) = app.prefs.updateSettings { it.copy(theme = mode) }

    fun deleteRun(id: Long) {
        viewModelScope.launch { app.history.delete(id) }
    }

    fun clearHistory() {
        viewModelScope.launch { app.history.clear() }
    }

    fun reloadDebugLog() {
        viewModelScope.launch {
            _debugLogText.value = withContext(Dispatchers.IO) { DebugLog.read() }
        }
    }

    fun clearDebugLog() {
        DebugLog.clear()
        _debugLogText.value = ""
    }
}
