package com.dips.adblocktest.ui

import com.dips.adblocktest.BuildConfig
import com.dips.adblocktest.model.RunReport
import com.dips.adblocktest.net.NetworkEnvironment
import com.dips.adblocktest.probe.ProbeCatalog
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReportExporter {
    fun toPlainText(report: RunReport, env: NetworkEnvironment?): String = buildString {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        appendLine("AdBlock Test v${BuildConfig.VERSION_NAME} — Audit Report")
        appendLine("Run time: ${fmt.format(Date(report.startedAt))} (${report.durationMs} ms)")
        appendLine(
            "Score: ${report.protectionScore?.let { "$it%" } ?: "Inconclusive"} " +
                "(${report.blockedCount} blocked, ${report.leakedCount} ad loaded, ${report.inconclusiveCount} other)"
        )
        if (env != null) {
            appendLine("Network: ${env.transport} · ${env.blockerHint} · Internet=${env.internetReachable}")
        } else {
            appendLine("Internet reachable: ${report.internetAvailable}")
        }
        appendLine()
        for (probe in ProbeCatalog.all) {
            val verdict = report.verdictFor(probe.id)
            appendLine("${probe.name} [${verdict.label}] (${probe.sdkVersion()})")
            for (r in report.byNetwork[probe.id].orEmpty()) {
                val code = r.errorCode?.let { " [$it]" }.orEmpty()
                appendLine("  - ${r.format.label}: ${r.status.label}$code · ${r.latencyMs} ms${r.message?.let { " — $it" }.orEmpty()}")
            }
        }
    }

    fun toJson(report: RunReport, env: NetworkEnvironment?): String {
        val root = JSONObject()
            .put("appVersion", BuildConfig.VERSION_NAME)
            .put("startedAt", report.startedAt)
            .put("durationMs", report.durationMs)
            .put("internetAvailable", report.internetAvailable)
            .put("cancelled", report.cancelled)
            .put("protectionScore", report.protectionScore ?: JSONObject.NULL)
            .put("blockedCount", report.blockedCount)
            .put("leakedCount", report.leakedCount)
        if (env != null) {
            root.put(
                "environment",
                JSONObject()
                    .put("transport", env.transport)
                    .put("vpnActive", env.vpnActive)
                    .put("privateDnsMode", env.privateDnsMode)
                    .put("privateDnsHost", env.privateDnsHost ?: JSONObject.NULL),
            )
        }
        root.put(
            "results",
            JSONArray().apply {
                report.results.forEach { r ->
                    put(
                        JSONObject()
                            .put("network", r.networkId)
                            .put("format", r.format.name)
                            .put("status", r.status.name)
                            .put("errorCode", r.errorCode ?: JSONObject.NULL)
                            .put("message", r.message ?: JSONObject.NULL)
                            .put("latencyMs", r.latencyMs)
                            .put("sdkVersion", r.sdkVersion)
                    )
                }
            },
        )
        return root.toString(2)
    }
}

object ReferenceContent {
    const val DEVELOPER_EMAIL = "bronzefloor66@gmail.com"

    val errorReference: String = """
        AdMob (Google Mobile Ads)
        • 2 (NETWORK_ERROR) → Blocked
        • 3 (NO_FILL) → No fill
        • 0 / 1 (INTERNAL / INVALID_REQUEST) → Retried once with Google's official demo ad unit so ad-blocking can still be measured.

        Unity Ads
        • TIMEOUT → Blocked (test-mode placements respond immediately when reachable)
        • NO_FILL → No fill
        • INITIALIZE_FAILED → Init failed
        • INVALID_ARGUMENT → Retried once with Unity's default placement ID.

        ironSource / Unity LevelPlay
        • 520 (No internet connection) → Blocked
        • 509 / 606 (No ads to show) → No fill
        • 508 (Init failed) → Init failed

        InMobi
        • NETWORK_UNREACHABLE / REQUEST_TIMED_OUT → Blocked
        • NO_FILL → No fill
        • MISSING_REQUIRED_DEPENDENCIES / MONETIZATION_DISABLED → Init failed

        Chartboost
        • INTERNET_UNAVAILABLE / NETWORK_FAILURE → Blocked
        • NO_AD_FOUND → No fill
        • SESSION_NOT_STARTED → Init failed

        Start.io
        • Exposes no granular error codes on load failure; since test ads always fill when reachable, failures with working internet map to Blocked.

        Liftoff Monetize (Vungle)
        • API_REQUEST / ASSET_REQUEST / INVALID_ADS_ENDPOINT / NETWORK errors → Blocked
        • AD_NO_FILL (10001) → No fill
    """.trimIndent()

