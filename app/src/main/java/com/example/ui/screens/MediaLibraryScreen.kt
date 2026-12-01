package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.ChannelEntity
import com.example.ui.components.SectionTitleRow
import com.example.ui.components.TvFilterChip
import com.example.ui.components.TvFocusCard
import com.example.ui.theme.HerthaAbyss
import com.example.ui.theme.HerthaNavy
import com.example.ui.theme.HerthaRoyalBlue
import com.example.ui.theme.HerthaSkyAccent
import com.example.ui.theme.HerthaSurface
import com.example.ui.theme.HerthaTextMuted
import com.example.ui.theme.HerthaWhite

@Composable
fun MediaLibraryScreen(
    movies: List<ChannelEntity>,
    seriesEpisodes: List<ChannelEntity>,
    favorites: List<ChannelEntity>,
    onPlayItem: (ChannelEntity) -> Unit,
    onOpenSettings: () -> Unit
) {
    var activeTab by remember { mutableStateOf("Filme") }
    var searchQuery by remember { mutableStateOf("") }
    var selectedSeriesName by remember { mutableStateOf<String?>(null) }
    val firstFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { firstFocus.requestFocus() }
    }

    val seriesGroups = remember(seriesEpisodes, searchQuery) {
        seriesEpisodes
            .filter { searchQuery.isBlank() || it.seriesName.contains(searchQuery, true) || it.name.contains(searchQuery, true) }
            .groupBy { it.seriesName.ifBlank { it.name } }
    }

    val filteredMovies = remember(movies, searchQuery) {
        movies.filter { searchQuery.isBlank() || it.name.contains(searchQuery, true) || it.groupTitle.contains(searchQuery, true) }
    }

    val filteredFavorites = remember(favorites, searchQuery) {
        favorites.filter { searchQuery.isBlank() || it.name.contains(searchQuery, true) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HerthaAbyss)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SectionTitleRow(
            title = "Filme, Serien & Mediatheken",
            subtitle = "${movies.size} Filme · ${seriesGroups.size} Serien · ${favorites.size} Favoriten"
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TvFilterChip(
                label = "Filme (${movies.size})",
                selected = activeTab == "Filme",
                icon = Icons.Default.Movie,
                onClick = {
                    activeTab = "Filme"
                    selectedSeriesName = null
                },
                modifier = Modifier.focusRequester(firstFocus),
                testTag = "media_tab_movies"
            )
            TvFilterChip(
                label = "Serien (${seriesGroups.size})",
                selected = activeTab == "Serien",
                icon = Icons.Default.Tv,
                onClick = { activeTab = "Serien" },
                testTag = "media_tab_series"
            )
            TvFilterChip(
                label = "Favoriten (${favorites.size})",
                selected = activeTab == "Favoriten",
                icon = Icons.Default.Star,
                onClick = {
                    activeTab = "Favoriten"
                    selectedSeriesName = null
                },
                testTag = "media_tab_favorites"
            )
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Titel oder Genre suchen…") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        when (activeTab) {
            "Filme" -> {
                if (filteredMovies.isEmpty()) {
                    EmptyMediaState(
                        message = "Noch keine VOD-Filme importiert. Importiere eine M3U-Playlist oder Xtream-Codes-Zugangsdaten mit Filmen.",
                        onOpenSettings = onOpenSettings,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 180.dp),
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(filteredMovies, key = { it.id }) { movie ->
                            VodPosterCard(item = movie, onClick = { onPlayItem(movie) })
                        }
                    }
                }
            }

            "Serien" -> {
                val chosenSeries = selectedSeriesName
                if (chosenSeries != null && seriesGroups.containsKey(chosenSeries)) {
                    val eps = seriesGroups[chosenSeries].orEmpty()
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        TvFilterChip(
                            label = "← Alle Serien ($chosenSeries)",
                            selected = true,
                            onClick = { selectedSeriesName = null }
                        )
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(eps, key = { it.id }) { ep ->
                                TvFocusCard(onClick = { onPlayItem(ep) }, modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Staffel ${ep.seasonNumber} · Episode ${ep.episodeNumber}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = HerthaSkyAccent
                                            )
                                            Text(
                                                text = ep.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = HerthaWhite
                                            )
                                        }
                                        Icon(Icons.Default.PlayArrow, contentDescription = "Abspielen", tint = HerthaWhite)
                                    }
                                }
                            }
                        }
                    }
                } else if (seriesGroups.isEmpty()) {
                    EmptyMediaState(
                        message = "Keine Serien in deiner Bibliothek gefunden.",
                        onOpenSettings = onOpenSettings,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 180.dp),
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(seriesGroups.keys.toList(), key = { it }) { title ->
                            val firstEp = seriesGroups[title]?.firstOrNull()
                            TvFocusCard(
                                onClick = { selectedSeriesName = title },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(140.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(HerthaNavy),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (!firstEp?.logoUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = firstEp?.logoUrl,
                                                contentDescription = title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(Icons.Default.Tv, contentDescription = title, tint = HerthaSkyAccent, modifier = Modifier.size(40.dp))
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = HerthaWhite,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${seriesGroups[title]?.size ?: 0} Episoden",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = HerthaSkyAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                if (filteredFavorites.isEmpty()) {
                    EmptyMediaState(
                        message = "Markiere Sender oder Filme als Favorit, um sie hier sofort griffbereit zu haben.",
                        onOpenSettings = onOpenSettings,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 180.dp),
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredFavorites, key = { it.id }) { fav ->
                            VodPosterCard(item = fav, onClick = { onPlayItem(fav) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VodPosterCard(item: ChannelEntity, onClick: () -> Unit) {
    TvFocusCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(10.dp))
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
                    Icon(Icons.Default.Movie, contentDescription = item.name, tint = HerthaSkyAccent, modifier = Modifier.size(40.dp))
                }
                if (item.resumePositionMs > 10_000L) {
                    Surface(
                        color = HerthaRoyalBlue,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = "Fortsetzen",
                            style = MaterialTheme.typography.labelSmall,
                            color = HerthaWhite,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleMedium,
                color = HerthaWhite,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = listOfNotNull(
                    item.releaseYear.takeIf { it.isNotBlank() },
                    item.groupTitle.takeIf { it.isNotBlank() }
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = HerthaTextMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun EmptyMediaState(
    message: String,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        TvFocusCard(onClick = onOpenSettings, containerColor = HerthaSurface) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.Movie, contentDescription = null, tint = HerthaSkyAccent, modifier = Modifier.size(40.dp))
                Spacer(modifier = Modifier.height(10.dp))
                Text(text = message, style = MaterialTheme.typography.bodyLarge, color = HerthaTextMuted)
                Spacer(modifier = Modifier.height(10.dp))
                Text(text = "Einstellungen öffnen →", style = MaterialTheme.typography.labelLarge, color = HerthaWhite)
            }
        }
    }
}
