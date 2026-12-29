package com.dips.adblocktest.probe

import android.app.Activity
import android.os.SystemClock
import com.dips.adblocktest.data.Scope
import com.dips.adblocktest.data.Settings
import com.dips.adblocktest.diag.DebugLog
import com.dips.adblocktest.model.AdFormat
import com.dips.adblocktest.model.ProbeResult
import com.dips.adblocktest.model.ProbeStatus
import com.dips.adblocktest.model.RunReport
import com.dips.adblocktest.net.NetworkEnvironment
import com.dips.adblocktest.net.NetworkInspector
import com.dips.adblocktest.probe.providers.AdMobProbe
import com.dips.adblocktest.probe.providers.ChartboostProbe
import com.dips.adblocktest.probe.providers.InMobiProbe
import com.dips.adblocktest.probe.providers.IronSourceProbe
import com.dips.adblocktest.probe.providers.LiftoffProbe
import com.dips.adblocktest.probe.providers.StartIoProbe
import com.dips.adblocktest.probe.providers.UnityProbe
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Live per-(network, format) stage during an active audit run. */
sealed interface LiveCellState {
    data object Queued : LiveCellState
    data object Initializing : LiveCellState
    data object Loading : LiveCellState
    data class Done(val result: ProbeResult) : LiveCellState
}

data class LiveAuditState(
    val running: Boolean = false,
    val phase: String = "",
    val startedAt: Long = 0L,
    val totalActiveProbes: Int = 0,
    val completedProbes: Int = 0,
    val environment: NetworkEnvironment? = null,
    val cells: Map<String, LiveCellState> = emptyMap(),
) {
    val progress: Float
        get() = if (totalActiveProbes <= 0) 0f else (completedProbes.toFloat() / totalActiveProbes).coerceIn(0f, 1f)
}

/**
 * Singleton catalog of all 7 integrated ad-network probes.
 */
object ProbeCatalog {
    val all: List<AdProbe> = listOf(
        AdMobProbe(),
        UnityProbe(),
        IronSourceProbe(),
        InMobiProbe(),
        ChartboostProbe(),
        StartIoProbe(),
        LiftoffProbe(),
    )

    val byId: Map<String, AdProbe> = all.associateBy { it.id }

    val formatsByNetwork: Map<String, List<AdFormat>> = all.associate { it.id to it.formats }

    val totalFormatsCount: Int = all.sumOf { it.formats.size }
}

/**
 * High-performance coroutine audit runner.
 *
 * Unlike v1 (which probed every network sequentially on raw threads + main-handler
 * callbacks, taking up to 10+ minutes when multiple networks timed out), [AuditEngine]
 * probes enabled networks concurrently in parallel coroutines (or sequentially if
 * configured), cutting blocked-network audit latency by up to 7x while streaming
 * granular cell updates through [live].
 */
class AuditEngine(val previews: AdPreviewRegistry) {
    private val _live = MutableStateFlow(LiveAuditState())
    val live: StateFlow<LiveAuditState> = _live.asStateFlow()

    suspend fun runAudit(
        activity: Activity,
        slotHost: BannerSlotHost,
        scope: Scope,
        settings: Settings,
        onlyNetworkId: String? = null,
        existingResults: List<ProbeResult> = emptyList(),
    ): RunReport {
        val startedWall = System.currentTimeMillis()
        val startedMono = SystemClock.elapsedRealtime()
        val timeoutMs = settings.probeTimeoutSec.coerceIn(8, 60) * 1_000L

        val targets = if (onlyNetworkId != null) {
            ProbeCatalog.all.filter { it.id == onlyNetworkId }
        } else {
            ProbeCatalog.all
        }

        if (onlyNetworkId == null) {
            previews.clear()
            slotHost.clearAll()
        } else {
            previews.removeNetwork(onlyNetworkId)
        }

        val initialCells = LinkedHashMap<String, LiveCellState>()
        var activeProbes = 0
        for (probe in targets) {
            val enabledFormats = if (onlyNetworkId != null) {
                probe.formats.toSet()
            } else {
                scope.formatsFor(probe.id)
            }
            for (fmt in probe.formats) {
                val key = ProbeResult.key(probe.id, fmt)
                if (fmt in enabledFormats) {
                    initialCells[key] = LiveCellState.Queued
                    activeProbes++
                } else {
                    initialCells[key] = LiveCellState.Done(
                        ProbeResult(
                            networkId = probe.id,
                            format = fmt,
                            status = ProbeStatus.SKIPPED,
                            message = "Disabled in scope.",
                            sdkVersion = runCatching { probe.sdkVersion() }.getOrDefault("unknown"),
                        )
                    )
                }
            }
        }

        _live.value = LiveAuditState(
            running = true,
            phase = "Checking internet connectivity…",
            startedAt = startedWall,
            totalActiveProbes = activeProbes,
            completedProbes = 0,
            cells = initialCells,
        )

        DebugLog.log("=== Audit started (parallel=${settings.parallel}, timeout=${settings.probeTimeoutSec}s, single=${onlyNetworkId ?: "all"}) ===")
        val env = NetworkInspector.checkConnectivity(activity)
        DebugLog.log("[PREFLIGHT] internet=${env.internetReachable} transport=${env.transport} vpn=${env.vpnActive} dns=${env.privateDnsHost ?: env.privateDnsMode}")

        _live.update {
            it.copy(
                environment = env,
                phase = if (settings.parallel && targets.size > 1) {
                    "Probing ${targets.count { p -> scope.isNetworkEnabled(p.id) }} networks in parallel…"
                } else {
                    "Probing ad networks…"
                },
            )
        }

        var wasCancelled = false
        try {
            coroutineScope {
                if (settings.parallel && targets.size > 1) {
                    targets.map { probe ->
                        async {
                            runSingleNetwork(
                                activity = activity,
                                slotHost = slotHost,
                                probe = probe,
                                enabledFormats = if (onlyNetworkId != null) probe.formats.toSet() else scope.formatsFor(probe.id),
                                timeoutMs = timeoutMs,
                                internetAvailable = env.internetReachable,
                            )
                        }
                    }.awaitAll()
                } else {
                    for (probe in targets) {
                        _live.update { it.copy(phase = "Testing ${probe.name}…") }
                        runSingleNetwork(
                            activity = activity,
                            slotHost = slotHost,
                            probe = probe,
                            enabledFormats = if (onlyNetworkId != null) probe.formats.toSet() else scope.formatsFor(probe.id),
                            timeoutMs = timeoutMs,
                            internetAvailable = env.internetReachable,
                        )
                    }
                }
            }
        } catch (_: CancellationException) {
            wasCancelled = true
            DebugLog.log("=== Audit cancelled ===")
        }

        val collected = collectFinalResults(targets, existingResults, onlyNetworkId)
        val duration = SystemClock.elapsedRealtime() - startedMono
        _live.update { it.copy(running = false, phase = if (wasCancelled) "Cancelled" else "Completed") }
        DebugLog.log("=== Audit finished in ${duration}ms (cancelled=$wasCancelled, results=${collected.size}) ===")

        return RunReport(
            id = startedWall,
            startedAt = startedWall,
            durationMs = duration,
            internetAvailable = env.internetReachable,
            cancelled = wasCancelled,
            results = collected,
        )
    }

