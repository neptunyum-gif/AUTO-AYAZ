package com.autoayaz.media.data.repository

import com.autoayaz.media.data.model.EpgProgram
import com.autoayaz.media.data.model.MediaEntry
import com.autoayaz.media.data.model.MediaSourceType
import com.autoayaz.media.data.model.PortalConfig
import com.autoayaz.media.data.model.PortalType
import com.autoayaz.media.data.network.HttpClientProvider
import com.autoayaz.media.data.parser.M3uParser
import com.autoayaz.media.data.parser.XmlTvParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

object XtreamUrlBuilder {
    fun normalizeBaseUrl(rawUrl: String): String = rawUrl.trim().trimEnd('/')

    fun apiUrl(baseUrl: String, username: String, password: String, action: String): String {
        val base = normalizeBaseUrl(baseUrl)
        val u = URLEncoder.encode(username, "UTF-8")
        val p = URLEncoder.encode(password, "UTF-8")
        return "$base/player_api.php?username=$u&password=$p&action=$action"
    }

    fun liveStreamUrl(baseUrl: String, username: String, password: String, streamId: String, ext: String = "m3u8"): String =
        "${normalizeBaseUrl(baseUrl)}/live/$username/$password/$streamId.$ext"

    fun vodStreamUrl(baseUrl: String, username: String, password: String, streamId: String, ext: String = "mp4"): String =
        "${normalizeBaseUrl(baseUrl)}/movie/$username/$password/$streamId.$ext"

    fun xmlTvUrl(baseUrl: String, username: String, password: String): String =
        "${normalizeBaseUrl(baseUrl)}/xmltv.php?username=$username&password=$password"
}

class IptvRepository {

    suspend fun loadPortal(portal: PortalConfig): Result<List<MediaEntry>> = withContext(Dispatchers.IO) {
        runCatching {
            when (portal.type) {
                PortalType.M3U_URL -> {
                    val body = HttpClientProvider.getText(portal.url.trim())
                    M3uParser.parse(body, portalPrefix = portal.id)
                }

                PortalType.XTREAM -> loadXtreamPortal(portal)

                PortalType.STALKER -> loadStalkerPortal(portal)
            }
        }
    }

    suspend fun loadEpg(epgUrl: String): Result<List<EpgProgram>> = withContext(Dispatchers.IO) {
        runCatching {
            if (epgUrl.isBlank()) return@runCatching emptyList()
            val xml = HttpClientProvider.getText(epgUrl.trim())
            XmlTvParser.parse(xml)
        }
    }

    private fun loadXtreamPortal(portal: PortalConfig): List<MediaEntry> {
        val categoryMap = fetchXtreamCategories(
            portal.url, portal.username, portal.password, "get_live_categories"
        )
        val liveRaw = HttpClientProvider.getText(
            XtreamUrlBuilder.apiUrl(portal.url, portal.username, portal.password, "get_live_streams")
        )
        val liveEntries = parseXtreamStreams(
            rawJson = liveRaw,
            portal = portal,
            categoryMap = categoryMap,
            isLive = true
        )

        val vodRaw = runCatching {
            HttpClientProvider.getText(
                XtreamUrlBuilder.apiUrl(portal.url, portal.username, portal.password, "get_vod_streams")
            )
        }.getOrDefault("[]")
        val vodCategories = runCatching {
            fetchXtreamCategories(portal.url, portal.username, portal.password, "get_vod_categories")
        }.getOrDefault(emptyMap())
        val vodEntries = parseXtreamStreams(
            rawJson = vodRaw,
            portal = portal,
            categoryMap = vodCategories,
            isLive = false
        ).take(200)

        return liveEntries + vodEntries
    }

