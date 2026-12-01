package com.example

import com.example.data.local.ContentType
import com.example.data.network.IptvParser
import com.example.data.network.StreamingWorlds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IptvParserTest {

    @Test
    fun `parses M3U live movie and series entries accurately`() {
        val m3u = """
            #EXTM3U
            #EXTINF:-1 tvg-id="DasErste.de" tvg-logo="https://example.com/ard.png" group-title="Sport & Live",Das Erste HD
            https://example.com/live/ard.m3u8
            #EXTINF:-1 group-title="Kino Filme",Der Hauptmann (2017)
            https://example.com/movie/hauptmann.mp4
            #EXTINF:-1 group-title="Serien",Berlin Babylons S02E04
            https://example.com/series/bb_s02e04.mkv
        """.trimIndent()

        val channels = IptvParser.parseM3uStream(m3u.byteInputStream(), providerId = 7L)
        assertEquals(3, channels.size)

        val live = channels[0]
        assertEquals("Das Erste HD", live.name)
        assertEquals("Sport & Live", live.groupTitle)
        assertEquals("DasErste.de", live.epgChannelId)
        assertEquals(ContentType.LIVE, live.contentType)

        val movie = channels[1]
        assertEquals(ContentType.MOVIE, movie.contentType)

        val series = channels[2]
        assertEquals(ContentType.SERIES, series.contentType)
        assertEquals("Berlin Babylons", series.seriesName)
        assertEquals(2, series.seasonNumber)
        assertEquals(4, series.episodeNumber)
    }

    @Test
    fun `starter public channels link with streaming worlds and include IMDb metadata`() {
        val starter = IptvParser.starterPublicChannels(providerId = 1L)
        assertTrue(starter.size >= 8)
        assertTrue(starter.all { it.streamUrl.startsWith("https://") })

        val linked = StreamingWorlds.linkWithIptvDatabase(starter)
        val netflix = linked.first { it.spec.id == "netflix" }
        val disney = linked.first { it.spec.id == "disney" }
        assertTrue(netflix.matchedItems.isNotEmpty())
        assertTrue(disney.matchedItems.isNotEmpty())
    }
}
