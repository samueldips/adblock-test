package com.dips.adblocktest.probe

import android.app.Activity
import android.content.Context
import android.os.SystemClock
import com.dips.adblocktest.diag.DebugLog
import com.dips.adblocktest.model.AdFormat
import com.dips.adblocktest.model.ProbeResult
import com.dips.adblocktest.model.ProbeStatus
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

data class ProbeOutcome(
    val result: ProbeResult,
    val preview: AdPreview? = null,
)

/**
 * Contract implemented by each integrated ad-network SDK probe.
 */
interface AdProbe {
    val id: String
    val name: String
    val subtitle: String
    val formats: List<AdFormat>
    val credentials: List<Pair<String, String>>
    val methodology: String

    fun sdkVersion(): String

    suspend fun ensureInitialized(context: Context, timeoutMs: Long): Result<Unit>

    suspend fun probeFormat(
        activity: Activity,
        slotHost: BannerSlotHost,
        format: AdFormat,
        timeoutMs: Long,
        internetAvailable: Boolean,
    ): ProbeOutcome
}

/**
 * Shared coroutine + main-thread plumbing for all 7 SDK probes:
 * - Thread-safe one-time SDK initialization guarded by [initMutex].
 * - Single-shot callback guard so late/duplicate SDK callbacks are ignored.
 * - Per-probe watchdog timeout via [withTimeoutOrNull].
 */
abstract class BaseAdProbe : AdProbe {
    private val initMutex = Mutex()
    @Volatile private var isInitialized = false

    protected abstract suspend fun doInitialize(context: Context): Result<Unit>

    protected abstract suspend fun doProbe(
        activity: Activity,
        slotHost: BannerSlotHost,
        format: AdFormat,
        internetAvailable: Boolean,
    ): RawOutcome

    protected open fun mapSdkError(code: String?, message: String?): ProbeStatus? = null

    protected sealed interface RawOutcome {
        data class Loaded(val note: String = "Test ad loaded.", val preview: AdPreview? = null) : RawOutcome
        data class Failed(val code: String?, val message: String?) : RawOutcome
    }

    override suspend fun ensureInitialized(context: Context, timeoutMs: Long): Result<Unit> =
        initMutex.withLock {
            if (isInitialized) return@withLock Result.success(Unit)
            val start = SystemClock.elapsedRealtime()
            DebugLog.log("[INIT-START] $id")
            val outcome = withTimeoutOrNull(timeoutMs) {
                runCatching { doInitialize(context) }.getOrElse { Result.failure(it) }
            } ?: Result.failure(InitTimeoutException("SDK initialization timed out after ${timeoutMs / 1000}s."))
            val elapsed = SystemClock.elapsedRealtime() - start
            outcome
                .onSuccess {
                    isInitialized = true
                    DebugLog.log("[INIT-OK] $id (${elapsed}ms)")
                }
                .onFailure { err ->
                    DebugLog.log("[INIT-FAIL] $id (${elapsed}ms): ${err.message}")
                }
        }

    override suspend fun probeFormat(
        activity: Activity,
        slotHost: BannerSlotHost,
        format: AdFormat,
        timeoutMs: Long,
        internetAvailable: Boolean,
    ): ProbeOutcome {
        val start = SystemClock.elapsedRealtime()
        val sdk = runCatching { sdkVersion() }.getOrDefault("unknown")
        DebugLog.log("[LOAD-START] $id/${format.name}")

        val raw: RawOutcome? = withTimeoutOrNull(timeoutMs) {
            try {
                withContext(Dispatchers.Main.immediate) {
                    doProbe(activity, slotHost, format, internetAvailable)
                }
            } catch (t: Throwable) {
                DebugLog.error("$id/${format.name}", t)
                RawOutcome.Failed("exception", t.message ?: t.toString())
            }
        }

        val elapsed = SystemClock.elapsedRealtime() - start
        val outcome = when (raw) {
            null -> {
                val status = if (internetAvailable) ProbeStatus.BLOCKED else ProbeStatus.TIMEOUT
                val msg = if (internetAvailable) {
                    "Ad request timed out (${timeoutMs / 1000}s) while internet is reachable — connection blocked."
                } else {
                    "Probe timed out (${timeoutMs / 1000}s) with no internet connection."
                }
                ProbeOutcome(
                    ProbeResult(
                        networkId = id,
                        format = format,
                        status = status,
                        errorCode = "watchdog_timeout",
                        message = withOfflineNote(msg, internetAvailable),
                        latencyMs = elapsed,
                        sdkVersion = sdk,
                    )
                )
            }
            is RawOutcome.Loaded -> ProbeOutcome(
                result = ProbeResult(
                    networkId = id,
                    format = format,
                    status = ProbeStatus.AD_LOADED,
                    errorCode = null,
                    message = raw.note,
                    latencyMs = elapsed,
                    sdkVersion = sdk,
                ),
                preview = raw.preview,
            )
            is RawOutcome.Failed -> {
                val status = FailureClassifier.classifyLoad(
                    code = raw.code,
                    message = raw.message,
                    internetAvailable = internetAvailable,
                    networkSpecific = mapSdkError(raw.code, raw.message),
                )
                ProbeOutcome(
                    ProbeResult(
                        networkId = id,
                        format = format,
                        status = status,
                        errorCode = raw.code,
                        message = withOfflineNote(raw.message, internetAvailable),
                        latencyMs = elapsed,
                        sdkVersion = sdk,
                    )
                )
            }
        }

        DebugLog.log(
            "[LOAD-${outcome.result.status}] $id/${format.name} (${elapsed}ms) code=${outcome.result.errorCode} msg=${outcome.result.message}"
        )
        return outcome
    }

    protected suspend fun <T> awaitCallback(
        onCancel: (() -> Unit)? = null,
        block: (complete: (T) -> Unit) -> Unit,
    ): T = withContext(Dispatchers.Main.immediate) {
        suspendCancellableCoroutine { cont: CancellableContinuation<T> ->
            val done = AtomicBoolean(false)
            if (onCancel != null) {
                cont.invokeOnCancellation { runCatching { onCancel() } }
            }
            try {
                block { value ->
                    if (done.compareAndSet(false, true) && cont.isActive) {
                        cont.resume(value)
                    }
                }
            } catch (t: Throwable) {
                if (done.compareAndSet(false, true) && cont.isActive) {
                    cont.cancel(t)
                }
            }
        }
    }

    private fun withOfflineNote(message: String?, internetAvailable: Boolean): String? {
        if (internetAvailable) return message
        val note = "[Device offline during test; result may reflect missing internet rather than ad blocking.]"
        return if (message.isNullOrBlank()) note else "$message $note"
    }
}

class InitTimeoutException(message: String) : Exception(message)
