package com.autoayaz.media.media

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.autoayaz.media.data.model.MediaEntry
import com.autoayaz.media.data.model.PlaybackSnapshot
import com.autoayaz.media.data.prefs.AutoAyazPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MediaControllerBridge(
    private val context: Context,
    private val preferences: AutoAyazPreferences
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controller: MediaController? = null
    private var connecting = false

    private val _snapshot = MutableStateFlow(PlaybackSnapshot())
    val snapshot: StateFlow<PlaybackSnapshot> = _snapshot.asStateFlow()

    private val _queue = MutableStateFlow<List<MediaEntry>>(emptyList())
    val queue: StateFlow<List<MediaEntry>> = _queue.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            refreshState()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            refreshState()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val entry = mediaItem?.mediaId?.let { id -> _queue.value.firstOrNull { it.id == id } }
            if (entry != null) {
                _snapshot.value = _snapshot.value.copy(current = entry, errorMessage = null)
                scope.launch { preferences.recordRecent(entry) }
            }
            refreshState()
        }

        override fun onPlayerError(error: PlaybackException) {
            _snapshot.value = _snapshot.value.copy(
                isPlaying = false,
                isBuffering = false,
                errorMessage = "Oynatma hatası: ${error.errorCodeName}"
            )
        }
    }

    init {
        startPositionTicker()
    }

    fun ensureConnected(onReady: (() -> Unit)? = null) {
        if (controller != null) {
            onReady?.invoke()
            return
        }
        if (connecting) return
        connecting = true
        val token = SessionToken(context, ComponentName(context, AutoAyazMediaService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            connecting = false
            runCatching {
                controller = future.get().also {
                    it.addListener(playerListener)
                }
                refreshState()
                onReady?.invoke()
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun playEntry(entry: MediaEntry, newQueue: List<MediaEntry> = listOf(entry)) {
        _queue.value = newQueue
        _snapshot.value = _snapshot.value.copy(
            current = entry,
            isBuffering = true,
            errorMessage = null
        )
        scope.launch {
            preferences.recordRecent(entry)
            val resumePos = if (!entry.isLive) {
                preferences.resumePositionsFlow.first()[entry.id] ?: 0L
            } else {
                0L
            }
            ensureConnected {
                val ctrl = controller ?: return@ensureConnected
                val mediaItems = newQueue.map { it.toMediaItem() }
                val startIndex = newQueue.indexOfFirst { it.id == entry.id }.coerceAtLeast(0)
                ctrl.setMediaItems(mediaItems, startIndex, resumePos)
                ctrl.prepare()
                ctrl.play()
            }
        }
    }

    fun togglePlayPause() {
        ensureConnected {
            val ctrl = controller ?: return@ensureConnected
            if (ctrl.isPlaying) ctrl.pause() else ctrl.play()
        }
    }

    fun skipNext() {
        ensureConnected { controller?.seekToNext() }
    }

    fun skipPrevious() {
        ensureConnected { controller?.seekToPrevious() }
    }

    fun seekTo(positionMs: Long) {
        ensureConnected { controller?.seekTo(positionMs.coerceAtLeast(0L)) }
    }

    fun setPlaybackSpeed(speed: Float) {
        ensureConnected { controller?.setPlaybackSpeed(speed.coerceIn(0.5f, 2.5f)) }
    }

    fun getPlayerOrNull(): Player? = controller

    private fun refreshState() {
        val ctrl = controller ?: return
        _snapshot.value = _snapshot.value.copy(
            isPlaying = ctrl.isPlaying,
            isBuffering = ctrl.playbackState == Player.STATE_BUFFERING,
            positionMs = ctrl.currentPosition.coerceAtLeast(0L),
            durationMs = ctrl.duration.coerceAtLeast(0L)
        )
    }

    private fun startPositionTicker() {
        scope.launch {
            var tick = 0
            while (true) {
                delay(1000L)
                val ctrl = controller
                if (ctrl != null && ctrl.isPlaying) {
                    val pos = ctrl.currentPosition.coerceAtLeast(0L)
                    val dur = ctrl.duration.coerceAtLeast(0L)
                    _snapshot.value = _snapshot.value.copy(positionMs = pos, durationMs = dur)
                    tick++
                    val current = _snapshot.value.current
                    if (tick % 5 == 0 && current != null && !current.isLive && pos > 2000L) {
                        preferences.saveResumePosition(current.id, pos)
                    }
                }
            }
        }
    }

    companion object {
        fun MediaEntry.toMediaItem(): MediaItem {
            val metadata = MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(subtitle)
                .setAlbumTitle(group)
                .setArtworkUri(artworkUrl?.let { runCatching { Uri.parse(it) }.getOrNull() })
                .setIsBrowsable(false)
                .setIsPlayable(true)
                .build()
            return MediaItem.Builder()
                .setMediaId(id)
                .setUri(streamUrl)
                .setMediaMetadata(metadata)
                .build()
        }
    }
}
