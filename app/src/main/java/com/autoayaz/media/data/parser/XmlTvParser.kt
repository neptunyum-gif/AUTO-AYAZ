package com.autoayaz.media.data.parser

import com.autoayaz.media.data.model.EpgProgram
import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.StringReader
import java.text.SimpleDateFormat
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

object XmlTvParser {
    fun parse(xml: String): List<EpgProgram> {
        if (xml.isBlank()) return emptyList()
        return runCatching {
            val factory = DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = false
            }
            val doc = factory.newDocumentBuilder().parse(InputSource(StringReader(xml)))
            val nodes = doc.getElementsByTagName("programme")
            buildList {
                for (i in 0 until nodes.length) {
                    val el = nodes.item(i) as? Element ?: continue
                    val channelId = el.getAttribute("channel").trim()
                    if (channelId.isBlank()) continue
                    val startMs = parseXmlTvTime(el.getAttribute("start"))
                    val stopMs = parseXmlTvTime(el.getAttribute("stop"))
                    val title = el.getElementsByTagName("title").item(0)?.textContent?.trim().orEmpty()
                    val desc = el.getElementsByTagName("desc").item(0)?.textContent?.trim().orEmpty()
                    if (title.isNotBlank() && startMs > 0L) {
                        add(
                            EpgProgram(
                                channelId = channelId,
                                title = title,
                                description = desc,
                                startEpochMs = startMs,
                                endEpochMs = if (stopMs > startMs) stopMs else startMs + 3_600_000L
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    internal fun parseXmlTvTime(raw: String): Long {
        val cleaned = raw.trim()
        if (cleaned.length < 14) return 0L
        return runCatching {
            val pattern = if (cleaned.contains(' ')) "yyyyMMddHHmmss Z" else "yyyyMMddHHmmss"
            SimpleDateFormat(pattern, Locale.US).parse(cleaned)?.time ?: 0L
        }.getOrDefault(0L)
    }

    fun currentProgramFor(
        programs: List<EpgProgram>,
        channelId: String?,
        nowEpochMs: Long = System.currentTimeMillis()
    ): EpgProgram? {
        if (channelId.isNullOrBlank()) return null
        return programs.firstOrNull {
            it.channelId.equals(channelId, ignoreCase = true) &&
                nowEpochMs in it.startEpochMs..it.endEpochMs
        }
    }
}
