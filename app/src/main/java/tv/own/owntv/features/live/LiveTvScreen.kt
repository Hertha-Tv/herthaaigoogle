package tv.own.owntv.features.live

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import tv.own.owntv.core.content.ChannelLanguage
import tv.own.owntv.core.content.StreamingWorlds
import tv.own.owntv.core.model.ChannelEntity
import tv.own.owntv.core.model.EpgProgramEntity
import tv.own.owntv.core.theme.OwnAbyss
import tv.own.owntv.core.theme.OwnBorderSubtle
import tv.own.owntv.core.theme.OwnElectricBlue
import tv.own.owntv.core.theme.OwnFocusGlow
import tv.own.owntv.core.theme.OwnGold
import tv.own.owntv.core.theme.OwnLiveRed
import tv.own.owntv.core.theme.OwnNavy
import tv.own.owntv.core.theme.OwnSkyAccent
import tv.own.owntv.core.theme.OwnSurface
import tv.own.owntv.core.theme.OwnSurfaceElevated
import tv.own.owntv.core.theme.OwnTextMuted
import tv.own.owntv.core.theme.OwnWhite
import tv.own.owntv.ui.components.FlexibleSplitBar
import tv.own.owntv.ui.components.SectionTitleRow
import tv.own.owntv.ui.components.TvActionButton
import tv.own.owntv.ui.components.TvFilterChip
import tv.own.owntv.ui.components.TvFocusCard
import tv.own.owntv.ui.components.TvKeyboardDialog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun matchesEpg(prog: EpgProgramEntity, channel: ChannelEntity): Boolean {
    if (prog.epgChannelId.isNotBlank() && prog.epgChannelId.equals(channel.epgChannelId, ignoreCase = true)) return true
    if (channel.epgChannelId.isNotBlank() && prog.epgChannelId.equals(channel.epgChannelId, ignoreCase = true)) return true
    val hay = "${prog.epgChannelId} ${prog.title}".lowercase()
    val needle = channel.name.lowercase()
    return needle.isNotBlank() && hay.contains(needle)
}

