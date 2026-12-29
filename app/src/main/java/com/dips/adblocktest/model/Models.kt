package com.dips.adblocktest.model

/** Ad formats probed per network. */
enum class AdFormat(val label: String) {
    BANNER("Banner"),
    INTERSTITIAL("Interstitial"),
    REWARDED("Rewarded");

    val isFullscreen: Boolean get() = this != BANNER
}

/** Classification of a single ad-load probe. */
enum class ProbeStatus(val label: String) {
    /** A test ad was fetched: the blocker let it through. */
    AD_LOADED("Ad loaded"),
    /** Network-layer failure reaching the ad server: ad blocked. */
    BLOCKED("Blocked"),
    /** SDK reached the server but got no ad (inconclusive). */
    NO_FILL("No fill"),
    /** The SDK failed to initialize. */
    INIT_FAILED("Init failed"),
    /** Probe exceeded the watchdog without internet. */
    TIMEOUT("Timed out"),
    /** Any other SDK error. */
    ERROR("Error"),
    /** Probe did not run (disabled by the user or cancelled). */
    SKIPPED("Skipped");

    /** True when the result says something definite about the ad blocker. */
    val isConclusive: Boolean get() = this == AD_LOADED || this == BLOCKED

    companion object {
        /** Accepts legacy names stored by v1.x of the app. */
        fun parse(name: String): ProbeStatus = when (name) {
            "TEST_AD_LOADED" -> AD_LOADED
            "SDK_INIT_FAILED" -> INIT_FAILED
            "NOT_CONFIGURED" -> ERROR
            else -> runCatching { valueOf(name) }.getOrDefault(ERROR)
        }
    }
}

/** Immutable result of one (network, format) probe. */
data class ProbeResult(
    val networkId: String,
    val format: AdFormat,
    val status: ProbeStatus,
    val errorCode: String? = null,
    val message: String? = null,
    val latencyMs: Long = 0,
    val sdkVersion: String = "",
    val timestampMs: Long = System.currentTimeMillis(),
) {
    val key: String get() = key(networkId, format)

    companion object {
        fun key(networkId: String, format: AdFormat) = "$networkId|${format.name}"
    }
}

/** Per-network verdict derived from its format results. */
enum class Verdict(val label: String) {
    BLOCKED("Blocked"),
    PARTIAL("Partially blocked"),
    LEAKING("Ads getting through"),
    NO_FILL("No fill"),
    ERRORS("Errors"),
    DISABLED("Disabled"),
    NOT_TESTED("Not tested");

    companion object {
        fun of(results: List<ProbeResult>?): Verdict {
            if (results.isNullOrEmpty()) return NOT_TESTED
            var loaded = 0; var blocked = 0; var noFill = 0; var skipped = 0; var failed = 0
            for (r in results) when (r.status) {
                ProbeStatus.AD_LOADED -> loaded++
                ProbeStatus.BLOCKED -> blocked++
                ProbeStatus.NO_FILL -> noFill++
                ProbeStatus.SKIPPED -> skipped++
                else -> failed++
            }
            return when {
                skipped == results.size -> DISABLED
                blocked > 0 && loaded == 0 -> BLOCKED
                blocked > 0 && loaded > 0 -> PARTIAL
                loaded > 0 -> LEAKING
                noFill > 0 && failed == 0 -> NO_FILL
                else -> ERRORS
            }
        }
    }
}
