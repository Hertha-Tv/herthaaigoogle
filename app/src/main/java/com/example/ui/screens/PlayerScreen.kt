package com.example.ui.screens

import android.app.Activity
import android.view.LayoutInflater
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.local.ChannelEntity
import com.example.data.preferences.AppSettings
import com.example.ui.components.TvActionButton
import com.example.ui.components.TvFilterChip
import com.example.ui.theme.HerthaAbyss
import com.example.ui.theme.HerthaElectricBlue
import com.example.ui.theme.HerthaSkyAccent
import com.example.ui.theme.HerthaSurface
import com.example.ui.theme.HerthaTextMuted
import com.example.ui.theme.HerthaWhite
import com.example.ui.theme.LiveRed
import com.example.ui.theme.PitchEmerald
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    initialChannel: ChannelEntity?,
    directUrl: String,
    directTitle: String,
    allLiveChannels: List<ChannelEntity>,
    settings: AppSettings,
    onProgressSaved: (channelId: Long, posMs: Long, durMs: Long) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var currentChannel by remember { mutableStateOf(initialChannel) }
    val activeUrl = currentChannel?.streamUrl ?: directUrl
    val activeTitle = currentChannel?.name ?: directTitle.ifBlank { "HERTHA ONE Player" }

    var showControls by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var playerError by remember { mutableStateOf<String?>(null) }
    var videoResolution by remember { mutableStateOf("Warte auf Videobild…") }
    var resizeModeIndex by remember { mutableIntStateOf(0) }
    var subtitleEnabled by remember { mutableStateOf(false) }

    val controlsFocusRequester = remember { FocusRequester() }
    val rootFocusRequester = remember { FocusRequester() }

    val resizeModes = listOf(
        AspectRatioFrameLayout.RESIZE_MODE_FIT to "Original",
        AspectRatioFrameLayout.RESIZE_MODE_FILL to "Vollbild",
        AspectRatioFrameLayout.RESIZE_MODE_ZOOM to "Zoom 16:9"
    )

    // Build Media3 ExoPlayer hardened for Amazon Fire TV Stick (decoder fallback + tuned buffer)
    val exoPlayer = remember(settings.enableDecoderFallback, settings.bufferProfile) {
        val renderersFactory = DefaultRenderersFactory(context).apply {
            setEnableDecoderFallback(settings.enableDecoderFallback)
            setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
        }
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                settings.bufferProfile.minBufferMs,
                settings.bufferProfile.maxBufferMs,
                settings.bufferProfile.playbackMs,
                settings.bufferProfile.playbackMs * 2
            )
            .build()

        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 (Linux; Android 11; AFTMM) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36")
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(20_000)
        val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)

        ExoPlayer.Builder(context, renderersFactory)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setLoadControl(loadControl)
            .build()
    }

    // Keep screen on during playback
    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Lifecycle & Player Listener
    DisposableEffect(lifecycleOwner, exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    playerError = null
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    videoResolution = "${videoSize.width}x${videoSize.height}"
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                playerError = "Wiedergabefehler (${error.errorCodeName}): ${error.message ?: "Stream nicht erreichbar"}"
            }
        }
        exoPlayer.addListener(listener)

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    currentChannel?.let { ch ->
                        onProgressSaved(ch.id, exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
                    }
                    exoPlayer.pause()
                }
                Lifecycle.Event.ON_RESUME -> {
                    exoPlayer.playWhenReady = true
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            currentChannel?.let { ch ->
                onProgressSaved(ch.id, exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
            }
            lifecycleOwner.lifecycle.removeObserver(observer)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Load media whenever activeUrl changes
    LaunchedEffect(activeUrl) {
        if (activeUrl.isNotBlank()) {
            playerError = null
            isBuffering = true
            val mediaItem = MediaItem.fromUri(activeUrl)
            exoPlayer.setMediaItem(mediaItem)
            val resumePos = currentChannel?.resumePositionMs ?: 0L
            if (resumePos > 10_000L && currentChannel?.contentType?.name != "LIVE") {
                exoPlayer.seekTo(resumePos)
            }
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
            currentChannel?.let { onProgressSaved(it.id, 0L, 0L) }
        }
    }

    // Auto-hide controls after 6 seconds while playing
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

    BackHandler {
        if (showControls) {
            showControls = false
        } else {
            onBack()
        }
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
                        if (!showControls) {
                            showControls = true
                            true
                        } else {
                            false
                        }
                    }
                    Key.MediaPlayPause, Key.Spacebar -> {
                        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                        showControls = true
                        true
                    }
                    Key.ChannelUp -> {
                        switchChannelByOffset(-1)
                        true
                    }
                    Key.ChannelDown -> {
                        switchChannelByOffset(1)
                        true
                    }
                    Key.DirectionUp -> {
                        if (!showControls) {
                            switchChannelByOffset(-1)
                            true
                        } else false
                    }
                    Key.DirectionDown -> {
                        if (!showControls) {
                            switchChannelByOffset(1)
                            true
                        } else false
                    }
                    Key.DirectionLeft -> {
                        if (!showControls) {
                            exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                            showControls = true
                            true
                        } else false
                    }
                    Key.DirectionRight -> {
                        if (!showControls) {
                            exoPlayer.seekTo(exoPlayer.currentPosition + 10_000L)
                            showControls = true
                            true
                        } else false
                    }
                    else -> false
                }
            }
    ) {
        // Inflate XML layout with app:surface_type="texture_view" for Fire TV compatibility (no frozen frames!)
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val layoutRes = if (settings.useTextureView) {
                    R.layout.view_player_texture
                } else {
                    R.layout.view_player_surface
                }
                (LayoutInflater.from(ctx).inflate(layoutRes, null) as PlayerView).apply {
                    player = exoPlayer
                    resizeMode = resizeModes[resizeModeIndex].first
                    isFocusable = false
                    isFocusableInTouchMode = false
                }
            },
            update = { view ->
                if (view.player !== exoPlayer) {
                    view.player = exoPlayer
                }
                view.resizeMode = resizeModes[resizeModeIndex].first
            }
        )

        if (isBuffering && playerError == null) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = HerthaElectricBlue
            )
        }

        if (playerError != null) {
            Surface(
                color = HerthaAbyss.copy(alpha = 0.92f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = playerError!!,
                        style = MaterialTheme.typography.titleMedium,
                        color = LiveRed
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TvActionButton(
                            label = "Erneut versuchen",
                            selected = true,
                            onClick = {
                                playerError = null
                                exoPlayer.prepare()
                                exoPlayer.play()
                            }
                        )
                        if (allLiveChannels.size > 1) {
                            TvActionButton(
                                label = "Nächster Sender",
                                onClick = { switchChannelByOffset(1) }
                            )
                        }
                        TvActionButton(
                            label = "Zurück",
                            onClick = onBack
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                HerthaAbyss.copy(alpha = 0.85f),
                                Color.Transparent,
                                HerthaAbyss.copy(alpha = 0.92f)
                            )
                        )
                    )
                    .padding(24.dp)
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TvActionButton(
                            label = "Zurück",
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            onClick = onBack,
                            testTag = "player_back_btn"
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = activeTitle,
                                style = MaterialTheme.typography.headlineSmall,
                                color = HerthaWhite
                            )
                            Text(
                                text = "${if (settings.useTextureView) "TextureView (Fire TV)" else "SurfaceView"} · $videoResolution",
                                style = MaterialTheme.typography.labelSmall,
                                color = PitchEmerald
                            )
                        }
                    }

                    Surface(
                        color = HerthaSurface.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = settings.bufferProfile.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = HerthaSkyAccent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                // Bottom Controls + Channel Zapper Strip
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TvActionButton(
                            label = if (isPlaying) "Pause" else "Abspielen",
                            icon = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            selected = true,
                            onClick = {
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            },
                            modifier = Modifier.focusRequester(controlsFocusRequester),
                            testTag = "player_play_pause_btn"
                        )
                        TvActionButton(
                            label = "-10s",
                            icon = Icons.Default.Replay10,
                            onClick = { exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)) }
                        )
                        TvActionButton(
                            label = "+10s",
                            icon = Icons.Default.Forward10,
                            onClick = { exoPlayer.seekTo(exoPlayer.currentPosition + 10_000L) }
                        )
                        TvActionButton(
                            label = "Vorheriger",
                            icon = Icons.Default.SkipPrevious,
                            onClick = { switchChannelByOffset(-1) }
                        )
                        TvActionButton(
                            label = "Nächster",
                            icon = Icons.Default.SkipNext,
                            onClick = { switchChannelByOffset(1) }
                        )
                        TvActionButton(
                            label = resizeModes[resizeModeIndex].second,
                            icon = Icons.Default.AspectRatio,
                            onClick = { resizeModeIndex = (resizeModeIndex + 1) % resizeModes.size }
                        )
                        TvActionButton(
                            label = if (subtitleEnabled) "UT: An" else "UT: Aus",
                            icon = Icons.Default.Subtitles,
                            selected = subtitleEnabled,
                            onClick = {
                                subtitleEnabled = !subtitleEnabled
                                val params = exoPlayer.trackSelectionParameters.buildUpon()
                                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !subtitleEnabled)
                                    .build()
                                exoPlayer.trackSelectionParameters = params
                            }
                        )
                    }

                    if (allLiveChannels.isNotEmpty()) {
                        Text(
                            text = "Schnell-Umschalten (Senderliste)",
                            style = MaterialTheme.typography.labelSmall,
                            color = HerthaTextMuted
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(allLiveChannels.take(20), key = { "zap_${it.id}" }) { ch ->
                                TvFilterChip(
                                    label = ch.name,
                                    selected = currentChannel?.id == ch.id,
                                    onClick = { currentChannel = ch }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
