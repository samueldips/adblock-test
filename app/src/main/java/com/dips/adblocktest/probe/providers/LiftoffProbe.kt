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
import com.vungle.ads.AdConfig
import com.vungle.ads.BannerAdListener
import com.vungle.ads.BaseAd
import com.vungle.ads.BaseAdListener
import com.vungle.ads.InitializationListener
import com.vungle.ads.InterstitialAd
import com.vungle.ads.RewardedAd
import com.vungle.ads.VungleAdSize
import com.vungle.ads.VungleAds
import com.vungle.ads.VungleBannerView
import com.vungle.ads.VungleError
import java.util.Locale

/** Liftoff Monetize (Vungle 7.7.9) probe using modern VungleBannerView + VungleAdSize. */
class LiftoffProbe : BaseAdProbe() {
    override val id = "liftoff"
    override val name = "Liftoff"
    override val subtitle = "Vungle Monetize"
    override val formats = listOf(AdFormat.BANNER, AdFormat.INTERSTITIAL, AdFormat.REWARDED)

    override val credentials = listOf(
        "App ID" to AdIds.LIFTOFF_APP_ID,
        "Banner Placement" to AdIds.LIFTOFF_BANNER,
        "Interstitial Placement" to AdIds.LIFTOFF_INTERSTITIAL,
        "Rewarded Placement" to AdIds.LIFTOFF_REWARDED,
    )

    override val methodology =
        "Initializes VungleAds with the application ID, then loads each placement (all placements " +
            "are in dashboard Test Mode). AD_NO_FILL maps to No fill; API/ASSET/network request " +
            "errors map to Blocked."

    override fun sdkVersion(): String = runCatching {
        "vungle-ads ${VungleAds.getSdkVersion()}"
    }.getOrDefault("vungle-ads 7.7.9")

    override suspend fun doInitialize(context: Context): Result<Unit> {
        if (VungleAds.isInitialized()) return Result.success(Unit)
        return awaitCallback { complete ->
            VungleAds.init(
                context.applicationContext,
                AdIds.LIFTOFF_APP_ID,
                object : InitializationListener {
                    override fun onSuccess() = complete(Result.success(Unit))
                    override fun onError(vungleError: VungleError) {
                        complete(
                            Result.failure(
                                IllegalStateException("${vungleError.code}: ${vungleError.errorMessage}")
                            )
                        )
                    }
                },
            )
        }
    }

    override fun mapSdkError(code: String?, message: String?): ProbeStatus? {
        val m = message.orEmpty().uppercase(Locale.US)
        if ("NO_FILL" in m || code == "AD_NO_FILL" || code == "10001") return ProbeStatus.NO_FILL
        if ("API_REQUEST" in m || "ASSET_REQUEST" in m || "INVALID_ADS_ENDPOINT" in m || "NETWORK" in m) {
            return ProbeStatus.BLOCKED
        }
        return null
    }

    override suspend fun doProbe(
        activity: Activity,
        slotHost: BannerSlotHost,
        format: AdFormat,
        internetAvailable: Boolean,
    ): RawOutcome = when (format) {
        AdFormat.INTERSTITIAL -> awaitCallback { complete ->
            val ad = InterstitialAd(activity, AdIds.LIFTOFF_INTERSTITIAL, AdConfig())
            ad.adListener = fullscreenListener(
                label = "Interstitial loaded.",
                preview = AdPreview.Fullscreen("Liftoff Interstitial") { host ->
                    if (ad.canPlayAd()) ad.play(host)
                },
                complete = complete,
            )
            ad.load(null as String?)
        }

        AdFormat.REWARDED -> awaitCallback { complete ->
            val ad = RewardedAd(activity, AdIds.LIFTOFF_REWARDED, AdConfig())
            ad.adListener = fullscreenListener(
                label = "Rewarded ad loaded.",
                preview = AdPreview.Fullscreen("Liftoff Rewarded") { host ->
                    if (ad.canPlayAd()) ad.play(host)
                },
                complete = complete,
            )
            ad.load(null as String?)
        }

        AdFormat.BANNER -> awaitCallback { complete ->
            val bannerView = VungleBannerView(activity, AdIds.LIFTOFF_BANNER, VungleAdSize.BANNER)
            bannerView.adListener = object : BannerAdListener {
                override fun onAdLoaded(baseAd: BaseAd) {
                    complete(
                        RawOutcome.Loaded(
                            note = "Banner loaded.",
                            preview = AdPreview.Banner("Liftoff Banner", bannerView),
                        )
                    )
                }

                override fun onAdFailedToLoad(baseAd: BaseAd, adError: VungleError) {
                    complete(RawOutcome.Failed(adError.code.toString(), adError.errorMessage))
                }

                override fun onAdStart(baseAd: BaseAd) {}
                override fun onAdImpression(baseAd: BaseAd) {}
                override fun onAdEnd(baseAd: BaseAd) {}
                override fun onAdClicked(baseAd: BaseAd) {}
                override fun onAdLeftApplication(baseAd: BaseAd) {}
                override fun onAdFailedToPlay(baseAd: BaseAd, adError: VungleError) {}
            }
            slotHost.slotFor(id).addView(
                bannerView,
                ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
            )
            bannerView.load(null as String?)
        }
    }

    private fun fullscreenListener(
        label: String,
        preview: AdPreview,
        complete: (RawOutcome) -> Unit,
    ) = object : BaseAdListener {
        override fun onAdLoaded(baseAd: BaseAd) = complete(RawOutcome.Loaded(label, preview))
        override fun onAdFailedToLoad(baseAd: BaseAd, adError: VungleError) {
            complete(RawOutcome.Failed(adError.code.toString(), adError.errorMessage))
        }
        override fun onAdStart(baseAd: BaseAd) {}
        override fun onAdImpression(baseAd: BaseAd) {}
        override fun onAdEnd(baseAd: BaseAd) {}
        override fun onAdClicked(baseAd: BaseAd) {}
        override fun onAdLeftApplication(baseAd: BaseAd) {}
        override fun onAdFailedToPlay(baseAd: BaseAd, adError: VungleError) {}
    }
}
