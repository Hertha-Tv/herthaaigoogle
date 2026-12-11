package tv.own.owntv.features.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import tv.own.owntv.R
import tv.own.owntv.core.content.BerlinWeather
import tv.own.owntv.core.content.ChannelLanguage
import tv.own.owntv.core.content.HerthaMatchcenterData
import tv.own.owntv.core.content.LinkedStreamingPlatform
import tv.own.owntv.core.content.StreamingWorlds
import tv.own.owntv.core.content.YouTubeHistoryItem
import tv.own.owntv.core.content.YouTubeVideoItem
import tv.own.owntv.core.model.ChannelEntity
import tv.own.owntv.core.model.ContentType
import tv.own.owntv.core.model.EpgProgramEntity
import tv.own.owntv.core.model.UserProfileEntity
import tv.own.owntv.core.theme.OwnAbyss
import tv.own.owntv.core.theme.OwnElectricBlue
import tv.own.owntv.core.theme.OwnGold
import tv.own.owntv.core.theme.OwnLiveRed
import tv.own.owntv.core.theme.OwnNavy
import tv.own.owntv.core.theme.OwnRoyalBlue
import tv.own.owntv.core.theme.OwnSkyAccent
import tv.own.owntv.core.theme.OwnSurface
import tv.own.owntv.core.theme.OwnTextMuted
import tv.own.owntv.core.theme.OwnWhite
import tv.own.owntv.core.theme.OwnYouTubeRed
import tv.own.owntv.ui.components.FlexibleSplitBar
import tv.own.owntv.ui.components.ProfileAvatarBadge
import tv.own.owntv.ui.components.RichMediaCard
import tv.own.owntv.ui.components.SectionTitleRow
import tv.own.owntv.ui.components.TvActionButton
import tv.own.owntv.ui.components.TvFilterChip
import tv.own.owntv.ui.components.TvFocusCard
import tv.own.owntv.ui.components.TvKeyboardDialog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Isolated clock so the 30 s tick does not recompose the whole home screen. */
@Composable
private fun HomeClock() {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(30_000L)
        }
    }
    val clockFormatter = remember { SimpleDateFormat("HH:mm", Locale.GERMANY) }
    val dateFormatter = remember { SimpleDateFormat("EEE, dd.MM.yyyy", Locale.GERMANY) }
    Column(horizontalAlignment = Alignment.End) {
        Text(
            text = clockFormatter.format(Date(now)),
            style = MaterialTheme.typography.titleLarge,
            color = OwnWhite
        )
        Text(
            text = dateFormatter.format(Date(now)),
            style = MaterialTheme.typography.labelSmall,
            color = OwnTextMuted
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    activeProfile: UserProfileEntity?,
    berlinWeather: BerlinWeather?,
    linkedStreamingPlatforms: List<LinkedStreamingPlatform>,
    allIptvItems: List<ChannelEntity>,
    liveChannels: List<ChannelEntity>,
    favorites: List<ChannelEntity>,
    recentlyWatchedMedia: List<ChannelEntity>,
    newestMovies: List<ChannelEntity>,
    newestSeries: List<ChannelEntity>,
    upcomingEpg: List<EpgProgramEntity>,
    herthaData: HerthaMatchcenterData?,
    matchingHerthaChannels: List<ChannelEntity>,
    youTubeQuery: String,
    youTubeCategory: String,
    youTubeRecentSearches: List<String>,
    youTubeVideos: List<YouTubeVideoItem>,
    youTubeHistory: List<YouTubeHistoryItem>,
    youTubeHistoryRecommendations: List<YouTubeVideoItem>,
    isLoadingYouTube: Boolean,
    onPlayChannel: (ChannelEntity) -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    onOpenLiveTv: () -> Unit,
    onOpenHerthaMatchcenter: () -> Unit,
    onOpenMediaLibrary: () -> Unit,
    onOpenMovies: () -> Unit = onOpenMediaLibrary,
    onOpenSeries: () -> Unit = onOpenMediaLibrary,
    onReturnToFireTv: () -> Unit,
    onOpenSettings: () -> Unit,
    onSwitchProfile: () -> Unit,
    onYouTubeQueryChange: (String) -> Unit,
    onYouTubeSearch: (String, String) -> Unit,
    onPlayYouTubeVideo: (YouTubeVideoItem) -> Unit
) {
    val primaryFocusRequester = remember { FocusRequester() }
    val homeListState = rememberLazyListState()
    val firstStreamingPlatformId = linkedStreamingPlatforms.firstOrNull()?.spec?.id
    var activeStreamingMenuPlatformId by remember { mutableStateOf<String?>(null) }
    var currentTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var homeLanguage by remember(activeProfile?.id) { mutableStateOf(activeProfile?.defaultLanguage ?: "Alle") }
    var showYouTubeKeyboard by remember { mutableStateOf(false) }

    LaunchedEffect(firstStreamingPlatformId) {
        homeListState.scrollToItem(0)
        if (firstStreamingPlatformId != null) {
            delay(100L)
            runCatching { primaryFocusRequester.requestFocus() }
        }
        while (true) {
            currentTimeMillis = System.currentTimeMillis()
            delay(30_000L)
        }
    }

    val favoriteLiveChannels = remember(favorites) {
        favorites.filter { it.contentType == ContentType.LIVE }
    }

    val homeMovies = remember(newestMovies, homeLanguage) {
        newestMovies.filter { item ->
            when (homeLanguage) {
                "Deutsch" -> StreamingWorlds.detectLanguage(item) == ChannelLanguage.GERMAN
                "Polnisch" -> StreamingWorlds.detectLanguage(item) == ChannelLanguage.POLISH
                else -> true
            }
        }
    }

    val homeSeries = remember(newestSeries, homeLanguage) {
        newestSeries.filter { item ->
            when (homeLanguage) {
                "Deutsch" -> StreamingWorlds.detectLanguage(item) == ChannelLanguage.GERMAN
                "Polnisch" -> StreamingWorlds.detectLanguage(item) == ChannelLanguage.POLISH
                else -> true
            }
        }
    }

    val selectedPlatform = remember(linkedStreamingPlatforms, activeStreamingMenuPlatformId) {
        linkedStreamingPlatforms.firstOrNull { it.spec.id == activeStreamingMenuPlatformId }
    }

    val featuredHerthaMatch = remember(herthaData) {
        val matches = herthaData?.matches.orEmpty()
        matches.firstOrNull { it.isLive }
            ?: matches.lastOrNull { !it.isFinished }
            ?: matches.firstOrNull()
    }

    LazyColumn(
        state = homeListState,
        modifier = Modifier
            .fillMaxSize()
            .background(OwnAbyss)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // HEADER
        item {
            FlexibleSplitBar(
                minSplitWidth = 640.dp,
                startContent = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.hometv_logo),
                            contentDescription = "German4K",
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Column {
                            Text(
                                text = "HomeTV",
                                style = MaterialTheme.typography.headlineMedium,
                                color = OwnWhite
                            )
                            Text(
                                text = "Smart TV · v${tv.own.owntv.BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelSmall,
                                color = OwnSkyAccent
                            )
                        }
                    }
                },
                endContent = {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = OwnSurface.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                HomeClock()
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if ((berlinWeather?.weatherCode ?: 0) <= 1) Icons.Default.WbSunny else Icons.Default.Cloud,
                                        contentDescription = "Wetter Berlin",
                                        tint = OwnGold,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column {
                                        Text(
                                            text = if (berlinWeather != null) "${berlinWeather.temperatureC}°C" else "Berlin",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = OwnWhite
                                        )
                                        Text(
                                            text = berlinWeather?.conditionLabel ?: "Lade…",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = OwnSkyAccent
                                        )
                                    }
                                }
                            }
                        }

                        TvActionButton(
                            label = "Fire TV",
                            icon = Icons.AutoMirrored.Filled.ExitToApp,
                            compact = true,
                            accentColor = OwnGold,
                            onClick = onReturnToFireTv,
                            testTag = "home_top_return_firetv"
                        )

                        ProfileAvatarBadge(
                            avatarKey = activeProfile?.avatarKey,
                            onClick = onSwitchProfile,
                            size = 36.dp,
                            testTag = "home_profile_avatar_btn"
                        )
                    }
                }
            )
        }

        // Hero spotlight: newest movie, one big image (fast to load)
        item {
            val hero = newestMovies.firstOrNull()
            if (hero != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(330.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(OwnNavy)
                ) {
                    AsyncImage(
                        model = hero.logoUrl,
                        contentDescription = hero.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f)),
                                startY = 180f
                            )
                        )
                    )
                    Column(
                        modifier = Modifier.align(Alignment.BottomStart).padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = hero.name,
                            style = MaterialTheme.typography.headlineLarge,
                            color = OwnWhite,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (hero.releaseYear.isNotBlank()) {
                                Text(hero.releaseYear, style = MaterialTheme.typography.titleMedium, color = OwnWhite)
                            }
                            val heroRating = hero.imdbRating.ifBlank { hero.rating }
                            if (heroRating.isNotBlank()) {
                                Surface(color = OwnGold.copy(alpha = 0.18f), shape = RoundedCornerShape(8.dp)) {
                                    Text(
                                        text = "IMDb $heroRating",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = OwnGold,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Text(
                                text = StreamingWorlds.detectLanguage(hero).label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = OwnSkyAccent
                            )
                        }
                        TvActionButton(
                            label = "Abspielen",
                            icon = Icons.Default.PlayArrow,
                            selected = true,
                            onClick = { onPlayChannel(hero) },
                            testTag = "home_hero_play_btn"
                        )
                    }
                }
            }
        }

        // Streaming platforms
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitleRow(
                    title = "IPTV Streamingdienste",
                    subtitle = "Klick öffnet das IPTV-Auswahlmenü für den jeweiligen Anbieter"
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(linkedStreamingPlatforms, key = { it.spec.id }) { platform ->
                        TvFocusCard(
                            onClick = { activeStreamingMenuPlatformId = platform.spec.id },
                            modifier = Modifier.width(210.dp).then(
                                if (platform.spec.id == firstStreamingPlatformId) Modifier.focusRequester(primaryFocusRequester) else Modifier
                            ),
                            testTag = "streaming_world_${platform.spec.id}"
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Image(
                                    painter = painterResource(platform.spec.logoResId),
                                    contentDescription = platform.spec.displayName,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = platform.spec.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = OwnWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = platform.spec.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = OwnTextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (platform.matchedItems.isNotEmpty()) {
                                            "${platform.matchedItems.size} IPTV-Einträge →"
                                        } else {
                                            "Menü öffnen →"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (platform.matchedItems.isNotEmpty()) OwnEmeraldAlias() else OwnSkyAccent,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Movies & series per provider
        item {
            val providerPlatforms = linkedStreamingPlatforms.filter { p ->
                p.matchedItems.any { it.contentType == ContentType.MOVIE || it.contentType == ContentType.SERIES }
            }
            if (providerPlatforms.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    Text(
                        text = "Filme & Serien nach Anbieter",
                        style = MaterialTheme.typography.headlineSmall,
                        color = OwnWhite
                    )
                    providerPlatforms.take(4).forEach { platform ->
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Image(
                                    painter = painterResource(platform.spec.logoResId),
                                    contentDescription = platform.spec.displayName,
                                    modifier = Modifier.size(34.dp).clip(RoundedCornerShape(8.dp))
                                )
                                Text(
                                    text = platform.spec.displayName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = OwnWhite,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${platform.matchedItems.count { it.contentType == ContentType.MOVIE }} Filme · ${platform.matchedItems.count { it.contentType == ContentType.SERIES }} Serien",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = OwnTextMuted
                                )
                                TvActionButton(
                                    label = "Alle anzeigen",
                                    compact = true,
                                    onClick = { activeStreamingMenuPlatformId = platform.spec.id }
                                )
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                items(
                                    platform.matchedItems.filter { it.contentType != ContentType.LIVE }.take(12),
                                    key = { "prov_${platform.spec.id}_${it.id}" }
                                ) { item ->
                                    RichMediaCard(
                                        item = item,
                                        showProgress = item.resumePositionMs > 0L,
                                        onClick = { onPlayChannel(item) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Resume
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitleRow(
                    title = "Wiedergabe fortsetzen",
                    subtitle = "Zuletzt geschaute Filme & Serien mit letztem Stand, Staffel/Folge & IMDb",
                    actionLabel = "Alle Medien",
                    onActionClick = onOpenMediaLibrary
                )
                if (recentlyWatchedMedia.isEmpty()) {
                    TvFocusCard(
                        onClick = onOpenMediaLibrary,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "home_resume_empty_card"
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = OwnSkyAccent)
                                Text("Noch keine angefangenen Filme oder Serien", style = MaterialTheme.typography.titleMedium, color = OwnWhite)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Starte einen Titel, und er erscheint hier mit Poster und Fortschritt.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = OwnTextMuted
                            )
                        }
                    }
                } else {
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

        // Because you watched
        item {
            val seenGroups = remember(recentlyWatchedMedia) {
                recentlyWatchedMedia
                    .map { StreamingWorlds.normalizeCategory(it.groupTitle) }
                    .groupingBy { it }
                    .eachCount()
                    .entries
                    .sortedByDescending { it.value }
                    .take(2)
                    .map { it.key }
            }
            val recommendations = remember(newestMovies, newestSeries, seenGroups, recentlyWatchedMedia) {
                val seenIds = recentlyWatchedMedia.mapTo(mutableSetOf()) { it.id }
                (newestMovies + newestSeries).filter {
                    StreamingWorlds.normalizeCategory(it.groupTitle) in seenGroups && it.id !in seenIds
                }
            }
            if (recommendations.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionTitleRow(
                        title = "Weil du sahst",
                        subtitle = "Mehr aus deinen zuletzt gesehenen Kategorien"
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(recommendations, key = { "because_${it.id}" }) { item ->
                            RichMediaCard(
                                item = item,
                                showProgress = item.resumePositionMs > 0L,
                                onClick = { onPlayChannel(item) }
                            )
                        }
                    }
                }
            }
        }

        // Live favorites
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FlexibleSplitBar(
                    minSplitWidth = 600.dp,
                    startContent = {
                        Column {
                            Text(
                                text = "Live im TV · Meine Favoriten (${favoriteLiveChannels.size})",
                                style = MaterialTheme.typography.headlineSmall,
                                color = OwnWhite
                            )
                            Text(
                                text = "Auf deine Favoritensender beschränkt – mit EPG & Schnellauswahl",
                                style = MaterialTheme.typography.bodyMedium,
                                color = OwnTextMuted
                            )
                        }
                    },
                    endContent = {
                        TvActionButton(
                            label = "Alle Sender & EPG",
                            icon = Icons.Default.LiveTv,
                            onClick = onOpenLiveTv,
                            testTag = "home_open_livetv_btn"
                        )
                    }
                )

                if (favoriteLiveChannels.isEmpty()) {
                    TvFocusCard(
                        onClick = onOpenLiveTv,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "home_no_favorites_card"
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Default.LiveTv, contentDescription = null, tint = OwnGold)
                            Column {
                                Text("Noch keine Live-TV Favoriten ausgewählt", style = MaterialTheme.typography.titleMedium, color = OwnWhite)
                                Text("Klicke hier, um Sender aus deinem deutschen oder polnischen TV als Favorit zu markieren.", style = MaterialTheme.typography.bodyMedium, color = OwnTextMuted)
                            }
                        }
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(favoriteLiveChannels, key = { "fav_live_${it.id}" }) { channel ->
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
        }

        // YouTube
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitleRow(
                    title = "YouTube · Suche & Empfehlungen",
                    subtitle = "Generelle Suche mit Verlauf aus deinen letzten Suchen & personalisierten Empfehlungen"
                )

                if (youTubeHistory.isNotEmpty()) {
                    Text(
                        text = "Zuletzt angesehen",
                        style = MaterialTheme.typography.titleMedium,
                        color = OwnWhite,
                        fontWeight = FontWeight.Bold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(youTubeHistory, key = { "yt_hist_${it.videoId}" }) { entry ->
                            YouTubeMiniCard(
                                video = YouTubeVideoItem(entry.videoId, entry.title, entry.channelName, entry.thumbnailUrl, "", "Verlauf"),
                                onClick = {
                                    onPlayYouTubeVideo(
                                        YouTubeVideoItem(entry.videoId, entry.title, entry.channelName, entry.thumbnailUrl, "", "Verlauf")
                                    )
                                },
                                testTag = "yt_history_${entry.videoId}"
                            )
                        }
                    }
                }

                if (youTubeHistoryRecommendations.isNotEmpty()) {
                    Text(
                        text = "Nach deinem Verlauf",
                        style = MaterialTheme.typography.titleMedium,
                        color = OwnWhite,
                        fontWeight = FontWeight.Bold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(youTubeHistoryRecommendations, key = { "yt_rec_${it.videoId}" }) { video ->
                            YouTubeMiniCard(
                                video = video,
                                onClick = { onPlayYouTubeVideo(video) },
                                testTag = "yt_rec_${video.videoId}"
                            )
                        }
                    }
                }

                FlexibleSplitBar(
                    minSplitWidth = 580.dp,
                    startContent = {
                        TvActionButton(
                            label = youTubeQuery.ifBlank { "YouTube durchsuchen (Filme, Musik, Sport, Technik…)" },
                            icon = Icons.Default.Search,
                            selected = youTubeQuery.isNotBlank(),
                            onClick = { showYouTubeKeyboard = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    endContent = {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TvActionButton(
                                label = "Suchen",
                                icon = Icons.Default.Search,
                                selected = true,
                                accentColor = OwnYouTubeRed,
                                onClick = { onYouTubeSearch(youTubeQuery, youTubeCategory) },
                                testTag = "home_youtube_search_btn"
                            )
                            TvActionButton(
                                label = "Empfehlungen",
                                icon = Icons.Default.Refresh,
                                onClick = {
                                    onYouTubeQueryChange("")
                                    onYouTubeSearch("", "Empfohlen")
                                },
                                testTag = "home_youtube_refresh_btn"
                            )
                        }
                    }
                )

                if (showYouTubeKeyboard) {
                    TvKeyboardDialog(
                        initialValue = youTubeQuery,
                        label = "YouTube durchsuchen",
                        onDone = { query ->
                            onYouTubeQueryChange(query)
                            showYouTubeKeyboard = false
                            onYouTubeSearch(query, youTubeCategory)
                        },
                        onCancel = { showYouTubeKeyboard = false }
                    )
                }

                if (isLoadingYouTube) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = OwnElectricBlue, strokeWidth = 2.5.dp)
                        Text("Lade YouTube-Videos…", style = MaterialTheme.typography.bodyMedium, color = OwnTextMuted)
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(youTubeVideos, key = { it.videoId }) { video ->
                            YouTubeMiniCard(
                                video = video,
                                onClick = { onPlayYouTubeVideo(video) },
                                testTag = "yt_card_${video.videoId}"
                            )
                        }
                    }
                }
            }
        }

        // Language filter for newest sections
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Sprache:", style = MaterialTheme.typography.titleMedium, color = OwnWhite)
                TvFilterChip(label = "🌍 Alle", selected = homeLanguage == "Alle", onClick = { homeLanguage = "Alle" })
                TvFilterChip(label = "🇩🇪 Deutsch", selected = homeLanguage == "Deutsch", onClick = { homeLanguage = "Deutsch" })
                TvFilterChip(label = "🇵🇱 Polnisch", selected = homeLanguage == "Polnisch", onClick = { homeLanguage = "Polnisch" })
            }
        }

        // Newest movies
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitleRow(
                    title = "Neueste Filme",
                    subtitle = "Aktuelle Kinofilme & VODs vom IPTV-Anbieter mit IMDb-Daten",
                    actionLabel = "Alle Filme",
                    onActionClick = onOpenMovies
                )
                if (homeMovies.isEmpty()) {
                    TvFocusCard(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Noch keine Filme geladen", style = MaterialTheme.typography.titleMedium, color = OwnWhite)
                            Text("Importiere Filme über Xtream Codes oder M3U in den Einstellungen.", style = MaterialTheme.typography.bodyMedium, color = OwnTextMuted)
                        }
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(homeMovies, key = { "new_movie_${it.id}" }) { movie ->
                            RichMediaCard(
                                item = movie,
                                showProgress = movie.resumePositionMs > 0L,
                                onClick = { onPlayChannel(movie) }
                            )
                        }
                    }
                }
            }
        }

        // Newest series
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitleRow(
                    title = "Neueste Serien",
                    subtitle = "Aktuelle Serien & Episoden vom IPTV-Anbieter mit Staffel/Folge & IMDb",
                    actionLabel = "Alle Serien",
                    onActionClick = onOpenSeries
                )
                if (homeSeries.isEmpty()) {
                    TvFocusCard(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Noch keine Serien geladen", style = MaterialTheme.typography.titleMedium, color = OwnWhite)
                            Text("Importiere Serien über Xtream Codes oder M3U in den Einstellungen.", style = MaterialTheme.typography.bodyMedium, color = OwnTextMuted)
                        }
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(homeSeries, key = { "new_series_${it.id}" }) { ep ->
                            RichMediaCard(
                                item = ep,
                                showProgress = ep.resumePositionMs > 0L,
                                onClick = { onPlayChannel(ep) }
                            )
                        }
                    }
                }
            }
        }

        // Hertha next match
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitleRow(
                    title = "Hertha BSC · Nächstes Spiel & TV-Kanal",
                    subtitle = "Live-Spielplan aus dem Netz direkt mit deinen IPTV-Sportsendern verknüpft",
                    actionLabel = "Matchcenter öffnen",
                    onActionClick = onOpenHerthaMatchcenter
                )
                Surface(
                    color = OwnSurface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .background(
                                Brush.horizontalGradient(
                                    listOf(OwnRoyalBlue.copy(alpha = 0.45f), OwnSurface)
                                )
                            )
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val match = featuredHerthaMatch
                        if (match != null) {
                            val score = if (match.homeGoals != null && match.awayGoals != null) "${match.homeGoals} : ${match.awayGoals}" else "VS"
                            FlexibleSplitBar(
                                minSplitWidth = 520.dp,
                                startContent = {
                                    Column {
                                        Text(
                                            text = "${match.competition} · ${match.dateTimeIso.take(10)}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = OwnSkyAccent
                                        )
                                        Text(
                                            text = "${match.homeTeam}  $score  ${match.awayTeam}",
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = OwnWhite
                                        )
                                        Text(
                                            text = "Stadion: ${match.suggestedBroadcastHint}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = OwnTextMuted
                                        )
                                    }
                                },
                                endContent = {
                                    TvActionButton(
                                        label = "Matchcenter",
                                        selected = true,
                                        onClick = onOpenHerthaMatchcenter
                                    )
                                }
                            )
                        } else {
                            Text(
                                text = "Lade Hertha-BSC-Spielplan von OpenLigaDB…",
                                style = MaterialTheme.typography.titleMedium,
                                color = OwnTextMuted
                            )
                        }

                        if (matchingHerthaChannels.isNotEmpty()) {
                            Text(
                                text = "Direkt im IPTV ansehen:",
                                style = MaterialTheme.typography.labelLarge,
                                color = OwnEmeraldAlias()
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(matchingHerthaChannels.take(8), key = { "hertha_link_${it.id}" }) { ch ->
                                    TvActionButton(
                                        label = ch.name,
                                        onClick = { onPlayChannel(ch) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (selectedPlatform != null) {
        StreamingServiceMenuDialog(
            platform = selectedPlatform,
            allIptvItems = allIptvItems,
            onPlayItem = { item ->
                activeStreamingMenuPlatformId = null
                onPlayChannel(item)
            },
            onToggleFavorite = onToggleFavorite,
            onOpenSettings = {
                activeStreamingMenuPlatformId = null
                onOpenSettings()
            },
            onDismiss = { activeStreamingMenuPlatformId = null }
        )
    }
}

@Composable
private fun OwnEmeraldAlias(): Color = tv.own.owntv.core.theme.OwnEmerald

@Composable
private fun YouTubeMiniCard(
    video: YouTubeVideoItem,
    onClick: () -> Unit,
    testTag: String
) {
    TvFocusCard(
        onClick = onClick,
        modifier = Modifier.width(250.dp),
        testTag = testTag
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(136.dp)
                .background(OwnAbyss)
        ) {
            AsyncImage(
                model = video.thumbnailUrl,
                contentDescription = video.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (video.durationOrDate.isNotBlank()) {
                Surface(
                    color = OwnAbyss.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
                ) {
                    Text(
                        text = video.durationOrDate,
                        style = MaterialTheme.typography.labelSmall,
                        color = OwnWhite,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Surface(
                color = OwnYouTubeRed.copy(alpha = 0.9f),
                shape = CircleShape,
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = OwnWhite,
                    modifier = Modifier.padding(4.dp).size(16.dp)
                )
            }
        }
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = video.title,
                style = MaterialTheme.typography.titleMedium,
                color = OwnWhite,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = video.channelName,
                style = MaterialTheme.typography.bodyMedium,
                color = OwnTextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
        modifier = Modifier.width(190.dp),
        testTag = "home_live_fav_${channel.id}"
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(OwnNavy),
                contentAlignment = Alignment.Center
            ) {
                if (channel.logoUrl.isNotBlank()) {
                    AsyncImage(
                        model = channel.logoUrl,
                        contentDescription = channel.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().padding(8.dp)
                    )
                } else {
                    Icon(Icons.Default.LiveTv, contentDescription = channel.name, tint = OwnSkyAccent, modifier = Modifier.size(36.dp))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = channel.name,
                style = MaterialTheme.typography.titleSmall,
                color = OwnWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (epg != null) {
                val pct = if (epg.endTimeMillis > epg.startTimeMillis) {
                    (((nowMillis - epg.startTimeMillis).toFloat() / (epg.endTimeMillis - epg.startTimeMillis).toFloat()).coerceIn(0f, 1f))
                } else 0f
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(OwnSurface)
                ) {
                    Box(Modifier.fillMaxWidth(pct).height(4.dp).background(OwnLiveRed))
                }
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = epg.title,
                    style = MaterialTheme.typography.labelSmall,
                    color = OwnTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Text(
                    text = StreamingWorlds.normalizeCategory(channel.groupTitle),
                    style = MaterialTheme.typography.labelSmall,
                    color = OwnTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StreamingServiceMenuDialog(
    platform: LinkedStreamingPlatform,
    allIptvItems: List<ChannelEntity>,
    onPlayItem: (ChannelEntity) -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    var activeTab by remember(platform.spec.id) { mutableStateOf("Alle") }
    val sourceItems = platform.matchedItems.ifEmpty { allIptvItems }
    val tabs = remember(sourceItems) {
        buildList {
            add("Alle" to "Alle")
            if (sourceItems.any { it.contentType == ContentType.LIVE }) add("Live-TV" to "Live-TV")
            if (sourceItems.any { it.contentType == ContentType.MOVIE }) add("Filme" to "Filme")
            if (sourceItems.any { it.contentType == ContentType.SERIES }) add("Serien" to "Serien")
        }
    }
    val visibleItems = remember(sourceItems, activeTab) {
        when (activeTab) {
            "Live-TV" -> sourceItems.filter { it.contentType == ContentType.LIVE }
            "Filme" -> sourceItems.filter { it.contentType == ContentType.MOVIE }
            "Serien" -> sourceItems.filter { it.contentType == ContentType.SERIES }
            else -> sourceItems
        }
    }

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = OwnSurface, modifier = Modifier.width(860.dp)) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Image(
                        painter = painterResource(platform.spec.logoResId),
                        contentDescription = platform.spec.displayName,
                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(platform.spec.displayName, style = MaterialTheme.typography.titleLarge, color = OwnWhite, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${platform.matchedItems.size} direkte Treffer · ${allIptvItems.size} IPTV-Einträge gesamt",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OwnTextMuted
                        )
                    }
                    TvActionButton(label = "Schließen", compact = true, onClick = onDismiss)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    tabs.forEach { (key, label) ->
                        TvFilterChip(label = label, selected = activeTab == key, onClick = { activeTab = key })
                    }
                }
                if (visibleItems.isEmpty()) {
                    Text(
                        text = "Importiere eine Xtream-Codes- oder M3U-Playlist in den Einstellungen.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = OwnTextMuted,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                    TvActionButton(label = "Einstellungen öffnen", selected = true, onClick = onOpenSettings)
                } else {
                    androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                        columns = androidx.compose.foundation.lazy.grid.GridCells.Adaptive(minSize = 150.dp),
                        modifier = Modifier.height(380.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(visibleItems.take(120), key = { it.id }) { item ->
                            TvFocusCard(onClick = { onPlayItem(item) }, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Box(
                                        modifier = Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(8.dp)).background(OwnNavy),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (item.logoUrl.isNotBlank()) {
                                            AsyncImage(model = item.logoUrl, contentDescription = item.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                        } else {
                                            Icon(Icons.Default.PlayArrow, contentDescription = item.name, tint = OwnSkyAccent, modifier = Modifier.size(36.dp))
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(item.name, style = MaterialTheme.typography.titleSmall, color = OwnWhite, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    TvActionButton(
                                        label = if (item.isFavorite) "Favorit ✓" else "Favorit",
                                        compact = true,
                                        selected = item.isFavorite,
                                        onClick = { onToggleFavorite(item) }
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
