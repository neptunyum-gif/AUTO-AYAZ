package com.autoayaz.media.data.repository

import com.autoayaz.media.data.model.MediaEntry
import com.autoayaz.media.data.model.MediaSourceType
import com.autoayaz.media.data.model.PodcastFeed
import com.autoayaz.media.data.network.HttpClientProvider
import com.autoayaz.media.data.parser.PodcastRssParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

class AudiobookRepository {

    suspend fun loadPodcastEpisodes(feed: PodcastFeed): Result<List<MediaEntry>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val xml = HttpClientProvider.getText(feed.feedUrl)
                PodcastRssParser.parse(xml, feed.title, MediaSourceType.PODCAST)
            }
        }

    suspend fun fetchLibriVoxAudiobooks(limit: Int = 20): Result<List<MediaEntry>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = "https://librivox.org/api/feed/audiobooks/?format=json&limit=$limit"
                val root = JSONObject(HttpClientProvider.getText(url))
                val books = root.optJSONArray("books") ?: return@runCatching emptyList()
                buildList {
                    for (i in 0 until books.length()) {
                        val b = books.getJSONObject(i)
                        val id = b.optString("id")
                        val title = b.optString("title", "Sesli Kitap")
                        val rssUrl = b.optString("url_rss").trim()
                        if (rssUrl.isBlank()) continue
                        val authors = b.optJSONArray("authors")?.let { arr ->
                            (0 until arr.length()).mapNotNull { idx ->
                                val a = arr.optJSONObject(idx) ?: return@mapNotNull null
                                "${a.optString("first_name")} ${a.optString("last_name")}".trim()
                                    .ifBlank { null }
                            }.joinToString(", ")
                        }.orEmpty()
                        add(
                            MediaEntry(
                                id = "librivox_$id",
                                title = title,
                                subtitle = authors.ifBlank { "LibriVox • ${b.optString("language", "Sesli Kitap")}" },
                                streamUrl = rssUrl,
                                sourceType = MediaSourceType.AUDIOBOOK,
                                group = b.optString("language", "Genel"),
                                isLive = false,
                                isVideo = false
                            )
                        )
                    }
                }
            }
        }

    suspend fun resolveAudiobookChapters(book: MediaEntry): Result<List<MediaEntry>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val xml = HttpClientProvider.getText(book.streamUrl)
                PodcastRssParser.parse(xml, book.title, MediaSourceType.AUDIOBOOK)
            }
        }
}
