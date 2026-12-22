package com.autoayaz.media

import com.autoayaz.media.data.model.PrayerTimes
import com.autoayaz.media.data.parser.M3uParser
import com.autoayaz.media.data.parser.PodcastRssParser
import com.autoayaz.media.data.parser.XmlTvParser
import com.autoayaz.media.data.repository.LifestyleRepository
import com.autoayaz.media.data.repository.XtreamUrlBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoAyazParsersAndLogicTest {

    @Test
    fun parsesM3uPlaylistWithMetadata() {
        val sample = """
            #EXTM3U
            #EXTINF:-1 tvg-id="trt1.tr" tvg-logo="https://example.com/trt1.png" group-title="Ulusal",TRT 1 HD
            https://example.com/live/trt1.m3u8
            #EXTINF:-1 group-title="Müzik",Slow Türk
            http://example.com/radio/slow.mp3
        """.trimIndent()

        val items = M3uParser.parse(sample, portalPrefix = "test")
        assertEquals(2, items.size)
        assertEquals("TRT 1 HD", items[0].title)
        assertEquals("Ulusal", items[0].group)
        assertEquals("trt1.tr", items[0].epgChannelId)
        assertEquals("https://example.com/trt1.png", items[0].artworkUrl)
        assertTrue(items[0].isLive)
        assertEquals("Slow Türk", items[1].title)
    }

    @Test
    fun buildsXtreamStreamUrlsCorrectly() {
        val live = XtreamUrlBuilder.liveStreamUrl("http://iptv.local:8080/", "user", "pass", "123", "ts")
        val vod = XtreamUrlBuilder.vodStreamUrl("http://iptv.local:8080", "user", "pass", "456", "mp4")
        val api = XtreamUrlBuilder.apiUrl("http://iptv.local:8080/", "user", "pass", "get_live_streams")
        assertEquals("http://iptv.local:8080/live/user/pass/123.ts", live)
        assertEquals("http://iptv.local:8080/movie/user/pass/456.mp4", vod)
        assertEquals("http://iptv.local:8080/player_api.php?username=user&password=pass&action=get_live_streams", api)
    }

    @Test
    fun calculatesNextPrayerSameDayAndNextDay() {
        val times = PrayerTimes(
            cityName = "İstanbul",
            dateLabel = "22 Dec 2026",
            hijriLabel = "",
            imsak = "06:45",
            gunes = "08:20",
            ogle = "13:05",
            ikindi = "15:30",
            aksam = "17:45",
            yatsi = "19:15"
        )
        val beforeOgle = LifestyleRepository.calculateNextPrayer(times, nowHour = 12, nowMinute = 5)
        assertEquals("Öğle", beforeOgle.name)
        assertEquals(60, beforeOgle.remainingMinutes)
        assertEquals("1 sa 0 dk", beforeOgle.formattedRemaining())

        val afterYatsi = LifestyleRepository.calculateNextPrayer(times, nowHour = 23, nowMinute = 45)
        assertEquals("İmsak", afterYatsi.name)
        assertEquals(420, afterYatsi.remainingMinutes)
    }

    @Test
    fun mapsWmoWeatherCodesToTurkish() {
        assertEquals("Açık", LifestyleRepository.mapWmoCodeToTurkish(0))
        assertEquals("Yağmurlu", LifestyleRepository.mapWmoCodeToTurkish(63))
        assertEquals("Kar Yağışlı", LifestyleRepository.mapWmoCodeToTurkish(73))
    }

    @Test
    fun parsesPodcastRssEpisodes() {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0">
              <channel>
                <title>Test Podcast</title>
                <item>
                  <title>Bölüm 1</title>
                  <pubDate>Mon, 21 Dec 2026 10:00:00 GMT</pubDate>
                  <enclosure url="https://example.com/ep1.mp3" type="audio/mpeg" />
                </item>
              </channel>
            </rss>
        """.trimIndent()
        val episodes = PodcastRssParser.parse(xml, "Test Podcast")
        assertEquals(1, episodes.size)
        assertEquals("Bölüm 1", episodes[0].title)
        assertEquals("https://example.com/ep1.mp3", episodes[0].streamUrl)
    }

    @Test
    fun parsesXmlTvAndFindsCurrentProgram() {
        val xml = """
            <tv>
              <programme start="20261222100000 +0000" stop="20261222110000 +0000" channel="trt1.tr">
                <title>Sabah Haberleri</title>
                <desc>Güncel haberler</desc>
              </programme>
            </tv>
        """.trimIndent()
        val programs = XmlTvParser.parse(xml)
        assertEquals(1, programs.size)
        val mid = (programs[0].startEpochMs + programs[0].endEpochMs) / 2
        val current = XmlTvParser.currentProgramFor(programs, "trt1.tr", mid)
        assertNotNull(current)
        assertEquals("Sabah Haberleri", current?.title)
    }
}
