package com.dips.adblocktest.data

import android.content.Context
import com.dips.adblocktest.model.AdFormat
import com.dips.adblocktest.model.ProbeResult
import com.dips.adblocktest.model.ProbeStatus
import com.dips.adblocktest.model.RunReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Persists the most recent [MAX_RUNS] test runs as a JSON file in private
 * storage. All disk I/O happens on [Dispatchers.IO]; the UI observes [runs].
 */
class HistoryStore(context: Context, private val prefs: Prefs) {
    private val file = File(context.filesDir, "run_history.json")
    private val mutex = Mutex()
    private val _runs = MutableStateFlow<List<RunReport>>(emptyList())
    /** Newest first. */
    val runs: StateFlow<List<RunReport>> = _runs.asStateFlow()

    suspend fun load() = mutex.withLock {
        val loaded = withContext(Dispatchers.IO) {
            val list = runCatching { if (file.exists()) parseRuns(file.readText()) else emptyList() }
                .getOrDefault(emptyList())
            if (list.isEmpty()) migrateLegacy()?.let { listOf(it) } ?: emptyList() else list
        }
        _runs.value = loaded
        if (loaded.isNotEmpty() && !file.exists()) persist(loaded)
    }

    suspend fun add(report: RunReport) = mutex.withLock {
        val updated = (listOf(report) + _runs.value).take(MAX_RUNS)
        _runs.value = updated
        persist(updated)
    }

    suspend fun delete(id: Long) = mutex.withLock {
        val updated = _runs.value.filterNot { it.id == id }
        _runs.value = updated
        persist(updated)
    }

    suspend fun clear() = mutex.withLock {
        _runs.value = emptyList()
        persist(emptyList())
    }

    private suspend fun persist(list: List<RunReport>) = withContext(Dispatchers.IO) {
        runCatching {
            val tmp = File(file.parentFile, file.name + ".tmp")
            tmp.writeText(JSONArray().apply { list.forEach { put(it.toJson()) } }.toString())
            tmp.renameTo(file)
        }
    }

    private fun migrateLegacy(): RunReport? {
        val json = prefs.takeLegacyResults() ?: return null
        return runCatching {
            val results = parseResults(JSONArray(json))
            if (results.isEmpty()) return null
            val ts = results.maxOf { it.timestampMs }
            RunReport(ts, ts, results.sumOf { it.latencyMs }, true, false, results)
        }.getOrNull()
    }

    private fun parseRuns(text: String): List<RunReport> {
        val arr = JSONArray(text)
        return (0 until arr.length()).mapNotNull { i ->
            runCatching {
                val o = arr.getJSONObject(i)
                RunReport(
                    id = o.getLong("id"),
                    startedAt = o.getLong("startedAt"),
                    durationMs = o.getLong("durationMs"),
                    internetAvailable = o.optBoolean("internet", true),
                    cancelled = o.optBoolean("cancelled", false),
                    results = parseResults(o.getJSONArray("results")),
                )
            }.getOrNull()
        }
    }

    private fun parseResults(arr: JSONArray): List<ProbeResult> =
        (0 until arr.length()).mapNotNull { i ->
            runCatching {
                val o = arr.getJSONObject(i)
                ProbeResult(
                    networkId = o.getString("network"),
                    format = AdFormat.valueOf(o.getString("format")),
                    status = ProbeStatus.parse(o.getString("status")),
                    errorCode = o.optStringOrNull("code"),
                    message = o.optStringOrNull("message"),
                    latencyMs = o.optLong("latency"),
                    sdkVersion = o.optStringOrNull("sdk") ?: "unknown",
                    timestampMs = o.optLong("ts", System.currentTimeMillis()),
                )
            }.getOrNull()
        }

    private fun RunReport.toJson() = JSONObject()
        .put("id", id)
        .put("startedAt", startedAt)
        .put("durationMs", durationMs)
        .put("internet", internetAvailable)
        .put("cancelled", cancelled)
        .put("results", JSONArray().apply {
            results.forEach { r ->
                put(JSONObject()
                    .put("network", r.networkId)
                    .put("format", r.format.name)
                    .put("status", r.status.name)
                    .put("code", r.errorCode ?: JSONObject.NULL)
                    .put("message", r.message ?: JSONObject.NULL)
                    .put("latency", r.latencyMs)
                    .put("ts", r.timestampMs)
                    .put("sdk", r.sdkVersion))
            }
        })

    private fun JSONObject.optStringOrNull(key: String): String? =
        if (isNull(key) || !has(key)) null else optString(key, "").ifEmpty { null }

    private companion object {
        const val MAX_RUNS = 30
    }
}
