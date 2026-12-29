package com.dips.adblocktest

import com.dips.adblocktest.config.AdIds
import com.dips.adblocktest.model.AdFormat
import com.dips.adblocktest.model.ProbeResult
import com.dips.adblocktest.model.ProbeStatus
import com.dips.adblocktest.model.Protection
import com.dips.adblocktest.model.RunReport
import com.dips.adblocktest.model.Verdict
import com.dips.adblocktest.probe.FailureClassifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AdBlockTestUnitTest {

    @Test
    fun preservedProviderIdsMatchOriginalConfig() {
        // AdMob
        assertEquals("ca-app-pub-1400886349165197~3492271370", AdIds.ADMOB_APP_ID)
        assertEquals("ca-app-pub-1400886349165197/9267342230", AdIds.ADMOB_BANNER)
        assertEquals("ca-app-pub-1400886349165197/2179189708", AdIds.ADMOB_INTERSTITIAL)
        assertEquals("ca-app-pub-1400886349165197/4083387602", AdIds.ADMOB_REWARDED)
        assertEquals("ca-app-pub-3940256099942544/9214589741", AdIds.ADMOB_DEMO_BANNER)
        assertEquals("ca-app-pub-3940256099942544/1033173712", AdIds.ADMOB_DEMO_INTERSTITIAL)
        assertEquals("ca-app-pub-3940256099942544/5224354917", AdIds.ADMOB_DEMO_REWARDED)

        // Unity Ads
        assertEquals("800386354", AdIds.UNITY_GAME_ID)
        assertEquals("BP_Banner_Android", AdIds.UNITY_BANNER)
        assertEquals("BP_Interstitial_Android", AdIds.UNITY_INTERSTITIAL)
        assertEquals("BP_Rewarded_Android", AdIds.UNITY_REWARDED)

        // ironSource / Unity LevelPlay
        assertEquals("2873a7315", AdIds.IRONSOURCE_APP_KEY)
        assertEquals("rwtdi87z1v0khkp5", AdIds.IRONSOURCE_BANNER)
        assertEquals("4uj8roubkxqemlrj", AdIds.IRONSOURCE_INTERSTITIAL)
        assertEquals("1qimeb6pgu9jacoc", AdIds.IRONSOURCE_REWARDED)

        // InMobi
        assertEquals("fc11834b495c404f9a22a4c44a21fbe2", AdIds.INMOBI_ACCOUNT_ID)
        assertEquals(10000828468L, AdIds.INMOBI_BANNER)
        assertEquals(10000828469L, AdIds.INMOBI_INTERSTITIAL)
        assertEquals(10000828470L, AdIds.INMOBI_REWARDED)

        // Chartboost
        assertEquals("6abf12285ddf923e73e5be01", AdIds.CHARTBOOST_APP_ID)
        assertEquals("bd6cf89cfa68ff63fca8947c5b1e5f8e0be4eeac", AdIds.CHARTBOOST_APP_SIGNATURE)
        assertEquals("Default", AdIds.CHARTBOOST_LOCATION)

        // Start.io
        assertEquals("209734902", AdIds.STARTIO_APP_ID)

        // Liftoff (Vungle)
        assertEquals("6abf1a9206f5c9624d3b9508", AdIds.LIFTOFF_APP_ID)
        assertEquals("DEFAULT-2548108", AdIds.LIFTOFF_INTERSTITIAL)
        assertEquals("ADBLOCK_TEST_BANNER-0566395", AdIds.LIFTOFF_BANNER)
        assertEquals("ADBLOCK_TEST_REWARDED-4495910", AdIds.LIFTOFF_REWARDED)
    }

    @Test
    fun legacyStatusNamesMigrateCleanly() {
        assertEquals(ProbeStatus.AD_LOADED, ProbeStatus.parse("TEST_AD_LOADED"))
        assertEquals(ProbeStatus.INIT_FAILED, ProbeStatus.parse("SDK_INIT_FAILED"))
        assertEquals(ProbeStatus.BLOCKED, ProbeStatus.parse("BLOCKED"))
    }

    @Test
    fun classifierDistinguishesOnlineBlockedFromOfflineError() {
        assertEquals(
            ProbeStatus.BLOCKED,
            FailureClassifier.classifyLoad("err", "Unable to resolve host googleads.g.doubleclick.net", internetAvailable = true),
        )
        assertEquals(
            ProbeStatus.ERROR,
            FailureClassifier.classifyLoad("err", "Unable to resolve host googleads.g.doubleclick.net", internetAvailable = false),
        )
        assertEquals(
            ProbeStatus.NO_FILL,
            FailureClassifier.classifyLoad("204", "Ad no fill", internetAvailable = true),
        )
    }

    @Test
    fun reportComputesScoreAndVerdicts() {
        val results = listOf(
            ProbeResult("admob", AdFormat.BANNER, ProbeStatus.BLOCKED),
            ProbeResult("admob", AdFormat.INTERSTITIAL, ProbeStatus.BLOCKED),
            ProbeResult("unity", AdFormat.BANNER, ProbeStatus.AD_LOADED),
            ProbeResult("inmobi", AdFormat.BANNER, ProbeStatus.NO_FILL),
        )
        val report = RunReport(
            id = 1L,
            startedAt = 1_000L,
            durationMs = 2_500L,
            internetAvailable = true,
            cancelled = false,
            results = results,
        )
        assertEquals(2, report.blockedCount)
        assertEquals(1, report.leakedCount)
        assertEquals(1, report.inconclusiveCount)
        assertEquals(66, report.protectionScore)
        assertEquals(Protection.PARTIAL, Protection.of(report))
        assertEquals(Verdict.BLOCKED, report.verdictFor("admob"))
        assertEquals(Verdict.LEAKING, report.verdictFor("unity"))
        assertEquals(Verdict.NO_FILL, report.verdictFor("inmobi"))

        val noFillOnly = report.copy(results = listOf(ProbeResult("inmobi", AdFormat.BANNER, ProbeStatus.NO_FILL)))
        assertNull(noFillOnly.protectionScore)
        assertEquals(Protection.UNKNOWN, Protection.of(noFillOnly))
    }
}
