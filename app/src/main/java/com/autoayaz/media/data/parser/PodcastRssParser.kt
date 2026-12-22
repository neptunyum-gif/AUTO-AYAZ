package com.autoayaz.media.data.parser

import com.autoayaz.media.data.model.MediaEntry
import com.autoayaz.media.data.model.MediaSourceType
import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.StringReader
import javax.xml.parsers.DocumentBuilderFactory

object PodcastRssParser {
    fun parse(
        xml: String,
        feedTitle: String,
        sourceType: MediaSourceType = MediaSourceType.PODCAST
    ): List<MediaEntry> {
        if (xml.isBlank()) return emptyList()
        return runCatching {
            val factory = DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = false
            }
            val doc = factory.newDocumentBuilder().parse(InputSource(StringReader(xml)))
            val items = doc.getElementsByTagName("item")
            buildList {
                for (i in 0 until items.length) {
                    val el = items.item(i) as? Element ?: continue
                    val title = el.getElementsByTagName("title").item(0)?.textContent?.trim().orEmpty()
                    val enclosure = el.getElementsByTagName("enclosure").item(0) as? Element
                    val url = enclosure?.getAttribute("url")?.trim().orEmpty()
                    val pubDate = el.getElementsByTagName("pubDate").item(0)?.textContent?.trim().orEmpty()
                    val imageEl = el.getElementsByTagName("itunes:image").item(0) as? Element
                    val artwork = imageEl?.getAttribute("href")?.trim()?.ifBlank { null }

                    if (title.isNotBlank() && url.isNotBlank()) {
                        add(
                            MediaEntry(
                                id = "rss_${url.hashCode()}",
                                title = title,
                                subtitle = if (pubDate.isNotBlank()) "$feedTitle • $pubDate" else feedTitle,
                                streamUrl = url,
                                sourceType = sourceType,
                                artworkUrl = artwork,
                                group = feedTitle,
                                isLive = false,
                                isVideo = false
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }
}
