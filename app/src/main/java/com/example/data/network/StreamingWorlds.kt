package com.example.data.network

import androidx.compose.ui.graphics.Color
import com.example.data.local.ChannelEntity

data class StreamingPlatformSpec(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val accentColor: Color,
    val keywords: List<String>
)

data class LinkedStreamingPlatform(
    val spec: StreamingPlatformSpec,
    val matchedItems: List<ChannelEntity>
)

object StreamingWorlds {

    val platforms = listOf(
        StreamingPlatformSpec(
            id = "netflix",
            displayName = "Netflix",
            subtitle = "Serien & Filme via IPTV",
            accentColor = Color(0xFFE50914),
            keywords = listOf("netflix", "nf ", "nf-")
        ),
        StreamingPlatformSpec(
            id = "disney",
            displayName = "Disney+",
            subtitle = "Disney, Marvel, Star Wars",
            accentColor = Color(0xFF113CCF),
            keywords = listOf("disney", "marvel", "pixar", "star wars")
        ),
        StreamingPlatformSpec(
            id = "prime",
            displayName = "Prime Video",
            subtitle = "Amazon Originals & Kino",
            accentColor = Color(0xFF00A8E1),
            keywords = listOf("amazon", "prime")
        ),
        StreamingPlatformSpec(
            id = "sky",
            displayName = "Sky / WOW",
            subtitle = "Bundesliga, Sport & Cinema",
            accentColor = Color(0xFF0072C9),
            keywords = listOf("sky", "wow", "bundesliga", "cinema")
        ),
        StreamingPlatformSpec(
            id = "dazn",
            displayName = "DAZN",
            subtitle = "Live-Sport & Champions League",
            accentColor = Color(0xFF1F2937),
            keywords = listOf("dazn", "sport1", "eurosport")
        ),
        StreamingPlatformSpec(
            id = "appletv",
            displayName = "Apple TV+",
            subtitle = "Apple Originals & 4K",
            accentColor = Color(0xFF4B5563),
            keywords = listOf("apple", "atv+")
        ),
        StreamingPlatformSpec(
            id = "paramount",
            displayName = "Paramount+",
            subtitle = "Blockbuster & Serien",
            accentColor = Color(0xFF0064FF),
            keywords = listOf("paramount", "showtime")
        ),
        StreamingPlatformSpec(
            id = "rtl_ard_zdf",
            displayName = "Mediatheken DE",
            subtitle = "ARD, ZDF, ARTE & RTL+",
            accentColor = Color(0xFF005CA9),
            keywords = listOf("rtl", "ard", "erste", "zdf", "arte", "öffentlich", "mediathek")
        )
    )

    fun linkWithIptvDatabase(allItems: List<ChannelEntity>): List<LinkedStreamingPlatform> {
        return platforms.map { spec ->
            val matched = allItems.filter { item ->
                val hay = "${item.groupTitle} ${item.name} ${item.seriesName}".lowercase()
                spec.keywords.any { kw -> hay.contains(kw) }
            }
            LinkedStreamingPlatform(spec = spec, matchedItems = matched)
        }
    }
}
