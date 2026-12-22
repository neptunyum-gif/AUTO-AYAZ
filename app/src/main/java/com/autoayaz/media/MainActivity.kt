package com.autoayaz.media

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.autoayaz.media.data.model.EpgProgram
import com.autoayaz.media.data.model.MediaEntry
import com.autoayaz.media.data.model.NavRailSide
import com.autoayaz.media.mirror.MirrorForegroundService
import com.autoayaz.media.remote.PhoneRemoteService
import com.autoayaz.media.ui.AyazDestination
import com.autoayaz.media.ui.MiniPlayerBar
import com.autoayaz.media.ui.screens.DashboardScreen
import com.autoayaz.media.ui.screens.IptvScreen
import com.autoayaz.media.ui.screens.LocalMediaScreen
import com.autoayaz.media.ui.screens.RadioPodcastScreen
import com.autoayaz.media.ui.screens.ToolsAndSettingsScreen
import com.autoayaz.media.ui.screens.VideoPlayerOverlay
import com.autoayaz.media.ui.screens.WebMediaScreen
import com.autoayaz.media.ui.theme.AutoAyazColors
import com.autoayaz.media.ui.theme.AutoAyazTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as AutoAyazApp).container
        container.playbackBridge.ensureConnected()
        setContent {
            AutoAyazTheme {
                AutoAyazRoot(container = container)
            }
        }
    }
}