    private fun fetchXtreamCategories(
        baseUrl: String,
        user: String,
        pass: String,
        action: String
    ): Map<String, String> = runCatching {
        val raw = HttpClientProvider.getText(XtreamUrlBuilder.apiUrl(baseUrl, user, pass, action))
        val arr = JSONArray(raw)
        buildMap {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                put(obj.optString("category_id"), obj.optString("category_name", "Genel"))
            }
        }
    }.getOrDefault(emptyMap())

    private fun parseXtreamStreams(
        rawJson: String,
        portal: PortalConfig,
        categoryMap: Map<String, String>,
        isLive: Boolean
    ): List<MediaEntry> {
        val arr = JSONArray(rawJson)
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val streamId = obj.optString("stream_id").ifBlank { continue }
                val name = obj.optString("name", "Yayın $streamId")
                val catId = obj.optString("category_id")
                val group = categoryMap[catId] ?: if (isLive) "Canlı TV" else "Film"
                val icon = obj.optString("stream_icon").ifBlank { null }
                val epgId = obj.optString("epg_channel_id").ifBlank { null }
                val ext = obj.optString("container_extension", if (isLive) "m3u8" else "mp4")
                    .ifBlank { if (isLive) "m3u8" else "mp4" }
                val streamUrl = if (isLive) {
                    XtreamUrlBuilder.liveStreamUrl(portal.url, portal.username, portal.password, streamId, ext)
                } else {
                    XtreamUrlBuilder.vodStreamUrl(portal.url, portal.username, portal.password, streamId, ext)
                }
                add(
                    MediaEntry(
                        id = "${portal.id}_${if (isLive) "live" else "vod"}_$streamId",
                        title = name,
                        subtitle = "${portal.name} • $group",
                        streamUrl = streamUrl,
                        sourceType = if (isLive) MediaSourceType.XTREAM_LIVE else MediaSourceType.XTREAM_VOD,
                        artworkUrl = icon,
                        group = group,
                        isLive = isLive,
                        isVideo = true,
                        epgChannelId = epgId
                    )
                )
            }
        }
    }

    private fun loadStalkerPortal(portal: PortalConfig): List<MediaEntry> {
        val base = portal.url.trim().trimEnd('/')
        val macEncoded = URLEncoder.encode(portal.macAddress.trim(), "UTF-8")
        val headers = mapOf(
            "Cookie" to "mac=$macEncoded; stb_lang=tr; timezone=Europe/Istanbul",
            "X-User-Agent" to "Model: MAG250; Link: WiFi"
        )
        val endpoint = if (base.contains("portal.php") || base.contains("load.php")) {
            base
        } else {
            "$base/portal.php"
        }
        val handshakeRaw = HttpClientProvider.getText(
            "$endpoint?type=stb&action=handshake&JsHttpRequest=1-xml",
            headers = headers
        )
        val token = JSONObject(handshakeRaw).optJSONObject("js")?.optString("token").orEmpty()
        val authHeaders = if (token.isNotBlank()) {
            headers + ("Authorization" to "Bearer $token")
        } else {
            headers
        }

        val channelsRaw = HttpClientProvider.getText(
            "$endpoint?type=itv&action=get_all_channels&JsHttpRequest=1-xml",
            headers = authHeaders
        )
        val data = JSONObject(channelsRaw).optJSONObject("js")?.optJSONArray("data") ?: JSONArray()
        return buildList {
            for (i in 0 until data.length()) {
                val obj = data.getJSONObject(i)
                val id = obj.optString("id").ifBlank { "$i" }
                val name = obj.optString("name", "Kanal $id")
                val cmd = obj.optString("cmd")
                    .removePrefix("ffmpeg ")
                    .removePrefix("ffrt ")
                    .trim()
                if (cmd.isBlank()) continue
                val logo = obj.optString("logo").ifBlank { null }
                add(
                    MediaEntry(
                        id = "${portal.id}_stb_$id",
                        title = name,
                        subtitle = portal.name,
                        streamUrl = cmd,
                        sourceType = MediaSourceType.STALKER_LIVE,
                        artworkUrl = logo,
                        group = "Stalker Canlı",
                        isLive = true,
                        isVideo = true,
                        extraHeaders = authHeaders
                    )
                )
            }
        }
    }
}
