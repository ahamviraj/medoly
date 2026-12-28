package com.example.local

import android.app.Application
import android.content.ComponentName
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.media.MediaSessionManager
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LocalPlayViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = LocalMediaRepository(application)
    private val _uiState = MutableStateFlow(
        LocalPlayUiState(hasPermission = LocalMediaRepository.hasMediaPermission(application))
    )
    val uiState: StateFlow<LocalPlayUiState> = _uiState.asStateFlow()

    private val _playerFlow = MutableStateFlow<Player?>(null)
    val playerFlow: StateFlow<Player?> = _playerFlow.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null

    init {
        connectController()
        if (_uiState.value.hasPermission) {
            scanMedia()
        }
        viewModelScope.launch {
            while (true) {
                val player = controller
                if (player != null) {
                    _uiState.update { state ->
                        state.copy(
                            isPlaying = player.isPlaying,
                            positionMs = player.currentPosition.coerceAtLeast(0L),
                            durationMs = player.duration.takeIf { it > 0L }
                                ?: state.currentItem?.durationMs
                                ?: 0L
                        )
                    }
                }
                delay(500)
            }
        }
    }

    private fun connectController() {
        val context = getApplication<Application>()
        val token = SessionToken(context, ComponentName(context, LocalPlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener({
            runCatching {
                val mediaController = future.get()
                controller = mediaController
                _playerFlow.value = mediaController
                mediaController.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        if (isPlaying) {
                            // Ensure web tab audio does not overlap with local playback
                            val activeWebTab = MediaSessionManager.activeMediaTabId.value
                            if (!activeWebTab.isNullOrBlank()) {
                                MediaSessionManager.pauseTabWebView(activeWebTab)
                                MediaSessionManager.stopPlayback(context)
                            }
                        }
                        _uiState.update { it.copy(isPlaying = isPlaying) }
                    }

                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        val id = mediaItem?.mediaId ?: return
                        val matched = _uiState.value.items.firstOrNull { it.id == id }
                        if (matched != null) {
                            _uiState.update { it.copy(currentItem = matched) }
                        }
                    }

                    override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                        _uiState.update { it.copy(shuffleEnabled = shuffleModeEnabled) }
                    }

                    override fun onRepeatModeChanged(repeatMode: Int) {
                        _uiState.update { it.copy(repeatMode = repeatMode) }
                    }
                })
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun onPermissionResult(granted: Boolean) {
        val hasPerm = granted || LocalMediaRepository.hasMediaPermission(getApplication())
        _uiState.update { it.copy(hasPermission = hasPerm) }
        if (hasPerm) {
            scanMedia()
        }
    }

    fun scanMedia() {
        val hasPerm = LocalMediaRepository.hasMediaPermission(getApplication())
        if (!hasPerm) {
            _uiState.update { it.copy(hasPermission = false) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(hasPermission = true, isScanning = true) }
            val loaded = repository.loadDeviceMedia()
            _uiState.update { it.copy(isScanning = false, items = loaded) }
        }
    }

    fun setFilter(filter: LocalMediaFilter) {
        _uiState.update { it.copy(filter = filter) }
    }

    fun playItem(item: LocalMediaItem) {
        val player = controller ?: return
        val list = _uiState.value.filteredItems.ifEmpty { _uiState.value.items }
        val startIndex = list.indexOfFirst { it.id == item.id }.coerceAtLeast(0)
        val mediaItems = list.map { entry ->
            MediaItem.Builder()
                .setMediaId(entry.id)
                .setUri(entry.uri)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(entry.title)
                        .setArtist(entry.artist)
                        .setArtworkUri(entry.artworkUri)
                        .build()
                )
                .build()
        }
        player.setMediaItems(mediaItems, startIndex, 0L)
        player.prepare()
        player.play()
        _uiState.update { it.copy(currentItem = item, isPlaying = true) }
    }

    fun togglePlayPause() {
        val player = controller ?: return
        if (player.isPlaying) {
            player.pause()
        } else {
            player.play()
        }
    }

    fun next() {
        controller?.seekToNextMediaItem()
    }

    fun previous() {
        controller?.seekToPreviousMediaItem()
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs.coerceAtLeast(0L))
    }

    fun toggleShuffle() {
        val player = controller ?: return
        player.shuffleModeEnabled = !player.shuffleModeEnabled
    }

    fun cycleRepeat() {
        val player = controller ?: return
        player.repeatMode = when (player.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    override fun onCleared() {
        controllerFuture?.let { MediaController.releaseFuture(it) }
        super.onCleared()
    }
}
