# Changelog

All notable changes to **Medoly** (`com.ahamviraj.medoly`) are documented in this file.

## [1.1.0] - 2026-12-28

### Added
- **YouTube AFK Auto-Resume**: Automatically detects YouTube's *"Video paused. Continue watching?"* dialog (`MutationObserver` + periodic check in `FingerprintScriptGenerator`) and clicks **Yes** to keep playback uninterrupted.
- **Pre-Added YouTube Search**: Added `SearchEngine.YOUTUBE` as the default search provider (`https://www.youtube.com/results?search_query=...` on tablets, `https://m.youtube.com/results?search_query=...` on phones).
- **One-Click Tab Switcher & Doodle Local Play Toggle**: Replaced separate `[1] [2]` buttons in `MinimalTopBar` with a single one-click tab switcher and a Local Play toggle button.
- **ViMusic-Inspired Local Play**: Added `LocalMediaRepository`, `LocalPlaybackService` (Media3 `ExoPlayer` + `MediaSessionService`), `LocalPlayViewModel`, and `LocalPlayScreen` for on-device music and video playback with background support.
- **Responsive Tablet/Desktop UI & Auto Routing**: Added `TabletSideRail` (with pinned Background Playback Deck), 2-pane split `LocalPlayScreen`, `index.html` UI inspiration prototype, and `DeviceUtils.isTablet` routing (`www.youtube.com` on tablets, `m.youtube.com` on mobile).

## [1.0.0] - 2026-12-23

### Added
- **Medoly Rebrand & Android 8.1+ Support**: Forked from Feather Browser (MIT) with `applicationId = "com.ahamviraj.medoly"`, `minSdk = 27`, and `targetSdk = 36`.
- **Minimal Browser UI**: Added `MinimalTopBar` (address/search bar, refresh/stop, tab switcher) and simplified `BrowserScreen`.
- **Fixed Two-Tab Lifecycle**: Enforced 2 persistent tabs kept alive in memory without reloading on switch, with exclusive single-tab audio playback via `MediaSessionManager` and `MediaPlaybackService`.
- **Persistent Logins**: Added `CookieManager.flush()` on `onPause()` / `onStop()` and defaulted `blockThirdPartyCookies` to `false` for cross-site logins.
