# AdBlock Test: Ad Blocker Check (v2.0)

Android app that tests whether your ad blocker (Private DNS, VPN firewall, hosts file, or network sinkhole like Pi-hole / AdGuard Home) actually blocks in-app mobile ads by attempting real test-ad loads across **7 major Android ad-network SDKs**.

- **Play title:** AdBlock Test: Ad Blocker Check
- **Package:** `com.dips.adblocktest`
- **Publisher:** `boofus productions`
- **Stack:** Kotlin, Jetpack Compose (Material 3), Coroutines + `StateFlow`, Gradle Version Catalog (`libs.versions.toml`)

## Build & Run in Android Studio

1. Open **Android Studio** (Ladybug / Meerkat or newer, with bundled JDK 17+).
2. Click **Open** and select this repository's root folder.
3. Wait for Gradle Sync to finish (uses the included Gradle 8.13 wrapper — `./gradlew`).
4. Select a connected Android device or emulator (API 24+) and click **Run**.

Command-line builds work out of the box with the included wrapper:

```bash
./gradlew assembleDebug
```

## Integrated Ad Networks & Test Identifiers

All publisher IDs and test placements are configured in [`AdIds.kt`](app/src/main/java/com/dips/adblocktest/config/AdIds.kt) and [`AndroidManifest.xml`](app/src/main/AndroidManifest.xml). Every network runs strictly in test mode / test placements — no live production ads are ever requested.

| Network | Artifact | Formats | Test Mode / Fallback |
|---------|----------|---------|----------------------|
| **AdMob** | `com.google.android.gms:play-services-ads:25.5.0` | Banner, Interstitial, Rewarded | Account units with automatic Google demo unit fallback |
| **Unity Ads** | `com.unity3d.ads:unity-ads:4.21.0` | Banner, Interstitial, Rewarded | `testMode = true` + default placement fallback |
| **ironSource (LevelPlay)** | `com.ironsource.sdk:mediationsdk:9.2.0` | Banner, Interstitial, Rewarded | LevelPlay test ad units |
| **InMobi** | `com.inmobi.monetization:inmobi-ads:10.1.4` | Banner, Interstitial, Rewarded | Account test placements |
| **Chartboost** | `com.chartboost:chartboost-sdk:9.2.1` | Banner, Interstitial, Rewarded | Dashboard Test Mode (`Default` location) |
| **Start.io** | `com.startapp:inapp-sdk:5.3.1` | Banner, Interstitial, Rewarded | `setTestAdsEnabled(true)` (return ads disabled) |
| **Liftoff (Vungle)** | `com.vungle:vungle-ads:7.7.9` | Banner, Interstitial, Rewarded | Dashboard Test Mode placements |

## What Changed in v2.0

- **Parallel Multi-Network Engine:** Probes all 7 networks concurrently in isolated coroutines with dedicated off-screen `320×50` banner slots (`BannerSlotHost`), reducing blocked-network audit times by up to **7×** while eliminating banner view collisions. Sequential mode remains available in Settings.
- **Lazy SDK Startup & Non-Blocking I/O:** No ad SDK initializes at app launch; disk persistence (`HistoryStore`) and diagnostic logging (`DebugLog`) run strictly off the main thread.
- **Jetpack Compose Material 3 UI:** Edge-to-edge dark/light/system themes, adaptive phone (`NavigationBar`) and tablet/landscape (`NavigationRail` + two-pane dashboard) layouts, animated circular protection score gauge, live per-format cell progress, modal network detail sheets, single-network re-testing, and on-demand loaded ad previews.
- **Network Environment Telemetry:** Automatically detects active transport (Wi-Fi / Cellular), active VPN tunnels, and Android Private DNS mode/hostname alongside a `generate_204` pre-flight check.
- **Audit History & Export:** Stores up to 30 past runs (migrating legacy v1 results automatically) with plain-text sharing and JSON export, plus an in-app searchable debug log viewer.

## Project Layout

```text
app/src/main/
├── AndroidManifest.xml
├── java/com/dips/adblocktest/
│   ├── AdBlockTestApp.kt            # Lazy app container
│   ├── config/AdIds.kt              # All 7 ad-network App IDs & placement IDs
│   ├── model/                       # AdFormat, ProbeStatus, ProbeResult, Verdict, RunReport
│   ├── data/                        # Prefs (v1-compatible keys) & HistoryStore
│   ├── net/NetworkInspector.kt      # Connectivity, VPN, and Private DNS detection
│   ├── probe/                       # AuditEngine, AdProbe, BannerSlotHost, FailureClassifier
│   │   └── providers/               # AdMob, Unity, IronSource, InMobi, Chartboost, StartIo, Liftoff
│   ├── play/PlayHelpers.kt          # Play In-App Updates & Play In-App Review
│   ├── diag/                        # Async DebugLog, CrashCatcherProvider, CrashActivity
│   └── ui/                          # Compose theme, AuditViewModel, MainActivity, 4 screens
└── res/
```