    val methodology: String = """
        1. PRE-FLIGHT & ENVIRONMENT CHECK
        Before probing, AdBlock Test checks general internet connectivity via https://www.google.com/generate_204 and inspects active network capabilities (VPN tunnel status and Android Private DNS configuration). If the device is offline, failures are flagged as offline rather than misattributed to an ad blocker.

        2. LAZY SDK INITIALIZATION (TEST MODE ONLY)
        No ad SDK runs on app startup. When you start an audit, each enabled network's SDK initializes in test mode (AdMob test/demo units, Unity testMode=true, LevelPlay app key, InMobi account ID, Chartboost test-mode app ID + signature, Start.io setTestAdsEnabled(true), Liftoff test-mode placements).

        3. PARALLEL MULTI-NETWORK PROBING
        By default, all enabled ad networks are probed concurrently in isolated coroutines with dedicated off-screen 320×50 banner slots. A blocked network that drops packets times out in parallel with the others instead of stalling the audit for minutes. You can switch to sequential probing anytime in Settings.

        4. CLASSIFICATION
        • Blocked — DNS sinkhole, firewall/VPN rejection, TLS/connection failure, or watchdog timeout while general internet is reachable.
        • Ad loaded — A real test creative arrived from the ad server (your blocker allowed it through). Tap Preview to inspect the loaded test ad.
        • No fill — The ad server was reached (meaning its domain was NOT blocked), but returned no test inventory for that request.
        • Init failed / Error — SDK initialization or configuration error.

        5. PROTECTION SCORE
        Protection Score = Blocked ÷ (Blocked + Ad loaded). Non-conclusive outcomes (No fill, Skipped, Offline errors) are shown transparently without skewing the score.
    """.trimIndent()

    val privacyPolicy: String = """
        PRIVACY POLICY — AdBlock Test: Ad Blocker Check
        Developer: boofus productions ($DEVELOPER_EMAIL)
        Last updated: December 2026

        WHAT THIS APP DOES
        AdBlock Test checks whether an ad blocker (Private DNS, VPN firewall, hosts file, or network-wide sinkhole like Pi-hole / AdGuard Home) blocks in-app mobile ad networks. When you tap Run Audit, the app initializes up to 7 ad-network SDKs (AdMob, Unity Ads, ironSource LevelPlay, InMobi, Chartboost, Start.io, Liftoff) and attempts to load one TEST ad per enabled format (Banner, Interstitial, Rewarded). Loaded ads are never shown automatically — only if you explicitly tap Preview.

        NETWORK TRAFFIC DURING A TEST
        No ad SDK is initialized until you start a test. During a test run, each enabled ad SDK intentionally contacts its ad servers over the internet — an authentic ad-blocker test is impossible without real SDK requests.

        WHAT DATA AD SDKS MAY TRANSMIT DURING A TEST
        As part of a standard ad request, each enabled SDK may transmit your IP address, device model and Android version, Google Advertising ID (unless disabled in Android Settings → Privacy → Ads), app package name/version, coarse network state, and the test placement IDs. Each network processes that request under its own privacy policy (Google, Unity, ironSource/LevelPlay, InMobi, Chartboost, Start.io, Liftoff).

        WHAT WE COLLECT
        Nothing. The developer operates no backend servers, collects no analytics, requires no account, and receives none of your audit results. Audit history and diagnostic logs are stored strictly in the app's private on-device storage and only leave your device if you explicitly export or share them.

        TEST ADS ONLY
        All placements use test mode or test units. No live production ads are served and the app earns zero ad revenue.

        PERMISSIONS
        • INTERNET & ACCESS_NETWORK_STATE / ACCESS_WIFI_STATE — Required to check connectivity, inspect VPN / Private DNS state, and attempt test-ad requests.
        • AD_ID & AdServices permissions — Declared by the integrated ad SDKs.

        CHILDREN
        This app is a technical utility and is not directed to children under 13.

        CONTACT
        boofus productions — $DEVELOPER_EMAIL
    """.trimIndent()

    fun aboutText(): String = """
        AdBlock Test: Ad Blocker Check
        Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})

        A fast, transparent mobile security utility by boofus productions that tests whether your Private DNS, VPN ad blocker, hosts filter, or router sinkhole blocks real in-app ads across 7 major Android ad SDKs:
        • Google AdMob
        • Unity Ads
        • ironSource (Unity LevelPlay)
        • InMobi
        • Chartboost
        • Start.io
        • Liftoff Monetize (Vungle)

        Every probe uses test mode / test placements — no live ads, no auto-popups, and zero tracking by the developer.

        Developer: boofus productions
        Contact: $DEVELOPER_EMAIL
        Package: ${BuildConfig.APPLICATION_ID}
    """.trimIndent()
}
