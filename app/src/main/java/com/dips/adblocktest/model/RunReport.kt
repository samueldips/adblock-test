package com.dips.adblocktest.model

/** A completed (or cancelled) test run. */
data class RunReport(
    val id: Long,
    val startedAt: Long,
    val durationMs: Long,
    val internetAvailable: Boolean,
    val cancelled: Boolean,
    val results: List<ProbeResult>,
) {
    val byNetwork: Map<String, List<ProbeResult>> by lazy { results.groupBy { it.networkId } }

    val blockedCount: Int get() = results.count { it.status == ProbeStatus.BLOCKED }
    val leakedCount: Int get() = results.count { it.status == ProbeStatus.AD_LOADED }
    val inconclusiveCount: Int
        get() = results.count { !it.status.isConclusive && it.status != ProbeStatus.SKIPPED }

    /**
     * Share of conclusive probes that were blocked, 0..100, or null when
     * no probe was conclusive.
     */
    val protectionScore: Int?
        get() {
            val total = blockedCount + leakedCount
            return if (total == 0) null else (blockedCount * 100f / total).toInt()
        }

    fun verdictFor(networkId: String): Verdict = Verdict.of(byNetwork[networkId])
}

/** Overall rating for a run, used for the hero card. */
enum class Protection(val title: String, val subtitle: String) {
    STRONG("You're protected", "Your ad blocker stopped every test ad."),
    PARTIAL("Partially protected", "Some test ads got through your ad blocker."),
    NONE("Not protected", "Test ads loaded normally. No ad blocking detected."),
    UNKNOWN("Inconclusive", "No probe returned a definite result."),
    NOT_RUN("Ready to test", "Check whether your ad blocker stops in-app ads.");

    companion object {
        fun of(report: RunReport?): Protection {
            val score = report?.protectionScore ?: return if (report == null) NOT_RUN else UNKNOWN
            return when {
                score >= 100 -> STRONG
                score <= 0 -> NONE
                else -> PARTIAL
            }
        }
    }
}
