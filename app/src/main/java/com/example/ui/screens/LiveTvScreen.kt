package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.ChannelEntity
import com.example.data.local.EpgProgramEntity
import com.example.data.network.ChannelLanguage
import com.example.data.network.StreamingWorlds
import com.example.ui.components.SectionTitleRow
import com.example.ui.components.TvActionButton
import com.example.ui.components.TvFilterChip
import com.example.ui.components.TvFocusCard
import com.example.ui.theme.AmberGold
import com.example.ui.theme.HerthaAbyss
import com.example.ui.theme.HerthaElectricBlue
import com.example.ui.theme.HerthaNavy
import com.example.ui.theme.HerthaRoyalBlue
import com.example.ui.theme.HerthaSkyAccent
import com.example.ui.theme.HerthaSurface
import com.example.ui.theme.HerthaTextMuted
import com.example.ui.theme.HerthaWhite
import com.example.ui.theme.LiveRed
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    val sortedBase = remember(channels) { StreamingWorlds.sortLiveChannelsForTvMenu(channels) }
    var selectedChannel by remember(sortedBase) { mutableStateOf(sortedBase.firstOrNull()) }
    val firstFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { firstFocus.requestFocus() }
    }

    val allCats = remember(categories) {
        listOf("Alle (Sortiert)", "Favoriten", "Deutsch", "Polnisch") + categories
    }

    val filtered = remember(sortedBase, selectedCategory, searchQuery) {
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
                ch.groupTitle.contains(searchQuery, ignoreCase = true)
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

    val nowMillis = System.currentTimeMillis()
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.GERMANY) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HerthaAbyss)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SectionTitleRow(
            title = "Live-TV Kanalmenü & EPG",
            subtitle = "Reihenfolge: Favoriten (${favSection.size}) → Deutsch (${deSection.size}) → Polnisch (${plSection.size})"
        )

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Sender oder Kategorie filtern…") },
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

        if (isWideScreen) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                LazyColumn(
                    modifier = Modifier
                        .weight(1.2f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    if (selectedCategory == "Alle (Sortiert)") {
                        if (favSection.isNotEmpty()) {
                            item { SectionGroupBanner("★ Favoriten (${favSection.size})") }
                            items(favSection, key = { "fav_${it.id}" }) { ch ->
                                val isFirst = ch.id == filtered.firstOrNull()?.id
                                val currentEpg = upcomingEpg.firstOrNull {
                                    it.epgChannelId.equals(ch.epgChannelId, ignoreCase = true) &&
                                        it.startTimeMillis <= nowMillis && it.endTimeMillis >= nowMillis
                                }
                                ChannelListRowCard(
                                    channel = ch,
                                    currentEpg = currentEpg,
                                    nowMillis = nowMillis,
                                    timeFormat = timeFormat,
                                    isSelected = selectedChannel?.id == ch.id,
                                    modifier = if (isFirst) Modifier.focusRequester(firstFocus) else Modifier,
                                    onClick = {
                                        if (selectedChannel?.id == ch.id) onPlayChannel(ch) else selectedChannel = ch
                                    }
                                )
                            }
                        }
                        if (deSection.isNotEmpty()) {
                            item { SectionGroupBanner("🇩🇪 Deutsches TV (${deSection.size})") }
                            items(deSection, key = { "de_${it.id}" }) { ch ->
                                val isFirst = favSection.isEmpty() && ch.id == filtered.firstOrNull()?.id
                                val currentEpg = upcomingEpg.firstOrNull {
                                    it.epgChannelId.equals(ch.epgChannelId, ignoreCase = true) &&
                                        it.startTimeMillis <= nowMillis && it.endTimeMillis >= nowMillis
                                }
                                ChannelListRowCard(
                                    channel = ch,
                                    currentEpg = currentEpg,
                                    nowMillis = nowMillis,
                                    timeFormat = timeFormat,
                                    isSelected = selectedChannel?.id == ch.id,
                                    modifier = if (isFirst) Modifier.focusRequester(firstFocus) else Modifier,
                                    onClick = {
                                        if (selectedChannel?.id == ch.id) onPlayChannel(ch) else selectedChannel = ch
                                    }
                                )
                            }
                        }
                        if (plSection.isNotEmpty()) {
                            item { SectionGroupBanner("🇵🇱 Polnisches TV (${plSection.size})") }
                            items(plSection, key = { "pl_${it.id}" }) { ch ->
                                val currentEpg = upcomingEpg.firstOrNull {
                                    it.epgChannelId.equals(ch.epgChannelId, ignoreCase = true) &&
                                        it.startTimeMillis <= nowMillis && it.endTimeMillis >= nowMillis
                                }
                                ChannelListRowCard(
                                    channel = ch,
                                    currentEpg = currentEpg,
                                    nowMillis = nowMillis,
                                    timeFormat = timeFormat,
                                    isSelected = selectedChannel?.id == ch.id,
                                    onClick = {
                                        if (selectedChannel?.id == ch.id) onPlayChannel(ch) else selectedChannel = ch
                                    }
                                )
                            }
                        }
                        if (otherSection.isNotEmpty()) {
                            item { SectionGroupBanner("Weitere Sender (${otherSection.size})") }
                            items(otherSection, key = { "other_${it.id}" }) { ch ->
                                val currentEpg = upcomingEpg.firstOrNull {
                                    it.epgChannelId.equals(ch.epgChannelId, ignoreCase = true) &&
                                        it.startTimeMillis <= nowMillis && it.endTimeMillis >= nowMillis
                                }
                                ChannelListRowCard(
                                    channel = ch,
                                    currentEpg = currentEpg,
                                    nowMillis = nowMillis,
                                    timeFormat = timeFormat,
                                    isSelected = selectedChannel?.id == ch.id,
                                    onClick = {
                                        if (selectedChannel?.id == ch.id) onPlayChannel(ch) else selectedChannel = ch
                                    }
                                )
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { ch ->
                            val isFirst = ch.id == filtered.firstOrNull()?.id
                            val currentEpg = upcomingEpg.firstOrNull {
                                it.epgChannelId.equals(ch.epgChannelId, ignoreCase = true) &&
                                    it.startTimeMillis <= nowMillis && it.endTimeMillis >= nowMillis
                            }
                            ChannelListRowCard(
                                channel = ch,
                                currentEpg = currentEpg,
                                nowMillis = nowMillis,
                                timeFormat = timeFormat,
                                isSelected = selectedChannel?.id == ch.id,
                                modifier = if (isFirst) Modifier.focusRequester(firstFocus) else Modifier,
                                onClick = {
                                    if (selectedChannel?.id == ch.id) onPlayChannel(ch) else selectedChannel = ch
                                }
                            )
                        }
                    }
                }

                // Right EPG + Actions Detail Pane
                val active = selectedChannel ?: filtered.firstOrNull()
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(16.dp),
                    color = HerthaNavy
                ) {
                    if (active == null) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Kein Sender in dieser Auswahl", color = HerthaTextMuted)
                        }
                    } else {
                        val epgItems = upcomingEpg.filter {
                            it.epgChannelId.equals(active.epgChannelId, ignoreCase = true)
                        }
                        LazyColumn(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                Text(
                                    text = active.name,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = HerthaWhite
                                )
                                Text(
                                    text = "${StreamingWorlds.detectLanguage(active).label} · ${active.groupTitle}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = HerthaSkyAccent
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    TvActionButton(
                                        label = "Sender abspielen",
                                        icon = Icons.Default.PlayArrow,
                                        selected = true,
                                        onClick = { onPlayChannel(active) },
                                        testTag = "livetv_play_btn"
                                    )
                                    TvActionButton(
                                        label = if (active.isFavorite) "Favorit ✓" else "Favorit",
                                        icon = if (active.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                        accentColor = AmberGold.copy(alpha = 0.25f),
                                        selected = active.isFavorite,
                                        onClick = { onToggleFavorite(active) }
                                    )
                                    TvActionButton(
                                        label = "Aufnehmen",
                                        icon = Icons.Default.FiberManualRecord,
                                        accentColor = LiveRed.copy(alpha = 0.25f),
                                        onClick = { onStartRecording(active) }
                                    )
                                    TvActionButton(
                                        label = "Zu Multiview",
                                        icon = Icons.Default.GridView,
                                        onClick = { onAddToMultiview(active) }
                                    )
                                }
                            }
                            item {
                                Text(
                                    text = "EPG Programmübersicht",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = HerthaWhite,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                            if (epgItems.isEmpty()) {
                                item {
                                    Text(
                                        text = "Keine XMLTV-Programmdaten für '${active.epgChannelId.ifBlank { active.name }}' hinterlegt.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = HerthaTextMuted
                                    )
                                }
                            } else {
                                items(epgItems) { prog ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = HerthaSurface,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = "${timeFormat.format(Date(prog.startTimeMillis))} - ${timeFormat.format(Date(prog.endTimeMillis))}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = HerthaSkyAccent
                                            )
                                            Text(
                                                text = prog.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = HerthaWhite
                                            )
                                            if (prog.description.isNotBlank()) {
                                                Text(
                                                    text = prog.description,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = HerthaTextMuted,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { ch ->
                    val currentEpg = upcomingEpg.firstOrNull {
                        it.epgChannelId.equals(ch.epgChannelId, ignoreCase = true) &&
                            it.startTimeMillis <= nowMillis && it.endTimeMillis >= nowMillis
                    }
                    ChannelListRowCard(
                        channel = ch,
                        currentEpg = currentEpg,
                        nowMillis = nowMillis,
                        timeFormat = timeFormat,
                        isSelected = false,
                        onClick = { onPlayChannel(ch) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionGroupBanner(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = HerthaSkyAccent,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
    )
}

@Composable
private fun ChannelListRowCard(
    channel: ChannelEntity,
    currentEpg: EpgProgramEntity?,
    nowMillis: Long,
    timeFormat: SimpleDateFormat,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val langTag = StreamingWorlds.detectLanguage(channel).shortTag
    TvFocusCard(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        containerColor = if (isSelected) HerthaRoyalBlue.copy(alpha = 0.35f) else HerthaSurface,
        testTag = "livetv_row_${channel.id}"
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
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
                            .padding(4.dp)
                    )
                } else {
                    Icon(Icons.Default.LiveTv, contentDescription = channel.name, tint = HerthaSkyAccent)
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = HerthaWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (currentEpg != null) {
                    Text(
                        text = "${timeFormat.format(Date(currentEpg.startTimeMillis))} · ${currentEpg.title}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = HerthaSkyAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (currentEpg.endTimeMillis > currentEpg.startTimeMillis) {
                        val ratio = ((nowMillis - currentEpg.startTimeMillis).toFloat() /
                            (currentEpg.endTimeMillis - currentEpg.startTimeMillis).toFloat()).coerceIn(0f, 1f)
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(CircleShape),
                            color = HerthaElectricBlue,
                            trackColor = HerthaAbyss
                        )
                    }
                } else {
                    Text(
                        text = "[$langTag] ${channel.groupTitle}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = HerthaTextMuted,
                        maxLines = 1
                    )
                }
            }
            if (channel.isFavorite) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = "Favorit",
                    tint = AmberGold,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
