<div align="center">

# Medoly

**A minimal Android 8.1+ media browser & local player built for uninterrupted background playback, persistent logins, and responsive phone + tablet layouts.**

[![Releases](https://img.shields.io/badge/Releases-v1.0_%26_v1.1-2563EB?style=for-the-badge&logo=github)](https://github.com/ahamviraj/medoly/releases)
[![Build Status](https://img.shields.io/github/actions/workflow/status/ahamviraj/medoly/release.yml?branch=main&style=for-the-badge&logo=githubactions&logoColor=white)](https://github.com/ahamviraj/medoly/actions)
[![Platform](https://img.shields.io/badge/Android-8.1%2B_(API_27%2B)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://www.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack_Compose_M3-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![License](https://img.shields.io/badge/License-MIT-F59E0B?style=for-the-badge)](LICENSE)

</div>

---

## Overview

**Medoly** (`com.ahamviraj.medoly`) is a focused, lightweight Android browser and on-device media player designed for **Android 8.1+ (API 27+)** devices (including low-RAM devices like the Oppo A5s) as well as **tablets and desktops**.

Instead of a cluttered multi-menu browser, Medoly strips the interface down to what matters for listening and watching:
- **Uninterrupted background playback** when locking the screen, turning the screen off, or switching apps (`ForegroundService` + `MediaSessionCompat`).
- **Persistent website logins** across restarts and between tabs (`CookieManager` flushing + third-party cookies enabled by default).
- **Two permanent tabs** kept alive in memory with a **one-click tab switcher**—only one tab plays audio at a time, without reloading pages on switch.
- **YouTube AFK auto-resume** that automatically clicks **Yes** on *"Video paused. Continue watching?"* prompts.
- **ViMusic-inspired Local Play** using **Media3 ExoPlayer** to play on-device music and videos in the background.

---

## Key Features

| Feature | Details |
| :--- | :--- |
| **Background Web Media** | Keeps YouTube, Dailymotion, and other web audio/video playing when the screen is locked or off, with lock-screen and notification media controls (`MediaPlaybackService`). |
| **YouTube AFK Auto-Click** | `MutationObserver` + periodic DOM check in `FingerprintScriptGenerator` detects YouTube's *"Video paused. Continue watching?"* dialog and clicks **Yes** automatically. |
| **Persistent Logins** | `CookieManager` flushes on `onPause()` / `onStop()` and `blockThirdPartyCookies` defaults to `false` so Google/YouTube and Dailymotion sessions stay signed in. |
| **One-Click 2-Tab Switcher** | Both Tab 1 and Tab 2 stay mounted in memory (`WebViewContainer`). Switching tabs never reloads the page, and `MediaSessionManager` prevents two tabs from playing audio simultaneously. |
| **Pre-Added YouTube Search** | Default search routes queries directly to YouTube (`results?search_query=...`) while direct URLs navigate normally. |
| **Auto Tablet vs. Mobile Routing** | `DeviceUtils.isTablet` (`smallestScreenWidthDp >= 600`) opens `www.youtube.com` on tablets/desktops and `m.youtube.com` on phones. |
| **Local Play (ViMusic UI)** | Scans on-device Music & Videos via `MediaStore` (`LocalMediaRepository`) and plays them via Media3 `ExoPlayer` (`LocalPlaybackService`) with a dark Obsidian/Aurora UI and automatic web-audio handoff. |
| **Responsive Tablet/Desktop UI** | Wide screens (`>= 600dp` smallest width or `>= 720dp` width) display `TabletSideRail` with Tab 1, Tab 2, Local Play, a pinned Background Playback Deck, and a 2-pane split Local Play view. |

---

## Releases

- **[v1.0](https://github.com/ahamviraj/medoly/releases/tag/v1.0)** — Minimal 2-tab browser with persistent background media playback, persistent logins, and exclusive single-tab audio (without Local Play).
- **[v1.1](https://github.com/ahamviraj/medoly/releases/tag/v1.1)** — Adds ViMusic-inspired Local Play (music & videos), YouTube AFK auto-resume, pre-added YouTube search, one-click tab switcher, and responsive Tablet/Desktop SideRail + split view.

---

## Architecture & Tech Stack

- **Package / Application ID:** `com.ahamviraj.medoly`
- **Minimum SDK:** `27` (Android 8.1 Oreo) • **Target SDK:** `36`
- **UI:** Kotlin, Jetpack Compose (Material 3), `MinimalTopBar`, `TabletSideRail`, `LocalPlayScreen`
- **Web Engine:** Android `WebView` + `androidx.webkit` (`PersistentWebView` + `MediaSessionManager` + `MediaPlaybackService`)
- **Local Media:** AndroidX Media3 (`media3-exoplayer`, `media3-session`, `media3-ui`) + `MediaStore`
- **Persistence:** Room (`BrowserTab`, `BrowserProfile`) + `SharedPreferences` (`BrowserPreferences`) + `CookieManager`
- **Tablet/Desktop UI Prototype:** [index.html](index.html)

---

## Building from Source

### Prerequisites
- JDK 17+ (or Android Studio JBR)
- Android SDK Platform 36

### Build & Test Locally
```powershell
# Run Medoly unit & Robolectric tests
.\gradlew.bat testDebugUnitTest --tests "com.example.MinimalTopBarRobolectricTest" --tests "com.example.TwoTabAndSessionUnitTest" --tests "com.example.MediaPlaybackUnitTest" --tests "com.example.ExampleRobolectricTest"

# Build debug APK
.\gradlew.bat assembleDebug
```

### Signed Release Builds
Create a git-ignored `keystore.properties` in the project root (or set `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` environment variables):
```properties
storeFile=medoly-release.jks
storePassword=your_store_password
keyAlias=medoly
keyPassword=your_key_password
```
Then run:
```powershell
.\gradlew.bat assembleRelease
```

---

## Credits & License

- Built on top of [Feather Browser](https://github.com/aanneion/feather_browser) (MIT License) for its lightweight WebView + `MediaSession` background playback foundation.
- Local Play UI and Media3 player architecture inspired by **ViMusic**.
- Licensed under the [MIT License](LICENSE).
