package com.autoayaz.media.data.model

enum class MediaSourceType(val labelTr: String) {
    LOCAL_AUDIO("Yerel Müzik"),
    LOCAL_VIDEO("Yerel Video"),
    IPTV_M3U("IPTV (M3U)"),
    XTREAM_LIVE("Xtream Canlı"),
    XTREAM_VOD("Xtream Film/Dizi"),
    STALKER_LIVE("Stalker Portal"),
    RADIO("İnternet Radyosu"),
    PODCAST("Podcast"),
    AUDIOBOOK("Sesli Kitap"),
    WEB_MEDIA("Web / YouTube")
}

data class MediaEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val streamUrl: String,
    val sourceType: MediaSourceType,
    val artworkUrl: String? = null,
    val group: String = "Genel",
    val durationMs: Long = 0L,
    val isLive: Boolean = false,
    val isVideo: Boolean = false,
    val epgChannelId: String? = null,
    val extraHeaders: Map<String, String> = emptyMap()
)

enum class PortalType(val labelTr: String) {
    M3U_URL("M3U Çalma Listesi"),
    XTREAM("Xtream Codes"),
    STALKER("Stalker / Ministra Portal")
}

data class PortalConfig(
    val id: String,
    val name: String,
    val type: PortalType,
    val url: String,
    val username: String = "",
    val password: String = "",
    val macAddress: String = "",
    val epgUrl: String = ""
)

data class EpgProgram(
    val channelId: String,
    val title: String,
    val description: String,
    val startEpochMs: Long,
    val endEpochMs: Long
)

data class PodcastFeed(
    val id: String,
    val title: String,
    val feedUrl: String,
    val artworkUrl: String? = null,
    val author: String = ""
)

data class WebBookmark(
    val id: String,
    val title: String,
    val url: String,
    val category: String = "Video"
)

data class AudioSettings(
    val playbackSpeed: Float = 1.0f,
    val bassBoostStrength: Int = 0,     // 0..1000
    val virtualizerStrength: Int = 0,   // 0..1000
    val equalizerPreset: String = "Dengeli"
)

data class PlaybackSnapshot(
    val current: MediaEntry? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isBuffering: Boolean = false,
    val errorMessage: String? = null
)

enum class NavRailSide(val labelTr: String) {
    LEFT("Sol"),
    RIGHT("Sağ")
}
