package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.ChannelEntity
import com.example.data.local.EpgProgramEntity
import com.example.data.network.ChannelLanguage
import com.example.data.network.StreamingWorlds
import com.example.ui.components.FlexibleSplitBar
import com.example.ui.components.SectionTitleRow
import com.example.ui.components.TvActionButton
import com.example.ui.components.TvFilterChip
import com.example.ui.theme.AmberGold
import com.example.ui.theme.HerthaAbyss
import com.example.ui.theme.HerthaBorderSubtle
import com.example.ui.theme.HerthaElectricBlue
import com.example.ui.theme.HerthaFocusGlow
import com.example.ui.theme.HerthaNavy
import com.example.ui.theme.HerthaRoyalBlue
import com.example.ui.theme.HerthaSkyAccent
import com.example.ui.theme.HerthaSurface
import com.example.ui.theme.HerthaSurfaceElevated
import com.example.ui.theme.HerthaTextMuted
import com.example.ui.theme.HerthaWhite
import com.example.ui.theme.LiveRed
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class EpgTimelineBlock(
    val title: String,
    val description: String,
    val startMs: Long,
    val endMs: Long,
    val isFallback: Boolean
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveTvScreen(
    channels: List<ChannelEntity>,
    categories: List<String>,
    upcomingEpg: List<EpgProgramEntity>,
    isWideScreen: Boolean,
    onPlayChannel: (ChannelEntity) -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    onStartRecording: (ChannelEntity) -> Unit,
    onAddToMultiview: (ChannelEntity) -> Unit
) {
    var selectedCategory by remember { mutableStateOf("Alle (Sortiert)") }
    var searchQuery by remember { mutableStateOf("") }
    var timeOffsetHours by remember { mutableIntStateOf(0) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(30_000L)
        }
    }

    val sortedBase = remember(channels) { StreamingWorlds.sortLiveChannelsForTvMenu(channels) }
    var selectedChannel by remember(sortedBase) { mutableStateOf(sortedBase.firstOrNull()) }
    var selectedProgram by remember { mutableStateOf<EpgTimelineBlock?>(null) }
    val firstFocus = remember { FocusRequester() }
    val timelineScrollState = rememberScrollState()

    LaunchedEffect(Unit) {
        runCatching { firstFocus.requestFocus() }
    }

    val allCats = remember(categories) {
        listOf("Alle (Sortiert)", "Favoriten", "Deutsch", "Polnisch") + categories
    }

    val filtered = remember(sortedBase, upcomingEpg, selectedCategory, searchQuery) {
        sortedBase.filter { ch ->
            val lang = StreamingWorlds.detectLanguage(ch)
            val matchesCat = when (selectedCategory) {
                "Alle (Sortiert)" -> true
                "Favoriten" -> ch.isFavorite
                "Deutsch" -> lang == ChannelLanguage.GERMAN
                "Polnisch" -> lang == ChannelLanguage.POLISH
                else -> ch.groupTitle.equals(selectedCategory, ignoreCase = true)
            }
            val matchesSearch = searchQuery.isBlank() ||
                ch.name.contains(searchQuery, ignoreCase = true) ||
                ch.groupTitle.contains(searchQuery, ignoreCase = true) ||
                upcomingEpg.any { prog ->
                    matchesEpgChannel(prog, ch) && prog.title.contains(searchQuery, ignoreCase = true)
                }
            matchesCat && matchesSearch
        }
    }

    val favSection = remember(filtered) { filtered.filter { it.isFavorite } }
    val deSection = remember(filtered) {
        filtered.filter { !it.isFavorite && StreamingWorlds.detectLanguage(it) == ChannelLanguage.GERMAN }
    }
    val plSection = remember(filtered) {
        filtered.filter { !it.isFavorite && StreamingWorlds.detectLanguage(it) == ChannelLanguage.POLISH }
    }
    val otherSection = remember(filtered) {
        filtered.filter { !it.isFavorite && StreamingWorlds.detectLanguage(it) == ChannelLanguage.OTHER }
    }

    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.GERMANY) }

    // 6-hour EPG timeline window aligned to 30-minute ticks
    val halfHourMs = 30 * 60_000L
    val windowStartMillis = remember(nowMillis, timeOffsetHours) {
        val base = ((nowMillis - halfHourMs) / halfHourMs) * halfHourMs
        base + timeOffsetHours * 3_600_000L
    }
    val windowMinutes = 360
    val windowEndMillis = windowStartMillis + windowMinutes * 60_000L
    val dpPerMinute = 4.4f
    val totalTimelineWidth: Dp = (windowMinutes * dpPerMinute).dp

    val activeChannel = selectedChannel ?: filtered.firstOrNull()
    val activePrograms = remember(activeChannel, upcomingEpg, windowStartMillis, windowEndMillis) {
        activeChannel?.let { buildChannelBlocks(it, upcomingEpg, windowStartMillis, windowEndMillis) }.orEmpty()
    }
    val activeProgram = selectedProgram
        ?: activePrograms.firstOrNull { nowMillis in it.startMs until it.endMs }
        ?: activePrograms.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HerthaAbyss)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        FlexibleSplitBar(
            minSplitWidth = 600.dp,
            startContent = {
                SectionTitleRow(
                    title = "Live-TV · EPG Programmführer",
                    subtitle = "Favoriten (${favSection.size}) → Deutsch (${deSection.size}) → Polnisch (${plSection.size}) · Komplette EPG-Zeitleiste"
                )
            },
            endContent = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TvActionButton(
                        label = "-2 Std",
                        compact = true,
                        onClick = { timeOffsetHours = (timeOffsetHours - 2).coerceAtLeast(-6) },
                        testTag = "epg_shift_back"
                    )
                    TvActionButton(
                        label = "Jetzt (${timeFormat.format(Date(nowMillis))})",
                        icon = Icons.Default.Schedule,
                        selected = timeOffsetHours == 0,
                        compact = true,
                        onClick = { timeOffsetHours = 0 },
                        testTag = "epg_shift_now"
                    )
                    TvActionButton(
                        label = "+2 Std",
                        compact = true,
                        onClick = { timeOffsetHours = (timeOffsetHours + 2).coerceAtMost(24) },
                        testTag = "epg_shift_forward"
                    )
                }
            }
        )

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Sender, Gruppe oder Sendung im EPG suchen…") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(allCats) { cat ->
                TvFilterChip(
                    label = cat,
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat }
                )
            }
        }

        // Compact Selected Channel & Program Detail / Quick-Action Bar
        if (activeChannel != null) {
            Surface(
                color = HerthaNavy,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, HerthaBorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                FlexibleSplitBar(
                    minSplitWidth = 620.dp,
                    modifier = Modifier.padding(14.dp),
                    startContent = {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = activeChannel.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = HerthaWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    color = HerthaRoyalBlue.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = StreamingWorlds.detectLanguage(activeChannel).shortTag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = HerthaWhite,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (activeProgram != null) {
                                val isLiveNow = nowMillis in activeProgram.startMs until activeProgram.endMs
                                Text(
                                    text = "${timeFormat.format(Date(activeProgram.startMs))}–${timeFormat.format(Date(activeProgram.endMs))} · ${activeProgram.title}" +
                                        if (isLiveNow) " (LIVE)" else "",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isLiveNow) HerthaFocusGlow else HerthaSkyAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (activeProgram.description.isNotBlank()) {
                                    Text(
                                        text = activeProgram.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = HerthaTextMuted,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    },
                    endContent = {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TvActionButton(
                                label = "Abspielen",
                                icon = Icons.Default.PlayArrow,
                                selected = true,
                                compact = true,
                                onClick = { onPlayChannel(activeChannel) },
                                testTag = "livetv_play_btn"
                            )
                            TvActionButton(
                                label = if (activeChannel.isFavorite) "Favorit ✓" else "Favorit",
                                icon = if (activeChannel.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                accentColor = AmberGold.copy(alpha = 0.25f),
                                selected = activeChannel.isFavorite,
                                compact = true,
                                onClick = { onToggleFavorite(activeChannel) }
                            )
                            TvActionButton(
                                label = "Aufnehmen",
                                icon = Icons.Default.FiberManualRecord,
                                accentColor = LiveRed.copy(alpha = 0.25f),
                                compact = true,
                                onClick = { onStartRecording(activeChannel) }
                            )
                            TvActionButton(
                                label = "Multiview",
                                icon = Icons.Default.GridView,
                                compact = true,
                                onClick = { onAddToMultiview(activeChannel) }
                            )
                        }
                    }
                )
            }
        }

        // Complete EPG Timeline Grid
        if (filtered.isEmpty()) {
            Surface(
                color = HerthaSurface,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Keine Sender für diesen Filter gefunden", color = HerthaTextMuted)
                }
            }
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(HerthaNavy)
            ) {
                val channelColWidth = if (maxWidth >= 640.dp) 172.dp else 124.dp

                Column(modifier = Modifier.fillMaxSize()) {
                    // Sticky EPG Time Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .background(HerthaSurfaceElevated),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(channelColWidth)
                                .fillMaxHeight()
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = "Sender (${filtered.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = HerthaSkyAccent,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .horizontalScroll(timelineScrollState)
                        ) {
                            Row(modifier = Modifier.width(totalTimelineWidth).fillMaxHeight()) {
                                val slotCount = windowMinutes / 30
                                val slotWidth = (30 * dpPerMinute).dp
                                for (i in 0 until slotCount) {
                                    val tickMillis = windowStartMillis + i * halfHourMs
                                    Box(
                                        modifier = Modifier
                                            .width(slotWidth)
                                            .fillMaxHeight()
                                            .padding(start = 8.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        Text(
                                            text = timeFormat.format(Date(tickMillis)),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = HerthaWhite,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }

                            if (nowMillis in windowStartMillis..windowEndMillis) {
                                val nowOffsetDp = (((nowMillis - windowStartMillis) / 60_000f) * dpPerMinute).dp
                                Surface(
                                    color = LiveRed,
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier
                                        .offset(x = (nowOffsetDp - 18.dp).coerceAtLeast(0.dp), y = 4.dp)
                                ) {
                                    Text(
                                        text = "JETZT",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = HerthaWhite,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }

                    // EPG Channel Rows
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        if (selectedCategory == "Alle (Sortiert)") {
                            if (favSection.isNotEmpty()) {
                                item(key = "hdr_fav") { SectionGroupBanner("★ Favoriten (${favSection.size})") }
                                items(favSection, key = { "epg_fav_${it.id}" }) { ch ->
                                    val isFirst = ch.id == filtered.firstOrNull()?.id
                                    EpgChannelTimelineRow(
                                        channel = ch,
                                        blocks = buildChannelBlocks(ch, upcomingEpg, windowStartMillis, windowEndMillis),
                                        channelColWidth = channelColWidth,
                                        totalTimelineWidth = totalTimelineWidth,
                                        dpPerMinute = dpPerMinute,
                                        nowMillis = nowMillis,
                                        timeFormat = timeFormat,
                                        timelineScrollState = timelineScrollState,
                                        isChannelSelected = activeChannel?.id == ch.id,
                                        selectedProgram = activeProgram,
                                        modifier = if (isFirst) Modifier.focusRequester(firstFocus) else Modifier,
                                        onSelectChannel = {
                                            if (activeChannel?.id == ch.id) {
                                                onPlayChannel(ch)
                                            } else {
                                                selectedChannel = ch
                                                selectedProgram = null
                                            }
                                        },
                                        onSelectProgram = { block ->
                                            val isLiveBlock = nowMillis in block.startMs until block.endMs
                                            if (activeChannel?.id == ch.id && selectedProgram == block && isLiveBlock) {
                                                onPlayChannel(ch)
                                            } else {
                                                selectedChannel = ch
                                                selectedProgram = block
                                            }
                                        }
                                    )
                                }
                            }
                            if (deSection.isNotEmpty()) {
                                item(key = "hdr_de") { SectionGroupBanner("🇩🇪 Deutsches TV (${deSection.size})") }
                                items(deSection, key = { "epg_de_${it.id}" }) { ch ->
                                    val isFirst = favSection.isEmpty() && ch.id == filtered.firstOrNull()?.id
                                    EpgChannelTimelineRow(
                                        channel = ch,
                                        blocks = buildChannelBlocks(ch, upcomingEpg, windowStartMillis, windowEndMillis),
                                        channelColWidth = channelColWidth,
                                        totalTimelineWidth = totalTimelineWidth,
                                        dpPerMinute = dpPerMinute,
                                        nowMillis = nowMillis,
                                        timeFormat = timeFormat,
                                        timelineScrollState = timelineScrollState,
                                        isChannelSelected = activeChannel?.id == ch.id,
                                        selectedProgram = activeProgram,
                                        modifier = if (isFirst) Modifier.focusRequester(firstFocus) else Modifier,
                                        onSelectChannel = {
                                            if (activeChannel?.id == ch.id) {
                                                onPlayChannel(ch)
                                            } else {
                                                selectedChannel = ch
                                                selectedProgram = null
                                            }
                                        },
                                        onSelectProgram = { block ->
                                            val isLiveBlock = nowMillis in block.startMs until block.endMs
                                            if (activeChannel?.id == ch.id && selectedProgram == block && isLiveBlock) {
                                                onPlayChannel(ch)
                                            } else {
                                                selectedChannel = ch
                                                selectedProgram = block
                                            }
                                        }
                                    )
                                }
                            }
                            if (plSection.isNotEmpty()) {
                                item(key = "hdr_pl") { SectionGroupBanner("🇵🇱 Polnisches TV (${plSection.size})") }
                                items(plSection, key = { "epg_pl_${it.id}" }) { ch ->
                                    EpgChannelTimelineRow(
                                        channel = ch,
                                        blocks = buildChannelBlocks(ch, upcomingEpg, windowStartMillis, windowEndMillis),
                                        channelColWidth = channelColWidth,
                                        totalTimelineWidth = totalTimelineWidth,
                                        dpPerMinute = dpPerMinute,
                                        nowMillis = nowMillis,
                                        timeFormat = timeFormat,
                                        timelineScrollState = timelineScrollState,
                                        isChannelSelected = activeChannel?.id == ch.id,
                                        selectedProgram = activeProgram,
                                        onSelectChannel = {
                                            if (activeChannel?.id == ch.id) {
                                                onPlayChannel(ch)
                                            } else {
                                                selectedChannel = ch
                                                selectedProgram = null
                                            }
                                        },
                                        onSelectProgram = { block ->
                                            val isLiveBlock = nowMillis in block.startMs until block.endMs
                                            if (activeChannel?.id == ch.id && selectedProgram == block && isLiveBlock) {
                                                onPlayChannel(ch)
                                            } else {
                                                selectedChannel = ch
                                                selectedProgram = block
                                            }
                                        }
                                    )
                                }
                            }
                            if (otherSection.isNotEmpty()) {
                                item(key = "hdr_other") { SectionGroupBanner("Weitere Sender (${otherSection.size})") }
                                items(otherSection, key = { "epg_other_${it.id}" }) { ch ->
                                    EpgChannelTimelineRow(
                                        channel = ch,
                                        blocks = buildChannelBlocks(ch, upcomingEpg, windowStartMillis, windowEndMillis),
                                        channelColWidth = channelColWidth,
                                        totalTimelineWidth = totalTimelineWidth,
                                        dpPerMinute = dpPerMinute,
                                        nowMillis = nowMillis,
                                        timeFormat = timeFormat,
                                        timelineScrollState = timelineScrollState,
                                        isChannelSelected = activeChannel?.id == ch.id,
                                        selectedProgram = activeProgram,
                                        onSelectChannel = {
                                            if (activeChannel?.id == ch.id) {
                                                onPlayChannel(ch)
                                            } else {
                                                selectedChannel = ch
                                                selectedProgram = null
                                            }
                                        },
                                        onSelectProgram = { block ->
                                            val isLiveBlock = nowMillis in block.startMs until block.endMs
                                            if (activeChannel?.id == ch.id && selectedProgram == block && isLiveBlock) {
                                                onPlayChannel(ch)
                                            } else {
                                                selectedChannel = ch
                                                selectedProgram = block
                                            }
                                        }
                                    )
                                }
                            }
                        } else {
                            items(filtered, key = { "epg_filt_${it.id}" }) { ch ->
                                val isFirst = ch.id == filtered.firstOrNull()?.id
                                EpgChannelTimelineRow(
                                    channel = ch,
                                    blocks = buildChannelBlocks(ch, upcomingEpg, windowStartMillis, windowEndMillis),
                                    channelColWidth = channelColWidth,
                                    totalTimelineWidth = totalTimelineWidth,
                                    dpPerMinute = dpPerMinute,
                                    nowMillis = nowMillis,
                                    timeFormat = timeFormat,
                                    timelineScrollState = timelineScrollState,
                                    isChannelSelected = activeChannel?.id == ch.id,
                                    selectedProgram = activeProgram,
                                    modifier = if (isFirst) Modifier.focusRequester(firstFocus) else Modifier,
                                    onSelectChannel = {
                                        if (activeChannel?.id == ch.id) {
                                            onPlayChannel(ch)
                                        } else {
                                            selectedChannel = ch
                                            selectedProgram = null
                                        }
                                    },
                                    onSelectProgram = { block ->
                                        val isLiveBlock = nowMillis in block.startMs until block.endMs
                                        if (activeChannel?.id == ch.id && selectedProgram == block && isLiveBlock) {
                                            onPlayChannel(ch)
                                        } else {
                                            selectedChannel = ch
                                            selectedProgram = block
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EpgChannelTimelineRow(
    channel: ChannelEntity,
    blocks: List<EpgTimelineBlock>,
    channelColWidth: Dp,
    totalTimelineWidth: Dp,
    dpPerMinute: Float,
    nowMillis: Long,
    timeFormat: SimpleDateFormat,
    timelineScrollState: androidx.compose.foundation.ScrollState,
    isChannelSelected: Boolean,
    selectedProgram: EpgTimelineBlock?,
    modifier: Modifier = Modifier,
    onSelectChannel: () -> Unit,
    onSelectProgram: (EpgTimelineBlock) -> Unit
) {
    val langTag = StreamingWorlds.detectLanguage(channel).shortTag
    var channelFocused by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(74.dp)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left fixed channel cell
        Surface(
            onClick = onSelectChannel,
            shape = RoundedCornerShape(12.dp),
            color = if (isChannelSelected) HerthaRoyalBlue.copy(alpha = 0.55f) else HerthaSurface,
            border = BorderStroke(
                width = if (channelFocused || isChannelSelected) 1.5.dp else 1.dp,
                color = if (channelFocused) HerthaWhite else if (isChannelSelected) HerthaFocusGlow else HerthaBorderSubtle
            ),
            modifier = modifier
                .width(channelColWidth - 6.dp)
                .fillMaxHeight()
                .testTag("livetv_row_${channel.id}")
                .onFocusChanged { channelFocused = it.isFocused }
                .focusable()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(HerthaAbyss),
                    contentAlignment = Alignment.Center
                ) {
                    if (channel.logoUrl.isNotBlank()) {
                        AsyncImage(
                            model = channel.logoUrl,
                            contentDescription = channel.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(3.dp)
                        )
                    } else {
                        Icon(Icons.Default.LiveTv, contentDescription = channel.name, tint = HerthaSkyAccent, modifier = Modifier.size(18.dp))
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = channel.name,
                        style = MaterialTheme.typography.labelLarge,
                        color = HerthaWhite,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 14.sp
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = langTag,
                            style = MaterialTheme.typography.labelSmall,
                            color = HerthaSkyAccent
                        )
                        if (channel.isFavorite) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Favorit",
                                tint = AmberGold,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        // Right horizontally scrolled EPG timeline cells (exact pixel alignment with time header)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .horizontalScroll(timelineScrollState)
        ) {
            Row(modifier = Modifier.width(totalTimelineWidth).fillMaxHeight()) {
                blocks.forEach { block ->
                    val durationMinutes = ((block.endMs - block.startMs) / 60_000f).coerceAtLeast(1f)
                    val slotWidth = (durationMinutes * dpPerMinute).dp
                    val isLive = nowMillis in block.startMs until block.endMs
                    val isCellSelected = isChannelSelected && selectedProgram == block
                    var cellFocused by remember { mutableStateOf(false) }

                    Box(
                        modifier = Modifier
                            .width(slotWidth)
                            .fillMaxHeight()
                            .padding(end = 3.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .fillMaxSize()
                                .onFocusChanged { cellFocused = it.isFocused }
                                .clickable { onSelectProgram(block) }
                                .focusable(),
                            shape = RoundedCornerShape(10.dp),
                            color = when {
                                isCellSelected -> HerthaRoyalBlue.copy(alpha = 0.65f)
                                isLive -> HerthaSurfaceElevated
                                else -> HerthaSurface.copy(alpha = 0.85f)
                            },
                            border = BorderStroke(
                                width = if (cellFocused || isCellSelected) 1.5.dp else 1.dp,
                                color = when {
                                    cellFocused -> HerthaWhite
                                    isCellSelected -> HerthaFocusGlow
                                    isLive -> HerthaElectricBlue.copy(alpha = 0.6f)
                                    else -> HerthaBorderSubtle.copy(alpha = 0.6f)
                                }
                            )
                        ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${timeFormat.format(Date(block.startMs))}–${timeFormat.format(Date(block.endMs))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isLive) HerthaFocusGlow else HerthaSkyAccent,
                                    maxLines = 1
                                )
                                if (isLive) {
                                    Surface(color = LiveRed, shape = RoundedCornerShape(4.dp)) {
                                        Text(
                                            text = "LIVE",
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = HerthaWhite,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = block.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isLive) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (block.isFallback) HerthaTextMuted else HerthaWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            if (isLive && block.endMs > block.startMs) {
                                val ratio = ((nowMillis - block.startMs).toFloat() /
                                    (block.endMs - block.startMs).toFloat()).coerceIn(0f, 1f)
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .clip(CircleShape),
                                    color = HerthaFocusGlow,
                                    trackColor = HerthaAbyss
                                )
                            } else {
                                Spacer(modifier = Modifier.height(3.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun matchesEpgChannel(prog: EpgProgramEntity, channel: ChannelEntity): Boolean {
    if (channel.epgChannelId.isNotBlank() &&
        prog.epgChannelId.equals(channel.epgChannelId, ignoreCase = true)
    ) {
        return true
    }
    val cleanChannel = channel.name.replace(" ", "").lowercase()
    val cleanProgId = prog.epgChannelId.replace(" ", "").lowercase()
    return cleanProgId.isNotBlank() && (cleanChannel.contains(cleanProgId) || cleanProgId.contains(cleanChannel))
}

/**
 * Builds continuous EPG blocks covering [windowStartMs, windowEndMs] so every channel
 * renders cleanly aligned in the full EPG timeline grid, filling gaps when XMLTV data is sparse.
 */
private fun buildChannelBlocks(
    channel: ChannelEntity,
    allPrograms: List<EpgProgramEntity>,
    windowStartMs: Long,
    windowEndMs: Long
): List<EpgTimelineBlock> {
    val matched = allPrograms
        .filter { matchesEpgChannel(it, channel) && it.endTimeMillis > windowStartMs && it.startTimeMillis < windowEndMs }
        .sortedBy { it.startTimeMillis }

    val result = mutableListOf<EpgTimelineBlock>()
    var cursor = windowStartMs
    val fillerStepMs = 90 * 60_000L

    for (prog in matched) {
        val clippedStart = maxOf(prog.startTimeMillis, windowStartMs)
        val clippedEnd = minOf(prog.endTimeMillis, windowEndMs)
        if (clippedEnd <= clippedStart) continue

        if (clippedStart - cursor > 5 * 60_000L) {
            result.add(
                EpgTimelineBlock(
                    title = "${channel.groupTitle.ifBlank { "Live-TV" }} · Laufendes Programm",
                    description = "Aktuelle Ausstrahlung auf ${channel.name} (keine XMLTV-Details)",
                    startMs = cursor,
                    endMs = clippedStart,
                    isFallback = true
                )
            )
        }
        result.add(
            EpgTimelineBlock(
                title = prog.title,
                description = prog.description,
                startMs = clippedStart,
                endMs = clippedEnd,
                isFallback = false
            )
        )
        cursor = maxOf(cursor, clippedEnd)
    }

    while (windowEndMs - cursor > 5 * 60_000L) {
        val nextEnd = minOf(cursor + fillerStepMs, windowEndMs)
        result.add(
            EpgTimelineBlock(
                title = if (result.isEmpty()) "${channel.name} · Live" else "Folgeprogramm · ${channel.name}",
                description = "${channel.groupTitle.ifBlank { "Live-TV" }} – XMLTV EPG optional in Einstellungen aktualisieren",
                startMs = cursor,
                endMs = nextEnd,
                isFallback = true
            )
        )
        cursor = nextEnd
    }

    return result
}

@Composable
private fun SectionGroupBanner(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = HerthaSkyAccent,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
    )
}
