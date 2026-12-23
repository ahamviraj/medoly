# Medoly Browser Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build **Medoly** (`com.ahamviraj.medoly`), a minimal Android 8.1+ (`minSdk = 27`) browser forked from Feather Browser (`aanneion/feather_browser`) with 2 persistent tabs, an address/search bar, a refresh button, shared persistent logins, and uninterrupted background media playback.

**Architecture:** Copy Feather Browser's MIT-licensed Android project into `c:\Users\testt\Desktop\Elora\medoly` (preserving `docs/` intact), rebrand `applicationId` and `app_name` to `com.ahamviraj.medoly` / `Medoly` with `minSdk = 27`, enforce a fixed 2-tab persistent model with shared `CookieManager` persistence, and replace the multi-sheet browser chrome in `BrowserScreen.kt` with a minimal single-row bar (2-tab switcher, address/search bar, refresh/stop button) while keeping `MediaPlaybackService` and `MediaSessionManager` intact.

**Tech Stack:** Kotlin, Jetpack Compose (Material 3), Android `WebView` + `androidx.webkit`, `MediaSessionCompat` + Foreground `Service`, Room, Gradle Kotlin DSL, JUnit 4 + Robolectric.

**Spec:** [2026-12-23-medoly-browser-design.md](file:///c:/Users/testt/Desktop/Elora/medoly/docs/superpowers/specs/2026-12-23-medoly-browser-design.md)

## Global Constraints

- App name: `Medoly` (`@string/app_name`)
- Package / Application ID: `com.ahamviraj.medoly`
- Minimum SDK: `minSdk = 27` (Android 8.1 Oreo, e.g., Oppo A5s)
- Target SDK: Keep Feather Browser's `targetSdk = 36` with `FOREGROUND_SERVICE_MEDIA_PLAYBACK` and `POST_NOTIFICATIONS` runtime prompt on Android 13+
- Only 2 tabs permanently open and active in memory; only one tab may play media at a time
- Shared persistent login session (`CookieManager` + `WebStorage`) across both tabs and app restarts
- Minimal UI: address/search bar, refresh/stop button, and 2-tab switcher only

## Review Focus

- **Both tabs kept alive in memory without reloading on switch:** Switching between Tab 1 and Tab 2 must not destroy or pause the inactive tab's `WebView` state, while `MediaSessionManager` pauses any previous tab's media when a new tab starts playing.
- **Persistent cookies flushed on background/pause:** Logging into `youtube.com` or `dailymotion.com` must survive app backgrounding and process death (`CookieManager.getInstance().flush()`).
- **Address/search bar input normalization:** Entering a bare domain (`youtube.com`), full URL (`https://dailymotion.com`), or search phrase (`lofi beats`) must navigate or search cleanly without crashing or leaving blank tabs.
- **Android 8.1 notification channel & background playback:** `MediaPlaybackService.createNotificationChannel` must run before `startForeground`, and `enableBackgroundPlay` must default to `true`.
- **Two-tab invariant:** App startup and tab operations must always maintain exactly 2 tabs (no 0-tab state, no >2 tab creation).

---

### Task 1: Import Feather Browser Base & Rebrand to Medoly (`minSdk = 27`)

**Files:**
- Create/Copy: Upstream `aanneion/feather_browser` files into `c:\Users\testt\Desktop\Elora\medoly` (preserving `docs/`)
- Modify: `app/build.gradle.kts` (`applicationId = "com.ahamviraj.medoly"`, `minSdk = 27`, `versionName = "1.0.0"`, `versionCode = 1`)
- Modify: `app/src/main/res/values/strings.xml` (`app_name` = `Medoly`)
- Modify: `app/src/main/java/com/example/media/MediaSessionManager.kt` (fallback artist/album `"Medoly"`)
- Test: Existing unit tests via `./gradlew.bat testDebugUnitTest`

**Interfaces:**
- Produces: Buildable Gradle project at `c:\Users\testt\Desktop\Elora\medoly` with `applicationId = "com.ahamviraj.medoly"`, `minSdk = 27`.

- [ ] **Step 1: Copy Feather Browser repository files into workspace (preserving `docs/`)**

Copy all files from the inspected `feather_browser` clone into `c:\Users\testt\Desktop\Elora\medoly` (initializing git in `medoly` if not already initialized).

- [ ] **Step 2: Update `app/build.gradle.kts` and `app/src/main/res/values/strings.xml`**

Set `applicationId = "com.ahamviraj.medoly"`, `minSdk = 27`, `versionCode = 1`, `versionName = "1.0.0"` in `app/build.gradle.kts`, and `app_name` to `Medoly` in `app/src/main/res/values/strings.xml`. Update fallback `"Feather Browser"` strings in `MediaSessionManager.kt` to `"Medoly"`.

- [ ] **Step 3: Verify Gradle build & baseline tests pass**

Run with Android Studio JBR (`JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"`):
`.\gradlew.bat assembleDebug testDebugUnitTest`
Expected: `BUILD SUCCESSFUL` and unit tests pass.

- [ ] **Step 4: Commit**

```bash
git add -A
git commit -m "chore: import Feather Browser base and rebrand to Medoly (minSdk 27)"
```

---

### Task 2: Enforce Fixed Two-Tab Model & Shared Persistent Login Session

**Files:**
- Modify: `app/src/main/java/com/example/browser/BrowserViewModel.kt`
- Modify: `app/src/main/java/com/example/MainActivity.kt`
- Test: `app/src/test/java/com/example/TwoTabAndSessionUnitTest.kt`

**Interfaces:**
- Consumes: `BrowserViewModel`, `BrowserPreferences`, `BrowserRepository`, `CookieManager`.
- Produces:
  - `BrowserViewModel.ensureTwoTabs()` — guarantees `currentTabs` always has 2 tabs (`Tab 1`, `Tab 2`)
  - `BrowserViewModel.selectTabByIndex(index: Int)` — switches between index `0` and `1`
  - `BrowserViewModel.createNewTab(...)` — reuses the inactive tab or active tab instead of exceeding 2 tabs
  - `MainActivity.onPause()` / `onStop()` — flushes `CookieManager.getInstance().flush()` so logins persist.

- [ ] **Step 1: Write the failing unit test in `app/src/test/java/com/example/TwoTabAndSessionUnitTest.kt`**

Test `ensureTwoTabs` / tab-cap invariant (always 2 tabs, `selectTabByIndex(0)` and `selectTabByIndex(1)` switch active tab, `createNewTab` does not exceed 2 tabs) and URL/search normalization (`normalizeInput("youtube.com") == "https://youtube.com"`, `normalizeInput("lofi beats")` returns search URL).

- [ ] **Step 2: Run test to verify it fails**

Run: `.\gradlew.bat testDebugUnitTest --tests "com.example.TwoTabAndSessionUnitTest"`
Expected: FAIL (missing `selectTabByIndex` / 2-tab enforcement).

- [ ] **Step 3: Implement 2-tab enforcement in `BrowserViewModel.kt` and `CookieManager.flush()` in `MainActivity.kt`**

Update `loadTabsForProfile` / `ensureTwoTabs` to seed and maintain exactly 2 tabs in the default profile, cap `createNewTab` at 2 tabs (navigating in the other tab instead of adding a 3rd), add `selectTabByIndex(index: Int)`, and call `CookieManager.getInstance().flush()` in `MainActivity.onPause()` and `onStop()`.

- [ ] **Step 4: Run tests to verify they pass**

Run: `.\gradlew.bat testDebugUnitTest --tests "com.example.TwoTabAndSessionUnitTest" --tests "com.example.MediaPlaybackUnitTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/browser/BrowserViewModel.kt app/src/main/java/com/example/MainActivity.kt app/src/test/java/com/example/TwoTabAndSessionUnitTest.kt
git commit -m "feat: enforce fixed two-tab model and persistent cookie flushing"
```

---

### Task 3: Minimal Browser UI (Address/Search Bar, Refresh/Stop, Two-Tab Switcher)

**Files:**
- Create: `app/src/main/java/com/example/ui/components/MinimalTopBar.kt`
- Modify: `app/src/main/java/com/example/ui/BrowserScreen.kt`
- Modify: `app/src/main/java/com/example/ui/components/WebViewContainer.kt` (verify both tabs stay mounted in the WebView pool without destroying on switch, and `onPause` does not pause media when `enableBackgroundPlay` is true)
- Test: `app/src/test/java/com/example/MinimalTopBarRobolectricTest.kt`

**Interfaces:**
- Consumes: `BrowserViewModel` (`activeTabState`, `currentTabs`, `selectTabByIndex`, `navigateTo`, `reload`, `stopLoading`).
- Produces:
  - `MinimalTopBar(tabs: List<BrowserTabState>, activeTabId: String?, activeTab: BrowserTabState?, onSelectTab: (Int) -> Unit, onNavigate: (String) -> Unit, onReload: () -> Unit, onStop: () -> Unit)`

- [ ] **Step 1: Write the failing Robolectric Compose UI test in `app/src/test/java/com/example/MinimalTopBarRobolectricTest.kt`**

Verify `MinimalTopBar` renders `Tab 1`, `Tab 2`, the address/search input field, and the Refresh/Stop button; clicking `Tab 2` invokes `onSelectTab(1)`; submitting text invokes `onNavigate`; clicking Refresh invokes `onReload`.

- [ ] **Step 2: Run test to verify it fails**

Run: `.\gradlew.bat testDebugUnitTest --tests "com.example.MinimalTopBarRobolectricTest"`
Expected: FAIL (`MinimalTopBar` does not exist).

- [ ] **Step 3: Implement `MinimalTopBar.kt` and simplify `BrowserScreen.kt`**

Create `MinimalTopBar.kt` with a clean Material 3 top bar containing:
1. Two compact tab pills (`1`, `2`) highlighting the active tab (and showing a small playing indicator if that tab is the `activeMediaTabId`).
2. An address/search `BasicTextField` / `OutlinedTextField` showing the active tab's URL (or placeholder `"Search or enter URL"`), submitting on IME Go/Search.
3. A Refresh / Stop `IconButton` based on `activeTab?.isLoading == true`.
Update `BrowserScreen.kt` to render `MinimalTopBar` as the `topBar`, keep both tab `WebViewContainer` instances alive in the viewport (only showing the active one, never destroying the inactive one), and omit unused dialogs/sheets/bottom bars/new-tab weather clutter.

- [ ] **Step 4: Run all unit & Robolectric tests and build debug APK**

Run: `.\gradlew.bat testDebugUnitTest assembleDebug`
Expected: `BUILD SUCCESSFUL`, all unit tests pass, and `app/build/outputs/apk/debug/app-debug.apk` is generated.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/ui/components/MinimalTopBar.kt app/src/main/java/com/example/ui/BrowserScreen.kt app/src/test/java/com/example/MinimalTopBarRobolectricTest.kt
git commit -m "feat: add minimal top bar with 2-tab switcher, address bar, and refresh"
```
