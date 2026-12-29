package com.dips.adblocktest.probe.providers

import android.app.Activity
import android.content.Context
import android.view.ViewGroup
import com.chartboost.sdk.Chartboost
import com.chartboost.sdk.ads.Banner
import com.chartboost.sdk.ads.Interstitial
import com.chartboost.sdk.ads.Rewarded
import com.chartboost.sdk.callbacks.BannerCallback
import com.chartboost.sdk.callbacks.InterstitialCallback
import com.chartboost.sdk.callbacks.RewardedCallback
import com.chartboost.sdk.events.CacheError
import com.chartboost.sdk.events.CacheEvent
import com.chartboost.sdk.events.ClickError
import com.chartboost.sdk.events.ClickEvent
import com.chartboost.sdk.events.DismissEvent
import com.chartboost.sdk.events.ImpressionEvent
import com.chartboost.sdk.events.RewardEvent
import com.chartboost.sdk.events.ShowError
import com.chartboost.sdk.events.ShowEvent
import com.dips.adblocktest.config.AdIds
import com.dips.adblocktest.model.AdFormat
import com.dips.adblocktest.model.ProbeStatus
import com.dips.adblocktest.probe.AdPreview
import com.dips.adblocktest.probe.BannerSlotHost
import com.dips.adblocktest.probe.BaseAdProbe

/** Chartboost probe. */
class ChartboostProbe : BaseAdProbe() {
    override val id = "chartboost"
    override val name = "Chartboost"
    override val subtitle = "Chartboost Monetization"
    override val formats = listOf(AdFormat.BANNER, AdFormat.INTERSTITIAL, AdFormat.REWARDED)

    override val credentials = listOf(
        "App ID" to AdIds.CHARTBOOST_APP_ID,
        "App Signature" to AdIds.CHARTBOOST_APP_SIGNATURE,
        "Location" to AdIds.CHARTBOOST_LOCATION,
    )

    override val methodology =
        "Starts Chartboost with the app ID + signature, then caches one ad per format on the " +
            "\"Default\" location (dashboard Test Mode enabled). INTERNET_UNAVAILABLE and " +
            "NETWORK_FAILURE map to Blocked; NO_AD_FOUND maps to No fill; SESSION_NOT_STARTED maps " +
            "to Init failed."

    override fun sdkVersion(): String = runCatching {
        "chartboost-sdk ${Chartboost.getSDKVersion()}"
    }.getOrDefault("chartboost-sdk 9.2.1")

    override suspend fun doInitialize(context: Context): Result<Unit> {
        if (Chartboost.isSdkStarted()) return Result.success(Unit)
        return awaitCallback { complete ->
            Chartboost.startWithAppId(
                context.applicationContext,
                AdIds.CHARTBOOST_APP_ID,
                AdIds.CHARTBOOST_APP_SIGNATURE,
            ) { startError ->
                if (startError == null) complete(Result.success(Unit))
                else complete(Result.failure(IllegalStateException(startError.toString())))
            }
        }
    }

    override fun mapSdkError(code: String?, message: String?): ProbeStatus? = when (code) {
        "INTERNET_UNAVAILABLE", "NETWORK_FAILURE" -> ProbeStatus.BLOCKED
        "NO_AD_FOUND" -> ProbeStatus.NO_FILL
        "SESSION_NOT_STARTED" -> ProbeStatus.INIT_FAILED
        else -> null
    }

    override suspend fun doProbe(
        activity: Activity,
        slotHost: BannerSlotHost,
        format: AdFormat,
        internetAvailable: Boolean,
    ): RawOutcome = when (format) {
        AdFormat.INTERSTITIAL -> awaitCallback { complete ->
            lateinit var ad: Interstitial
            ad = Interstitial(
                location = AdIds.CHARTBOOST_LOCATION,
                callback = object : InterstitialCallback {
                    override fun onAdLoaded(event: CacheEvent, error: CacheError?) {
                        complete(
                            cacheOutcome(
                                error = error,
                                label = "Interstitial cached.",
                                preview = AdPreview.Fullscreen("Chartboost Interstitial") {
                                    if (ad.isCached()) ad.show()
                                },
                            )
                        )
                    }

                    override fun onAdRequestedToShow(event: ShowEvent) {}
                    override fun onAdShown(event: ShowEvent, error: ShowError?) {}
                    override fun onAdClicked(event: ClickEvent, error: ClickError?) {}
                    override fun onImpressionRecorded(event: ImpressionEvent) {}
                    override fun onAdDismiss(event: DismissEvent) {}
                },
            )
            ad.cache()
        }

        AdFormat.REWARDED -> awaitCallback { complete ->
            lateinit var ad: Rewarded
            ad = Rewarded(
                location = AdIds.CHARTBOOST_LOCATION,
                callback = object : RewardedCallback {
                    override fun onAdLoaded(event: CacheEvent, error: CacheError?) {
                        complete(
                            cacheOutcome(
                                error = error,
                                label = "Rewarded ad cached.",
                                preview = AdPreview.Fullscreen("Chartboost Rewarded") {
                                    if (ad.isCached()) ad.show()
                                },
                            )
                        )
                    }

                    override fun onRewardEarned(event: RewardEvent) {}
                    override fun onAdRequestedToShow(event: ShowEvent) {}
                    override fun onAdShown(event: ShowEvent, error: ShowError?) {}
                    override fun onAdClicked(event: ClickEvent, error: ClickError?) {}
                    override fun onImpressionRecorded(event: ImpressionEvent) {}
                    override fun onAdDismiss(event: DismissEvent) {}
                },
            )
            ad.cache()
        }

        AdFormat.BANNER -> awaitCallback { complete ->
            lateinit var banner: Banner
            banner = Banner(
                context = activity,
                location = AdIds.CHARTBOOST_LOCATION,
                size = Banner.BannerSize.STANDARD,
                callback = object : BannerCallback {
                    override fun onAdLoaded(event: CacheEvent, error: CacheError?) {
                        if (error == null) runCatching { banner.show() }
                        complete(
                            cacheOutcome(
                                error = error,
                                label = "Banner cached.",
                                preview = AdPreview.Banner("Chartboost Banner", banner),
                            )
                        )
                    }

                    override fun onAdRequestedToShow(event: ShowEvent) {}
                    override fun onAdShown(event: ShowEvent, error: ShowError?) {}
                    override fun onAdClicked(event: ClickEvent, error: ClickError?) {}
                    override fun onImpressionRecorded(event: ImpressionEvent) {}
                },
            )
            slotHost.slotFor(id).addView(
                banner,
                ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
            )
            banner.cache()
        }
    }

    private fun cacheOutcome(error: CacheError?, label: String, preview: AdPreview): RawOutcome {
        if (error == null) return RawOutcome.Loaded(label, preview)
        val code = error.code.name
        val msg = error.exception?.toString() ?: code
        return RawOutcome.Failed(code, msg)
    }
}
