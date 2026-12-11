package tv.own.owntv.features.media

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import tv.own.owntv.core.content.ChannelLanguage
import tv.own.owntv.core.content.StreamingWorlds
import tv.own.owntv.core.model.ChannelEntity
import tv.own.owntv.core.theme.OwnAbyss
import tv.own.owntv.core.theme.OwnNavy
import tv.own.owntv.core.theme.OwnSkyAccent
import tv.own.owntv.core.theme.OwnTextMuted
import tv.own.owntv.core.theme.OwnWhite
import tv.own.owntv.ui.components.RichMediaCard
import tv.own.owntv.ui.components.SectionTitleRow
import tv.own.owntv.ui.components.TvActionButton
import tv.own.owntv.ui.components.TvFilterChip
import tv.own.owntv.ui.components.TvFocusCard
import tv.own.owntv.ui.components.TvKeyboardDialog

/**
 * Global search across live TV, movies and series with the D-pad keyboard.
 * Starts from the active profile's default language.
 */
@Composable
fun GlobalSearchScreen(
    liveChannels: List<ChannelEntity>,
    movies: List<ChannelEntity>,
    seriesEpisodes: List<ChannelEntity>,
    favorites: List<ChannelEntity>,
    defaultLanguage: String = "Alle",
    onPlayItem: (ChannelEntity) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var showKeyboard by remember { mutableStateOf(false) }
    var languageFilter by remember(defaultLanguage) { mutableStateOf(defaultLanguage) }
    val searchFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) { runCatching { searchFocus.requestFocus() } }

    fun matchesLang(item: ChannelEntity): Boolean = when (languageFilter) {
        "Deutsch" -> StreamingWorlds.detectLanguage(item) == ChannelLanguage.GERMAN
        "Polnisch" -> StreamingWorlds.detectLanguage(item) == ChannelLanguage.POLISH
        else -> true
    }

    fun matchesQuery(item: ChannelEntity): Boolean = query.isBlank() ||
        item.name.contains(query, ignoreCase = true) ||
        item.groupTitle.contains(query, ignoreCase = true) ||
        item.seriesName.contains(query, ignoreCase = true)

    val liveResults = remember(liveChannels, query, languageFilter) {
        liveChannels.filter { matchesLang(it) && matchesQuery(it) }
    }
    val movieResults = remember(movies, query, languageFilter) {
        movies.filter { matchesLang(it) && matchesQuery(it) }
    }
    val seriesResults = remember(seriesEpisodes, query, languageFilter) {
        seriesEpisodes
            .filter { matchesLang(it) && matchesQuery(it) }
            .groupBy { it.seriesName.ifBlank { it.name } }
            .values
            .mapNotNull { episodes -> episodes.firstOrNull() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OwnAbyss)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionTitleRow(
            title = "Suche",
            subtitle = "Sender, Filme und Serien aus deiner IPTV-Playlist durchsuchen"
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TvActionButton(
                label = query.ifBlank { "Suchbegriff eingeben…" },
                icon = Icons.Default.Search,
                selected = query.isNotBlank(),
                onClick = { showKeyboard = true },
                modifier = Modifier.weight(1f).focusRequester(searchFocus)
            )
            TvFilterChip(label = "🌍 Alle", selected = languageFilter == "Alle", onClick = { languageFilter = "Alle" })
            TvFilterChip(label = "🇩🇪 Deutsch", selected = languageFilter == "Deutsch", onClick = { languageFilter = "Deutsch" })
            TvFilterChip(label = "🇵🇱 Polnisch", selected = languageFilter == "Polnisch", onClick = { languageFilter = "Polnisch" })
        }

        if (showKeyboard) {
            TvKeyboardDialog(
                initialValue = query,
                label = "Suche",
                onDone = { query = it; showKeyboard = false },
                onCancel = { showKeyboard = false }
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            if (query.isBlank()) {
                if (favorites.isNotEmpty()) {
                    item {
                        Text(
                            text = "Deine Favoriten",
                            style = MaterialTheme.typography.titleMedium,
                            color = OwnWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(favorites.take(16), key = { "fav_${it.id}" }) { fav ->
                                RichMediaCard(item = fav, showProgress = fav.resumePositionMs > 0L, onClick = { onPlayItem(fav) })
                            }
                        }
                    }
                }
                item {
                    Text(
                        text = "Tipp: Über die Fernbedienungs-Tastatur nach Sendern, Filmen oder Serien suchen.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OwnTextMuted
                    )
                }
            } else {
                if (liveResults.isNotEmpty()) {
                    item {
                        Text(
                            text = "Sender (${liveResults.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = OwnWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(liveResults.take(24), key = { "live_${it.id}" }) { channel ->
                                TvFocusCard(
                                    onClick = { onPlayItem(channel) },
                                    modifier = Modifier.width(190.dp),
                                    testTag = "search_live_${channel.id}"
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(100.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(OwnNavy),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (channel.logoUrl.isNotBlank()) {
                                                AsyncImage(
                                                    model = channel.logoUrl,
                                                    contentDescription = channel.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                Icon(Icons.Default.LiveTv, contentDescription = channel.name, tint = OwnSkyAccent, modifier = Modifier.size(40.dp))
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = channel.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = OwnWhite,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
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
                    }
                }

                if (movieResults.isNotEmpty()) {
                    item {
                        Text(
                            text = "Filme (${movieResults.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = OwnWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(movieResults.take(24), key = { "movie_${it.id}" }) { movie ->
                                RichMediaCard(item = movie, showProgress = movie.resumePositionMs > 0L, onClick = { onPlayItem(movie) })
                            }
                        }
                    }
                }

                if (seriesResults.isNotEmpty()) {
                    item {
                        Text(
                            text = "Serien (${seriesResults.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = OwnWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(seriesResults.take(24), key = { "series_${it.id}" }) { firstEp ->
                                RichMediaCard(item = firstEp, showProgress = firstEp.resumePositionMs > 0L, onClick = { onPlayItem(firstEp) })
                            }
                        }
                    }
                }

                if (liveResults.isEmpty() && movieResults.isEmpty() && seriesResults.isEmpty()) {
                    item {
                        Text(
                            text = "Keine Treffer für \u201E$query\u201C. Prüfe die Schreibweise oder ändere die Sprache.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = OwnTextMuted
                        )
                    }
                }
            }
        }
    }
}
