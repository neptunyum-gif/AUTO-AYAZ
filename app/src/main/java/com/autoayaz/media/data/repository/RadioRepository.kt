package com.autoayaz.media.data.repository

import com.autoayaz.media.data.model.MediaEntry
import com.autoayaz.media.data.model.MediaSourceType
import com.autoayaz.media.data.network.HttpClientProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.URLEncoder

class RadioRepository {

    suspend fun fetchTurkishStations(limit: Int = 50): Result<List<MediaEntry>> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://de1.api.radio-browser.info/json/stations/bycountrycodeexact/TR" +
                "?order=clickcount&reverse=true&hidebroken=true&limit=$limit"
            parseStations(HttpClientProvider.getText(url))
        }
    }

    suspend fun searchStations(query: String, limit: Int = 40): Result<List<MediaEntry>> = withContext(Dispatchers.IO) {
        runCatching {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val url = "https://de1.api.radio-browser.info/json/stations/search" +
                "?name=$encoded&order=clickcount&reverse=true&hidebroken=true&limit=$limit"
            parseStations(HttpClientProvider.getText(url))
        }
    }

    private fun parseStations(rawJson: String): List<MediaEntry> {
        val arr = JSONArray(rawJson)
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val uuid = obj.optString("stationuuid").ifBlank { "$i" }
                val name = obj.optString("name").trim().ifBlank { continue }
                val streamUrl = obj.optString("url_resolved").ifBlank {
                    obj.optString("url")
                }.trim()
                if (streamUrl.isBlank()) continue
                val tags = obj.optString("tags").split(",").take(2)
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
                val bitrate = obj.optInt("bitrate", 0)
                val subtitle = listOfNotNull(
                    tags.ifBlank { obj.optString("country", "Türkiye") },
                    if (bitrate > 0) "$bitrate kbps" else null
                ).joinToString(" • ")
                val favicon = obj.optString("favicon").ifBlank { null }
                add(
                    MediaEntry(
                        id = "radio_$uuid",
                        title = name,
                        subtitle = subtitle,
                        streamUrl = streamUrl,
                        sourceType = MediaSourceType.RADIO,
                        artworkUrl = favicon,
                        group = obj.optString("country", "Türkiye"),
                        isLive = true,
                        isVideo = false
                    )
                )
            }
        }
    }
}
