package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.data.local.ChannelEntity
import com.example.data.local.ContentType
import com.example.data.local.EpgProgramEntity
import com.example.data.local.UserProfileEntity
import com.example.data.network.BerlinWeather
import com.example.data.network.HerthaMatchcenterData
import com.example.data.network.LinkedStreamingPlatform
import com.example.data.network.YouTubeVideoItem
import com.example.system.AdGuardVpnStatus
import com.example.system.ReleaseInfo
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
import com.example.ui.theme.HerthaSurfaceElevated
import com.example.ui.theme.HerthaTextMuted
import com.example.ui.theme.HerthaWhite
import com.example.ui.theme.LiveRed
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.YouTubeRed
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    activeProfile: UserProfileEntity?,
    adGuardStatus: AdGuardVpnStatus,
    berlinWeather: BerlinWeather?,
    releaseInfo: ReleaseInfo?,
    linkedStreamingPlatforms: List<LinkedStreamingPlatform>,
    liveChannels: List<ChannelEntity>,
    liveCategories: List<String>,
    selectedCategory: String,
    favorites: List<ChannelEntity>,
    recentlyWatchedMedia: List<ChannelEntity>,
    newestMedia: List<ChannelEntity>,
    upcomingEpg: List<EpgProgramEntity>,
    herthaData: HerthaMatchcenterData?,
    matchingHerthaChannels: List<ChannelEntity>,
    youTubeQuery: String,
    youTubeCategory: String,
    youTubeVideos: List<YouTubeVideoItem>,
    isLoadingYouTube: Boolean,
    onSelectCategory: (String) -> Unit,
    onPlayChannel: (ChannelEntity) -> Unit,
    onOpenLiveTv: () -> Unit,
    onOpenHerthaMatchcenter: () -> Unit,
    onOpenMediaLibrary: () -> Unit,
    onOpenSettingsUpdates: () -> Unit,
    onSwitchProfile: () -> Unit,
    onLaunchAdGuard: () -> Unit,
    onYouTubeQueryChange: (String) -> Unit,
    onYouTubeSearch: (String, String) -> Unit,
    onPlayYouTubeVideo: (YouTubeVideoItem) -> Unit
) {
    val primaryFocusRequester = remember { FocusRequester() }
    var selectedPlatformId by remember { mutableStateOf<String?>(null) }
    var currentTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        runCatching { primaryFocusRequester.requestFocus() }
        while (true) {
            currentTimeMillis = System.currentTimeMillis()
            delay(30_000L)
        }
    }

    val clockFormatter = remember { SimpleDateFormat("HH:mm", Locale.GERMANY) }
    val dateFormatter = remember { SimpleDateFormat("EEE, dd.MM.yyyy", Locale.GERMANY) }

    val categoriesWithAll = remember(liveCategories, favorites) {
        buildList {
            add("Favoriten & Alle")
            addAll(liveCategories)
        }
    }

    val filteredLiveChannels = remember(liveChannels, selectedCategory) {
        when (selectedCategory) {
            "Alle", "Favoriten & Alle" -> liveChannels.sortedByDescending { it.isFavorite }.take(24)
            "Favoriten" -> liveChannels.filter { it.isFavorite }
            else -> liveChannels.filter { it.groupTitle.equals(selectedCategory, ignoreCase = true) }
        }
    }

    val selectedPlatform = remember(linkedStreamingPlatforms, selectedPlatformId) {
        linkedStreamingPlatforms.firstOrNull { it.spec.id == selectedPlatformId }
    }

    val featuredHerthaMatch = remember(herthaData) {
        val matches = herthaData?.matches.orEmpty()
        matches.firstOrNull { it.isLive }
            ?: matches.lastOrNull { !it.isFinished }
            ?: matches.firstOrNull()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(HerthaAbyss, HerthaNavy, HerthaAbyss)
                )
            ),
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // HEADER: Left = Brand + Profile + Updates | Right = AdGuard VPN + Uhrzeit, Datum & Wetter Berlin
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.hertha_one_icon),
                        contentDescription = "HERTHA ONE",
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Column {
                        Text(
                            text = "HERTHA ONE",
                            style = MaterialTheme.typography.headlineSmall,
                            color = HerthaWhite
                        )
                        Text(
                            text = "Fire TV Home · v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelSmall,
                            color = HerthaSkyAccent
                        )
                    }
                    TvActionButton(
                        label = activeProfile?.name ?: "Profil",
                        icon = Icons.Default.Person,
                        onClick = onSwitchProfile,
                        testTag = "home_profile_button"
                    )
                    val updateAvailable = releaseInfo?.isUpdateAvailable == true
                    TvActionButton(
                        label = if (updateAvailable) "Update v${releaseInfo?.versionName}" else "Updates",
                        icon = Icons.Default.SystemUpdate,
                        selected = updateAvailable,
                        accentColor = if (updateAvailable) AmberGold.copy(alpha = 0.28f) else HerthaSurfaceElevated,
                        onClick = onOpenSettingsUpdates,
                        testTag = "home_update_button"
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TvActionButton(
                        label = if (adGuardStatus.isVpnActive) {
                            "AdGuard VPN Aktiv"
                        } else if (adGuardStatus.isAdGuardInstalled) {
                            "AdGuard (Aus)"
                        } else {
                            "VPN Prüfen"
                        },
                        icon = Icons.Default.Shield,
                        selected = adGuardStatus.isVpnActive,
                        accentColor = if (adGuardStatus.isVpnActive) PitchEmerald.copy(alpha = 0.28f) else LiveRed.copy(alpha = 0.22f),
                        onClick = onLaunchAdGuard,
                        testTag = "home_adguard_button"
                    )

                    // Top-right: Uhrzeit, Datum, Wetter Berlin
                    Surface(
                        color = HerthaSurface,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = clockFormatter.format(Date(currentTimeMillis)),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = HerthaWhite
                                )
                                Text(
                                    text = dateFormatter.format(Date(currentTimeMillis)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HerthaTextMuted
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if ((berlinWeather?.weatherCode ?: 0) <= 1) Icons.Default.WbSunny else Icons.Default.Cloud,
                                    contentDescription = "Wetter Berlin",
                                    tint = AmberGold,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text(
                                        text = if (berlinWeather != null) "${berlinWeather.temperatureC}°C" else "Berlin",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = HerthaWhite
                                    )
                                    Text(
                                        text = berlinWeather?.conditionLabel ?: "Lade…",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = HerthaSkyAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 1. STREAMING-WELTEN (Disney+, Netflix, Prime Video, Sky, DAZN, etc.) verlinkt mit IPTV-Datenbank
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitleRow(
                    title = "Streaming-Anbieter & IPTV-Welten",
                    subtitle = "Disney+, Netflix, Prime, Sky & mehr direkt mit deiner IPTV-Datenbank verlinkt",
                    actionLabel = "IPTV verwalten",
                    onActionClick = onOpenSettingsUpdates
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(linkedStreamingPlatforms, key = { it.spec.id }) { platform ->
                        val isFirst = platform.spec.id == linkedStreamingPlatforms.firstOrNull()?.spec?.id
                        val isSelected = selectedPlatformId == platform.spec.id
                        TvFocusCard(
                            onClick = {
                                selectedPlatformId = if (isSelected) null else platform.spec.id
                            },
                            modifier = Modifier
                                .width(195.dp)
                                .then(if (isFirst) Modifier.focusRequester(primaryFocusRequester) else Modifier),
                            containerColor = if (isSelected) platform.spec.accentColor.copy(alpha = 0.55f) else HerthaSurface,
                            testTag = "streaming_world_${platform.spec.id}"
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(platform.spec.accentColor)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = platform.spec.displayName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = HerthaWhite,
                                    maxLines = 1
                                )
                                Text(
                                    text = platform.spec.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HerthaTextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (platform.matchedItems.isNotEmpty()) {
                                        "${platform.matchedItems.size} Treffer in IPTV"
                                    } else {
                                        "Verknüpft (0 Treffer)"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (platform.matchedItems.isNotEmpty()) PitchEmerald else HerthaSkyAccent
                                )
                            }
                        }
                    }
                }

                if (selectedPlatform != null) {
                    Surface(
                        color = HerthaSurface,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${selectedPlatform.spec.displayName} · Verknüpfte IPTV-Einträge (${selectedPlatform.matchedItems.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = HerthaWhite
                                )
                                TvActionButton(label = "Schließen", onClick = { selectedPlatformId = null })
                            }
                            if (selectedPlatform.matchedItems.isEmpty()) {
                                Text(
                                    text = "Keine passenden Kanäle/VODs für ${selectedPlatform.spec.displayName} in deiner aktuellen IPTV-Liste. Importiere deine M3U/Xtream-Daten in den Einstellungen.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = HerthaTextMuted
                                )
                            } else {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    items(selectedPlatform.matchedItems.take(15), key = { "sw_${it.id}" }) { item ->
                                        ChannelPreviewCard(
                                            channel = item,
                                            epg = null,
                                            nowMillis = currentTimeMillis,
                                            onClick = { onPlayChannel(item) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. LIVE IM TV: Favoritensender samt EPG, Vorschaubild & Logos
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitleRow(
                    title = "Live im TV · Favoriten & EPG",
                    subtitle = "Favoritensender zuerst mit aktuellem Programm & Senderlogos",
                    actionLabel = "Alle Sender & EPG",
                    onActionClick = onOpenLiveTv
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categoriesWithAll) { cat ->
                        TvFilterChip(
                            label = cat,
                            selected = selectedCategory == cat || (selectedCategory == "Alle" && cat == "Favoriten & Alle"),
                            icon = if (cat.contains("Favoriten")) Icons.Default.Star else Icons.Default.LiveTv,
                            onClick = { onSelectCategory(cat) },
                            testTag = "home_cat_$cat"
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(filteredLiveChannels, key = { it.id }) { channel ->
                        val epg = upcomingEpg.firstOrNull {
                            it.epgChannelId.equals(channel.epgChannelId, ignoreCase = true) &&
                                it.startTimeMillis <= currentTimeMillis && it.endTimeMillis >= currentTimeMillis
                        }
                        ChannelPreviewCard(
                            channel = channel,
                            epg = epg,
                            nowMillis = currentTimeMillis,
                            onClick = { onPlayChannel(channel) }
                        )
                    }
                }
            }
        }

        // 3. ZULETZT ANGESEHEN / FORTFAHREN (Filme & Serien mit Titelbild, Staffel, Folge, Fortschritt, IMDb)
        if (recentlyWatchedMedia.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionTitleRow(
                        title = "Zuletzt angesehen · Fortfahren",
                        subtitle = "Filme & Serien mit Titelbild, Staffel, Folge, Fortschritt & IMDb-Daten",
                        actionLabel = "Mediathek",
                        onActionClick = onOpenMediaLibrary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(recentlyWatchedMedia, key = { "resume_${it.id}" }) { media ->
                            RichMediaCard(
                                item = media,
                                showProgress = true,
                                onClick = { onPlayChannel(media) }
                            )
                        }
                    }
                }
            }
        }

        // 4. NEUESTE FILME & SERIEN aus der IPTV-Mediathek mit IMDb-Metadaten
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitleRow(
                    title = "Neueste Filme & Serien (IPTV-Mediathek)",
                    subtitle = "Geladen vom IPTV-Anbieter mit Titelbild, Staffel/Folge & IMDb-Bewertung",
                    actionLabel = "Alle Filme & Serien",
                    onActionClick = onOpenMediaLibrary
                )
                if (newestMedia.isEmpty()) {
                    TvFocusCard(onClick = onOpenSettingsUpdates, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Noch keine VOD-Filme/Serien geladen", style = MaterialTheme.typography.titleMedium, color = HerthaWhite)
                            Text("Verbinde deinen Xtream-Codes- oder M3U-Anbieter in den Einstellungen.", style = MaterialTheme.typography.bodyMedium, color = HerthaTextMuted)
                        }
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(newestMedia, key = { "new_media_${it.id}" }) { media ->
                            RichMediaCard(
                                item = media,
                                showProgress = media.resumePositionMs > 0L,
                                onClick = { onPlayChannel(media) }
                            )
                        }
                    }
                }
            }
        }

        // 5. WANN SPIELT HERTHA BSC & AUF WELCHEM KANAL (aus dem Netz + IPTV verlinkt)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitleRow(
                    title = "Hertha BSC · Nächstes Spiel & TV-Kanal",
                    subtitle = "Live-Spielplan aus dem Netz direkt mit deinen IPTV-Sportsendern verknüpft",
                    actionLabel = "Matchcenter öffnen",
                    onActionClick = onOpenHerthaMatchcenter
                )
                Surface(
                    color = HerthaSurface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .background(
                                Brush.horizontalGradient(
                                    listOf(HerthaRoyalBlue.copy(alpha = 0.45f), HerthaSurface)
                                )
                            )
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (featuredHerthaMatch != null) {
                            val score = if (featuredHerthaMatch.homeGoals != null && featuredHerthaMatch.awayGoals != null) {
                                "${featuredHerthaMatch.homeGoals} : ${featuredHerthaMatch.awayGoals}"
                            } else {
                                "VS"
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${featuredHerthaMatch.competition} · ${featuredHerthaMatch.matchdayName} · ${featuredHerthaMatch.dateTimeIso.take(10)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = HerthaSkyAccent
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${featuredHerthaMatch.homeTeam}  $score  ${featuredHerthaMatch.awayTeam}",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = HerthaWhite
                                    )
                                    Text(
                                        text = "Stadion: ${featuredHerthaMatch.venue} · Übertragung: ${featuredHerthaMatch.suggestedBroadcastHint}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = HerthaTextMuted
                                    )
                                }
                                TvActionButton(
                                    label = "Matchcenter",
                                    icon = Icons.Default.SportsSoccer,
                                    selected = true,
                                    onClick = onOpenHerthaMatchcenter
                                )
                            }
                        } else {
                            Text(
                                text = "Lade Hertha-BSC-Spielplan von OpenLigaDB…",
                                style = MaterialTheme.typography.titleMedium,
                                color = HerthaWhite
                            )
                        }

                        if (matchingHerthaChannels.isNotEmpty()) {
                            Text(
                                text = "Direkt im IPTV ansehen:",
                                style = MaterialTheme.typography.labelLarge,
                                color = PitchEmerald
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(matchingHerthaChannels.take(8), key = { "hertha_link_${it.id}" }) { ch ->
                                    TvActionButton(
                                        label = ch.name,
                                        icon = Icons.Default.PlayArrow,
                                        selected = true,
                                        onClick = { onPlayChannel(ch) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. YOUTUBE DIREKT IM HOME-DISPLAY (SmartTube-inspiriert)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitleRow(
                    title = "YouTube im Home-Display",
                    subtitle = "SmartTube-inspirierte TV-Suche & integrierter Player ohne App-Wechsel"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = youTubeQuery,
                        onValueChange = onYouTubeQueryChange,
                        placeholder = { Text("YouTube durchsuchen (z.B. Hertha BSC, Highlights…)") },
                        singleLine = true,
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null, tint = HerthaSkyAccent)
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = { onYouTubeSearch(youTubeQuery, youTubeCategory) }
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    TvActionButton(
                        label = "Suchen",
                        icon = Icons.Default.Search,
                        selected = true,
                        accentColor = YouTubeRed,
                        onClick = { onYouTubeSearch(youTubeQuery, youTubeCategory) },
                        testTag = "home_youtube_search_btn"
                    )
                    TvActionButton(
                        label = "Neu",
                        icon = Icons.Default.Refresh,
                        onClick = { onYouTubeSearch(youTubeQuery, youTubeCategory) },
                        testTag = "home_youtube_refresh_btn"
                    )
                }

                val ytCategories = listOf("Hertha BSC", "Highlights", "Live", "Sport", "Nachrichten", "Musik", "Gaming")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(ytCategories) { ytCat ->
                        TvFilterChip(
                            label = ytCat,
                            selected = youTubeCategory == ytCat,
                            icon = Icons.Default.VideoLibrary,
                            onClick = { onYouTubeSearch(youTubeQuery, ytCat) },
                            testTag = "yt_cat_$ytCat"
                        )
                    }
                }

                if (isLoadingYouTube) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = HerthaElectricBlue, strokeWidth = 2.5.dp)
                        Text("Lade YouTube-Ergebnisse…", style = MaterialTheme.typography.bodyMedium, color = HerthaTextMuted)
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(youTubeVideos, key = { it.videoId }) { video ->
                            TvFocusCard(
                                onClick = { onPlayYouTubeVideo(video) },
                                modifier = Modifier.width(250.dp),
                                testTag = "yt_card_${video.videoId}"
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(136.dp)
                                        .background(HerthaAbyss)
                                ) {
                                    AsyncImage(
                                        model = video.thumbnailUrl,
                                        contentDescription = video.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Surface(
                                        color = HerthaAbyss.copy(alpha = 0.85f),
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(8.dp)
                                    ) {
                                        Text(
                                            text = video.durationOrDate,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = HerthaWhite,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Surface(
                                        color = YouTubeRed.copy(alpha = 0.9f),
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            tint = HerthaWhite,
                                            modifier = Modifier
                                                .padding(4.dp)
                                                .size(16.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = video.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = HerthaWhite,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = video.channelName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = HerthaTextMuted,
                                        maxLines = 1,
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

@Composable
private fun ChannelPreviewCard(
    channel: ChannelEntity,
    epg: EpgProgramEntity?,
    nowMillis: Long,
    onClick: () -> Unit
) {
    TvFocusCard(
        onClick = onClick,
        modifier = Modifier.width(240.dp),
        testTag = "channel_card_${channel.id}"
    ) {
        Column {
            // TV-style preview header with logo & LIVE badge
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .background(
                        Brush.linearGradient(
                            listOf(HerthaRoyalBlue.copy(alpha = 0.45f), HerthaAbyss)
                        )
                    )
                    .padding(12.dp)
            ) {
                if (channel.logoUrl.isNotBlank()) {
                    AsyncImage(
                        model = channel.logoUrl,
                        contentDescription = channel.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(58.dp)
                            .align(Alignment.Center)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.LiveTv,
                        contentDescription = channel.name,
                        tint = HerthaSkyAccent,
                        modifier = Modifier
                            .size(40.dp)
                            .align(Alignment.Center)
                    )
                }

                Surface(
                    color = if (channel.isFavorite) AmberGold else LiveRed,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.align(Alignment.TopStart)
                ) {
                    Text(
                        text = if (channel.isFavorite) "FAVORIT" else "LIVE",
                        style = MaterialTheme.typography.labelSmall,
                        color = HerthaAbyss,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = HerthaWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = epg?.title ?: channel.groupTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = HerthaTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (epg != null && epg.endTimeMillis > epg.startTimeMillis) {
                    val progress = ((nowMillis - epg.startTimeMillis).toFloat() /
                        (epg.endTimeMillis - epg.startTimeMillis).toFloat()).coerceIn(0f, 1f)
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape),
                        color = HerthaElectricBlue,
                        trackColor = HerthaAbyss
                    )
                }
            }
        }
    }
}

@Composable
private fun RichMediaCard(
    item: ChannelEntity,
    showProgress: Boolean,
    onClick: () -> Unit
) {
    TvFocusCard(
        onClick = onClick,
        modifier = Modifier.width(210.dp),
        testTag = "media_card_${item.id}"
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(155.dp)
                    .background(HerthaNavy),
                contentAlignment = Alignment.Center
            ) {
                if (item.logoUrl.isNotBlank()) {
                    AsyncImage(
                        model = item.logoUrl,
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Movie,
                        contentDescription = item.name,
                        tint = HerthaSkyAccent,
                        modifier = Modifier.size(44.dp)
                    )
                }

                val imdbBadge = item.imdbRating.ifBlank { item.rating }
                if (imdbBadge.isNotBlank()) {
                    Surface(
                        color = AmberGold,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "IMDb $imdbBadge",
                            style = MaterialTheme.typography.labelSmall,
                            color = HerthaAbyss,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                if (item.contentType == ContentType.SERIES && item.seasonNumber > 0) {
                    Surface(
                        color = HerthaRoyalBlue.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "S${item.seasonNumber.toString().padStart(2, '0')}E${item.episodeNumber.toString().padStart(2, '0')}",
                            style = MaterialTheme.typography.labelSmall,
                            color = HerthaWhite,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (item.contentType == ContentType.SERIES && item.seriesName.isNotBlank()) {
                        "${item.seriesName} · S${item.seasonNumber}E${item.episodeNumber}"
                    } else {
                        item.name
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = HerthaWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                val metaLine = listOfNotNull(
                    item.releaseYear.takeIf { it.isNotBlank() },
                    item.imdbId.takeIf { it.isNotBlank() },
                    item.groupTitle.takeIf { it.isNotBlank() }
                ).joinToString(" · ")
                Text(
                    text = metaLine.ifBlank { "IPTV Mediathek" },
                    style = MaterialTheme.typography.labelSmall,
                    color = HerthaSkyAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (showProgress && item.durationMs > 0L && item.resumePositionMs > 0L) {
                    val ratio = (item.resumePositionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f)
                    val minsWatched = item.resumePositionMs / 60_000L
                    val minsTotal = item.durationMs / 60_000L
                    LinearProgressIndicator(
                        progress = { ratio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(CircleShape),
                        color = PitchEmerald,
                        trackColor = HerthaAbyss
                    )
                    Text(
                        text = "Fortschritt: ${(ratio * 100).toInt()}% ($minsWatched/$minsTotal Min.)",
                        style = MaterialTheme.typography.labelSmall,
                        color = PitchEmerald
                    )
                }
            }
        }
    }
}
