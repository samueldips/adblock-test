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
import com.inmobi.ads.AdMetaInfo
import com.inmobi.ads.InMobiAdRequestStatus
import com.inmobi.ads.InMobiBanner
import com.inmobi.ads.InMobiInterstitial
import com.inmobi.ads.listeners.BannerAdEventListener
import com.inmobi.ads.listeners.InterstitialAdEventListener
import com.inmobi.sdk.InMobiSdk
import com.inmobi.sdk.SdkInitializationListener
import org.json.JSONObject

/** InMobi probe. */
class InMobiProbe : BaseAdProbe() {
    override val id = "inmobi"
    override val name = "InMobi"
    override val subtitle = "InMobi Monetization"
    override val formats = listOf(AdFormat.BANNER, AdFormat.INTERSTITIAL, AdFormat.REWARDED)

    override val credentials = listOf(
        "Account ID" to AdIds.INMOBI_ACCOUNT_ID,
        "Banner Placement" to AdIds.INMOBI_BANNER.toString(),
        "Interstitial Placement" to AdIds.INMOBI_INTERSTITIAL.toString(),
        "Rewarded Placement" to AdIds.INMOBI_REWARDED.toString(),
    )

    override val methodology =
        "Initializes InMobiSdk with the account ID, then loads each placement. " +
            "NETWORK_UNREACHABLE and REQUEST_TIMED_OUT map to Blocked; NO_FILL maps to No fill. " +
            "Rewarded placements are loaded via InMobiInterstitial in InMobi SDK 10.x."

    override fun sdkVersion(): String = runCatching {
        "inmobi-ads ${InMobiSdk.getVersion()}"
    }.getOrDefault("inmobi-ads 10.1.4")

    override suspend fun doInitialize(context: Context): Result<Unit> =
        awaitCallback { complete ->
            InMobiSdk.setLogLevel(InMobiSdk.LogLevel.ERROR)
            InMobiSdk.init(
                context,
                AdIds.INMOBI_ACCOUNT_ID,
                JSONObject(),
                SdkInitializationListener { error ->
                    if (error == null) complete(Result.success(Unit))
                    else complete(Result.failure(IllegalStateException(error.message ?: error.toString())))
                },
            )
        }

    override fun mapSdkError(code: String?, message: String?): ProbeStatus? = when (code) {
        "NETWORK_UNREACHABLE", "REQUEST_TIMED_OUT" -> ProbeStatus.BLOCKED
        "NO_FILL" -> ProbeStatus.NO_FILL
        "MISSING_REQUIRED_DEPENDENCIES", "MONETIZATION_DISABLED" -> ProbeStatus.INIT_FAILED
        else -> null
    }

    override suspend fun doProbe(
        activity: Activity,
        slotHost: BannerSlotHost,
        format: AdFormat,
        internetAvailable: Boolean,
    ): RawOutcome = when (format) {
        AdFormat.BANNER -> awaitCallback { complete ->
            val banner = InMobiBanner(activity, AdIds.INMOBI_BANNER)
            banner.setListener(object : BannerAdEventListener() {
                override fun onAdLoadSucceeded(ad: InMobiBanner, info: AdMetaInfo) {
                    complete(
                        RawOutcome.Loaded(
                            note = "Banner loaded.",
                            preview = AdPreview.Banner("InMobi Banner", banner),
                        )
                    )
                }

                override fun onAdLoadFailed(ad: InMobiBanner, status: InMobiAdRequestStatus) {
                    complete(toFailed(status))
                }

                override fun onAdFetchFailed(ad: InMobiBanner, status: InMobiAdRequestStatus) {
                    complete(toFailed(status))
                }
            })
            slotHost.slotFor(id).addView(
                banner,
                ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
            )
            banner.load()
        }

        AdFormat.INTERSTITIAL -> loadFullscreen(activity, format, AdIds.INMOBI_INTERSTITIAL)
        AdFormat.REWARDED -> loadFullscreen(activity, format, AdIds.INMOBI_REWARDED)
    }

    private suspend fun loadFullscreen(
        activity: Activity,
        format: AdFormat,
        placementId: Long,
    ): RawOutcome = awaitCallback { complete ->
        lateinit var interstitial: InMobiInterstitial
        interstitial = InMobiInterstitial(
            activity,
            placementId,
            object : InterstitialAdEventListener() {
                override fun onAdLoadSucceeded(ad: InMobiInterstitial, info: AdMetaInfo) {
                    complete(
                        RawOutcome.Loaded(
                            note = "${format.label} loaded.",
                            preview = AdPreview.Fullscreen("InMobi ${format.label}") {
                                if (interstitial.isReady) interstitial.show()
                            },
                        )
                    )
                }

                override fun onAdLoadFailed(ad: InMobiInterstitial, status: InMobiAdRequestStatus) {
                    complete(toFailed(status))
                }

                override fun onAdFetchFailed(ad: InMobiInterstitial, status: InMobiAdRequestStatus) {
                    complete(toFailed(status))
                }
            },
        )
        interstitial.load()
    }

    private fun toFailed(status: InMobiAdRequestStatus): RawOutcome.Failed {
        val code = status.statusCode.name
        return RawOutcome.Failed(code, status.message ?: code)
    }
}