@Composable
private fun AutoAyazRoot(container: AppContainer) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    var activeTab by remember { mutableStateOf(AyazDestination.DASHBOARD) }
    var showVideoOverlay by remember { mutableStateOf(false) }

    val selectedCity by container.preferences.selectedCityFlow.collectAsState(initial = "İstanbul")
    val navRailSide by container.preferences.navRailSideFlow.collectAsState(initial = NavRailSide.LEFT)
    val showWeather by container.preferences.showWeatherFlow.collectAsState(initial = true)
    val showPrayer by container.preferences.showPrayerFlow.collectAsState(initial = true)
    val autoResume by container.preferences.autoResumeFlow.collectAsState(initial = true)
    val audioSettings by container.preferences.audioSettingsFlow.collectAsState(
        initial = com.autoayaz.media.data.model.AudioSettings()
    )
    val audioDelayMs by container.preferences.audioDelayMsFlow.collectAsState(initial = 0)
    val portals by container.preferences.portalsFlow.collectAsState(initial = emptyList())
    val favorites by container.preferences.favoritesFlow.collectAsState(initial = emptyList())
    val recents by container.preferences.recentsFlow.collectAsState(initial = emptyList())
    val podcastFeeds by container.preferences.podcastFeedsFlow.collectAsState(initial = emptyList())
    val bookmarks by container.preferences.bookmarksFlow.collectAsState(initial = emptyList())

    val weather by container.weather.collectAsState()
    val prayerTimes by container.prayerTimes.collectAsState()
    val snapshot by container.playbackBridge.snapshot.collectAsState()
    val iptvChannels by container.cachedIptv.collectAsState()
    val radioStations by container.cachedRadio.collectAsState()
    val mirrorActive by container.mirrorActive.collectAsState()
    val remoteRunning by container.remoteRunning.collectAsState()
    val remoteUrl by container.remoteUrl.collectAsState()

    var localAudio by remember { mutableStateOf<List<MediaEntry>>(emptyList()) }
    var localVideo by remember { mutableStateOf<List<MediaEntry>>(emptyList()) }
    var epgPrograms by remember { mutableStateOf<List<EpgProgram>>(emptyList()) }
    var podcastEpisodes by remember { mutableStateOf<List<MediaEntry>>(emptyList()) }
    var audiobooks by remember { mutableStateOf<List<MediaEntry>>(emptyList()) }
    var iptvLoading by remember { mutableStateOf(false) }
    var iptvError by remember { mutableStateOf<String?>(null) }
    var radioLoading by remember { mutableStateOf(false) }

    val favoriteIds = remember(favorites) { favorites.map { it.id }.toSet() }

    val mediaPermissions = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.READ_MEDIA_AUDIO, Manifest.permission.READ_MEDIA_VIDEO)
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    var hasMediaPermission by remember {
        mutableStateOf(
            mediaPermissions.all {
                ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
            }
        )
    }

    fun scanLocalMedia() {
        scope.launch {
            val audio = container.localMediaRepository.scanAudio()
            val video = container.localMediaRepository.scanVideos()
            localAudio = audio
            localVideo = video
            container.updateLocalAudioCache(audio)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasMediaPermission = result.values.all { it }
        if (hasMediaPermission) scanLocalMedia()
    }

    val mirrorLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            MirrorForegroundService.start(context)
        }
    }

    LaunchedEffect(hasMediaPermission) {
        if (hasMediaPermission) scanLocalMedia()
    }

    val playHandler: (MediaEntry, List<MediaEntry>) -> Unit = { entry, queue ->
        container.playbackBridge.playEntry(entry, queue)
        if (entry.isVideo) showVideoOverlay = true
    }

    val navContent: @Composable () -> Unit = {
        AyazDestination.entries.forEach { dest ->
            NavigationRailItem(
                selected = activeTab == dest,
                onClick = { activeTab = dest },
                icon = { Icon(dest.icon, contentDescription = dest.labelTr) },
                label = { Text(dest.labelTr) }
            )
        }
    }

    val bodyContent: @Composable (Modifier) -> Unit = { mod ->
        Box(modifier = mod.fillMaxSize()) {
            when (activeTab) {
                AyazDestination.DASHBOARD -> DashboardScreen(
                    cityName = selectedCity,
                    weather = weather,
                    prayerTimes = prayerTimes,
                    showWeather = showWeather,
                    showPrayer = showPrayer,
                    favorites = favorites,
                    recents = recents,
                    mirrorActive = mirrorActive,
                    remoteUrl = remoteUrl,
                    onNavigate = { activeTab = it },
                    onPlayEntry = playHandler,
                    onRefreshLifestyle = { container.refreshLifestyle(selectedCity) }
                )

                AyazDestination.LOCAL -> LocalMediaScreen(
                    audioItems = localAudio,
                    videoItems = localVideo,
                    favoriteIds = favoriteIds,
                    hasPermission = hasMediaPermission,
                    onRequestPermission = { permissionLauncher.launch(mediaPermissions) },
                    onRescan = { scanLocalMedia() },
                    onPlay = playHandler,
                    onToggleFavorite = { entry -> scope.launch { container.preferences.toggleFavorite(entry) } }
                )

                AyazDestination.IPTV -> IptvScreen(
                    portals = portals,
                    channels = iptvChannels,
                    epgPrograms = epgPrograms,
                    isLoading = iptvLoading,
                    errorText = iptvError,
                    favoriteIds = favoriteIds,
                    onSavePortal = { portal -> scope.launch { container.preferences.savePortal(portal) } },
                    onDeletePortal = { id -> scope.launch { container.preferences.deletePortal(id) } },
                    onLoadPortal = { portal ->
                        scope.launch {
                            iptvLoading = true
                            iptvError = null
                            container.iptvRepository.loadPortal(portal)
                                .onSuccess { container.updateIptvCache(it) }
                                .onFailure { iptvError = "Portal yüklenemedi: ${it.localizedMessage}" }
                            if (portal.epgUrl.isNotBlank()) {
                                container.iptvRepository.loadEpg(portal.epgUrl)
                                    .onSuccess { epgPrograms = it }
                            }
                            iptvLoading = false
                        }
                    },
                    onPlay = playHandler,
                    onToggleFavorite = { entry -> scope.launch { container.preferences.toggleFavorite(entry) } }
                )

                AyazDestination.RADIO -> RadioPodcastScreen(
                    radioStations = radioStations,
                    podcastFeeds = podcastFeeds,
                    podcastEpisodes = podcastEpisodes,
                    audiobooks = audiobooks,
                    isLoading = radioLoading,
                    favoriteIds = favoriteIds,
                    onSearchRadio = { query ->
                        scope.launch {
                            radioLoading = true
                            val result = if (query.isBlank()) {
                                container.radioRepository.fetchTurkishStations(50)
                            } else {
                                container.radioRepository.searchStations(query)
                            }
                            result.onSuccess { container.updateRadioCache(it) }
                            radioLoading = false
                        }
                    },
                    onLoadPodcastFeed = { feed ->
                        scope.launch {
                            radioLoading = true
                            container.audiobookRepository.loadPodcastEpisodes(feed)
                                .onSuccess { podcastEpisodes = it }
                            radioLoading = false
                        }
                    },
                    onAddPodcastFeed = { feed -> scope.launch { container.preferences.addPodcastFeed(feed) } },
                    onLoadAudiobooks = {
                        scope.launch {
                            radioLoading = true
                            container.audiobookRepository.fetchLibriVoxAudiobooks()
                                .onSuccess { audiobooks = it }
                            radioLoading = false
                        }
                    },
                    onOpenAudiobook = { book ->
                        scope.launch {
                            radioLoading = true
                            container.audiobookRepository.resolveAudiobookChapters(book)
                                .onSuccess { chapters ->
                                    if (chapters.isNotEmpty()) {
                                        playHandler(chapters.first(), chapters)
                                    }
                                }
                            radioLoading = false
                        }
                    },
                    onPlay = playHandler,
                    onToggleFavorite = { entry -> scope.launch { container.preferences.toggleFavorite(entry) } }
                )

                AyazDestination.WEB -> WebMediaScreen(
                    bookmarks = bookmarks,
                    onAddBookmark = { bm -> scope.launch { container.preferences.addBookmark(bm) } }
                )

                AyazDestination.SETTINGS -> ToolsAndSettingsScreen(
                    selectedCity = selectedCity,
                    navRailSide = navRailSide,
                    showWeather = showWeather,
                    showPrayer = showPrayer,
                    autoResume = autoResume,
                    audioSettings = audioSettings,
                    audioDelayMs = audioDelayMs,
                    mirrorActive = mirrorActive,
                    remoteRunning = remoteRunning,
                    remoteUrl = remoteUrl,
                    onSelectCity = { city ->
                        scope.launch {
                            container.preferences.setSelectedCity(city)
                            container.refreshLifestyle(city)
                        }
                    },
                    onNavRailSideChange = { side ->
                        scope.launch { container.preferences.setNavRailSide(side) }
                    },
                    onDashboardFlagsChange = { w, p, r ->
                        scope.launch { container.preferences.setDashboardFlags(w, p, r) }
                    },
                    onAudioSettingsChange = { settings ->
                        scope.launch {
                            container.preferences.setAudioSettings(settings)
                            container.playbackBridge.setPlaybackSpeed(settings.playbackSpeed)
                        }
                    },
                    onAudioDelayChange = { ms ->
                        scope.launch { container.preferences.setAudioDelayMs(ms) }
                    },
                    onToggleMirror = {
                        if (mirrorActive) {
                            MirrorForegroundService.stop(context)
                        } else {
                            val mgr = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                            mirrorLauncher.launch(mgr.createScreenCaptureIntent())
                        }
                    },
                    onToggleRemote = {
                        if (remoteRunning) {
                            PhoneRemoteService.stop(context)
                        } else {
                            PhoneRemoteService.start(context)
                        }
                    }
                )
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(AutoAyazColors.Background)) {
        Scaffold(
            containerColor = AutoAyazColors.Background,
            bottomBar = {
                Column {
                    MiniPlayerBar(
                        snapshot = snapshot,
                        onTogglePlay = { container.playbackBridge.togglePlayPause() },
                        onPrev = { container.playbackBridge.skipPrevious() },
                        onNext = { container.playbackBridge.skipNext() },
                        onOpenVideo = { showVideoOverlay = true }
                    )
                    if (!isLandscape) {
                        NavigationBar(containerColor = AutoAyazColors.Surface) {
                            AyazDestination.entries.forEach { dest ->
                                NavigationBarItem(
                                    selected = activeTab == dest,
                                    onClick = { activeTab = dest },
                                    icon = { Icon(dest.icon, contentDescription = dest.labelTr) },
                                    label = { Text(dest.labelTr) }
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (navRailSide == NavRailSide.LEFT) {
                        NavigationRail(containerColor = AutoAyazColors.Surface) { navContent() }
                    }
                    bodyContent(Modifier.weight(1f))
                    if (navRailSide == NavRailSide.RIGHT) {
                        NavigationRail(containerColor = AutoAyazColors.Surface) { navContent() }
                    }
                }
            } else {
                bodyContent(Modifier.padding(innerPadding))
            }
        }

        if (showVideoOverlay) {
            VideoPlayerOverlay(
                player = container.playbackBridge.getPlayerOrNull(),
                onClose = { showVideoOverlay = false }
            )
        }
    }
}
