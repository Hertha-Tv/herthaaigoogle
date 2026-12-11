package tv.own.owntv.core.content

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import tv.own.owntv.core.model.ChannelEntity
import tv.own.owntv.core.model.ContentType
import tv.own.owntv.core.model.EpgProgramEntity
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

object IptvParser {

    private val tvgIdRegex = Regex("""tvg-id="([^"]*)"""", RegexOption.IGNORE_CASE)
    private val tvgNameRegex = Regex("""tvg-name="([^"]*)"""", RegexOption.IGNORE_CASE)
    private val tvgLogoRegex = Regex("""tvg-logo="([^"]*)"""", RegexOption.IGNORE_CASE)
    private val groupTitleRegex = Regex("""group-title="([^"]*)"""", RegexOption.IGNORE_CASE)
    private val groupDirectiveRegex = Regex("""#EXTGRP:\s*(.+)""", RegexOption.IGNORE_CASE)
    private val seasonEpisodeRegex = Regex("""[Ss](\d{1,2})[Ee](\d{1,3})""")

    fun parseM3u(inputStream: InputStream, providerId: Long): List<ChannelEntity> {
        val results = mutableListOf<ChannelEntity>()
        var currentExtInf: String? = null
        var currentGroupOverride: String? = null
        inputStream.bufferedReader().useLines { lines ->
            for (rawLine in lines) {
                val line = rawLine.trim()
                if (line.isBlank()) continue
                val groupMatch = groupDirectiveRegex.find(line)
                if (groupMatch != null) {
                    currentGroupOverride = groupMatch.groupValues.getOrNull(1)?.trim()
                    continue
                }
                if (line.startsWith("#EXTINF", ignoreCase = true)) {
                    currentExtInf = line
                    continue
                }
                if (line.startsWith("#") || line.startsWith("http", true).not() && !line.contains("://") && !line.endsWith(".ts")) {
                    // Unknown directive lines are ignored; stream URLs usually contain "://" or end with a media extension.
                    if (line.startsWith("#")) continue
                }
                val extInf = currentExtInf
                if (extInf != null) {
                    results.add(buildChannelFromExtInf(extInf, line, providerId, currentGroupOverride))
                    currentExtInf = null
                    currentGroupOverride = null
                }
            }
        }
        return results
    }

    private fun buildChannelFromExtInf(
        extInf: String,
        streamUrl: String,
        providerId: Long,
        groupOverride: String?
    ): ChannelEntity {
        val displayTitle = extInf.substringAfterLast(",", "").trim()
        val tvgId = tvgIdRegex.find(extInf)?.groupValues?.getOrNull(1)?.trim().orEmpty()
        val tvgName = tvgNameRegex.find(extInf)?.groupValues?.getOrNull(1)?.trim().orEmpty()
        val tvgLogo = tvgLogoRegex.find(extInf)?.groupValues?.getOrNull(1)?.trim().orEmpty()
        val groupTitle = groupOverride?.takeIf { it.isNotBlank() }
            ?: groupTitleRegex.find(extInf)?.groupValues?.getOrNull(1)?.trim()
                ?.takeIf { it.isNotBlank() }
            ?: "Allgemein"

        val finalName = displayTitle.ifBlank { tvgName.ifBlank { "Unbekannter Sender" } }
        val lowerUrl = streamUrl.lowercase(Locale.ROOT)
        val lowerGroup = groupTitle.lowercase(Locale.ROOT)
        val seMatch = seasonEpisodeRegex.find(finalName)

        val contentType = when {
            seMatch != null || lowerUrl.contains("/series/") || lowerGroup.contains("serie") || lowerGroup.contains("series") ->
                ContentType.SERIES
            lowerUrl.contains("/movie/") || lowerUrl.endsWith(".mp4") || lowerUrl.endsWith(".mkv") ||
                lowerUrl.endsWith(".avi") || lowerGroup.contains("film") || lowerGroup.contains("vod") || lowerGroup.contains("kino") ->
                ContentType.MOVIE
            else -> ContentType.LIVE
        }

        val seriesName = if (contentType == ContentType.SERIES && seMatch != null) {
            finalName.substring(0, seMatch.range.first).trim().trimEnd('-', ':').ifBlank { finalName }
        } else {
            ""
        }
        val seasonNum = seMatch?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
        val episodeNum = seMatch?.groupValues?.getOrNull(2)?.toIntOrNull() ?: 0

        return ChannelEntity(
            providerId = providerId,
            streamId = tvgId.ifBlank { finalName.hashCode().toString() },
            name = finalName,
            groupTitle = StreamingWorlds.normalizeCategory(groupTitle),
            logoUrl = tvgLogo,
            streamUrl = streamUrl,
            epgChannelId = tvgId,
            contentType = contentType,
            seriesName = seriesName,
            seasonNumber = seasonNum,
            episodeNumber = episodeNum,
            isAdultLocked = StreamingWorlds.isAdultContent(groupTitle, finalName)
        )
    }

    fun parseXmlTvStream(inputStream: InputStream): List<EpgProgramEntity> {
        val programs = mutableListOf<EpgProgramEntity>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(inputStream, null)

        var currentChannelId = ""
        var currentStart = 0L
        var currentStop = 0L
        var currentTitle = ""
        var currentDesc = ""
        var currentCategory = ""
        var inProgramme = false
        var currentTag = ""

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    currentTag = parser.name ?: ""
                    if (currentTag.equals("programme", ignoreCase = true)) {
                        inProgramme = true
                        currentChannelId = parser.getAttributeValue(null, "channel") ?: ""
                        currentStart = parseXmlTvDate(parser.getAttributeValue(null, "start"))
                        currentStop = parseXmlTvDate(parser.getAttributeValue(null, "stop"))
                        currentTitle = ""
                        currentDesc = ""
                        currentCategory = ""
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inProgramme) {
                        val text = parser.text?.trim().orEmpty()
                        when (currentTag.lowercase(Locale.ROOT)) {
                            "title" -> if (currentTitle.isBlank()) currentTitle = text
                            "desc" -> if (currentDesc.isBlank()) currentDesc = text
                            "category" -> if (currentCategory.isBlank()) currentCategory = text
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (inProgramme && parser.name.equals("programme", ignoreCase = true)) {
                        if (currentChannelId.isNotBlank() && currentTitle.isNotBlank() && currentStop > currentStart) {
                            programs.add(
                                EpgProgramEntity(
                                    epgChannelId = currentChannelId,
                                    title = currentTitle,
                                    description = currentDesc,
                                    startTimeMillis = currentStart,
                                    endTimeMillis = currentStop,
                                    category = currentCategory
                                )
                            )
                        }
                        inProgramme = false
                    }
                    currentTag = ""
                }
            }
            eventType = parser.next()
        }
        return programs
    }

    private fun parseXmlTvDate(value: String?): Long {
        if (value.isNullOrBlank()) return 0L
        val patterns = listOf(
            "yyyyMMddHHmmss Z",
            "yyyyMMddHHmmssZ",
            "yyyyMMddHHmm Z",
            "yyyyMMddHHmmZ"
        )
        for (pattern in patterns) {
            try {
                val format = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val cleaned = if (pattern.contains("Z") && !pattern.endsWith("Z")) value else value.replace("+", " +").replace("-", " -").trim()
                val parsed = format.parse(cleaned.trim()) ?: format.parse(value.trim())
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
                // try next pattern
            }
        }
        return 0L
    }

    /** A few public test streams so the app works out of the box before a provider is added. */
    fun starterPublicChannels(providerId: Long): List<ChannelEntity> {
        fun ch(name: String, group: String, url: String, type: ContentType = ContentType.LIVE) =
            ChannelEntity(
                providerId = providerId,
                streamId = name.hashCode().toString(),
                name = name,
                groupTitle = StreamingWorlds.normalizeCategory(group),
                streamUrl = url,
                epgChannelId = name.lowercase().replace(" ", "."),
                contentType = type
            )
        return listOf(
            ch("Mux Test Stream (HLS)", "Tests & Demos", "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8"),
            ch("Apple BipBop HLS", "Tests & Demos", "https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_hevc/master.m3u8"),
            ch("Sintel Trailer (MP4)", "Tests & Demos", "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4", ContentType.MOVIE),
            ch("Big Buck Bunny (MP4)", "Tests & Demos", "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4", ContentType.MOVIE)
        )
    }

    fun starterEpgPrograms(): List<EpgProgramEntity> {
        val now = System.currentTimeMillis()
        val hour = 3_600_000L
        return listOf(
            EpgProgramEntity(
                epgChannelId = "mux test stream (hls)",
                title = "Mux Testprogramm",
                description = "Öffentlicher HLS-Teststream.",
                startTimeMillis = now - hour / 2,
                endTimeMillis = now + hour,
                category = "Demo"
            )
        )
    }
}
