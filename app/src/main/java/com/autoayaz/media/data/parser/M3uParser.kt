package com.autoayaz.media.data.parser

import com.autoayaz.media.data.model.MediaEntry
import com.autoayaz.media.data.model.MediaSourceType

object M3uParser {
    private val attrRegex = Regex("([a-zA-Z0-9_-]+)=\"([^\"]*)\"")

    fun parse(content: String, portalPrefix: String = "m3u"): List<MediaEntry> {
        val result = mutableListOf<MediaEntry>()
        val lines = content.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()

        var pendingTitle = ""
        var pendingGroup = "Genel"
        var pendingLogo: String? = null
        var pendingEpgId: String? = null
        var index = 0

        for (line in lines) {
            when {
                line.startsWith("#EXTINF", ignoreCase = true) -> {
                    val attrs = attrRegex.findAll(line).associate {
                        it.groupValues[1].lowercase() to it.groupValues[2]
                    }
                    val commaIndex = line.lastIndexOf(',')
                    val displayName = if (commaIndex in 0 until line.lastIndex) {
                        line.substring(commaIndex + 1).trim()
                    } else {
                        attrs["tvg-name"].orEmpty()
                    }
                    pendingTitle = displayName.ifBlank { "Kanal ${index + 1}" }
                    pendingGroup = attrs["group-title"].orEmpty().ifBlank { "Genel" }
                    pendingLogo = attrs["tvg-logo"].orEmpty().ifBlank { null }
                    pendingEpgId = attrs["tvg-id"].orEmpty().ifBlank { null }
                }

                line.startsWith("#") -> continue

                line.startsWith("http://", ignoreCase = true) ||
                    line.startsWith("https://", ignoreCase = true) ||
                    line.startsWith("rtsp://", ignoreCase = true) ||
                    line.startsWith("rtmp://", ignoreCase = true) -> {
                    val title = pendingTitle.ifBlank { "Yayın ${index + 1}" }
                    result.add(
                        MediaEntry(
                            id = "${portalPrefix}_${index}_${line.hashCode()}",
                            title = title,
                            subtitle = pendingGroup,
                            streamUrl = line,
                            sourceType = MediaSourceType.IPTV_M3U,
                            artworkUrl = pendingLogo,
                            group = pendingGroup,
                            isLive = true,
                            isVideo = true,
                            epgChannelId = pendingEpgId
                        )
                    )
                    index++
                    pendingTitle = ""
                    pendingGroup = "Genel"
                    pendingLogo = null
                    pendingEpgId = null
                }
            }
        }
        return result
    }
}
