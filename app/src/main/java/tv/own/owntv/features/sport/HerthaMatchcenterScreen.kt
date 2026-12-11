package tv.own.owntv.features.sport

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import tv.own.owntv.core.content.HerthaMatchcenterData
import tv.own.owntv.core.model.ChannelEntity
import tv.own.owntv.core.theme.OwnAbyss
import tv.own.owntv.core.theme.OwnEmerald
import tv.own.owntv.core.theme.OwnLiveRed
import tv.own.owntv.core.theme.OwnSkyAccent
import tv.own.owntv.core.theme.OwnSurface
import tv.own.owntv.core.theme.OwnTextMuted
import tv.own.owntv.core.theme.OwnWhite
import tv.own.owntv.ui.components.SectionTitleRow
import tv.own.owntv.ui.components.TvActionButton

@Composable
fun HerthaMatchcenterScreen(
    data: HerthaMatchcenterData?,
    isLoading: Boolean,
    matchingChannels: List<ChannelEntity>,
    onRefresh: () -> Unit,
    onPlayChannel: (ChannelEntity) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OwnAbyss)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SectionTitleRow(
            title = "Hertha BSC · Matchcenter",
            subtitle = data?.displayName ?: "Spielplan & Ergebnisse"
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TvActionButton(
                label = if (isLoading) "Lade…" else "Aktualisieren",
                icon = Icons.Default.Refresh,
                selected = true,
                onClick = onRefresh
            )
            if (matchingChannels.isNotEmpty()) {
                matchingChannels.take(3).forEach { ch ->
                    TvActionButton(label = ch.name, compact = true, onClick = { onPlayChannel(ch) })
                }
            }
        }

        if (isLoading && data == null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(vertical = 12.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.height(20.dp), color = OwnSkyAccent)
                Text("Lade Spielplan…", color = OwnTextMuted, style = MaterialTheme.typography.bodyMedium)
            }
        }

        val matches = data?.matches.orEmpty()
        if (matches.isEmpty() && !isLoading) {
            Surface(color = OwnSurface, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Keine Spiele gefunden. Prüfe die Internetverbindung und aktualisiere.",
                    color = OwnTextMuted,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(18.dp)
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(matches, key = { "${it.homeTeam}_${it.dateTimeIso}_${it.awayTeam}" }) { match ->
                Surface(color = OwnSurface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (match.isLive) {
                                Surface(color = OwnLiveRed, shape = RoundedCornerShape(4.dp)) {
                                    Text(
                                        text = "LIVE",
                                        color = OwnWhite,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = match.competition,
                                style = MaterialTheme.typography.labelLarge,
                                color = OwnSkyAccent
                            )
                            Text(
                                text = match.dateTimeIso.take(16).replace("T", " "),
                                style = MaterialTheme.typography.labelMedium,
                                color = OwnTextMuted
                            )
                        }
                        val score = if (match.homeGoals != null && match.awayGoals != null) {
                            "${match.homeGoals} : ${match.awayGoals}"
                        } else {
                            "VS"
                        }
                        Text(
                            text = "${match.homeTeam}  $score  ${match.awayTeam}",
                            style = MaterialTheme.typography.titleLarge,
                            color = OwnWhite,
                            fontWeight = FontWeight.Bold
                        )
                        if (match.isFinished) {
                            Text("Beendet", style = MaterialTheme.typography.bodyMedium, color = OwnEmerald)
                        }
                        if (match.suggestedBroadcastHint.isNotBlank()) {
                            Text(match.suggestedBroadcastHint, style = MaterialTheme.typography.bodyMedium, color = OwnTextMuted)
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        if (matchingChannels.isNotEmpty() && !match.isFinished) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                matchingChannels.take(2).forEach { ch ->
                                    TvActionButton(label = "▶ ${ch.name}", compact = true, onClick = { onPlayChannel(ch) })
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
