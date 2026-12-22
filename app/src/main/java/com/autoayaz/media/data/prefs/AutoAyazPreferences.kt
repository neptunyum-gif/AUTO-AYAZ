package com.autoayaz.media.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.autoayaz.media.data.model.AudioSettings
import com.autoayaz.media.data.model.MediaEntry
import com.autoayaz.media.data.model.MediaSourceType
import com.autoayaz.media.data.model.NavRailSide
import com.autoayaz.media.data.model.PodcastFeed
import com.autoayaz.media.data.model.PortalConfig
import com.autoayaz.media.data.model.PortalType
import com.autoayaz.media.data.model.WebBookmark
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.autoAyazDataStore: DataStore<Preferences> by preferencesDataStore(name = "auto_ayaz_prefs")

class AutoAyazPreferences(private val context: Context) {

    private object Keys {
        val SELECTED_CITY = stringPreferencesKey("selected_city")
        val NAV_RAIL_SIDE = stringPreferencesKey("nav_rail_side")
        val REMOTE_PORT = intPreferencesKey("remote_port")
        val SHOW_PRAYER_ON_DASHBOARD = booleanPreferencesKey("show_prayer_on_dashboard")
        val SHOW_WEATHER_ON_DASHBOARD = booleanPreferencesKey("show_weather_on_dashboard")
        val AUTO_RESUME_PLAYBACK = booleanPreferencesKey("auto_resume_playback")
        val PORTALS_JSON = stringPreferencesKey("portals_json")
        val FAVORITES_JSON = stringPreferencesKey("favorites_json")
        val RECENTS_JSON = stringPreferencesKey("recents_json")
        val RESUME_POSITIONS_JSON = stringPreferencesKey("resume_positions_json")
        val PODCASTS_JSON = stringPreferencesKey("podcasts_json")
        val BOOKMARKS_JSON = stringPreferencesKey("bookmarks_json")
        val AUDIO_SPEED = floatPreferencesKey("audio_speed")
        val BASS_BOOST = intPreferencesKey("bass_boost")
        val VIRTUALIZER = intPreferencesKey("virtualizer")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val AUDIO_DELAY_MS = intPreferencesKey("audio_delay_ms")
    }

    val selectedCityFlow: Flow<String> = context.autoAyazDataStore.data.map {
        it[Keys.SELECTED_CITY] ?: "İstanbul"
    }

    val navRailSideFlow: Flow<NavRailSide> = context.autoAyazDataStore.data.map {
        runCatching { NavRailSide.valueOf(it[Keys.NAV_RAIL_SIDE] ?: NavRailSide.LEFT.name) }
            .getOrDefault(NavRailSide.LEFT)
    }

    val showPrayerFlow: Flow<Boolean> = context.autoAyazDataStore.data.map {
        it[Keys.SHOW_PRAYER_ON_DASHBOARD] ?: true
    }

    val showWeatherFlow: Flow<Boolean> = context.autoAyazDataStore.data.map {
        it[Keys.SHOW_WEATHER_ON_DASHBOARD] ?: true
    }

    val autoResumeFlow: Flow<Boolean> = context.autoAyazDataStore.data.map {
        it[Keys.AUTO_RESUME_PLAYBACK] ?: true
    }

    val audioSettingsFlow: Flow<AudioSettings> = context.autoAyazDataStore.data.map {
        AudioSettings(
            playbackSpeed = it[Keys.AUDIO_SPEED] ?: 1.0f,
            bassBoostStrength = it[Keys.BASS_BOOST] ?: 0,
            virtualizerStrength = it[Keys.VIRTUALIZER] ?: 0,
            equalizerPreset = it[Keys.EQ_PRESET] ?: "Dengeli"
        )
    }

    val audioDelayMsFlow: Flow<Int> = context.autoAyazDataStore.data.map {
        it[Keys.AUDIO_DELAY_MS] ?: 0
    }

    val remotePortFlow: Flow<Int> = context.autoAyazDataStore.data.map {
        it[Keys.REMOTE_PORT] ?: 8089
    }

    val portalsFlow: Flow<List<PortalConfig>> = context.autoAyazDataStore.data.map {
        decodePortals(it[Keys.PORTALS_JSON])
    }

    val favoritesFlow: Flow<List<MediaEntry>> = context.autoAyazDataStore.data.map {
        decodeEntries(it[Keys.FAVORITES_JSON])
    }

    val recentsFlow: Flow<List<MediaEntry>> = context.autoAyazDataStore.data.map {
        decodeEntries(it[Keys.RECENTS_JSON])
    }

