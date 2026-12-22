package com.autoayaz.media.media

import android.app.PendingIntent
import android.content.Intent
import android.media.audiofx.BassBoost
import android.media.audiofx.Virtualizer
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import com.autoayaz.media.AutoAyazApp
import com.autoayaz.media.MainActivity
import com.autoayaz.media.data.model.MediaEntry
import com.autoayaz.media.media.MediaControllerBridge.Companion.toMediaItem
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class AutoAyazMediaService : MediaLibraryService() {

    private var player: ExoPlayer? = null
    private var mediaLibrarySession: MediaLibrarySession? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val libraryCallback = object : MediaLibrarySession.Callback {

        override fun onGetLibraryRoot(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<MediaItem>> {
            val root = MediaItem.Builder()
                .setMediaId(ROOT_ID)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle("AUTO-AYAZ")
                        .setIsBrowsable(true)
                        .setIsPlayable(false)
                        .build()
                )
                .build()
            return Futures.immediateFuture(LibraryResult.ofItem(root, params))
        }

        override fun onGetChildren(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            parentId: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
            val app = application as AutoAyazApp
            val children: List<MediaItem> = when (parentId) {
                ROOT_ID -> listOf(
                    folderItem(NODE_FAVORITES, "Favoriler"),
                    folderItem(NODE_RECENTS, "Son Oynatılanlar"),
                    folderItem(NODE_RADIO, "Canlı Radyo"),
                    folderItem(NODE_IPTV, "IPTV Kanalları"),
                    folderItem(NODE_LOCAL, "Yerel Müzik")
                )

                NODE_FAVORITES -> runBlocking {
                    app.container.preferences.favoritesFlow.first()
                }.map { it.toMediaItem() }

                NODE_RECENTS -> runBlocking {
                    app.container.preferences.recentsFlow.first()
                }.map { it.toMediaItem() }

                NODE_RADIO -> app.container.cachedRadio.value.take(50).map { it.toMediaItem() }
                NODE_IPTV -> app.container.cachedIptv.value.take(50).map { it.toMediaItem() }
                NODE_LOCAL -> app.container.cachedLocalAudio.value.take(50).map { it.toMediaItem() }
                else -> emptyList()
            }
            return Futures.immediateFuture(
                LibraryResult.ofItemList(ImmutableList.copyOf(children), params)
            )
        }

        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>
        ): ListenableFuture<MutableList<MediaItem>> {
            val app = application as AutoAyazApp
            val allKnown: List<MediaEntry> =
                app.container.cachedRadio.value +
                    app.container.cachedIptv.value +
                    app.container.cachedLocalAudio.value +
                    runBlocking {
                        app.container.preferences.favoritesFlow.first() +
                            app.container.preferences.recentsFlow.first()
                    }
            val resolved = mediaItems.map { requested ->
                val match = allKnown.firstOrNull { it.id == requested.mediaId }
                match?.toMediaItem() ?: requested
            }.toMutableList()
            return Futures.immediateFuture(resolved)
        }
    }

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val exoPlayer = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
        player = exoPlayer

        runCatching {
            bassBoost = BassBoost(0, exoPlayer.audioSessionId)
            virtualizer = Virtualizer(0, exoPlayer.audioSessionId)
        }

        val sessionActivityIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        mediaLibrarySession = MediaLibrarySession.Builder(this, exoPlayer, libraryCallback)
            .setSessionActivity(sessionActivityIntent)
            .build()

        val app = application as AutoAyazApp
        serviceScope.launch {
            app.container.preferences.audioSettingsFlow.collectLatest { settings ->
                exoPlayer.setPlaybackSpeed(settings.playbackSpeed.coerceIn(0.5f, 2.5f))
                runCatching {
                    bassBoost?.enabled = settings.bassBoostStrength > 0
                    bassBoost?.setStrength(settings.bassBoostStrength.coerceIn(0, 1000).toShort())
                    virtualizer?.enabled = settings.virtualizerStrength > 0
                    virtualizer?.setStrength(settings.virtualizerStrength.coerceIn(0, 1000).toShort())
                }
            }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? =
        mediaLibrarySession

    override fun onDestroy() {
        serviceScope.cancel()
        runCatching {
            bassBoost?.release()
            virtualizer?.release()
        }
        mediaLibrarySession?.run {
            player.release()
            release()
        }
        mediaLibrarySession = null
        player = null
        super.onDestroy()
    }

    private fun folderItem(id: String, title: String): MediaItem =
        MediaItem.Builder()
            .setMediaId(id)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setIsBrowsable(true)
                    .setIsPlayable(false)
                    .build()
            )
            .build()

    companion object {
        const val ROOT_ID = "auto_ayaz_root"
        const val NODE_FAVORITES = "node_favorites"
        const val NODE_RECENTS = "node_recents"
        const val NODE_RADIO = "node_radio"
        const val NODE_IPTV = "node_iptv"
        const val NODE_LOCAL = "node_local"
    }
}
