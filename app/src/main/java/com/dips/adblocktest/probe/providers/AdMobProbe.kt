package com.dips.adblocktest.probe.providers

import android.app.Activity
import android.content.Context
import android.view.ViewGroup
import com.dips.adblocktest.config.AdIds
import com.dips.adblocktest.model.AdFormat
import com.dips.adblocktest.model.ProbeStatus
import com.dips.adblocktest.probe.AdPreview
import com.dips.adblocktest.probe.BannerSlotHost
import com.dips.adblocktest.probe.BaseAdProbe
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Google AdMob probe.
 * Tries the publisher's account units first and falls back once to Google's
 * official demo units on configuration errors (code 0 / 1) so blocking signals
 * remain measurable even while an app is under AdMob review.
 */
class AdMobProbe : BaseAdProbe() {
    override val id = "admob"
    override val name = "AdMob"
    override val subtitle = "Google Mobile Ads"
    override val formats = listOf(AdFormat.BANNER, AdFormat.INTERSTITIAL, AdFormat.REWARDED)

    override val credentials = listOf(
        "App ID" to AdIds.ADMOB_APP_ID,
        "Banner Unit" to AdIds.ADMOB_BANNER,
        "Interstitial Unit" to AdIds.ADMOB_INTERSTITIAL,
        "Rewarded Unit" to AdIds.ADMOB_REWARDED,
        "Demo Fallback Banner" to AdIds.ADMOB_DEMO_BANNER,
        "Demo Fallback Interstitial" to AdIds.ADMOB_DEMO_INTERSTITIAL,
        "Demo Fallback Rewarded" to AdIds.ADMOB_DEMO_REWARDED,
    )

    override val methodology =
        "Initializes Google Mobile Ads SDK, then loads one ad per format. Account ad units are " +
            "probed first; if they return code 0 or 1 (internal/invalid request, e.g. app review), " +
            "the probe retries once with Google's official demo units. Code 2 (NETWORK_ERROR) maps " +
            "to Blocked; code 3 (NO_FILL) maps to No fill."

    override fun sdkVersion(): String = runCatching {
        "play-services-ads ${MobileAds.getVersion()}"
    }.getOrDefault("play-services-ads 25.5.0")

    override suspend fun doInitialize(context: Context): Result<Unit> =
        withContext(Dispatchers.Main.immediate) {
            runCatching {
                MobileAds.initialize(context) {}
            }
        }

    override fun mapSdkError(code: String?, message: String?): ProbeStatus? = when (code) {
        "2" -> ProbeStatus.BLOCKED
        "3" -> ProbeStatus.NO_FILL
        else -> null
    }

    override suspend fun doProbe(
        activity: Activity,
        slotHost: BannerSlotHost,
        format: AdFormat,
        internetAvailable: Boolean,
    ): RawOutcome = when (format) {
        AdFormat.BANNER -> loadBanner(activity, slotHost, AdIds.ADMOB_BANNER, isDemo = false)
            .let { if (it is RawOutcome.Failed && shouldRetryDemo(it.code)) loadBanner(activity, slotHost, AdIds.ADMOB_DEMO_BANNER, isDemo = true) else it }
        AdFormat.INTERSTITIAL -> loadInterstitial(activity, AdIds.ADMOB_INTERSTITIAL, isDemo = false)
            .let { if (it is RawOutcome.Failed && shouldRetryDemo(it.code)) loadInterstitial(activity, AdIds.ADMOB_DEMO_INTERSTITIAL, isDemo = true) else it }
        AdFormat.REWARDED -> loadRewarded(activity, AdIds.ADMOB_REWARDED, isDemo = false)
            .let { if (it is RawOutcome.Failed && shouldRetryDemo(it.code)) loadRewarded(activity, AdIds.ADMOB_DEMO_REWARDED, isDemo = true) else it }
    }

    private fun shouldRetryDemo(code: String?): Boolean = code == "0" || code == "1"

    private suspend fun loadBanner(
        activity: Activity,
        slotHost: BannerSlotHost,
        unitId: String,
        isDemo: Boolean,
    ): RawOutcome = awaitCallback { complete ->
        val adView = AdView(activity).apply {
            setAdSize(AdSize.BANNER)
            adUnitId = unitId
        }
        adView.adListener = object : AdListener() {
            override fun onAdLoaded() {
                complete(
                    RawOutcome.Loaded(
                        note = "${tag(isDemo)} Banner test ad loaded.",
                        preview = AdPreview.Banner("AdMob Banner", adView),
                    )
                )
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                complete(RawOutcome.Failed(error.code.toString(), "${tag(isDemo)} ${error.message}"))
            }
        }
        slotHost.slotFor(id).addView(
            adView,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
        adView.loadAd(AdRequest.Builder().build())
    }

    private suspend fun loadInterstitial(
        activity: Activity,
        unitId: String,
        isDemo: Boolean,
    ): RawOutcome = awaitCallback { complete ->
        InterstitialAd.load(
            activity,
            unitId,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    complete(
                        RawOutcome.Loaded(
                            note = "${tag(isDemo)} Interstitial test ad loaded.",
                            preview = AdPreview.Fullscreen("AdMob Interstitial") { host -> ad.show(host) },
                        )
                    )
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    complete(RawOutcome.Failed(error.code.toString(), "${tag(isDemo)} ${error.message}"))
                }
            },
        )
    }

    private suspend fun loadRewarded(
        activity: Activity,
        unitId: String,
        isDemo: Boolean,
    ): RawOutcome = awaitCallback { complete ->
        RewardedAd.load(
            activity,
            unitId,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    complete(
                        RawOutcome.Loaded(
                            note = "${tag(isDemo)} Rewarded test ad loaded.",
                            preview = AdPreview.Fullscreen("AdMob Rewarded") { host -> ad.show(host) {} },
                        )
                    )
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    complete(RawOutcome.Failed(error.code.toString(), "${tag(isDemo)} ${error.message}"))
                }
            },
        )
    }

    private fun tag(isDemo: Boolean) = if (isDemo) "[Google demo unit]" else "[Account unit]"
}
