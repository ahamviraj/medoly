package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.browser.ActiveTabState
import com.example.data.model.BrowserTab

@Composable
fun MinimalTopBar(
    tabs: List<BrowserTab>,
    activeTabId: String?,
    activeTab: ActiveTabState?,
    activeMediaTabId: String?,
    onSelectTab: (Int) -> Unit,
    onNavigate: (String) -> Unit,
    onReload: () -> Unit,
    onStop: () -> Unit,
    isLocalPlayMode: Boolean = false,
    onToggleLocalPlay: () -> Unit = {},
    showTabSwitcher: Boolean = true,
    showNavigationButtons: Boolean = false,
    onBack: () -> Unit = {},
    onForward: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val rawUrl = activeTab?.url.orEmpty()
    val displayUrl = if (rawUrl == "about:blank") "" else rawUrl
    var isFocused by remember { mutableStateOf(false) }
    var textFieldValue by remember {
        mutableStateOf(TextFieldValue(text = displayUrl))
    }

    LaunchedEffect(activeTab?.id, displayUrl) {
        if (!isFocused) {
            textFieldValue = TextFieldValue(text = displayUrl)
        }
    }

    val submit: () -> Unit = {
        val query = textFieldValue.text.trim()
        if (query.isNotEmpty()) {
            focusManager.clearFocus(force = true)
            onNavigate(query)
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 2.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (showNavigationButtons) {
                    IconButton(
                        onClick = onBack,
                        enabled = activeTab?.canGoBack == true,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("nav_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                    IconButton(
                        onClick = onForward,
                        enabled = activeTab?.canGoForward == true,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("nav_forward")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Forward"
                        )
                    }
                }

                if (showTabSwitcher) {
                    // One-click tab switcher (toggles between Tab 1 and Tab 2)
                    val currentIndex = tabs.indexOfFirst { it.id == activeTabId }.let { if (it in 0..1) it else 0 }
                    val nextIndex = if (currentIndex == 0) 1 else 0
                    val isAnyTabPlaying = !activeMediaTabId.isNullOrBlank() && tabs.any { it.id == activeMediaTabId }

                    Surface(
                        onClick = { onSelectTab(nextIndex) },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .height(34.dp)
                            .widthIn(min = 42.dp)
                            .testTag("tab_switcher")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            Text(
                                text = "${currentIndex + 1}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            if (isAnyTabPlaying) {
                                Icon(
                                    imageVector = Icons.Default.MusicNote,
                                    contentDescription = "Playing audio",
                                    modifier = Modifier.size(13.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.SwapHoriz,
                                    contentDescription = "Switch tab",
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                // Address / search input field
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp)
                    ) {
                        BasicTextField(
                            value = textFieldValue,
                            onValueChange = { textFieldValue = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(
                                imeAction = ImeAction.Go,
                                keyboardType = KeyboardType.Uri
                            ),
                            keyboardActions = KeyboardActions(
                                onGo = { submit() },
                                onSearch = { submit() },
                                onDone = { submit() },
                                onSend = { submit() }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("address_input")
                                .onFocusChanged { focusState ->
                                    if (!isFocused && focusState.isFocused && textFieldValue.text.isNotEmpty()) {
                                        textFieldValue = textFieldValue.copy(
                                            selection = TextRange(0, textFieldValue.text.length)
                                        )
                                    }
                                    isFocused = focusState.isFocused
                                },
                            decorationBox = { innerTextField ->
                                if (textFieldValue.text.isEmpty()) {
                                    Text(
                                        text = "Search or enter URL",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                innerTextField()
                            }
                        )
                    }
                }

                // Refresh / Stop button
                val isLoading = activeTab?.isLoading == true
                IconButton(
                    onClick = { if (isLoading) onStop() else onReload() },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = if (isLoading) Icons.Default.Close else Icons.Default.Refresh,
                        contentDescription = if (isLoading) "Stop" else "Refresh"
                    )
                }

                if (showTabSwitcher) {
                    // Doodle / Local Play toggle button (on mobile; tablet uses TabletSideRail)
                    Surface(
                        onClick = onToggleLocalPlay,
                        shape = RoundedCornerShape(10.dp),
                        color = if (isLocalPlayMode) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        contentColor = if (isLocalPlayMode) {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("local_play_toggle")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = "Local Play",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            if (activeTab?.isLoading == true) {
                val progress = activeTab.progress
                if (progress in 1..99) {
                    LinearProgressIndicator(
                        progress = { progress / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                    )
                }
            }
        }
    }
}
