package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Web
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BrowserTab
import com.example.local.LocalPlayUiState
import com.example.media.BrowserMediaMetadata
import com.example.media.BrowserPlaybackState

@Composable
fun TabletSideRail(
    tabs: List<BrowserTab>,
    activeTabId: String?,
    isLocalPlayMode: Boolean,
    activeMediaTabId: String?,
    webPlaybackState: BrowserPlaybackState,
    webMetadata: BrowserMediaMetadata?,
    localUiState: LocalPlayUiState,
    onSelectTab: (Int) -> Unit,
    onSelectLocalPlay: () -> Unit,
    onToggleWebPlayPause: () -> Unit,
    onWebNext: () -> Unit,
    onWebPrev: () -> Unit,
    onToggleLocalPlayPause: () -> Unit,
    onLocalNext: () -> Unit,
    onLocalPrev: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
            .width(228.dp)
            .fillMaxHeight()
            .testTag("tablet_side_rail")
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Medoly",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = "Tablet",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                Text(
                    text = "Browser tabs",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )

                for (index in 0..1) {
                    val tab = tabs.getOrNull(index)
                    val selected = !isLocalPlayMode && tab != null && tab.id == activeTabId
                    val isPlaying = tab != null &&
                        tab.id == activeMediaTabId &&
                        (webPlaybackState == BrowserPlaybackState.PLAYING ||
                            webPlaybackState == BrowserPlaybackState.BUFFERING)
                    val subtitle = tab?.url?.takeIf { it.isNotBlank() && it != "about:blank" }
                        ?.removePrefix("https://")
                        ?.removePrefix("http://")
                        ?.substringBefore('/')
                        ?: if (index == 0) "YouTube" else "Web Tab"

                    RailNavItem(
                        title = "Tab ${index + 1}",
                        subtitle = subtitle,
                        icon = if (index == 0) Icons.Rounded.PlayCircleOutline else Icons.Rounded.Web,
                        selected = selected,
                        isPlaying = isPlaying,
                        onClick = { onSelectTab(index) },
                        testTag = "rail_tab_${index + 1}"
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "On-device media",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )

                RailNavItem(
                    title = "Local Play",
                    subtitle = "${localUiState.items.size} tracks & videos",
                    icon = Icons.Rounded.GraphicEq,
                    selected = isLocalPlayMode,
                    isPlaying = localUiState.isPlaying,
                    onClick = onSelectLocalPlay,
                    testTag = "rail_local_play"
                )
            }

            // Pinned Background Playback Deck
            val hasLocalActive = localUiState.currentItem != null &&
                (localUiState.isPlaying || webPlaybackState != BrowserPlaybackState.PLAYING)
            val deckTitle = when {
                hasLocalActive -> localUiState.currentItem?.title ?: "Local Media"
                webMetadata != null -> webMetadata.title
                else -> "No media playing"
            }
            val deckSource = when {
                hasLocalActive -> if (localUiState.isPlaying) "Local Play active" else "Local Play paused"
                !activeMediaTabId.isNullOrBlank() -> {
                    val tabIdx = tabs.indexOfFirst { it.id == activeMediaTabId }
                    val label = if (tabIdx >= 0) "Tab ${tabIdx + 1}" else "Web"
                    if (webPlaybackState == BrowserPlaybackState.PLAYING) "$label audio active" else "$label paused"
                }
                else -> "Background deck"
            }
            val deckIsPlaying = if (hasLocalActive) {
                localUiState.isPlaying
            } else {
                webPlaybackState == BrowserPlaybackState.PLAYING
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = deckSource,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = deckTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { if (hasLocalActive) onLocalPrev() else onWebPrev() },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", modifier = Modifier.size(18.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .clickable {
                                    if (hasLocalActive) onToggleLocalPlayPause() else onToggleWebPlayPause()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (deckIsPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (deckIsPlaying) "Pause" else "Play",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = { if (hasLocalActive) onLocalNext() else onWebNext() },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Next", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RailNavItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
        border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isPlaying) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "Playing",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
