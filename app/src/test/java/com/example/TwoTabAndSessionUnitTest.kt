package com.example

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.browser.BrowserViewModel
import com.example.browser.UrlUtils
import com.example.data.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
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
}
