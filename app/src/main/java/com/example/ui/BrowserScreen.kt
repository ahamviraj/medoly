package com.example.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.browser.AppThemeMode
import com.example.browser.BrowserViewModel
import com.example.browser.DeviceUtils
import com.example.data.model.BrowserTab
import com.example.local.LocalPlayScreen
import com.example.local.LocalPlayViewModel
import com.example.media.MediaControlAction
import com.example.media.MediaSessionManager
import com.example.ui.components.MinimalTopBar
import com.example.ui.components.TabletSideRail
import com.example.ui.components.WebViewContainer

@Composable
fun BrowserScreen(
    viewModel: BrowserViewModel,
    modifier: Modifier = Modifier
) {
    val activeTabState by viewModel.activeTabState.collectAsStateWithLifecycle()
    val currentProfile by viewModel.currentProfile.collectAsStateWithLifecycle()
    val currentTabs by viewModel.currentTabs.collectAsStateWithLifecycle()
    val activeMediaTabId by MediaSessionManager.activeMediaTabId.collectAsStateWithLifecycle()

    // WebView settings
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val isAdBlockEnabled by viewModel.isAdBlockEnabled.collectAsStateWithLifecycle()
    val blockThirdPartyCookies by viewModel.blockThirdPartyCookies.collectAsStateWithLifecycle()
    val httpsMode by viewModel.httpsMode.collectAsStateWithLifecycle()
    val enableBackgroundPlay by viewModel.enableBackgroundPlay.collectAsStateWithLifecycle()
    val profileIdentityVersion by viewModel.profileIdentityVersion.collectAsStateWithLifecycle()
    val adBlockExceptions by viewModel.adBlockExceptions.collectAsStateWithLifecycle()
    val stripTrackingParams by viewModel.stripTrackingParams.collectAsStateWithLifecycle()
    val sendPrivacySignals by viewModel.sendPrivacySignals.collectAsStateWithLifecycle()
    val hideCookieBanners by viewModel.hideCookieBanners.collectAsStateWithLifecycle()
    val pageTextZoom by viewModel.pageTextZoom.collectAsStateWithLifecycle()

    val whitelistedDomains = remember(adBlockExceptions) {
        adBlockExceptions.filter { it.isAdBlockDisabled }.map { it.domain }.toSet()
    }

    val currentUrl = activeTabState?.url ?: ""
    val isHome = currentUrl.isBlank() || currentUrl == "about:blank"

    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isTablet = configuration.smallestScreenWidthDp >= 600 || configuration.screenWidthDp >= 720
    val focusManager = LocalFocusManager.current
    var isLocalPlayMode by remember { mutableStateOf(false) }
    val localPlayViewModel: LocalPlayViewModel = viewModel()
    val localUiState by localPlayViewModel.uiState.collectAsStateWithLifecycle()
    val localPlayer by localPlayViewModel.playerFlow.collectAsStateWithLifecycle()
    val webPlaybackState by MediaSessionManager.playbackState.collectAsStateWithLifecycle()
    val webMetadata by MediaSessionManager.currentMetadata.collectAsStateWithLifecycle()

    val systemInDark = isSystemInDarkTheme()
    val isDarkTheme = when (themeMode) {
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK, AppThemeMode.AMOLED -> true
        AppThemeMode.SYSTEM -> systemInDark
    }

    Row(modifier = modifier.fillMaxSize()) {
        BackHandler {
            if (isLocalPlayMode) {
                isLocalPlayMode = false
            } else if (activeTabState?.canGoBack == true) {
                viewModel.goBack()
            } else {
                (context as? Activity)?.finish()
            }
        }

        if (isTablet) {
            TabletSideRail(
                tabs = currentTabs,
                activeTabId = activeTabState?.id,
                isLocalPlayMode = isLocalPlayMode,
                activeMediaTabId = activeMediaTabId,
                webPlaybackState = webPlaybackState,
                webMetadata = webMetadata,
                localUiState = localUiState,
                onSelectTab = { index ->
                    isLocalPlayMode = false
                    focusManager.clearFocus(force = true)
                    viewModel.selectTabByIndex(index)
                },
                onSelectLocalPlay = {
                    focusManager.clearFocus(force = true)
                    isLocalPlayMode = true
                },
                onToggleWebPlayPause = { MediaSessionManager.dispatchAction(MediaControlAction.TOGGLE_PLAY_PAUSE) },
                onWebNext = { MediaSessionManager.dispatchAction(MediaControlAction.NEXT) },
                onWebPrev = { MediaSessionManager.dispatchAction(MediaControlAction.PREVIOUS) },
                onToggleLocalPlayPause = { localPlayViewModel.togglePlayPause() },
                onLocalNext = { localPlayViewModel.next() },
                onLocalPrev = { localPlayViewModel.previous() },
                modifier = Modifier
                    .statusBarsPadding()
                    .navigationBarsPadding()
            )
        }

        Scaffold(
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                ) {
                    Spacer(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsTopHeight(WindowInsets.statusBars)
                    )
                    MinimalTopBar(
                        tabs = currentTabs,
                        activeTabId = activeTabState?.id,
                        activeTab = activeTabState,
                        activeMediaTabId = activeMediaTabId,
                        onSelectTab = { index ->
                            isLocalPlayMode = false
                            focusManager.clearFocus(force = true)
                            viewModel.selectTabByIndex(index)
                        },
                        onNavigate = { query ->
                            isLocalPlayMode = false
                            focusManager.clearFocus(force = true)
                            viewModel.navigateTo(query)
                        },
                        onReload = { viewModel.reload() },
                        onStop = { viewModel.stopLoading() },
                        isLocalPlayMode = isLocalPlayMode,
                        onToggleLocalPlay = {
                            focusManager.clearFocus(force = true)
                            isLocalPlayMode = !isLocalPlayMode
                        },
                        showTabSwitcher = !isTablet,
                        showNavigationButtons = isTablet,
                        onBack = { viewModel.goBack() },
                        onForward = { viewModel.goForward() }
                    )
                }
            },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) { _ ->
            val activeTabId = activeTabState?.id ?: ""
            val activeTabProfileId = activeTabState?.profileId
            val activeTabUrl = activeTabState?.url
            val activeTabTitle = activeTabState?.title
            val activeTabIsDesktop = activeTabState?.isDesktopMode
            val activeTabIsPrivate = activeTabState?.isPrivate

            val openTabs = remember(
                currentTabs,
                activeTabId,
                activeTabUrl,
                activeTabTitle,
                activeTabIsDesktop,
                activeTabIsPrivate
            ) {
                val map = linkedMapOf<String, BrowserTab>()
                currentTabs.forEach { tab ->
                    if (tab.id == activeTabId && activeTabUrl != null) {
                        map[tab.id] = tab.copy(
                            url = activeTabUrl,
                            title = activeTabTitle ?: tab.title,
                            isDesktopMode = activeTabIsDesktop ?: tab.isDesktopMode,
                            isPrivate = activeTabIsPrivate ?: tab.isPrivate
                        )
                    } else {
                        map[tab.id] = tab
                    }
                }
                if (activeTabId.isNotBlank() && !map.containsKey(activeTabId)) {
                    map[activeTabId] = BrowserTab(
                        id = activeTabId,
                        profileId = activeTabProfileId ?: "default",
                        url = activeTabUrl ?: "",
                        title = activeTabTitle ?: "New Tab",
                        isDesktopMode = activeTabIsDesktop ?: false,
                        isPrivate = activeTabIsPrivate ?: false
                    )
                }
                map.values.toList()
            }

            val density = LocalDensity.current
            val statusBarTopDp = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
            val navBarBottomDp = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = statusBarTopDp + 56.dp, bottom = navBarBottomDp)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                // Keep both tab WebViewContainer instances mounted and alive in memory
                // so media playback and page state survive tab switches.
                for (tab in openTabs) {
                    val isActive = (!isLocalPlayMode && tab.id == activeTabId && !isHome)
                    key(tab.id) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(if (isActive) 1f else 0f)
                                .then(
                                    if (!isActive) Modifier.pointerInput(Unit) {} else Modifier
                                )
                        ) {
                            WebViewContainer(
                                tabId = tab.id,
                                initialUrl = tab.url,
                                isDesktopMode = tab.isDesktopMode || isTablet,
                                isAdBlockEnabled = isAdBlockEnabled,
                                whitelistedDomains = whitelistedDomains,
                                blockThirdPartyCookies = blockThirdPartyCookies,
                                enableBackgroundPlay = enableBackgroundPlay,
                                httpsMode = httpsMode,
                                isDarkTheme = isDarkTheme,
                                currentProfile = currentProfile,
                                viewModel = viewModel,
                                actions = viewModel.webViewActionEvent,
                                isActive = isActive,
                                isPrivate = tab.isPrivate,
                                profileIdentityVersion = profileIdentityVersion,
                                stripTrackingParams = stripTrackingParams,
                                sendPrivacySignals = sendPrivacySignals,
                                hideCookieBanners = hideCookieBanners,
                                pageTextZoom = pageTextZoom,
                                isAddressBarEditing = false,
                                onDismissAddressBar = { focusManager.clearFocus(force = true) }
                            )
                        }
                    }
                }

                if (isHome && !isLocalPlayMode) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(10f)
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        Text(
                            text = "Medoly",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        FilledTonalButton(onClick = { viewModel.navigateTo(DeviceUtils.youtubeHomeUrl(isTablet)) }) {
                            Text("Open YouTube")
                        }
                    }
                }

                if (isLocalPlayMode) {
                    LocalPlayScreen(
                        uiState = localUiState,
                        player = localPlayer,
                        onPermissionResult = { granted -> localPlayViewModel.onPermissionResult(granted) },
                        onRescan = { localPlayViewModel.scanMedia() },
                        onFilterChange = { filter -> localPlayViewModel.setFilter(filter) },
                        onPlayItem = { item -> localPlayViewModel.playItem(item) },
                        onTogglePlayPause = { localPlayViewModel.togglePlayPause() },
                        onNext = { localPlayViewModel.next() },
                        onPrevious = { localPlayViewModel.previous() },
                        onSeek = { pos -> localPlayViewModel.seekTo(pos) },
                        onToggleShuffle = { localPlayViewModel.toggleShuffle() },
                        onCycleRepeat = { localPlayViewModel.cycleRepeat() },
                        isTablet = isTablet,
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(20f)
                    )
                }
            }
        }
    }
}
