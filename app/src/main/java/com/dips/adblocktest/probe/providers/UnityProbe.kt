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
import com.unity3d.ads.IUnityAdsInitializationListener
import com.unity3d.ads.IUnityAdsLoadListener
import com.unity3d.ads.UnityAds
import com.unity3d.services.banners.BannerErrorInfo
import com.unity3d.services.banners.BannerView
import com.unity3d.services.banners.UnityBannerSize

/** Unity Ads probe (testMode = true). */
class UnityProbe : BaseAdProbe() {
    override val id = "unity"
    override val name = "Unity Ads"
    override val subtitle = "Unity Monetization"
    override val formats = listOf(AdFormat.BANNER, AdFormat.INTERSTITIAL, AdFormat.REWARDED)

    override val credentials = listOf(
        "Game ID" to AdIds.UNITY_GAME_ID,
        "Banner Placement" to AdIds.UNITY_BANNER,
        "Interstitial Placement" to AdIds.UNITY_INTERSTITIAL,
        "Rewarded Placement" to AdIds.UNITY_REWARDED,
    )

    override val methodology =
        "Initializes Unity Ads with testMode=true, then loads each placement (retrying once " +
            "with Unity's default placement name on INVALID_ARGUMENT). NO_FILL maps to No fill; " +
            "TIMEOUT maps to Blocked (a reachable ad server answers quickly in test mode); " +
            "INITIALIZE_FAILED maps to Init failed."

    override fun sdkVersion(): String = runCatching {
        "unity-ads ${UnityAds.version}"
    }.getOrDefault("unity-ads 4.21.0")

    override suspend fun doInitialize(context: Context): Result<Unit> {
        if (UnityAds.isInitialized) return Result.success(Unit)
        return awaitCallback { complete ->
            UnityAds.initialize(
                context,
                AdIds.UNITY_GAME_ID,
                true,
                object : IUnityAdsInitializationListener {
                    override fun onInitializationComplete() = complete(Result.success(Unit))
                    override fun onInitializationFailed(
                        error: UnityAds.UnityAdsInitializationError?,
                        message: String?,
                    ) = complete(Result.failure(IllegalStateException("$error: $message")))
                },
            )
        }
    }

    override fun mapSdkError(code: String?, message: String?): ProbeStatus? = when (code) {
        "NO_FILL" -> ProbeStatus.NO_FILL
        "TIMEOUT" -> ProbeStatus.BLOCKED
        "INITIALIZE_FAILED" -> ProbeStatus.INIT_FAILED
        "INVALID_ARGUMENT" -> ProbeStatus.ERROR
        else -> null
    }

    override suspend fun doProbe(
        activity: Activity,
        slotHost: BannerSlotHost,
        format: AdFormat,
        internetAvailable: Boolean,
    ): RawOutcome = when (format) {
        AdFormat.BANNER -> loadBanner(activity, slotHost, AdIds.UNITY_BANNER).let {
            if (it is RawOutcome.Failed && it.code != "TIMEOUT" && it.code != "NO_FILL") {
                loadBanner(activity, slotHost, AdIds.UNITY_FALLBACK_BANNER)
            } else it
        }
        AdFormat.INTERSTITIAL -> loadFullscreen(format, AdIds.UNITY_INTERSTITIAL).let {
            if (it is RawOutcome.Failed && it.code == "INVALID_ARGUMENT") {
                loadFullscreen(format, AdIds.UNITY_FALLBACK_INTERSTITIAL)
            } else it
        }
        AdFormat.REWARDED -> loadFullscreen(format, AdIds.UNITY_REWARDED).let {
            if (it is RawOutcome.Failed && it.code == "INVALID_ARGUMENT") {
                loadFullscreen(format, AdIds.UNITY_FALLBACK_REWARDED)
            } else it
        }
    }

    private suspend fun loadFullscreen(format: AdFormat, placementId: String): RawOutcome =
        awaitCallback { complete ->
            UnityAds.load(
                placementId,
                object : IUnityAdsLoadListener {
                    override fun onUnityAdsAdLoaded(pId: String) {
                        complete(
                            RawOutcome.Loaded(
                                note = "${format.label} loaded ($pId).",
                                preview = AdPreview.Fullscreen("Unity ${format.label}") { host ->
                                    UnityAds.show(host, pId)
                                },
                            )
                        )
                    }

                    override fun onUnityAdsFailedToLoad(
                        pId: String,
                        error: UnityAds.UnityAdsLoadError,
                        message: String,
                    ) {
                        complete(RawOutcome.Failed(error.name, message))
                    }
                },
            )
        }

    private suspend fun loadBanner(
        activity: Activity,
        slotHost: BannerSlotHost,
        placementId: String,
    ): RawOutcome = awaitCallback { complete ->
        val bannerView = BannerView(activity, placementId, UnityBannerSize(320, 50))
        bannerView.listener = object : BannerView.IListener {
            override fun onBannerLoaded(banner: BannerView?) {
                complete(
                    RawOutcome.Loaded(
                        note = "Banner loaded ($placementId).",
                        preview = AdPreview.Banner("Unity Banner", bannerView),
                    )
                )
            }

            override fun onBannerShown(banner: BannerView?) {}
            override fun onBannerClick(banner: BannerView?) {}
            override fun onBannerLeftApplication(banner: BannerView?) {}

            override fun onBannerFailedToLoad(banner: BannerView?, errorInfo: BannerErrorInfo?) {
                val code = errorInfo?.errorCode?.name ?: "NO_FILL"
                val msg = errorInfo?.errorMessage ?: "Failed to load Unity banner."
                complete(RawOutcome.Failed(code, msg))
            }
        }
        slotHost.slotFor(id).addView(
            bannerView,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
        bannerView.load()
    }
}
