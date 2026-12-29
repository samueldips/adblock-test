package com.dips.adblocktest.config

/**
 * Publisher credentials for the 7 integrated ad networks.
 *
 * These are publisher-side identifiers (app IDs / placement IDs), not secrets;
 * every ad SDK requires them client-side to initialize. All placements are
 * TEST placements / test mode — the app never loads live production ads.
 *
 * IMPORTANT: values are carried over 1:1 from the original app. Do not change
 * them without updating the network dashboards.
 */
object AdIds {

    // ---- AdMob (account samueldips@gmail.com) ----
    const val ADMOB_APP_ID = "ca-app-pub-1400886349165197~3492271370"
    const val ADMOB_BANNER = "ca-app-pub-1400886349165197/9267342230"
    const val ADMOB_INTERSTITIAL = "ca-app-pub-1400886349165197/2179189708"
    const val ADMOB_REWARDED = "ca-app-pub-1400886349165197/4083387602"

    // Official Google demo units, used as a safe fallback for probing.
    const val ADMOB_DEMO_BANNER = "ca-app-pub-3940256099942544/9214589741"
    const val ADMOB_DEMO_INTERSTITIAL = "ca-app-pub-3940256099942544/1033173712"
    const val ADMOB_DEMO_REWARDED = "ca-app-pub-3940256099942544/5224354917"

    // ---- Unity Ads (org bronzefloor66) ----
    const val UNITY_GAME_ID = "800386354"
    const val UNITY_BANNER = "BP_Banner_Android"
    const val UNITY_INTERSTITIAL = "BP_Interstitial_Android"
    const val UNITY_REWARDED = "BP_Rewarded_Android"

    // Unity default placement names, used as a fallback on INVALID_ARGUMENT.
    const val UNITY_FALLBACK_BANNER = "banner"
    const val UNITY_FALLBACK_INTERSTITIAL = "interstitial"
    const val UNITY_FALLBACK_REWARDED = "rewardedVideo"

    // ---- ironSource / Unity LevelPlay ----
    const val IRONSOURCE_APP_KEY = "2873a7315"
    const val IRONSOURCE_BANNER = "rwtdi87z1v0khkp5"
    const val IRONSOURCE_INTERSTITIAL = "4uj8roubkxqemlrj"
    const val IRONSOURCE_REWARDED = "1qimeb6pgu9jacoc"

    // ---- InMobi ----
    const val INMOBI_ACCOUNT_ID = "fc11834b495c404f9a22a4c44a21fbe2"
    const val INMOBI_BANNER = 10000828468L
    const val INMOBI_INTERSTITIAL = 10000828469L
    const val INMOBI_REWARDED = 10000828470L

    // ---- Chartboost ----
    const val CHARTBOOST_APP_ID = "6abf12285ddf923e73e5be01"
    const val CHARTBOOST_APP_SIGNATURE = "bd6cf89cfa68ff63fca8947c5b1e5f8e0be4eeac"
    const val CHARTBOOST_LOCATION = "Default"

    // ---- Start.io ----
    const val STARTIO_APP_ID = "209734902"

    // ---- Liftoff (Vungle) ----
    const val LIFTOFF_APP_ID = "6abf1a9206f5c9624d3b9508"
    const val LIFTOFF_INTERSTITIAL = "DEFAULT-2548108"
    const val LIFTOFF_BANNER = "ADBLOCK_TEST_BANNER-0566395"
    const val LIFTOFF_REWARDED = "ADBLOCK_TEST_REWARDED-4495910"

    // Pre-flight connectivity check endpoint (designed for captive-portal checks).
    const val CONNECTIVITY_URL = "https://www.google.com/generate_204"
}
