package com.example

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.browser.BrowserViewModel
import com.example.browser.UrlUtils
import com.example.browser.WebViewAction
import com.example.data.AppDatabase
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TwoTabAndSessionUnitTest {

    private lateinit var application: Application
    private lateinit var viewModel: BrowserViewModel

    private fun awaitCondition(timeoutMs: Long = 5000, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (!condition() && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(25)
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Before
    fun setUp() {
        application = ApplicationProvider.getApplicationContext()
        val db = AppDatabase.getDatabase(application)
        runBlocking(Dispatchers.IO) {
            db.clearAllTables()
        }
        viewModel = BrowserViewModel(application)
        awaitCondition { viewModel.currentTabs.value.size == 2 }
    }

    @Test
    fun startupAndEnsureTwoTabs_maintainsExactlyTwoTabs() {
        viewModel.ensureTwoTabs()
        awaitCondition { viewModel.currentTabs.value.size == 2 }

        assertEquals(2, viewModel.currentTabs.value.size)
        assertEquals(false, viewModel.isPrivateMode.value)
        assertTrue(viewModel.currentTabs.value.none { it.isPrivate })
    }

    @Test
    fun selectTabByIndex_switchesActiveTabBetweenTab1AndTab2() {
        val tabs = viewModel.currentTabs.value
        assertEquals(2, tabs.size)
        val tab1Id = tabs[0].id
        val tab2Id = tabs[1].id
        assertNotEquals(tab1Id, tab2Id)

        viewModel.selectTabByIndex(0)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(tab1Id, viewModel.activeTabState.value?.id)

        viewModel.selectTabByIndex(1)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(tab2Id, viewModel.activeTabState.value?.id)

        // Out-of-range indices clamp safely to 0..1
        viewModel.selectTabByIndex(99)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(tab2Id, viewModel.activeTabState.value?.id)

        viewModel.selectTabByIndex(-5)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(tab1Id, viewModel.activeTabState.value?.id)
    }

    @Test
    fun createNewTab_reusesInactiveTabWithoutExceedingTwoTabs() {
        val tabsBefore = viewModel.currentTabs.value
        assertEquals(2, tabsBefore.size)
        viewModel.selectTabByIndex(0)
        shadowOf(Looper.getMainLooper()).idle()

        viewModel.createNewTab(url = "https://youtube.com")
        awaitCondition {
            viewModel.activeTabState.value?.url == "https://youtube.com"
        }

        assertEquals(2, viewModel.currentTabs.value.size)
        assertEquals("https://youtube.com", viewModel.activeTabState.value?.url)
        assertEquals(tabsBefore[1].id, viewModel.activeTabState.value?.id)
    }

    @Test
    fun closeTab_preservesTwoTabInvariantAndResetsTabUrl() {
        val tabsBefore = viewModel.currentTabs.value
        assertEquals(2, tabsBefore.size)
        val tab1Id = tabsBefore[0].id

        viewModel.selectTabByIndex(0)
        viewModel.navigateTo("https://youtube.com")
        awaitCondition {
            viewModel.currentTabs.value.firstOrNull { it.id == tab1Id }?.url == "https://youtube.com"
        }

        viewModel.closeTab(tab1Id)
        awaitCondition {
            viewModel.currentTabs.value.firstOrNull { it.id == tab1Id }?.url == ""
        }

        assertEquals(2, viewModel.currentTabs.value.size)
        val resetTab = viewModel.currentTabs.value.firstOrNull { it.id == tab1Id }
        assertNotNull(resetTab)
        assertEquals("", resetTab?.url)
    }

    @Test
    fun urlAndSearchInputNormalization_worksAsExpected() {
        assertEquals("https://youtube.com", UrlUtils.parseInputToUrl("youtube.com"))
        assertEquals("https://dailymotion.com", UrlUtils.parseInputToUrl("https://dailymotion.com"))
        val searchUrl = UrlUtils.parseInputToUrl("lofi beats")
        assertTrue("Expected search URL to contain 'lofi', got: $searchUrl", searchUrl.contains("lofi"))
        assertTrue("Expected search URL to start with https://, got: $searchUrl", searchUrl.startsWith("https://"))
    }

    @Test
    fun closeTabAndBlankCreateNewTab_emitStopLoadingAndAboutBlank() {
        val tab1Id = viewModel.currentTabs.value[0].id
        val tab2Id = viewModel.currentTabs.value[1].id

        val actions = mutableListOf<WebViewAction>()
        val collectJob = kotlinx.coroutines.CoroutineScope(Dispatchers.Unconfined).launch(
            start = CoroutineStart.UNDISPATCHED
        ) {
            viewModel.webViewActionEvent.collect { actions.add(it) }
        }

        try {
            viewModel.selectTabByIndex(0)
            viewModel.navigateTo("https://youtube.com")
            awaitCondition {
                actions.any { it is WebViewAction.LoadUrl && it.url == "https://youtube.com" && it.targetTabId == tab1Id }
            }

            actions.clear()
            viewModel.closeTab(tab1Id)
            awaitCondition {
                actions.any { it is WebViewAction.StopLoading && it.targetTabId == tab1Id } &&
                    actions.any { it is WebViewAction.LoadUrl && it.url == "about:blank" && it.targetTabId == tab1Id }
            }

            // Now createNewTab(url = "") while Tab 1 is active -> reuses Tab 2 and resets WebView to about:blank
            actions.clear()
            viewModel.selectTabByIndex(0)
            viewModel.createNewTab(url = "")
            awaitCondition {
                actions.any { it is WebViewAction.StopLoading && it.targetTabId == tab2Id } &&
                    actions.any { it is WebViewAction.LoadUrl && it.url == "about:blank" && it.targetTabId == tab2Id }
            }
        } finally {
            collectJob.cancel()
        }
    }

    @Test
    fun openLinkInNewTab_reopenLastClosedTab_andColdStartNavigateTo_neverExceedTwoTabs() {
        val tab1Id = viewModel.currentTabs.value[0].id
        val tab2Id = viewModel.currentTabs.value[1].id
        val originalIds = setOf(tab1Id, tab2Id)

        // Mark Tab 2 with stale navigation state before reusing it
        viewModel.selectTabByIndex(1)
        viewModel.onNavigationStateChanged(tab2Id, canGoBack = true, canGoForward = true)
        assertTrue(viewModel.activeTabState.value?.canGoBack == true)

        // Switch back to Tab 1 and open link in "new" tab -> reuses Tab 2 and clears stale nav state
        viewModel.selectTabByIndex(0)
        viewModel.openLinkInNewTab("https://dailymotion.com", openInBackground = false, isPrivate = false)
        awaitCondition {
            viewModel.activeTabState.value?.id == tab2Id &&
                viewModel.activeTabState.value?.url == "https://dailymotion.com"
        }

        assertEquals(2, viewModel.currentTabs.value.size)
        assertEquals(originalIds, viewModel.currentTabs.value.map { it.id }.toSet())
        assertFalse(viewModel.activeTabState.value?.canGoBack ?: true)
        assertFalse(viewModel.activeTabState.value?.canGoForward ?: true)

        // Close Tab 2, then reopenLastClosedTab -> reuses a slot without adding a 3rd tab
        viewModel.closeTab(tab2Id)
        awaitCondition {
            viewModel.currentTabs.value.first { it.id == tab2Id }.url == ""
        }
        viewModel.selectTabByIndex(0)
        viewModel.reopenLastClosedTab()
        awaitCondition {
            viewModel.activeTabState.value?.url == "https://dailymotion.com"
        }

        assertEquals(2, viewModel.currentTabs.value.size)
        assertEquals(originalIds, viewModel.currentTabs.value.map { it.id }.toSet())

        // Cold-start navigateTo before init finishes -> still converges to 2 tabs with deterministic slot IDs
        val coldVm = BrowserViewModel(application)
        coldVm.navigateTo("https://youtube.com")
        awaitCondition {
            coldVm.currentTabs.value.size == 2 &&
                coldVm.currentTabs.value.any { it.url == "https://youtube.com" }
        }
        assertEquals(2, coldVm.currentTabs.value.size)
        assertEquals(originalIds, coldVm.currentTabs.value.map { it.id }.toSet())
    }

    @Test
    fun closeTab_and_createNewTab_stopActiveMediaPlaybackImmediately() {
        val tab1Id = viewModel.currentTabs.value[0].id
        val tab2Id = viewModel.currentTabs.value[1].id

        try {
            viewModel.selectTabByIndex(0)
            com.example.media.MediaSessionManager.updatePlaybackState(
                application,
                tab1Id,
                com.example.media.BrowserPlaybackState.PLAYING
            )
            com.example.media.MediaSessionManager.updateMetadata(
                application,
                tab1Id,
                "Playing Video",
                "Channel"
            )
            assertEquals(tab1Id, com.example.media.MediaSessionManager.activeMediaTabId.value)

            // Closing the playing tab must immediately stop playback rather than leaving it PLAYING
            viewModel.closeTab(tab1Id)
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(null, com.example.media.MediaSessionManager.activeMediaTabId.value)
            assertEquals(
                com.example.media.BrowserPlaybackState.IDLE,
                com.example.media.MediaSessionManager.playbackState.value
            )

            // Reusing a playing inactive tab via createNewTab must also stop its playback
            com.example.media.MediaSessionManager.updatePlaybackState(
                application,
                tab2Id,
                com.example.media.BrowserPlaybackState.PLAYING
            )
            com.example.media.MediaSessionManager.updateMetadata(
                application,
                tab2Id,
                "Tab 2 Video",
                "Channel 2"
            )
            viewModel.selectTabByIndex(0)
            viewModel.createNewTab(url = "https://example.com")
            awaitCondition {
                viewModel.activeTabState.value?.url == "https://example.com"
            }
            assertEquals(null, com.example.media.MediaSessionManager.activeMediaTabId.value)
            assertEquals(
                com.example.media.BrowserPlaybackState.IDLE,
                com.example.media.MediaSessionManager.playbackState.value
            )
        } finally {
            com.example.media.MediaSessionManager.stopPlayback(application)
        }
    }

    @Test
    fun preAddedYouTubeSearch_isDefaultAndBuildsExpectedUrl() {
        val prefs = com.example.data.BrowserPreferences(application)
        assertEquals(com.example.browser.SearchEngine.YOUTUBE, prefs.getSearchEngine())
        val searchUrl = com.example.browser.UrlUtils.parseInputToUrl(
            "lauryn hill",
            com.example.browser.SearchEngine.YOUTUBE
        )
        assertEquals("https://www.youtube.com/results?search_query=lauryn+hill", searchUrl)
    }

    @Test
    fun localPlayUiState_filtersMusicAndVideos() {
        val items = listOf(
            com.example.local.LocalMediaItem("a1", android.net.Uri.EMPTY, "Song 1", "Artist", 1000L, isVideo = false),
            com.example.local.LocalMediaItem("v1", android.net.Uri.EMPTY, "Clip 1", "Camera", 2000L, isVideo = true)
        )
        val allState = com.example.local.LocalPlayUiState(items = items, filter = com.example.local.LocalMediaFilter.ALL)
        val musicState = allState.copy(filter = com.example.local.LocalMediaFilter.MUSIC)
        val videoState = allState.copy(filter = com.example.local.LocalMediaFilter.VIDEOS)

        assertEquals(2, allState.filteredItems.size)
        assertEquals(listOf("a1"), musicState.filteredItems.map { it.id })
        assertEquals(listOf("v1"), videoState.filteredItems.map { it.id })
    }

    @Test
    fun deviceUtils_routesYouTubeByTabletVsMobile() {
        assertEquals("https://www.youtube.com", com.example.browser.DeviceUtils.youtubeHomeUrl(isTablet = true))
        assertEquals("https://m.youtube.com", com.example.browser.DeviceUtils.youtubeHomeUrl(isTablet = false))
        assertEquals(
            "https://www.youtube.com/results?search_query=",
            com.example.browser.DeviceUtils.youtubeSearchBase(isTablet = true)
        )
        assertEquals(
            "https://m.youtube.com/results?search_query=",
            com.example.browser.DeviceUtils.youtubeSearchBase(isTablet = false)
        )
    }
}
