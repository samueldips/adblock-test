package com.dips.adblocktest.probe.providers

import android.app.Activity
import android.content.Context
import android.view.View
import android.view.ViewGroup
import com.dips.adblocktest.config.AdIds
import com.dips.adblocktest.model.AdFormat
import com.dips.adblocktest.model.ProbeStatus
import com.dips.adblocktest.probe.AdPreview
import com.dips.adblocktest.probe.BannerSlotHost
import com.dips.adblocktest.probe.BaseAdProbe
import com.startapp.sdk.ads.banner.Banner
import com.startapp.sdk.ads.banner.BannerListener
import com.startapp.sdk.adsbase.Ad
import com.startapp.sdk.adsbase.StartAppAd
import com.startapp.sdk.adsbase.StartAppSDK
import com.startapp.sdk.adsbase.adlisteners.AdEventListener
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Start.io probe (`setTestAdsEnabled(true)`, return ads disabled). */
class StartIoProbe : BaseAdProbe() {
    override val id = "startio"
    override val name = "Start.io"
    override val subtitle = "StartApp In-App SDK"
    override val formats = listOf(AdFormat.BANNER, AdFormat.INTERSTITIAL, AdFormat.REWARDED)

    override val credentials = listOf(
        "App ID" to AdIds.STARTIO_APP_ID,
        "Mode" to "Test Ads Enabled (Return Ads Off)",
    )

    override val methodology =
        "Initializes StartAppSDK with the app ID, disables auto-return ads, and enables SDK test " +
            "ads (setTestAdsEnabled(true)). Start.io exposes no granular failure codes; because " +
            "test ads always fill when Start.io's servers are reachable, a load failure while " +
            "internet is available maps to Blocked."

    override fun sdkVersion(): String = runCatching {
        "inapp-sdk ${StartAppSDK.getVersion()}"
    }.getOrDefault("inapp-sdk 5.3.1")

    override suspend fun doInitialize(context: Context): Result<Unit> =
        withContext(Dispatchers.Main.immediate) {
            runCatching {
                StartAppSDK.initParams(context.applicationContext, AdIds.STARTIO_APP_ID)
                    .setReturnAdsEnabled(false)
                    .init()
                StartAppSDK.setTestAdsEnabled(true)
            }
        }

    override fun mapSdkError(code: String?, message: String?): ProbeStatus = ProbeStatus.BLOCKED

    override suspend fun doProbe(
        activity: Activity,
        slotHost: BannerSlotHost,
        format: AdFormat,
        internetAvailable: Boolean,
    ): RawOutcome = when (format) {
        AdFormat.INTERSTITIAL -> loadFullscreen(activity, format, StartAppAd.AdMode.FULLPAGE)
        AdFormat.REWARDED -> loadFullscreen(activity, format, StartAppAd.AdMode.REWARDED_VIDEO)
        AdFormat.BANNER -> awaitCallback { complete ->
            lateinit var banner: Banner
            banner = Banner(
                activity,
                object : BannerListener {
                    override fun onReceiveAd(view: View?) {
                        complete(
                            RawOutcome.Loaded(
                                note = "Banner test ad loaded.",
                                preview = AdPreview.Banner("Start.io Banner", banner),
                            )
                        )
                    }

                    override fun onFailedToReceiveAd(view: View?) {
                        complete(
                            RawOutcome.Failed(
                                "no-error-code",
                                "Start.io test ad failed to load (no error code exposed by SDK; classified as blocked when internet is reachable).",
                            )
                        )
                    }

                    override fun onImpression(view: View?) {}
                    override fun onClick(view: View?) {}
                },
            )
            slotHost.slotFor(id).addView(
                banner,
                ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
            )
        }
    }

    private suspend fun loadFullscreen(
        activity: Activity,
        format: AdFormat,
        mode: StartAppAd.AdMode,
    ): RawOutcome = awaitCallback { complete ->
        val ad = StartAppAd(activity)
        ad.loadAd(
            mode,
            object : AdEventListener {
                override fun onReceiveAd(adObj: Ad) {
                    complete(
                        RawOutcome.Loaded(
                            note = "${format.label} test ad loaded.",
                            preview = AdPreview.Fullscreen("Start.io ${format.label}") { ad.showAd() },
                        )
                    )
                }

                override fun onFailedToReceiveAd(adObj: Ad?) {
                    complete(
                        RawOutcome.Failed(
                            "no-error-code",
                            adObj?.errorMessage
                                ?: "Start.io test ad failed to load (classified as blocked when internet is reachable).",
                        )
                    )
                }
            },
        )
    }
}