    val resumePositionsFlow: Flow<Map<String, Long>> = context.autoAyazDataStore.data.map { prefs ->
        val raw = prefs[Keys.RESUME_POSITIONS_JSON] ?: return@map emptyMap()
        runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    put(key, obj.optLong(key, 0L))
                }
            }
        }.getOrDefault(emptyMap())
    }

    val podcastFeedsFlow: Flow<List<PodcastFeed>> = context.autoAyazDataStore.data.map { prefs ->
        val raw = prefs[Keys.PODCASTS_JSON]
        if (raw.isNullOrBlank()) defaultPodcastFeeds()
        else decodePodcasts(raw)
    }

    val bookmarksFlow: Flow<List<WebBookmark>> = context.autoAyazDataStore.data.map { prefs ->
        val raw = prefs[Keys.BOOKMARKS_JSON]
        if (raw.isNullOrBlank()) defaultWebBookmarks()
        else decodeBookmarks(raw)
    }

    suspend fun setSelectedCity(cityName: String) {
        context.autoAyazDataStore.edit { it[Keys.SELECTED_CITY] = cityName }
    }

    suspend fun setNavRailSide(side: NavRailSide) {
        context.autoAyazDataStore.edit { it[Keys.NAV_RAIL_SIDE] = side.name }
    }

    suspend fun setDashboardFlags(showWeather: Boolean, showPrayer: Boolean, autoResume: Boolean) {
        context.autoAyazDataStore.edit {
            it[Keys.SHOW_WEATHER_ON_DASHBOARD] = showWeather
            it[Keys.SHOW_PRAYER_ON_DASHBOARD] = showPrayer
            it[Keys.AUTO_RESUME_PLAYBACK] = autoResume
        }
    }

    suspend fun setAudioSettings(settings: AudioSettings) {
        context.autoAyazDataStore.edit {
            it[Keys.AUDIO_SPEED] = settings.playbackSpeed
            it[Keys.BASS_BOOST] = settings.bassBoostStrength
            it[Keys.VIRTUALIZER] = settings.virtualizerStrength
            it[Keys.EQ_PRESET] = settings.equalizerPreset
        }
    }

    suspend fun setAudioDelayMs(delayMs: Int) {
        context.autoAyazDataStore.edit { it[Keys.AUDIO_DELAY_MS] = delayMs }
    }

    suspend fun savePortal(portal: PortalConfig) {
        context.autoAyazDataStore.edit { prefs ->
            val current = decodePortals(prefs[Keys.PORTALS_JSON]).filterNot { it.id == portal.id }
            prefs[Keys.PORTALS_JSON] = encodePortals(listOf(portal) + current)
        }
    }

    suspend fun deletePortal(portalId: String) {
        context.autoAyazDataStore.edit { prefs ->
            val current = decodePortals(prefs[Keys.PORTALS_JSON]).filterNot { it.id == portalId }
            prefs[Keys.PORTALS_JSON] = encodePortals(current)
        }
    }

    suspend fun toggleFavorite(entry: MediaEntry) {
        context.autoAyazDataStore.edit { prefs ->
            val current = decodeEntries(prefs[Keys.FAVORITES_JSON])
            val updated = if (current.any { it.id == entry.id }) {
                current.filterNot { it.id == entry.id }
            } else {
                (listOf(entry) + current).take(100)
            }
            prefs[Keys.FAVORITES_JSON] = encodeEntries(updated)
        }
    }

    suspend fun recordRecent(entry: MediaEntry) {
        context.autoAyazDataStore.edit { prefs ->
            val current = decodeEntries(prefs[Keys.RECENTS_JSON]).filterNot { it.id == entry.id }
            prefs[Keys.RECENTS_JSON] = encodeEntries((listOf(entry) + current).take(30))
        }
    }

    suspend fun saveResumePosition(mediaId: String, positionMs: Long) {
        if (mediaId.isBlank() || positionMs < 0L) return
        context.autoAyazDataStore.edit { prefs ->
            val obj = runCatching {
                JSONObject(prefs[Keys.RESUME_POSITIONS_JSON] ?: "{}")
            }.getOrDefault(JSONObject())
            obj.put(mediaId, positionMs)
            prefs[Keys.RESUME_POSITIONS_JSON] = obj.toString()
        }
    }

    suspend fun addPodcastFeed(feed: PodcastFeed) {
        context.autoAyazDataStore.edit { prefs ->
            val existing = prefs[Keys.PODCASTS_JSON]?.let { decodePodcasts(it) } ?: defaultPodcastFeeds()
            val updated = listOf(feed) + existing.filterNot { it.feedUrl == feed.feedUrl }
            prefs[Keys.PODCASTS_JSON] = encodePodcasts(updated)
        }
    }

    suspend fun addBookmark(bookmark: WebBookmark) {
        context.autoAyazDataStore.edit { prefs ->
            val existing = prefs[Keys.BOOKMARKS_JSON]?.let { decodeBookmarks(it) } ?: defaultWebBookmarks()
            val updated = listOf(bookmark) + existing.filterNot { it.url == bookmark.url }
            prefs[Keys.BOOKMARKS_JSON] = encodeBookmarks(updated)
        }
    }

    private fun encodePortals(items: List<PortalConfig>): String {
        val arr = JSONArray()
        items.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("type", p.type.name)
                    put("url", p.url)
                    put("username", p.username)
                    put("password", p.password)
                    put("macAddress", p.macAddress)
                    put("epgUrl", p.epgUrl)
                }
            )
        }
        return arr.toString()
    }

    private fun decodePortals(raw: String?): List<PortalConfig> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { idx ->
                val obj = arr.getJSONObject(idx)
                PortalConfig(
                    id = obj.getString("id"),
                    name = obj.optString("name", "Portal"),
                    type = runCatching { PortalType.valueOf(obj.getString("type")) }
                        .getOrDefault(PortalType.M3U_URL),
                    url = obj.optString("url", ""),
                    username = obj.optString("username", ""),
                    password = obj.optString("password", ""),
                    macAddress = obj.optString("macAddress", ""),
                    epgUrl = obj.optString("epgUrl", "")
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeEntries(items: List<MediaEntry>): String {
        val arr = JSONArray()
        items.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("title", e.title)
                    put("subtitle", e.subtitle)
                    put("streamUrl", e.streamUrl)
                    put("sourceType", e.sourceType.name)
                    put("artworkUrl", e.artworkUrl ?: "")
                    put("group", e.group)
                    put("durationMs", e.durationMs)
                    put("isLive", e.isLive)
                    put("isVideo", e.isVideo)
                    put("epgChannelId", e.epgChannelId ?: "")
                }
            )
        }
        return arr.toString()
    }

    private fun decodeEntries(raw: String?): List<MediaEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { idx ->
                val obj = arr.getJSONObject(idx)
                MediaEntry(
                    id = obj.getString("id"),
                    title = obj.optString("title", "Medya"),
                    subtitle = obj.optString("subtitle", ""),
                    streamUrl = obj.optString("streamUrl", ""),
                    sourceType = runCatching { MediaSourceType.valueOf(obj.getString("sourceType")) }
                        .getOrDefault(MediaSourceType.LOCAL_AUDIO),
                    artworkUrl = obj.optString("artworkUrl").ifBlank { null },
                    group = obj.optString("group", "Genel"),
                    durationMs = obj.optLong("durationMs", 0L),
                    isLive = obj.optBoolean("isLive", false),
                    isVideo = obj.optBoolean("isVideo", false),
                    epgChannelId = obj.optString("epgChannelId").ifBlank { null }
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun encodePodcasts(items: List<PodcastFeed>): String {
        val arr = JSONArray()
        items.forEach { f ->
            arr.put(
                JSONObject().apply {
                    put("id", f.id)
                    put("title", f.title)
                    put("feedUrl", f.feedUrl)
                    put("artworkUrl", f.artworkUrl ?: "")
                    put("author", f.author)
                }
            )
        }
        return arr.toString()
    }

    private fun decodePodcasts(raw: String): List<PodcastFeed> = runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { idx ->
            val obj = arr.getJSONObject(idx)
            PodcastFeed(
                id = obj.getString("id"),
                title = obj.optString("title", "Podcast"),
                feedUrl = obj.optString("feedUrl", ""),
                artworkUrl = obj.optString("artworkUrl").ifBlank { null },
                author = obj.optString("author", "")
            )
        }
    }.getOrDefault(defaultPodcastFeeds())

    private fun encodeBookmarks(items: List<WebBookmark>): String {
        val arr = JSONArray()
        items.forEach { b ->
            arr.put(
                JSONObject().apply {
                    put("id", b.id)
                    put("title", b.title)
                    put("url", b.url)
                    put("category", b.category)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeBookmarks(raw: String): List<WebBookmark> = runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { idx ->
            val obj = arr.getJSONObject(idx)
            WebBookmark(
                id = obj.getString("id"),
                title = obj.optString("title", "Site"),
                url = obj.optString("url", ""),
                category = obj.optString("category", "Video")
            )
        }
    }.getOrDefault(defaultWebBookmarks())

    private fun defaultPodcastFeeds(): List<PodcastFeed> = listOf(
        PodcastFeed(
            id = "trt_dinle_tarih",
            title = "TRT Radio / Tarih & Kültür",
            feedUrl = "https://feeds.npr.org/510289/podcast.xml",
            author = "Örnek Akış"
        )
    )

    private fun defaultWebBookmarks(): List<WebBookmark> = listOf(
        WebBookmark("yt", "YouTube", "https://m.youtube.com", "Video"),
        WebBookmark("yt_music", "YouTube Music", "https://music.youtube.com", "Müzik"),
        WebBookmark("trt_izle", "TRT İzle", "https://www.tabii.com", "Canlı TV"),
        WebBookmark("google", "Google", "https://www.google.com", "Web")
    )
}
