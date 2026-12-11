package tv.own.owntv.features.recordings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import tv.own.owntv.core.content.OfflineDownload
import tv.own.owntv.core.model.ChannelEntity
import tv.own.owntv.core.model.RecordingEntity
import tv.own.owntv.core.model.RecordingStatus
import tv.own.owntv.core.theme.OwnAbyss
import tv.own.owntv.core.theme.OwnEmerald
import tv.own.owntv.core.theme.OwnLiveRed
import tv.own.owntv.core.theme.OwnSkyAccent
import tv.own.owntv.core.theme.OwnSurface
import tv.own.owntv.core.theme.OwnTextMuted
import tv.own.owntv.core.theme.OwnWhite
import tv.own.owntv.ui.components.FlexibleSplitBar
import tv.own.owntv.ui.components.SectionTitleRow
import tv.own.owntv.ui.components.TvActionButton
import tv.own.owntv.ui.components.TvFilterChip
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecordingsMultiviewScreen(
    liveChannels: List<ChannelEntity>,
    multiviewChannels: List<ChannelEntity>,
    recordings: List<RecordingEntity>,
    useTextureView: Boolean,
    onEnsureMultiviewSeeded: (Int) -> Unit,
    onSetMultiviewSlot: (index: Int, channel: ChannelEntity) -> Unit,
    onRemoveFromMultiview: (Long) -> Unit,
    onPlayFullscreen: (ChannelEntity) -> Unit,
    onStartRecording: (ChannelEntity) -> Unit,
    onStopRecording: (Long) -> Unit,
    onPlayRecordingFile: (url: String, title: String) -> Unit,
    onDeleteRecording: (RecordingEntity) -> Unit,
    offlineDownloads: List<OfflineDownload> = emptyList(),
    onDeleteOffline: (Long) -> Unit = {},
    onPlayOffline: (OfflineDownload) -> Unit = {}
) {
    var mode by remember { mutableStateOf("Multiview") }
    var targetGridCount by remember { mutableIntStateOf(2) }

    val slots = remember(multiviewChannels) {
        multiviewChannels.take(4)
    }

    LaunchedEffect(targetGridCount) {
        onEnsureMultiviewSeeded(targetGridCount)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OwnAbyss)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SectionTitleRow(
            title = "Aufnahmen & Multiview",
            subtitle = "Live-TV parallel schauen oder eigene Aufnahmen und Downloads abspielen"
        )

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TvFilterChip(
                label = "Multiview",
                icon = Icons.Default.GridView,
                selected = mode == "Multiview",
                onClick = { mode = "Multiview" }
            )
            TvFilterChip(
                label = "Aufnahmen (${recordings.size})",
                selected = mode == "Aufnahmen",
                onClick = { mode = "Aufnahmen" }
            )
            TvFilterChip(
                label = "Downloads (${offlineDownloads.size})",
                selected = mode == "Downloads",
                onClick = { mode = "Downloads" }
            )
        }

        if (mode == "Multiview") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(2, 3, 4).forEach { count ->
                    TvFilterChip(
                        label = "$count Bildschirme",
                        selected = targetGridCount == count,
                        onClick = { targetGridCount = count }
                    )
                }
            }

            if (slots.isEmpty()) {
                Surface(color = OwnSurface, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Noch keine Sender im Multiview. Wähle unten einen Sender für ein Feld aus.",
                            color = OwnTextMuted,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    slots.chunked(2).forEach { rowChannels ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            rowChannels.forEach { channel ->
                                MultiviewTile(
                                    channel = channel,
                                    modifier = Modifier.weight(1f),
                                    onPlayFullscreen = { onPlayFullscreen(channel) },
                                    onStartRecording = { onStartRecording(channel) },
                                    onRemove = { onRemoveFromMultiview(channel.id) }
                                )
                            }
                            if (rowChannels.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            Text(
                text = "Sender für Multiview-Felder:",
                style = MaterialTheme.typography.titleMedium,
                color = OwnWhite,
                fontWeight = FontWeight.Bold
            )
            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(liveChannels.take(40), key = { "mv_pick_${it.id}" }) { ch ->
                    TvActionButton(
                        label = ch.name,
                        compact = true,
                        onClick = { onSetMultiviewSlot(0, ch) }
                    )
                }
            }
            Text(
                text = "Tipp: In der Live-TV-Liste über „Zu Multiview“ Sender hinzufügen.",
                style = MaterialTheme.typography.bodyMedium,
                color = OwnTextMuted
            )
        } else if (mode == "Downloads") {
            val sdf = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.GERMANY) }
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (offlineDownloads.isEmpty()) {
                    item {
                        SurfaceLet(
                            text = "Noch keine Downloads. Öffne einen Film oder eine Serie und lade sie über „Herunterladen“ herunter."
                        )
                    }
                } else {
                    items(offlineDownloads, key = { "dl_${it.channelId}" }) { dl ->
                        Surface(color = OwnSurface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            FlexibleSplitBar(
                                minSplitWidth = 520.dp,
                                modifier = Modifier.padding(14.dp),
                                startContent = {
                                    Column {
                                        Text(text = dl.name, style = MaterialTheme.typography.titleMedium, color = OwnWhite)
                                        Text(
                                            text = "${"%.1f".format(dl.sizeBytes / 1024f / 1024f)} MB",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = OwnTextMuted
                                        )
                                    }
                                },
                                endContent = {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TvActionButton(
                                            label = "Abspielen",
                                            icon = Icons.Default.PlayArrow,
                                            compact = true,
                                            selected = true,
                                            onClick = { onPlayOffline(dl) }
                                        )
                                        TvActionButton(
                                            label = "Löschen",
                                            icon = Icons.Default.Delete,
                                            compact = true,
                                            onClick = { onDeleteOffline(dl.channelId) }
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }
        } else {
            val sdf = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.GERMANY) }
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (recordings.isEmpty()) {
                    item {
                        SurfaceLet(text = "Noch keine Aufnahmen vorhanden. Wähle oben einen Sender oder drücke im Live-TV auf „Aufnehmen“.")
                    }
                } else {
                    items(recordings, key = { it.id }) { rec ->
                        Surface(color = OwnSurface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            FlexibleSplitBar(
                                minSplitWidth = 520.dp,
                                modifier = Modifier.padding(14.dp),
                                startContent = {
                                    Column {
                                        Text(
                                            text = "${rec.channelName} · ${rec.status.name}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = when (rec.status) {
                                                RecordingStatus.RECORDING -> OwnLiveRed
                                                RecordingStatus.COMPLETED -> OwnEmerald
                                                else -> OwnSkyAccent
                                            }
                                        )
                                        Text(
                                            text = "${sdf.format(Date(rec.startTimeMillis))} · ${(rec.fileSizeBytes / 1024f / 1024f).let { "%.2f MB".format(it) }}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = OwnTextMuted
                                        )
                                        Text(
                                            text = rec.programTitle,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = OwnWhite
                                        )
                                    }
                                },
                                endContent = {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (rec.status == RecordingStatus.RECORDING) {
                                            TvActionButton(
                                                label = "Stoppen",
                                                icon = Icons.Default.Stop,
                                                compact = true,
                                                accentColor = OwnLiveRed.copy(alpha = 0.3f),
                                                onClick = { onStopRecording(rec.id) }
                                            )
                                        }
                                        if (rec.filePath.isNotBlank()) {
                                            TvActionButton(
                                                label = "Abspielen",
                                                icon = Icons.Default.PlayArrow,
                                                compact = true,
                                                selected = true,
                                                onClick = { onPlayRecordingFile(rec.filePath, rec.programTitle) }
                                            )
                                        }
                                        TvActionButton(
                                            label = "Löschen",
                                            icon = Icons.Default.Delete,
                                            compact = true,
                                            onClick = { onDeleteRecording(rec) }
                                        )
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

@Composable
private fun SurfaceLet(text: String) {
    Surface(color = OwnSurface, shape = RoundedCornerShape(14.dp), modifier = androidx.compose.ui.Modifier.fillMaxWidth()) {
        Text(
            text = text,
            color = OwnTextMuted,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(18.dp)
        )
    }
}

@Composable
private fun MultiviewTile(
    channel: ChannelEntity,
    modifier: Modifier = Modifier,
    onPlayFullscreen: () -> Unit,
    onStartRecording: () -> Unit,
    onRemove: () -> Unit
) {
    val context = LocalContext.current
    val player = remember(channel.id) {
        ExoPlayer.Builder(context).build().apply { volume = 0f }
    }
    DisposableEffect(channel.id) {
        onDispose { player.release() }
    }
    LaunchedEffect(channel.streamUrl) {
        if (channel.streamUrl.isNotBlank()) {
            player.setMediaItem(MediaItem.fromUri(channel.streamUrl))
            player.prepare()
            player.playWhenReady = true
        }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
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
                    text = channel.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = OwnWhite,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TvActionButton(label = "Vollbild", icon = Icons.Default.PlayArrow, compact = true, selected = true, onClick = onPlayFullscreen)
            TvActionButton(label = "Aufnehmen", compact = true, onClick = onStartRecording)
            TvActionButton(label = "Entfernen", compact = true, onClick = onRemove)
        }
    }
}
