package tv.own.owntv.player

import android.content.Context
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import tv.own.owntv.core.content.OfflineDownload
import tv.own.owntv.core.model.ChannelEntity
import tv.own.owntv.core.model.ContentType
import tv.own.owntv.core.model.RecordingEntity
import tv.own.owntv.core.model.RecordingStatus
import tv.own.owntv.core.settings.AppSettings
import tv.own.owntv.core.theme.OwnAbyss
import tv.own.owntv.core.theme.OwnLiveRed
import tv.own.owntv.core.theme.OwnSkyAccent
import tv.own.owntv.core.theme.OwnSurface
import tv.own.owntv.core.theme.OwnTextMuted
import tv.own.owntv.core.theme.OwnWhite
import tv.own.owntv.ui.components.TvActionButton

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayerScreen(
    initialChannel: ChannelEntity?,
    directUrl: String,
    directTitle: String,
    allLiveChannels: List<ChannelEntity>,
    recordings: List<RecordingEntity>,
    offlineDownloads: List<OfflineDownload> = emptyList(),
    settings: AppSettings,
    onProgressSaved: (channelId: Long, posMs: Long, durMs: Long) -> Unit,
    onStartRecording: (ChannelEntity) -> Unit,
    onStopRecording: (Long) -> Unit,
    onBack: () -> Unit,
    onZoomModeChanged: (Int) -> Unit = {},
    preferredLanguage: String = "Alle"
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var currentChannel by remember { mutableStateOf(initialChannel) }
    LaunchedEffect(initialChannel?.id) {
        if (currentChannel == null && initialChannel != null) {
            currentChannel = initialChannel
        }
    }

    val offlinePath = remember(currentChannel?.id, currentChannel?.contentType, offlineDownloads) {
        val ch = currentChannel
        if (ch != null && ch.contentType != ContentType.LIVE) {
            offlineDownloads.firstOrNull { it.channelId == ch.id }?.file?.absolutePath
        } else null
    }
    val activeUrl = offlinePath?.let { "file://$it" } ?: currentChannel?.streamUrl ?: directUrl
    val activeTitle = currentChannel?.name ?: directTitle.ifBlank { "HomeTV Player" }
    val isLiveChannel = currentChannel?.contentType == ContentType.LIVE

    val activeRecording = remember(recordings, activeUrl) {
        recordings.firstOrNull {
            it.status == RecordingStatus.RECORDING &&
                it.streamUrl.equals(activeUrl, ignoreCase = true)
        }
    }

    var showControls by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var playerError by remember { mutableStateOf<String?>(null) }
    var videoResolution by remember { mutableStateOf("Warte auf Videobild…") }
    var resizeModeIndex by remember { mutableIntStateOf(settings.playerZoomMode.coerceIn(0, 2)) }
    var sleepTimerMinutes by remember { mutableIntStateOf(0) }
    var subtitleEnabled by remember { mutableStateOf(false) }
    var liveOffsetSeconds by remember { mutableLongStateOf(0L) }
    var showSlidesaver by remember { mutableStateOf(false) }
    var slideshowIndex by remember { mutableIntStateOf(0) }
    val slideshowItems = remember(allLiveChannels) {
        allLiveChannels.filter { it.logoUrl.isNotBlank() }.take(24)
    }

    val controlsFocusRequester = remember { FocusRequester() }
    val rootFocusRequester = remember { FocusRequester() }

    val resizeModes = listOf(
        AspectRatioFrameLayout.RESIZE_MODE_FIT to "Original",
        AspectRatioFrameLayout.RESIZE_MODE_FILL to "Vollbild",
        AspectRatioFrameLayout.RESIZE_MODE_ZOOM to "Zoom 16:9"
    )

    val exoPlayer = remember(settings.enableDecoderFallback, settings.bufferProfile, isLiveChannel, preferredLanguage) {
        val renderersFactory = DefaultRenderersFactory(context).apply {
            setEnableDecoderFallback(settings.enableDecoderFallback)
            setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
        }
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                settings.bufferProfile.minBufferMs,
                maxOf(settings.bufferProfile.maxBufferMs, 45_000),
                settings.bufferProfile.playbackMs,
                settings.bufferProfile.playbackMs * 2
            )
            .setBackBuffer(if (isLiveChannel) 180_000 else 0, isLiveChannel)
            .build()

        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 (Linux; Android 11; AFTMM) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36")
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(20_000)
        val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)

        val trackSelector = DefaultTrackSelector(context).apply {
            val lang = when (preferredLanguage) {
                "Deutsch" -> "de"
                "Polnisch" -> "pl"
                else -> null
            }
            if (lang != null) {
                setParameters(buildUponParameters().setPreferredAudioLanguage(lang).setPreferredTextLanguage(lang))
            }
        }
        ExoPlayer.Builder(context, renderersFactory)
            .setTrackSelector(trackSelector)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setLoadControl(loadControl)
            .build()
    }

    var attachedPlayerView by remember(exoPlayer) { mutableStateOf<PlayerView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { exoPlayer.release() }
        }
    }

    LaunchedEffect(resizeModeIndex) {
        attachedPlayerView?.resizeMode = resizeModes[resizeModeIndex.coerceIn(0, resizeModes.lastIndex)].first
    }

    LaunchedEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_ENDED) {
                    isPlaying = false
                }
            }

            override fun onIsPlayingChanged(isPlayingNow: Boolean) {
                isPlaying = isPlayingNow
                if (isPlayingNow) isBuffering = false
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                playerError = error.message ?: "Wiedergabefehler"
                isBuffering = false
            }

            override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) {
                videoResolution = if (videoSize.width > 0 && videoSize.height > 0) {
                    "${videoSize.width}×${videoSize.height}"
                } else {
                    "Warte auf Videobild…"
                }
            }

            override fun onRenderedFirstFrame() {
                isBuffering = false
            }
        }
        exoPlayer.addListener(listener)

        var resumeAfterBackground = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    resumeAfterBackground = exoPlayer.playWhenReady
                    currentChannel?.takeIf { it.contentType != ContentType.LIVE }?.let { ch ->
                        onProgressSaved(ch.id, exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
                    }
                    exoPlayer.pause()
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (resumeAfterBackground) {
                        exoPlayer.playWhenReady = true
                    }
                    resumeAfterBackground = false
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        try {
            while (true) {
                delay(1000L)
                val ch = currentChannel
                if (ch != null && ch.contentType != ContentType.LIVE && exoPlayer.isPlaying) {
                    onProgressSaved(ch.id, exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
                }
                if (isLiveChannel) {
                    val offset = exoPlayer.currentLiveOffset
                    liveOffsetSeconds = if (offset != C.TIME_UNSET && offset > 0L) offset / 1000L else 0L
                } else {
                    liveOffsetSeconds = 0L
                }
            }
        } finally {
            exoPlayer.removeListener(listener)
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(exoPlayer, activeUrl) {
        if (activeUrl.isNotBlank()) {
            playerError = null
            isBuffering = true
            val mediaItem = MediaItem.fromUri(activeUrl)
            val resumePos = currentChannel
                ?.takeIf { it.contentType != ContentType.LIVE }
                ?.resumePositionMs
                ?.coerceAtLeast(0L)
                ?: 0L
            if (resumePos > 1_000L) {
                exoPlayer.setMediaItem(mediaItem, resumePos)
            } else {
                exoPlayer.setMediaItem(mediaItem)
            }
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
        }
    }

    LaunchedEffect(showControls, isPlaying) {
        if (showControls) {
            runCatching { controlsFocusRequester.requestFocus() }
            if (isPlaying) {
                delay(6500)
                showControls = false
                runCatching { rootFocusRequester.requestFocus() }
            }
        } else {
            runCatching { rootFocusRequester.requestFocus() }
        }
    }

    LaunchedEffect(isPlaying) {
        if (isPlaying) showSlidesaver = false
        if (!isPlaying && slideshowItems.isNotEmpty()) {
            delay(25_000L)
            if (!isPlaying) showSlidesaver = true
        }
    }

    LaunchedEffect(showSlidesaver, slideshowItems) {
        if (showSlidesaver) {
            while (true) {
                delay(4000L)
                if (slideshowItems.isNotEmpty()) {
                    slideshowIndex = (slideshowIndex + 1) % slideshowItems.size
                }
            }
        }
    }

    LaunchedEffect(sleepTimerMinutes) {
        if (sleepTimerMinutes > 0) {
            delay(sleepTimerMinutes * 60_000L)
            exoPlayer.pause()
            showControls = true
        }
    }

    val switchChannelByOffset: (Int) -> Unit = { offset ->
        val cur = currentChannel
        if (cur != null && allLiveChannels.isNotEmpty()) {
            val idx = allLiveChannels.indexOfFirst { it.id == cur.id }
            if (idx >= 0) {
                val nextIdx = (idx + offset + allLiveChannels.size) % allLiveChannels.size
                currentChannel = allLiveChannels[nextIdx]
                showControls = true
            }
        }
    }

    val togglePlayPause: () -> Unit = {
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
            showControls = true
        } else {
            exoPlayer.play()
        }
    }

    BackHandler {
        onBack()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocusRequester)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyUp) return@onPreviewKeyEvent false
                when (keyEvent.key) {
                    Key.DirectionCenter, Key.Enter -> {
                        if (showSlidesaver) {
                            showSlidesaver = false
                            true
                        } else if (!showControls) {
                            showControls = true
                            true
                        } else {
                            false
                        }
                    }
                    Key.MediaPlayPause, Key.Spacebar -> {
                        togglePlayPause()
                        true
                    }
                    Key.DirectionLeft -> {
                        if (isLiveChannel && !showControls) {
                            switchChannelByOffset(-1)
                        } else {
                            exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                        }
                        true
                    }
                    Key.DirectionRight -> {
                        if (isLiveChannel && !showControls) {
                            switchChannelByOffset(1)
                        } else {
                            val dur = exoPlayer.duration
                            val target = exoPlayer.currentPosition + 10_000L
                            exoPlayer.seekTo(if (dur == C.TIME_UNSET) target else minOf(target, dur))
                        }
                        true
                    }
                    Key.ChannelUp -> {
                        switchChannelByOffset(1)
                        true
                    }
                    Key.ChannelDown -> {
                        switchChannelByOffset(-1)
                        true
                    }
                    else -> false
                }
            }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    layoutParams = android.view.ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    player = exoPlayer
                    useController = false
                    resizeMode = resizeModes[resizeModeIndex.coerceIn(0, resizeModes.lastIndex)].first
                    attachedPlayerView = this
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        if (playerError != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = playerError!!,
                    style = MaterialTheme.typography.titleMedium,
                    color = OwnLiveRed
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TvActionButton(
                        label = "Erneut versuchen",
                        selected = true,
                        onClick = {
                            playerError = null
                            isBuffering = true
                            exoPlayer.prepare()
                            exoPlayer.play()
                        }
                    )
                    TvActionButton(
                        label = "Zurück",
                        onClick = onBack
                    )
                }
            }
        } else if (isBuffering) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(color = OwnSkyAccent, modifier = Modifier.size(42.dp), strokeWidth = 3.dp)
                Text("Stream wird geladen…", style = MaterialTheme.typography.titleMedium, color = OwnWhite)
                Text(videoResolution, style = MaterialTheme.typography.bodyMedium, color = OwnTextMuted)
            }
        }

        if (showSlidesaver && slideshowItems.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.88f))
                    .clickable { showSlidesaver = false },
                contentAlignment = Alignment.Center
            ) {
                val current = slideshowItems[slideshowIndex % slideshowItems.size]
                AsyncImage(
                    model = current.logoUrl,
                    contentDescription = current.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Column(
                    modifier = Modifier.align(Alignment.BottomCenter).padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(current.name, style = MaterialTheme.typography.headlineSmall, color = OwnWhite, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Bildschirmschoner – OK oder Tippen zum Fortfahren", style = MaterialTheme.typography.bodyMedium, color = OwnTextMuted)
                }
            }
        }

        if (showControls && playerError == null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp, vertical = 18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = OwnWhite,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    if (isLiveChannel) {
                                        append("LIVE")
                                        if (liveOffsetSeconds > 0) append(" · −${liveOffsetSeconds}s")
                                    } else {
                                        append(videoResolution)
                                    }
                                    append(" · ${if (isPlaying) "Läuft" else "Pausiert"}")
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = OwnTextMuted
                            )
                        }
                        if (isLiveChannel) {
                            Surface(color = OwnLiveRed, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = if (!isPlaying || liveOffsetSeconds > 12L) "TIMESHIFT -${liveOffsetSeconds}s" else "LIVE",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = OwnWhite,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    if (!isLiveChannel && exoPlayer.duration != C.TIME_UNSET && exoPlayer.duration > 0) {
                        val duration = exoPlayer.duration
                        val position = exoPlayer.currentPosition
                        val fraction = if (duration > 0) (position.toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(OwnSurface)
                        ) {
                            Box(Modifier.fillMaxWidth(fraction).height(6.dp).background(OwnSkyAccent))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(formatTime(position), style = MaterialTheme.typography.labelMedium, color = OwnTextMuted)
                            Text("-${formatTime((duration - position).coerceAtLeast(0L))}", style = MaterialTheme.typography.labelMedium, color = OwnTextMuted)
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        TvActionButton(
                            label = if (isPlaying) "Pause" else "Weiter",
                            icon = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            selected = true,
                            compact = true,
                            onClick = togglePlayPause,
                            modifier = Modifier.focusRequester(controlsFocusRequester),
                            testTag = "player_toggle_btn"
                        )
                        if (currentChannel != null) {
                            TvActionButton(
                                label = "Vorheriger Sender",
                                icon = Icons.Default.SkipPrevious,
                                compact = true,
                                onClick = { switchChannelByOffset(-1) }
                            )
                            TvActionButton(
                                label = "Nächster Sender",
                                icon = Icons.Default.SkipNext,
                                compact = true,
                                onClick = { switchChannelByOffset(1) }
                            )
                        }
                        if (isLiveChannel && (!isPlaying || liveOffsetSeconds > 8L)) {
                            TvActionButton(
                                label = if (liveOffsetSeconds > 0) "Zu Live (−${liveOffsetSeconds / 60} Min.)" else "Zu Live",
                                icon = Icons.Default.LiveTv,
                                selected = true,
                                compact = true,
                                accentColor = OwnLiveRed,
                                onClick = {
                                    exoPlayer.seekToDefaultPosition()
                                    exoPlayer.play()
                                },
                                testTag = "player_jump_live_btn"
                            )
                        }

                        val recChannel = currentChannel
                        if (recChannel != null) {
                            TvActionButton(
                                label = if (activeRecording != null) "REC stoppen" else "Aufnehmen",
                                icon = if (activeRecording != null) Icons.Default.Stop else Icons.Default.FiberManualRecord,
                                selected = activeRecording != null,
                                compact = true,
                                accentColor = OwnLiveRed,
                                onClick = {
                                    if (activeRecording != null) {
                                        onStopRecording(activeRecording.id)
                                    } else {
                                        onStartRecording(recChannel)
                                    }
                                },
                                testTag = "player_record_btn"
                            )
                        }

                        TvActionButton(
                            label = resizeModes[resizeModeIndex.coerceIn(0, resizeModes.lastIndex)].second,
                            icon = Icons.Default.AspectRatio,
                            compact = true,
                            onClick = {
                                val next = (resizeModeIndex + 1) % resizeModes.size
                                resizeModeIndex = next
                                onZoomModeChanged(next)
                            },
                            testTag = "player_aspect_ratio_btn"
                        )

                        TvActionButton(
                            label = if (subtitleEnabled) "UT: An" else "UT: Aus",
                            icon = Icons.Default.Subtitles,
                            selected = subtitleEnabled,
                            compact = true,
                            onClick = {
                                subtitleEnabled = !subtitleEnabled
                                val params = exoPlayer.trackSelectionParameters.buildUpon()
                                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !subtitleEnabled)
                                    .build()
                                exoPlayer.trackSelectionParameters = params
                            },
                            testTag = "player_subtitles_btn"
                        )

                        TvActionButton(
                            label = "Schlaf-Timer: ${if (sleepTimerMinutes == 0) "Aus" else "${sleepTimerMinutes} Min."}",
                            compact = true,
                            selected = sleepTimerMinutes > 0,
                            onClick = {
                                val opts = listOf(0, 15, 30, 60)
                                sleepTimerMinutes = opts[(opts.indexOf(sleepTimerMinutes) + 1) % opts.size]
                            },
                            testTag = "player_sleep_timer_btn"
                        )
                    }
                }
            }
        }
    }
}

private fun formatTime(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%d:%02d", minutes, seconds)
    }
}
