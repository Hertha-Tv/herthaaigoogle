package com.example.ui.screens

import android.view.LayoutInflater
import androidx.annotation.OptIn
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.local.ChannelEntity
import com.example.data.local.RecordingEntity
import com.example.data.local.RecordingStatus
import com.example.ui.components.SectionTitleRow
import com.example.ui.components.TvActionButton
import com.example.ui.components.TvFilterChip
import com.example.ui.components.TvFocusCard
import com.example.ui.theme.HerthaAbyss
import com.example.ui.theme.HerthaFocusGlow
import com.example.ui.theme.HerthaNavy
import com.example.ui.theme.HerthaSkyAccent
import com.example.ui.theme.HerthaSurface
import com.example.ui.theme.HerthaTextMuted
import com.example.ui.theme.HerthaWhite
import com.example.ui.theme.LiveRed
import com.example.ui.theme.PitchEmerald
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RecordingsMultiviewScreen(
    liveChannels: List<ChannelEntity>,
    multiviewChannels: List<ChannelEntity>,
    recordings: List<RecordingEntity>,
    useTextureView: Boolean,
    onSetMultiviewSlot: (index: Int, channel: ChannelEntity) -> Unit,
    onRemoveFromMultiview: (Long) -> Unit,
    onPlayFullscreen: (ChannelEntity) -> Unit,
    onStartRecording: (ChannelEntity) -> Unit,
    onStopRecording: (Long) -> Unit,
    onPlayRecordingFile: (url: String, title: String) -> Unit,
    onDeleteRecording: (RecordingEntity) -> Unit
) {
    var mode by remember { mutableStateOf("Multiview") }
    var activeAudioSlot by remember { mutableIntStateOf(0) }
    val firstFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { firstFocus.requestFocus() }
    }

    // Pre-populate up to 2 channels if multiview is empty so the user sees live multiview immediately
    val slots = remember(multiviewChannels, liveChannels) {
        multiviewChannels.ifEmpty { liveChannels.take(2) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HerthaAbyss)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SectionTitleRow(
            title = "Multiview & Aufnahmen (DVR)",
            subtitle = "Parallele Live-Wiedergabe (TextureView) & Stream-Mitschnitte"
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TvFilterChip(
                label = "Multiview (${slots.size}/4)",
                selected = mode == "Multiview",
                icon = Icons.Default.GridView,
                onClick = { mode = "Multiview" },
                modifier = Modifier.focusRequester(firstFocus),
                testTag = "tab_multiview"
            )
            TvFilterChip(
                label = "Aufnahmen (${recordings.size})",
                selected = mode == "Aufnahmen",
                icon = Icons.Default.FiberManualRecord,
                onClick = { mode = "Aufnahmen" },
                testTag = "tab_recordings"
            )
        }

        if (mode == "Multiview") {
            if (slots.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("Keine Live-Sender für Multiview verfügbar.", color = HerthaTextMuted)
                }
            } else {
                // Quick sender picker to swap active slot
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(liveChannels.take(16), key = { "mv_pick_${it.id}" }) { ch ->
                        TvFilterChip(
                            label = "+ Slot ${activeAudioSlot + 1}: ${ch.name}",
                            selected = slots.getOrNull(activeAudioSlot)?.id == ch.id,
                            onClick = { onSetMultiviewSlot(activeAudioSlot, ch) }
                        )
                    }
                }

                // 2x2 or 1x2 Grid
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val topRow = slots.take(2)
                    val bottomRow = slots.drop(2).take(2)

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        topRow.forEachIndexed { idx, ch ->
                            MultiviewTile(
                                channel = ch,
                                isAudioActive = activeAudioSlot == idx,
                                useTextureView = useTextureView,
                                onFocusAudio = { activeAudioSlot = idx },
                                onFullscreen = { onPlayFullscreen(ch) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (bottomRow.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            bottomRow.forEachIndexed { idx, ch ->
                                val slotIdx = idx + 2
                                MultiviewTile(
                                    channel = ch,
                                    isAudioActive = activeAudioSlot == slotIdx,
                                    useTextureView = useTextureView,
                                    onFocusAudio = { activeAudioSlot = slotIdx },
                                    onFullscreen = { onPlayFullscreen(ch) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // DVR Recordings Manager
            Text(
                text = "Sofort-Aufnahme starten:",
                style = MaterialTheme.typography.titleMedium,
                color = HerthaSkyAccent
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(liveChannels.take(15), key = { "rec_start_${it.id}" }) { ch ->
                    TvActionButton(
                        label = "Rec: ${ch.name}",
                        icon = Icons.Default.FiberManualRecord,
                        accentColor = LiveRed.copy(alpha = 0.25f),
                        onClick = { onStartRecording(ch) }
                    )
                }
            }

            val sdf = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.GERMANY) }
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (recordings.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = HerthaSurface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Noch keine Aufnahmen vorhanden. Wähle oben einen Sender, um eine echte Stream-Aufnahme in den App-Speicher zu starten.",
                                color = HerthaTextMuted,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                } else {
                    items(recordings, key = { it.id }) { rec ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = HerthaSurface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${rec.channelName} · ${rec.status.name}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = when (rec.status) {
                                            RecordingStatus.RECORDING -> LiveRed
                                            RecordingStatus.COMPLETED -> PitchEmerald
                                            else -> HerthaSkyAccent
                                        }
                                    )
                                    Text(
                                        text = "${sdf.format(Date(rec.startTimeMillis))} · ${(rec.fileSizeBytes / 1024f / 1024f).let { "%.2f MB".format(it) }}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = HerthaTextMuted
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (rec.status == RecordingStatus.RECORDING) {
                                        TvActionButton(
                                            label = "Stopp",
                                            icon = Icons.Default.Stop,
                                            selected = true,
                                            accentColor = LiveRed,
                                            onClick = { onStopRecording(rec.id) }
                                        )
                                    } else if (rec.filePath.isNotBlank() && File(rec.filePath).exists()) {
                                        TvActionButton(
                                            label = "Abspielen",
                                            icon = Icons.Default.PlayArrow,
                                            selected = true,
                                            onClick = {
                                                onPlayRecordingFile(
                                                    File(rec.filePath).toURI().toString(),
                                                    rec.programTitle
                                                )
                                            }
                                        )
                                    }
                                    TvActionButton(
                                        label = "Löschen",
                                        icon = Icons.Default.Delete,
                                        onClick = { onDeleteRecording(rec) }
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

@OptIn(UnstableApi::class)
@Composable
private fun MultiviewTile(
    channel: ChannelEntity,
    isAudioActive: Boolean,
    useTextureView: Boolean,
    onFocusAudio: () -> Unit,
    onFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var tileError by remember(channel.id) { mutableStateOf<String?>(null) }

    val player = remember(channel.id) {
        val factory = DefaultRenderersFactory(context).setEnableDecoderFallback(true)
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 (Linux; Android 11; AFTMM) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36")
            .setAllowCrossProtocolRedirects(true)
        val dsFactory = DefaultDataSource.Factory(context, httpFactory)

        ExoPlayer.Builder(context, factory)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dsFactory))
            .build()
            .apply {
                addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        tileError = "Stream nicht verfügbar (${error.errorCodeName})"
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_READY) {
                            tileError = null
                        }
                    }
                })
                setMediaItem(MediaItem.fromUri(channel.streamUrl))
                prepare()
                playWhenReady = true
            }
    }

    LaunchedEffect(isAudioActive) {
        player.volume = if (isAudioActive) 1f else 0f
    }

    DisposableEffect(channel.id) {
        onDispose {
            player.release()
        }
    }

    TvFocusCard(
        onClick = {
            if (isAudioActive) onFullscreen() else onFocusAudio()
        },
        modifier = modifier.fillMaxSize(),
        containerColor = if (isAudioActive) HerthaFocusGlow.copy(alpha = 0.25f) else HerthaNavy
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val res = if (useTextureView) R.layout.view_player_texture else R.layout.view_player_surface
                    (LayoutInflater.from(ctx).inflate(res, null) as PlayerView).apply {
                        this.player = player
                        isFocusable = false
                    }
                },
                update = { view ->
                    if (view.player !== player) view.player = player
                }
            )
            if (tileError != null) {
                Surface(
                    color = HerthaAbyss.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Text(
                        text = tileError!!,
                        color = LiveRed,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
            Surface(
                color = Color.Black.copy(alpha = 0.72f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isAudioActive) {
                        androidx.compose.material3.Icon(
                            imageVector = Icons.Default.VolumeUp,
                            contentDescription = "Ton aktiv",
                            tint = PitchEmerald
                        )
                    }
                    Text(
                        text = channel.name,
                        color = HerthaWhite,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
            if (isAudioActive) {
                Surface(
                    color = HerthaNavy.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        androidx.compose.material3.Icon(
                            imageVector = Icons.Default.Fullscreen,
                            contentDescription = "OK für Vollbild",
                            tint = HerthaSkyAccent
                        )
                    }
                }
            }
        }
    }
}
