package com.autoayaz.media

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.autoayaz.media.data.model.MediaEntry
import com.autoayaz.media.data.model.PrayerTimes
import com.autoayaz.media.data.model.TurkishCities
import com.autoayaz.media.data.model.WeatherInfo
import com.autoayaz.media.data.prefs.AutoAyazPreferences
import com.autoayaz.media.data.repository.AudiobookRepository
import com.autoayaz.media.data.repository.IptvRepository
import com.autoayaz.media.data.repository.LifestyleRepository
import com.autoayaz.media.data.repository.LocalMediaRepository
import com.autoayaz.media.data.repository.RadioRepository
import com.autoayaz.media.media.MediaControllerBridge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AppContainer(val application: Application) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val preferences = AutoAyazPreferences(application)
    val iptvRepository = IptvRepository()
    val radioRepository = RadioRepository()
    val localMediaRepository = LocalMediaRepository(application)
    val lifestyleRepository = LifestyleRepository()
    val audiobookRepository = AudiobookRepository()
    val playbackBridge = MediaControllerBridge(application, preferences)

    private val _weather = MutableStateFlow<WeatherInfo?>(null)
    val weather: StateFlow<WeatherInfo?> = _weather.asStateFlow()

    private val _prayerTimes = MutableStateFlow<PrayerTimes?>(null)
    val prayerTimes: StateFlow<PrayerTimes?> = _prayerTimes.asStateFlow()

    private val _cachedIptv = MutableStateFlow<List<MediaEntry>>(emptyList())
    val cachedIptv: StateFlow<List<MediaEntry>> = _cachedIptv.asStateFlow()

    private val _cachedRadio = MutableStateFlow<List<MediaEntry>>(emptyList())
    val cachedRadio: StateFlow<List<MediaEntry>> = _cachedRadio.asStateFlow()

    private val _cachedLocalAudio = MutableStateFlow<List<MediaEntry>>(emptyList())
    val cachedLocalAudio: StateFlow<List<MediaEntry>> = _cachedLocalAudio.asStateFlow()

    private val _mirrorActive = MutableStateFlow(false)
    val mirrorActive: StateFlow<Boolean> = _mirrorActive.asStateFlow()

    private val _remoteRunning = MutableStateFlow(false)
    val remoteRunning: StateFlow<Boolean> = _remoteRunning.asStateFlow()

    private val _remoteUrl = MutableStateFlow<String?>(null)
    val remoteUrl: StateFlow<String?> = _remoteUrl.asStateFlow()

    fun updateIptvCache(items: List<MediaEntry>) {
        _cachedIptv.value = items
    }

    fun updateRadioCache(items: List<MediaEntry>) {
        _cachedRadio.value = items
    }

    fun updateLocalAudioCache(items: List<MediaEntry>) {
        _cachedLocalAudio.value = items
    }

    fun setMirrorActive(active: Boolean) {
        _mirrorActive.value = active
    }

    fun setRemoteState(running: Boolean, url: String?) {
        _remoteRunning.value = running
        _remoteUrl.value = url
    }

    fun refreshLifestyle(forceCityName: String? = null) {
        scope.launch {
            val cityName = forceCityName ?: preferences.selectedCityFlow.first()
            val city = TurkishCities.findByName(cityName)
            lifestyleRepository.fetchWeather(city).onSuccess { _weather.value = it }
            lifestyleRepository.fetchPrayerTimes(city).onSuccess { _prayerTimes.value = it }
        }
    }

    fun preloadRadioIfEmpty() {
        if (_cachedRadio.value.isNotEmpty()) return
        scope.launch {
            radioRepository.fetchTurkishStations(40).onSuccess { _cachedRadio.value = it }
        }
    }
}

class AutoAyazApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        createNotificationChannels()
        container.refreshLifestyle()
        container.preloadRadioIfEmpty()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_PLAYBACK,
                    getString(R.string.notification_channel_playback),
                    NotificationManager.IMPORTANCE_LOW
                )
            )
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_MIRROR,
                    getString(R.string.notification_channel_mirror),
                    NotificationManager.IMPORTANCE_LOW
                )
            )
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_REMOTE,
                    getString(R.string.notification_channel_remote),
                    NotificationManager.IMPORTANCE_LOW
                )
            )
        }
    }

    companion object {
        const val CHANNEL_PLAYBACK = "auto_ayaz_playback"
        const val CHANNEL_MIRROR = "auto_ayaz_mirror"
        const val CHANNEL_REMOTE = "auto_ayaz_remote"
    }
}