/** Timeline guide: one row per channel with its upcoming programmes. */
@Composable
private fun ProgrammeGuideList(
    channels: List<ChannelEntity>,
    upcomingEpg: List<EpgProgramEntity>,
    nowMillis: Long,
    timeFormat: SimpleDateFormat,
    modifier: Modifier = Modifier,
    onPlayChannel: (ChannelEntity) -> Unit,
    onScheduleReminder: (ChannelEntity, EpgProgramEntity) -> Unit,
    onScheduleRecording: (ChannelEntity, EpgProgramEntity) -> Unit
) {
    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        items(channels.take(60), key = { "guide_${it.id}" }) { channel ->
            val programs = remember(upcomingEpg, channel) {
                upcomingEpg.filter { matchesEpg(it, channel) }.sortedBy { it.startTimeMillis }.take(6)
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TvFocusCard(onClick = { onPlayChannel(channel) }, modifier = Modifier.width(210.dp)) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (channel.logoUrl.isNotBlank()) {
                            AsyncImage(
                                model = channel.logoUrl,
                                contentDescription = channel.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(38.dp)
                            )
                        } else {
                            Icon(Icons.Default.LiveTv, contentDescription = channel.name, tint = OwnSkyAccent, modifier = Modifier.size(30.dp))
                        }
                        Column {
                            Text(channel.name, style = MaterialTheme.typography.titleSmall, color = OwnWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(StreamingWorlds.normalizeCategory(channel.groupTitle), style = MaterialTheme.typography.labelSmall, color = OwnTextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (programs.isEmpty()) {
                        item {
                            Text(
                                text = "Kein EPG verfügbar",
                                color = OwnTextMuted,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(top = 14.dp)
                            )
                        }
                    }
                    items(programs, key = { "guidepg_${channel.id}_${it.startTimeMillis}" }) { prog ->
                        val isCurrent = nowMillis in prog.startTimeMillis until prog.endTimeMillis
                        val isFuture = prog.startTimeMillis > nowMillis
                        TvFocusCard(onClick = { onPlayChannel(channel) }, modifier = Modifier.width(230.dp)) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "${timeFormat.format(Date(prog.startTimeMillis))} – ${timeFormat.format(Date(prog.endTimeMillis))}" + if (isCurrent) " · LÄUFT" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isCurrent) OwnLiveRed else OwnSkyAccent,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(prog.title, style = MaterialTheme.typography.titleSmall, color = OwnWhite, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                if (isFuture) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        TvActionButton(label = "Erinnern", compact = true, onClick = { onScheduleReminder(channel, prog) })
                                        TvActionButton(label = "Aufnehmen", compact = true, onClick = { onScheduleRecording(channel, prog) })
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Muted live preview of the focused channel (debounced, released on dispose). */
@Composable
private fun LivePreviewPane(channel: ChannelEntity) {
    val context = LocalContext.current
    val player = remember {
        ExoPlayer.Builder(context).build().apply { volume = 0f }
    }
    DisposableEffect(Unit) {
        onDispose { player.release() }
    }
    var lastLoadedUrl by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(channel.streamUrl) {
        delay(600L)
        if (lastLoadedUrl != channel.streamUrl && channel.streamUrl.isNotBlank()) {
            lastLoadedUrl = channel.streamUrl
            player.setMediaItem(MediaItem.fromUri(channel.streamUrl))
            player.prepare()
            player.playWhenReady = true
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black)
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = player
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                }
            },
            modifier = Modifier.fillMaxSize()
        )
        Surface(
            color = OwnAbyss.copy(alpha = 0.85f),
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier.align(Alignment.BottomStart).padding(8.dp)
        ) {
            Text(
                text = "VORSCHAU · ohne Ton",
                style = MaterialTheme.typography.labelSmall,
                color = OwnWhite,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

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
    onAddToMultiview: (ChannelEntity) -> Unit,
    onScheduleReminder: (ChannelEntity, EpgProgramEntity) -> Unit = { _, _ -> },
    onScheduleRecording: (ChannelEntity, EpgProgramEntity) -> Unit = { _, _ -> }
) {
    var showOnlyFavorites by remember(channels) { mutableStateOf(channels.any { it.isFavorite }) }
    var selectedCategory by remember { mutableStateOf("Alle") }
    var searchQuery by remember { mutableStateOf("") }
    var showSearchKeyboard by remember { mutableStateOf(false) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var guideMode by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(30_000L)
        }
    }

    val sortedBase = remember(channels) {
        StreamingWorlds.sortLiveChannelsForTvMenu(channels).sortedByDescending { it.isFavorite }
    }
    val totalFavoritesCount = remember(sortedBase) { sortedBase.count { it.isFavorite } }
    val totalAllCount = remember(sortedBase) { sortedBase.size }
    var selectedChannel by remember(sortedBase) { mutableStateOf(sortedBase.firstOrNull()) }
    val firstFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { firstFocus.requestFocus() }
    }

    val subCategories = remember(categories) {
        listOf("Alle", "Deutsch", "Polnisch") + categories.filter {
            !it.equals("Favoriten", ignoreCase = true) &&
                !it.equals("Alle", ignoreCase = true) &&
                !it.equals("Alle (Sortiert)", ignoreCase = true)
        }
    }

    val filtered = remember(sortedBase, upcomingEpg, showOnlyFavorites, selectedCategory, searchQuery) {
        sortedBase.filter { ch ->
            val lang = StreamingWorlds.detectLanguage(ch)
            val matchesScope = if (showOnlyFavorites) ch.isFavorite else true
            val matchesCat = when (selectedCategory) {
                "Alle" -> true
                "Deutsch" -> lang == ChannelLanguage.GERMAN
                "Polnisch" -> lang == ChannelLanguage.POLISH
                else -> StreamingWorlds.normalizeCategory(ch.groupTitle).equals(selectedCategory, ignoreCase = true)
            }
            val matchesSearch = searchQuery.isBlank() ||
                ch.name.contains(searchQuery, ignoreCase = true) ||
                ch.groupTitle.contains(searchQuery, ignoreCase = true) ||
                upcomingEpg.any { prog ->
                    matchesEpg(prog, ch) && prog.title.contains(searchQuery, ignoreCase = true)
                }
            matchesScope && matchesCat && matchesSearch
        }
    }

    val deSection = remember(filtered) {
        filtered.filter { StreamingWorlds.detectLanguage(it) == ChannelLanguage.GERMAN }
    }
    val plSection = remember(filtered) {
        filtered.filter { StreamingWorlds.detectLanguage(it) == ChannelLanguage.POLISH }
    }
    val otherSection = remember(filtered) {
        filtered.filter {
            val l = StreamingWorlds.detectLanguage(it)
            l != ChannelLanguage.GERMAN && l != ChannelLanguage.POLISH
        }
    }

    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.GERMANY) }
    val activeChannel = selectedChannel ?: filtered.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OwnAbyss)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionTitleRow(
            title = if (showOnlyFavorites) "Live-TV · Meine Favoriten" else "Live-TV · Alle Sender",
            subtitle = if (showOnlyFavorites) {
                "Getrennte Favoriten-Auswahl (${filtered.size} von $totalFavoritesCount Sendern)"
            } else {
                "EPG · Alle Sender (${filtered.size} von $totalAllCount) · Deutsch (#1) & Polnisch"
            }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TvFilterChip(
                label = "★ Favoriten ($totalFavoritesCount)",
                icon = Icons.Default.Star,
                selected = showOnlyFavorites,
                onClick = {
                    showOnlyFavorites = true
                    selectedCategory = "Alle"
                },
                modifier = Modifier.focusRequester(firstFocus),
                testTag = "livetv_tab_favorites_only"
            )
            TvFilterChip(
                label = "📺 Alle Sender ($totalAllCount)",
                selected = !showOnlyFavorites,
                onClick = {
                    showOnlyFavorites = false
                    selectedCategory = "Alle"
                },
                testTag = "livetv_tab_all_channels"
            )
            TvFilterChip(
                label = "🗓 Programmguide",
                selected = guideMode,
                onClick = { guideMode = true },
                testTag = "livetv_guide_on"
            )
            TvFilterChip(
                label = "Senderliste",
                selected = !guideMode,
                onClick = { guideMode = false },
                testTag = "livetv_guide_off"
            )
        }

        TvActionButton(
            label = searchQuery.ifBlank {
                if (showOnlyFavorites) "In Favoriten suchen…" else "Sender, Kategorie oder Sendung suchen…"
            },
            icon = Icons.Default.Search,
            selected = searchQuery.isNotBlank(),
            onClick = { showSearchKeyboard = true },
            modifier = Modifier.fillMaxWidth()
        )
        if (showSearchKeyboard) {
            TvKeyboardDialog(
                initialValue = searchQuery,
                label = "Live-TV durchsuchen",
                onDone = { searchQuery = it; showSearchKeyboard = false },
                onCancel = { showSearchKeyboard = false }
            )
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(subCategories) { cat ->
                TvFilterChip(
                    label = when (cat) {
                        "Deutsch" -> "🇩🇪 Deutsch"
                        "Polnisch" -> "🇵🇱 Polnisch"
                        else -> cat
                    },
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat }
                )
            }
        }

        if (filtered.isEmpty()) {
            Surface(
                color = OwnSurface,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Keine Sender für diese Auswahl gefunden", color = OwnTextMuted)
                }
            }
        } else if (guideMode) {
            ProgrammeGuideList(
                channels = filtered,
                upcomingEpg = upcomingEpg,
                nowMillis = nowMillis,
                timeFormat = timeFormat,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                onPlayChannel = onPlayChannel,
                onScheduleReminder = onScheduleReminder,
                onScheduleRecording = onScheduleRecording
            )
        } else if (isWideScreen) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                LazyColumn(
                    modifier = Modifier
                        .weight(1.15f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    if (showOnlyFavorites) {
                        item(key = "hdr_fav_mode") {
                            Text(
                                text = "★ Meine Favoriten (${filtered.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = OwnGold,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                            )
                        }
                        items(filtered, key = { "ch_fav_${it.id}" }) { ch ->
                            val isFirst = ch.id == filtered.firstOrNull()?.id
                            val channelEpgList = remember(upcomingEpg, ch) {
                                upcomingEpg.filter { matchesEpg(it, ch) }.sortedBy { it.startTimeMillis }
                            }
                            val currentProg = channelEpgList.firstOrNull { nowMillis in it.startTimeMillis until it.endTimeMillis }
                            val nextProg = channelEpgList.firstOrNull { it.startTimeMillis >= (currentProg?.endTimeMillis ?: nowMillis) }
                            OwlChannelRowCard(
                                channel = ch,
                                currentProg = currentProg,
                                nextProg = nextProg,
                                isSelected = activeChannel?.id == ch.id,
                                nowMillis = nowMillis,
                                timeFormat = timeFormat,
                                modifier = if (isFirst) Modifier.focusRequester(firstFocus) else Modifier,
                                onSelect = { selectedChannel = ch },
                                onPlay = { onPlayChannel(ch) }
                            )
                        }
                    } else if (selectedCategory == "Alle") {
                        if (deSection.isNotEmpty()) {
                            item(key = "hdr_de") {
                                Text(
                                    text = "🇩🇪 Deutsches TV (${deSection.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = OwnSkyAccent,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                                )
                            }
                            items(deSection, key = { "ch_de_${it.id}" }) { ch ->
                                val isFirst = ch.id == filtered.firstOrNull()?.id
                                val channelEpgList = remember(upcomingEpg, ch) {
                                    upcomingEpg.filter { matchesEpg(it, ch) }.sortedBy { it.startTimeMillis }
                                }
                                val currentProg = channelEpgList.firstOrNull { nowMillis in it.startTimeMillis until it.endTimeMillis }
                                val nextProg = channelEpgList.firstOrNull { it.startTimeMillis >= (currentProg?.endTimeMillis ?: nowMillis) }
                                OwlChannelRowCard(
                                    channel = ch,
                                    currentProg = currentProg,
                                    nextProg = nextProg,
                                    isSelected = activeChannel?.id == ch.id,
                                    nowMillis = nowMillis,
                                    timeFormat = timeFormat,
                                    modifier = if (isFirst) Modifier.focusRequester(firstFocus) else Modifier,
                                    onSelect = { selectedChannel = ch },
                                    onPlay = { onPlayChannel(ch) }
                                )
                            }
                        }
                        if (plSection.isNotEmpty()) {
                            item(key = "hdr_pl") {
                                Text(
                                    text = "🇵🇱 Polnisches TV (${plSection.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = OwnSkyAccent,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                                )
                            }
                            items(plSection, key = { "ch_pl_${it.id}" }) { ch ->
                                val channelEpgList = remember(upcomingEpg, ch) {
                                    upcomingEpg.filter { matchesEpg(it, ch) }.sortedBy { it.startTimeMillis }
                                }
                                val currentProg = channelEpgList.firstOrNull { nowMillis in it.startTimeMillis until it.endTimeMillis }
                                val nextProg = channelEpgList.firstOrNull { it.startTimeMillis >= (currentProg?.endTimeMillis ?: nowMillis) }
                                OwlChannelRowCard(
                                    channel = ch,
                                    currentProg = currentProg,
                                    nextProg = nextProg,
                                    isSelected = activeChannel?.id == ch.id,
                                    nowMillis = nowMillis,
                                    timeFormat = timeFormat,
                                    onSelect = { selectedChannel = ch },
                                    onPlay = { onPlayChannel(ch) }
                                )
                            }
                        }
                        if (otherSection.isNotEmpty()) {
                            item(key = "hdr_other") {
                                Text(
                                    text = "🌍 Weitere / International (${otherSection.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = OwnSkyAccent,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                                )
                            }
                            items(otherSection, key = { "ch_other_${it.id}" }) { ch ->
                                val channelEpgList = remember(upcomingEpg, ch) {
                                    upcomingEpg.filter { matchesEpg(it, ch) }.sortedBy { it.startTimeMillis }
                                }
                                val currentProg = channelEpgList.firstOrNull { nowMillis in it.startTimeMillis until it.endTimeMillis }
                                val nextProg = channelEpgList.firstOrNull { it.startTimeMillis >= (currentProg?.endTimeMillis ?: nowMillis) }
                                OwlChannelRowCard(
                                    channel = ch,
                                    currentProg = currentProg,
                                    nextProg = nextProg,
                                    isSelected = activeChannel?.id == ch.id,
                                    nowMillis = nowMillis,
                                    timeFormat = timeFormat,
                                    onSelect = { selectedChannel = ch },
                                    onPlay = { onPlayChannel(ch) }
                                )
                            }
                        }
                    } else {
                        items(filtered, key = { "ch_cat_${it.id}" }) { ch ->
                            val channelEpgList = remember(upcomingEpg, ch) {
                                upcomingEpg.filter { matchesEpg(it, ch) }.sortedBy { it.startTimeMillis }
                            }
                            val currentProg = channelEpgList.firstOrNull { nowMillis in it.startTimeMillis until it.endTimeMillis }
                            val nextProg = channelEpgList.firstOrNull { it.startTimeMillis >= (currentProg?.endTimeMillis ?: nowMillis) }
                            OwlChannelRowCard(
                                channel = ch,
                                currentProg = currentProg,
                                nextProg = nextProg,
                                isSelected = activeChannel?.id == ch.id,
                                nowMillis = nowMillis,
                                timeFormat = timeFormat,
                                onSelect = { selectedChannel = ch },
                                onPlay = { onPlayChannel(ch) }
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1.05f)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(18.dp),
                    color = OwnNavy,
                    border = BorderStroke(1.dp, OwnBorderSubtle)
                ) {
                    if (activeChannel != null) {
                        val channelSchedule = remember(upcomingEpg, activeChannel) {
                            upcomingEpg.filter { matchesEpg(it, activeChannel) }.sortedBy { it.startTimeMillis }
                        }
                        val currentLiveShow = channelSchedule.firstOrNull { nowMillis in it.startTimeMillis until it.endTimeMillis }

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            item {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(OwnAbyss),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (activeChannel.logoUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = activeChannel.logoUrl,
                                                contentDescription = activeChannel.name,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.fillMaxSize().padding(6.dp)
                                            )
                                        } else {
                                            Icon(Icons.Default.LiveTv, contentDescription = null, tint = OwnSkyAccent)
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = activeChannel.name,
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = OwnWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${StreamingWorlds.detectLanguage(activeChannel).label} · ${activeChannel.groupTitle}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = OwnSkyAccent
                                        )
                                    }
                                }
                            }

                            item {
                                LivePreviewPane(channel = activeChannel)
                            }

                            item {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TvActionButton(
                                        label = "Vollbild abspielen",
                                        icon = Icons.Default.PlayArrow,
                                        selected = true,
                                        onClick = { onPlayChannel(activeChannel) },
                                        testTag = "owltv_play_btn"
                                    )
                                    TvActionButton(
                                        label = if (activeChannel.isFavorite) "Favorit ✓" else "Favorit",
                                        icon = if (activeChannel.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                        accentColor = OwnGold.copy(alpha = 0.25f),
                                        selected = activeChannel.isFavorite,
                                        onClick = { onToggleFavorite(activeChannel) }
                                    )
                                    TvActionButton(
                                        label = "Aufnehmen",
                                        icon = Icons.Default.FiberManualRecord,
                                        accentColor = OwnLiveRed.copy(alpha = 0.25f),
                                        onClick = { onStartRecording(activeChannel) }
                                    )
                                    val nextShow = channelSchedule.firstOrNull { it.startTimeMillis > nowMillis }
                                    if (nextShow != null) {
                                        TvActionButton(
                                            label = "Erinnern",
                                            icon = Icons.Default.Notifications,
                                            compact = true,
                                            onClick = { onScheduleReminder(activeChannel, nextShow) }
                                        )
                                        TvActionButton(
                                            label = "Sendung aufnehmen",
                                            icon = Icons.Default.FiberManualRecord,
                                            accentColor = OwnLiveRed.copy(alpha = 0.25f),
                                            compact = true,
                                            onClick = { onScheduleRecording(activeChannel, nextShow) }
                                        )
                                    }
                                    TvActionButton(
                                        label = "Zu Multiview",
                                        icon = Icons.Default.GridView,
                                        onClick = { onAddToMultiview(activeChannel) }
                                    )
                                }
                            }

                            item {
                                Surface(
                                    color = OwnSurface,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, OwnFocusGlow.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Surface(color = OwnLiveRed, shape = RoundedCornerShape(4.dp)) {
                                                Text(
                                                    text = "JETZT LIVE",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = OwnWhite,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            if (currentLiveShow != null) {
                                                Text(
                                                    text = "${timeFormat.format(Date(currentLiveShow.startTimeMillis))} – ${timeFormat.format(Date(currentLiveShow.endTimeMillis))}",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = OwnFocusGlow
                                                )
                                                if (currentLiveShow.category.isNotBlank()) {
                                                    Text(
                                                        text = "· ${currentLiveShow.category}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = OwnSkyAccent
                                                    )
                                                }
                                            }
                                        }

                                        Text(
                                            text = currentLiveShow?.title ?: "Laufendes Fernsehprogramm",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = OwnWhite
                                        )

                                        if (!currentLiveShow?.description.isNullOrBlank()) {
                                            Text(
                                                text = currentLiveShow.description,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = OwnTextMuted
                                            )
                                        }

                                        if (currentLiveShow != null && currentLiveShow.endTimeMillis > currentLiveShow.startTimeMillis) {
                                            val ratio = ((nowMillis - currentLiveShow.startTimeMillis).toFloat() /
                                                (currentLiveShow.endTimeMillis - currentLiveShow.startTimeMillis).toFloat()).coerceIn(0f, 1f)
                                            LinearProgressIndicator(
                                                progress = { ratio },
                                                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                                                color = OwnLiveRed,
                                                trackColor = OwnSurfaceElevated
                                            )
                                        }
                                    }
                                }
                            }

                            item {
                                Text(
                                    text = "Programm heute",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = OwnWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (channelSchedule.isEmpty()) {
                                item {
                                    Text(
                                        text = "Kein EPG für diesen Sender verfügbar.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = OwnTextMuted
                                    )
                                }
                            } else {
                                items(channelSchedule, key = { "epg_${it.epgChannelId}_${it.startTimeMillis}" }) { prog ->
                                    val isCurrent = nowMillis in prog.startTimeMillis until prog.endTimeMillis
                                    val isFuture = prog.startTimeMillis > nowMillis
                                    Surface(
                                        color = if (isCurrent) OwnSurfaceElevated else OwnSurface,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, if (isCurrent) OwnLiveRed.copy(alpha = 0.6f) else OwnBorderSubtle),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Column(modifier = Modifier.width(92.dp)) {
                                                Text(
                                                    text = timeFormat.format(Date(prog.startTimeMillis)),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = if (isCurrent) OwnLiveRed else OwnSkyAccent,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = timeFormat.format(Date(prog.endTimeMillis)),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = OwnTextMuted
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = prog.title,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = OwnWhite,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (prog.category.isNotBlank()) {
                                                    Text(
                                                        text = prog.category,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = OwnTextMuted
                                                    )
                                                }
                                            }
                                            if (isFuture) {
                                                TvActionButton(label = "Erinnern", compact = true, onClick = { onScheduleReminder(activeChannel, prog) })
                                                Spacer(modifier = Modifier.width(6.dp))
                                                TvActionButton(label = "Aufnehmen", compact = true, onClick = { onScheduleRecording(activeChannel, prog) })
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
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(filtered.take(200), key = { "ch_narrow_${it.id}" }) { ch ->
                    val channelEpgList = remember(upcomingEpg, ch) {
                        upcomingEpg.filter { matchesEpg(it, ch) }.sortedBy { it.startTimeMillis }
                    }
                    val currentProg = channelEpgList.firstOrNull { nowMillis in it.startTimeMillis until it.endTimeMillis }
                    val nextProg = channelEpgList.firstOrNull { it.startTimeMillis >= (currentProg?.endTimeMillis ?: nowMillis) }
                    OwlChannelRowCard(
                        channel = ch,
                        currentProg = currentProg,
                        nextProg = nextProg,
                        isSelected = activeChannel?.id == ch.id,
                        nowMillis = nowMillis,
                        timeFormat = timeFormat,
                        onSelect = { selectedChannel = ch },
                        onPlay = { onPlayChannel(ch) }
                    )
                }
            }
        }
    }
}

@Composable
private fun OwlChannelRowCard(
    channel: ChannelEntity,
    currentProg: EpgProgramEntity?,
    nextProg: EpgProgramEntity?,
    isSelected: Boolean,
    nowMillis: Long,
    timeFormat: SimpleDateFormat,
    modifier: Modifier = Modifier,
    onSelect: () -> Unit,
    onPlay: () -> Unit
) {
    TvFocusCard(
        onClick = onPlay,
        modifier = modifier.fillMaxWidth().then(if (isSelected) Modifier.border(1.5.dp, OwnFocusGlow, RoundedCornerShape(16.dp)) else Modifier),
        focusedContainerColor = OwnSurfaceElevated
    ) {
        Row(
            modifier = Modifier.padding(12.dp).clickable { onSelect() },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(54.dp).clip(RoundedCornerShape(10.dp)).background(OwnAbyss),
                contentAlignment = Alignment.Center
            ) {
                if (channel.logoUrl.isNotBlank()) {
                    AsyncImage(
                        model = channel.logoUrl,
                        contentDescription = channel.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().padding(6.dp)
                    )
                } else {
                    Icon(Icons.Default.LiveTv, contentDescription = channel.name, tint = OwnSkyAccent)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = channel.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = OwnWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (channel.isFavorite) {
                        Icon(Icons.Default.Star, contentDescription = "Favorit", tint = OwnGold, modifier = Modifier.size(16.dp))
                    }
                    Text(
                        text = StreamingWorlds.detectLanguage(channel).shortTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = OwnSkyAccent,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (currentProg != null) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = currentProg.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = OwnWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val pct = if (currentProg.endTimeMillis > currentProg.startTimeMillis) {
                        (((nowMillis - currentProg.startTimeMillis).toFloat() / (currentProg.endTimeMillis - currentProg.startTimeMillis).toFloat()).coerceIn(0f, 1f))
                    } else 0f
                    Spacer(modifier = Modifier.height(5.dp))
                    LinearProgressIndicator(
                        progress = { pct },
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                        color = OwnLiveRed,
                        trackColor = OwnSurfaceElevated
                    )
                } else {
                    Text(
                        text = StreamingWorlds.normalizeCategory(channel.groupTitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = OwnTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (nextProg != null) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Als Nächstes: ${timeFormat.format(Date(nextProg.startTimeMillis))} · ${nextProg.title}",
                        style = MaterialTheme.typography.labelSmall,
                        color = OwnTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