    private suspend fun runSingleNetwork(
        activity: Activity,
        slotHost: BannerSlotHost,
        probe: AdProbe,
        enabledFormats: Set<AdFormat>,
        timeoutMs: Long,
        internetAvailable: Boolean,
    ) {
        if (enabledFormats.isEmpty()) return

        enabledFormats.forEach { fmt ->
            setCellState(probe.id, fmt, LiveCellState.Initializing)
        }

        val sdkVer = runCatching { probe.sdkVersion() }.getOrDefault("unknown")
        val initStart = SystemClock.elapsedRealtime()
        val initResult = probe.ensureInitialized(activity, timeoutMs)
        val initLatency = SystemClock.elapsedRealtime() - initStart

        if (initResult.isFailure) {
            val err = initResult.exceptionOrNull()
            val code = if (err is InitTimeoutException) "init_timeout" else "init_failed"
            val msg = err?.message ?: "SDK initialization failed."
            val status = FailureClassifier.classifyInit(code, msg, internetAvailable)
            for (fmt in enabledFormats) {
                val res = ProbeResult(
                    networkId = probe.id,
                    format = fmt,
                    status = status,
                    errorCode = code,
                    message = msg,
                    latencyMs = initLatency,
                    sdkVersion = sdkVer,
                )
                recordResult(res, preview = null)
            }
            return
        }

        // Formats within a single SDK run sequentially so each SDK's own state machine
        // and banner slot remain clean while all 7 SDKs run concurrently.
        for (fmt in probe.formats) {
            if (fmt !in enabledFormats) continue
            setCellState(probe.id, fmt, LiveCellState.Loading)
            val outcome = probe.probeFormat(
                activity = activity,
                slotHost = slotHost,
                format = fmt,
                timeoutMs = timeoutMs,
                internetAvailable = internetAvailable,
            )
            recordResult(outcome.result, outcome.preview)
        }
    }

    private fun setCellState(networkId: String, format: AdFormat, state: LiveCellState) {
        val key = ProbeResult.key(networkId, format)
        _live.update { cur -> cur.copy(cells = cur.cells + (key to state)) }
    }

    private fun recordResult(result: ProbeResult, preview: AdPreview?) {
        if (preview != null) {
            previews.put(result.networkId, result.format, preview)
        }
        _live.update { cur ->
            val nextCells = cur.cells + (result.key to LiveCellState.Done(result))
            cur.copy(
                completedProbes = cur.completedProbes + 1,
                cells = nextCells,
            )
        }
    }

    private fun collectFinalResults(
        targets: List<AdProbe>,
        existingResults: List<ProbeResult>,
        onlyNetworkId: String?,
    ): List<ProbeResult> {
        val cells = _live.value.cells
        val existingByKey = existingResults.associateBy { it.key }
        val out = ArrayList<ProbeResult>(ProbeCatalog.totalFormatsCount)
        val targetIds = targets.map { it.id }.toSet()

        for (probe in ProbeCatalog.all) {
            for (fmt in probe.formats) {
                val key = ProbeResult.key(probe.id, fmt)
                if (onlyNetworkId != null && probe.id !in targetIds) {
                    existingByKey[key]?.let { out.add(it) }
                    continue
                }
                val cell = cells[key]
                val res = when (cell) {
                    is LiveCellState.Done -> cell.result
                    else -> ProbeResult(
                        networkId = probe.id,
                        format = fmt,
                        status = ProbeStatus.SKIPPED,
                        errorCode = "cancelled",
                        message = "Cancelled before probe completed.",
                        sdkVersion = runCatching { probe.sdkVersion() }.getOrDefault("unknown"),
                    )
                }
                out.add(res)
            }
        }
        return out
    }
}
