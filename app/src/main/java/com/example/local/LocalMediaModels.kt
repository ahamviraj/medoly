package com.example.local

import android.net.Uri

enum class LocalMediaFilter(val label: String) {
    ALL("All"),
    MUSIC("Music"),
    VIDEOS("Videos")
}

data class LocalMediaItem(
    val id: String,
    val uri: Uri,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val isVideo: Boolean,
    val artworkUri: Uri? = null,
    val folderName: String = ""
)

data class LocalPlayUiState(
    val hasPermission: Boolean = false,
    val isScanning: Boolean = false,
    val filter: LocalMediaFilter = LocalMediaFilter.ALL,
    val items: List<LocalMediaItem> = emptyList(),
    val currentItem: LocalMediaItem? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = 0
) {
    val filteredItems: List<LocalMediaItem>
        get() = when (filter) {
            LocalMediaFilter.ALL -> items
            LocalMediaFilter.MUSIC -> items.filter { !it.isVideo }
            LocalMediaFilter.VIDEOS -> items.filter { it.isVideo }
        }
}
