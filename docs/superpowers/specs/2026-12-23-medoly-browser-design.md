# Medoly Browser Design Specification

**Date:** 2026-12-23  
**App Name:** Medoly  
**Package Name:** `com.ahamviraj.medoly`  
**Target Minimum OS:** Android 8.1 (API level 27, e.g., Oppo A5s)  
**Target SDK:** Keep Feather Browser's modern `targetSdk` (with `FOREGROUND_SERVICE_MEDIA_PLAYBACK` and a first-launch `POST_NOTIFICATIONS` prompt on Android 13+, which has no effect on Android 8.1)  
**Upstream Base:** Feather Browser (`aanneion/feather_browser`, MIT License)

---

## 1. Intent & Why

Medoly is a lightweight, minimal Android browser built to keep web media (such as `youtube.com` and `dailymotion.com`) playing uninterrupted in the background—even when the user locks the screen, turns the screen off, or switches to another app—while keeping website logins signed in across sessions.

---

## 2. Goals, Non-Goals, and Anti-Goals

### Goals
- **Android 8.1+ Compatibility:** Support `minSdk = 27` (Android 8.1 Oreo) cleanly, including Android 8.0+ Foreground Service notification channels.
- **Uninterrupted Background Media:** Keep WebView JS/audio/media active when the app is backgrounded, the screen is locked, or the screen is turned off, with `MediaSession` lock-screen and notification media controls.
- **Persistent Logins:** Websites (e.g., YouTube, Dailymotion) remain logged in across app restarts and across both tabs using a shared persistent cookie/storage profile.
- **Minimal UI:** Provide only the essential controls:
  - Address / search bar (URL navigation + search fallback)
  - Refresh button
  - Two-tab switcher (maximum of 2 tabs)
- **Rebranding:** Package `com.ahamviraj.medoly`, app name `Medoly`.

### Non-Goals
- Full-featured browser chrome (no bookmarks manager, history drawer, downloads UI, extensions, or multi-profile container switcher exposed in the UI).
- Supporting Android versions older than 8.1 (API < 27).
- Replacing system Android WebView with GeckoView/Chromium-bundled engines (which would bloat APK size).

### Anti-Goals
- Pausing or throttling WebView media when `onPause()`, `onStop()`, or screen-off events occur.
- Ephemeral/incognito-only sessions that log the user out on app close.
- Cluttered multi-menu browser UI.

---

## 3. Constraints

- **Android 8.1 (API 27) Background Execution Limits:** Background media playback requires a `ForegroundService` (with a valid `NotificationChannel` on API 26+) and a `PARTIAL_WAKE_LOCK` / audio focus handling so the OS does not suspend playback when the screen turns off.
- **WebView Visibility Behavior:** Android `WebView` normally pauses media/timers when its window visibility changes or `onPause()` is called; this must be overridden/guarded while background media mode is active.
- **Upstream API/Compose Compatibility:** `aanneion/feather_browser` may currently configure a `minSdk` higher than or equal to 27 and target a recent `compileSdk`; `minSdk` must be verified/set to `27`, and any API > 27 calls must be guarded with `Build.VERSION.SDK_INT` checks.
- **Shared Login Session:** Feather Browser supports isolated profiles; Medoly must use a single shared persistent default profile (`CookieManager.getInstance().setAcceptCookie(true)`, `setAcceptThirdPartyCookies`, `WebStorage`) so logins persist across tabs and restarts.

---

## 4. Approaches Considered

### Approach 1: Fork & Simplify Feather Browser *(Selected)*
Clone `aanneion/feather_browser`, rebrand to Medoly (`com.ahamviraj.medoly`), set `minSdk = 27`, configure a single shared persistent cookie/storage session, and strip the UI down to the address/search bar, refresh button, and 2-tab switcher.
- **Pros:** Preserves Feather's proven `MediaSession`, lock-screen/notification controls, and YouTube/media background playback hooks; fastest path to a stable app.
- **Cons:** Retains some internal Feather code until pruned.

### Approach 2: Clean Minimal App + Port Feather's Media Engine *(Rejected)*
Create a brand-new Compose project and manually port Feather's WebView wrapper, foreground service, and JS media hooks.
- **Pros:** Zero unused code from day one.
- **Cons:** High risk of missing subtle edge cases for background playback, audio focus, and Android 8.1 notification handling.

---

## 5. Architecture & UI Decisions

- **Top / Main Bar:** Compact single-row bar containing:
  - **2-Tab Switcher:** Toggle/pill showing Tab 1 and Tab 2. Both tabs stay permanently open and active in memory (no close button needed; switching tabs preserves page state without reloading). Only one tab may play media at a time—if media plays in one tab, any active media in the other tab is paused, and `MediaSession` tracks the currently playing tab.
  - **Address / Search Bar:** Accepts URLs (auto-prefixing `https://` when appropriate) or search queries (e.g., DuckDuckGo/Google search URL).
  - **Refresh Button:** Reloads the active tab's WebView (or stops loading while loading).
- **WebView Viewport:** Full remaining screen height below the bar, supporting hardware-accelerated video, fullscreen video if needed, and desktop/mobile site compatibility.
- **Background Playback Service:** Always-ready foreground `MediaSession` service triggered when media plays (or kept active for the active media tab) so locking the screen or switching apps keeps audio/video playing seamlessly.
- **Session Persistence:** Single shared `CookieManager` flushed periodically (`CookieManager.getInstance().flush()`) and on app pause/backgrounding.

---

## 6. Left to the Builder

- Inspect `aanneion/feather_browser` `build.gradle.kts`, `AndroidManifest.xml`, and source files after cloning into `c:\Users\testt\Desktop\Elora\medoly`.
- Verify `minSdk = 27` compatibility across all dependencies and add `SDK_INT` guards if any API 28+ calls exist.
- Configure the minimal 2-tab + address/search + refresh Compose UI and disable/remove unused Feather screens/menus.
- Verify build/compilation (`./gradlew assembleDebug`) and unit tests, and document any manual Android 8.1 device verification steps (background YouTube/Dailymotion playback + login persistence).
