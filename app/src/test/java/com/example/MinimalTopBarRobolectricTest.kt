package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextReplacement
import com.example.browser.ActiveTabState
import com.example.data.model.BrowserTab
import com.example.ui.components.MinimalTopBar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MinimalTopBarRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val twoTabs = listOf(
        BrowserTab(id = "tab-1", profileId = "default", url = "https://example.com", title = "Example"),
        BrowserTab(id = "tab-2", profileId = "default", url = "https://music.youtube.com", title = "YT Music")
    )

    @Test
    fun `renders tab 1, tab 2, address bar, and refresh button`() {
        composeTestRule.setContent {
            MaterialTheme {
                MinimalTopBar(
                    tabs = twoTabs,
                    activeTabId = "tab-1",
                    activeTab = ActiveTabState(
                        id = "tab-1",
                        profileId = "default",
                        url = "https://example.com",
                        isLoading = false
                    ),
                    activeMediaTabId = null,
                    onSelectTab = {},
                    onNavigate = {},
                    onReload = {},
                    onStop = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("tab_switcher").assertIsDisplayed()
        composeTestRule.onNodeWithText("1").assertIsDisplayed()
        composeTestRule.onNodeWithText("https://example.com").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Refresh").assertIsDisplayed()
        composeTestRule.onNodeWithTag("local_play_toggle").assertIsDisplayed()
    }

    @Test
    fun `clicking tab switcher invokes onSelectTab with index 1`() {
        var selectedIndex = -1
        composeTestRule.setContent {
            MaterialTheme {
                MinimalTopBar(
                    tabs = twoTabs,
                    activeTabId = "tab-1",
                    activeTab = ActiveTabState(id = "tab-1", profileId = "default", url = ""),
                    activeMediaTabId = null,
                    onSelectTab = { selectedIndex = it },
                    onNavigate = {},
                    onReload = {},
                    onStop = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("tab_switcher").performClick()
        assertEquals(1, selectedIndex)
    }

    @Test
    fun `clicking local play toggle invokes onToggleLocalPlay`() {
        var toggled = false
        composeTestRule.setContent {
            MaterialTheme {
                MinimalTopBar(
                    tabs = twoTabs,
                    activeTabId = "tab-1",
                    activeTab = ActiveTabState(id = "tab-1", profileId = "default", url = ""),
                    activeMediaTabId = null,
                    onSelectTab = {},
                    onNavigate = {},
                    onReload = {},
                    onStop = {},
                    onToggleLocalPlay = { toggled = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("local_play_toggle").performClick()
        assertTrue(toggled)
    }

    @Test
    fun `entering url and triggering IME action invokes onNavigate`() {
        var navigatedQuery = ""
        composeTestRule.setContent {
            MaterialTheme {
                MinimalTopBar(
                    tabs = twoTabs,
                    activeTabId = "tab-1",
                    activeTab = ActiveTabState(id = "tab-1", profileId = "default", url = ""),
                    activeMediaTabId = null,
                    onSelectTab = {},
                    onNavigate = { navigatedQuery = it },
                    onReload = {},
                    onStop = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("address_input").performTextReplacement("youtube.com")
        composeTestRule.onNodeWithTag("address_input").performImeAction()
        assertEquals("youtube.com", navigatedQuery)
    }

    @Test
    fun `refresh and stop buttons invoke onReload and onStop based on isLoading`() {
        var reloadCalled = false
        var stopCalled = false
        val isLoadingState = androidx.compose.runtime.mutableStateOf(false)

        composeTestRule.setContent {
            MaterialTheme {
                MinimalTopBar(
                    tabs = twoTabs,
                    activeTabId = "tab-1",
                    activeTab = ActiveTabState(
                        id = "tab-1",
                        profileId = "default",
                        url = "https://example.com",
                        isLoading = isLoadingState.value,
                        progress = if (isLoadingState.value) 40 else 0
                    ),
                    activeMediaTabId = null,
                    onSelectTab = {},
                    onNavigate = {},
                    onReload = { reloadCalled = true },
                    onStop = { stopCalled = true }
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Refresh").performClick()
        assertTrue(reloadCalled)

        isLoadingState.value = true
        composeTestRule.onNodeWithContentDescription("Stop").performClick()
        assertTrue(stopCalled)
    }

    @Test
    fun `preserves focused input when currentUrl changes and normalizes about blank`() {
        val urlState = androidx.compose.runtime.mutableStateOf("about:blank")

        composeTestRule.setContent {
            MaterialTheme {
                MinimalTopBar(
                    tabs = twoTabs,
                    activeTabId = "tab-1",
                    activeTab = ActiveTabState(
                        id = "tab-1",
                        profileId = "default",
                        url = urlState.value
                    ),
                    activeMediaTabId = null,
                    onSelectTab = {},
                    onNavigate = {},
                    onReload = {},
                    onStop = {}
                )
            }
        }

        // about:blank is normalized to empty string so placeholder is shown
        composeTestRule.onNodeWithText("Search or enter URL").assertIsDisplayed()

        // Focus address bar and type a query
        composeTestRule.onNodeWithTag("address_input").performClick()
        composeTestRule.onNodeWithTag("address_input").performTextReplacement("lofi hip hop")

        // Background URL update while focused must not clobber the user's typing
        urlState.value = "https://example.com/redirect"
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("lofi hip hop").assertIsDisplayed()
    }

    @Test
    fun `tablet side rail renders tabs, local play, and switches views`() {
        var selectedTab = -1
        var localSelected = false

        composeTestRule.setContent {
            MaterialTheme {
                com.example.ui.components.TabletSideRail(
                    tabs = twoTabs,
                    activeTabId = "tab-1",
                    isLocalPlayMode = false,
                    activeMediaTabId = "tab-1",
                    webPlaybackState = com.example.media.BrowserPlaybackState.PLAYING,
                    webMetadata = com.example.media.BrowserMediaMetadata("Test Track", "Artist"),
                    localUiState = com.example.local.LocalPlayUiState(),
                    onSelectTab = { selectedTab = it },
                    onSelectLocalPlay = { localSelected = true },
                    onToggleWebPlayPause = {},
                    onWebNext = {},
                    onWebPrev = {},
                    onToggleLocalPlayPause = {},
                    onLocalNext = {},
                    onLocalPrev = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("tablet_side_rail").assertIsDisplayed()
        composeTestRule.onNodeWithTag("rail_tab_2").performClick()
        assertEquals(1, selectedTab)
        composeTestRule.onNodeWithTag("rail_local_play").performClick()
        assertTrue(localSelected)
    }

    @Test
    fun `tablet top bar hides tab switcher and triggers back and forward`() {
        var backClicked = false
        var forwardClicked = false

        composeTestRule.setContent {
            MaterialTheme {
                MinimalTopBar(
                    tabs = twoTabs,
                    activeTabId = "tab-1",
                    activeTab = ActiveTabState(
                        id = "tab-1",
                        profileId = "default",
                        url = "https://www.youtube.com",
                        canGoBack = true,
                        canGoForward = true
                    ),
                    activeMediaTabId = null,
                    onSelectTab = {},
                    onNavigate = {},
                    onReload = {},
                    onStop = {},
                    showTabSwitcher = false,
                    showNavigationButtons = true,
                    onBack = { backClicked = true },
                    onForward = { forwardClicked = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("tab_switcher").assertDoesNotExist()
        composeTestRule.onNodeWithTag("nav_back").performClick()
        composeTestRule.onNodeWithTag("nav_forward").performClick()
        composeTestRule.onNodeWithContentDescription("Refresh").assertIsDisplayed()
        assertTrue(backClicked)
        assertTrue(forwardClicked)
    }
}
