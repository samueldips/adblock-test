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
import com.unity3d.mediation.LevelPlay
import com.unity3d.mediation.LevelPlayAdError
import com.unity3d.mediation.LevelPlayAdInfo
import com.unity3d.mediation.LevelPlayConfiguration
import com.unity3d.mediation.LevelPlayInitError
import com.unity3d.mediation.LevelPlayInitListener
import com.unity3d.mediation.LevelPlayInitRequest
import com.unity3d.mediation.banner.LevelPlayBannerAdView
import com.unity3d.mediation.banner.LevelPlayBannerAdViewListener
import com.unity3d.mediation.interstitial.LevelPlayInterstitialAd
import com.unity3d.mediation.interstitial.LevelPlayInterstitialAdListener
import com.unity3d.mediation.rewarded.LevelPlayReward
import com.unity3d.mediation.rewarded.LevelPlayRewardedAd
import com.unity3d.mediation.rewarded.LevelPlayRewardedAdListener

/** ironSource / Unity LevelPlay probe. */
class IronSourceProbe : BaseAdProbe() {
    override val id = "ironsource"
    override val name = "ironSource"
    override val subtitle = "Unity LevelPlay"
    override val formats = listOf(AdFormat.BANNER, AdFormat.INTERSTITIAL, AdFormat.REWARDED)

    override val credentials = listOf(
        "App Key" to AdIds.IRONSOURCE_APP_KEY,
        "Banner Ad Unit" to AdIds.IRONSOURCE_BANNER,
        "Interstitial Ad Unit" to AdIds.IRONSOURCE_INTERSTITIAL,
        "Rewarded Ad Unit" to AdIds.IRONSOURCE_REWARDED,
    )

    override val methodology =
        "Initializes Unity LevelPlay (ironSource) with the app key, then loads one ad per format. " +
            "Errors 509 / 606 (no ads to show) map to No fill; 520 (no internet) maps to Blocked; " +
            "508 (init failed) maps to Init failed."

    override fun sdkVersion(): String = runCatching {
        "LevelPlay ${LevelPlay.getSdkVersion()}"
    }.getOrDefault("mediationsdk 9.2.0")

    override suspend fun doInitialize(context: Context): Result<Unit> =
        awaitCallback { complete ->
            LevelPlay.init(
                context,
                LevelPlayInitRequest.Builder(AdIds.IRONSOURCE_APP_KEY).build(),
                object : LevelPlayInitListener {
                    override fun onInitSuccess(configuration: LevelPlayConfiguration) {
                        complete(Result.success(Unit))
                    }

                    override fun onInitFailed(error: LevelPlayInitError) {
                        complete(Result.failure(IllegalStateException("${error.errorCode}: ${error.errorMessage}")))
                    }
                },
            )
        }

    override fun mapSdkError(code: String?, message: String?): ProbeStatus? = when (code) {
        "509", "606" -> ProbeStatus.NO_FILL
        "520" -> ProbeStatus.BLOCKED
        "508" -> ProbeStatus.INIT_FAILED
        else -> null
    }

    override suspend fun doProbe(
        activity: Activity,
        slotHost: BannerSlotHost,
        format: AdFormat,
        internetAvailable: Boolean,
    ): RawOutcome = when (format) {
        AdFormat.BANNER -> awaitCallback { complete ->
            val banner = LevelPlayBannerAdView(activity, AdIds.IRONSOURCE_BANNER)
            banner.setBannerListener(object : LevelPlayBannerAdViewListener {
                override fun onAdLoaded(adInfo: LevelPlayAdInfo) {
                    complete(
                        RawOutcome.Loaded(
                            note = "Banner loaded.",
                            preview = AdPreview.Banner("ironSource Banner", banner),
                        )
                    )
                }

                override fun onAdLoadFailed(error: LevelPlayAdError) {
                    complete(RawOutcome.Failed(error.errorCode.toString(), error.errorMessage))
                }
            })
            slotHost.slotFor(id).addView(
                banner,
                ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
            )
            banner.loadAd()
        }

        AdFormat.INTERSTITIAL -> awaitCallback { complete ->
            val ad = LevelPlayInterstitialAd(AdIds.IRONSOURCE_INTERSTITIAL)
            ad.setListener(object : LevelPlayInterstitialAdListener {
                override fun onAdLoaded(adInfo: LevelPlayAdInfo) {
                    complete(
                        RawOutcome.Loaded(
                            note = "Interstitial loaded.",
                            preview = AdPreview.Fullscreen("ironSource Interstitial") { host ->
                                if (ad.isAdReady) ad.showAd(host)
                            },
                        )
                    )
                }

                override fun onAdLoadFailed(error: LevelPlayAdError) {
                    complete(RawOutcome.Failed(error.errorCode.toString(), error.errorMessage))
                }

                override fun onAdDisplayed(adInfo: LevelPlayAdInfo) {}
            })
            ad.loadAd()
        }

        AdFormat.REWARDED -> awaitCallback { complete ->
            val ad = LevelPlayRewardedAd(AdIds.IRONSOURCE_REWARDED)
            ad.setListener(object : LevelPlayRewardedAdListener {
                override fun onAdLoaded(adInfo: LevelPlayAdInfo) {
                    complete(
                        RawOutcome.Loaded(
                            note = "Rewarded ad loaded.",
                            preview = AdPreview.Fullscreen("ironSource Rewarded") { host ->
                                if (ad.isAdReady) ad.showAd(host)
                            },
                        )
                    )
                }

                override fun onAdLoadFailed(error: LevelPlayAdError) {
                    complete(RawOutcome.Failed(error.errorCode.toString(), error.errorMessage))
                }

                override fun onAdDisplayed(adInfo: LevelPlayAdInfo) {}
                override fun onAdRewarded(reward: LevelPlayReward, adInfo: LevelPlayAdInfo) {}
            })
            ad.loadAd()
        }
    }
}
