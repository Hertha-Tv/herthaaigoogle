package com.example.player

import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.core.database.ChannelEntity
import com.example.core.database.ContentType
import com.example.core.content.OfflineFiles
import com.example.core.settings.AppSettings
import com.example.ui.components.TvActionButton
import com.example.ui.theme.HerthaTextMuted
import com.example.ui.theme.HerthaWhite
import dev.jdtech.mpv.MPVLib
import kotlinx.coroutines.delay

/**
 * MPV-based player (FFmpeg) like the reference app. If the stream does not
 * start within 9 seconds, [onFallbackToExo] switches back to ExoPlayer.
 */
@Composable
fun MpvPlayerScreen(
    initialChannel: ChannelEntity?,
    directUrl: String,
    directTitle: String,
    settings: AppSettings,
    preferredLanguage: String = "Alle",
    onProgressSaved: (channelId: Long, posMs: Long, durMs: Long) -> Unit,
    onBack: () -> Unit,
    onFallbackToExo: () -> Unit
) {
    val context = LocalContext.current
    val channel = initialChannel
    val offlinePath = remember(channel?.id) {
        val ch = channel
        if (ch != null && ch.contentType != ContentType.LIVE) OfflineFiles.find(context, ch.id)?.absolutePath else null
    }
    val url = offlinePath ?: channel?.streamUrl ?: directUrl
    val title = channel?.name ?: directTitle.ifBlank { "HomeTV Player (MPV)" }
    val isLive = channel?.contentType == ContentType.LIVE

    var loaded by remember(url) { mutableStateOf(false) }
    var paused by remember(url) { mutableStateOf(false) }
    var sleepTimerMinutes by remember { mutableIntStateOf(0) }
    var startSeekApplied by remember(url) { mutableStateOf(false) }
    var surfaceHolder by remember { mutableStateOf<SurfaceHolder?>(null) }
    val rootFocus = remember { FocusRequester() }

    val mpv = remember(context) {
        (MPVLib.create(context) ?: error("MPVLib konnte nicht erstellt werden")).apply {
            setOptionString("vo", "gpu")
            setOptionString("gpu-context", "android")
            setOptionString("hwdec", "auto")
            val langPref = when (preferredLanguage) {
                "Deutsch" -> "de"
                "Polnisch" -> "pl"
                else -> null
            }
            if (langPref != null) {
                setOptionString("alang", langPref)
                setOptionString("slang", langPref)
            }
            setOptionString("cache", "yes")
            setOptionString("cache-secs", "30")
            setOptionString("demuxer-max-bytes", "64MiB")
            init()
        }
    }

    val observer = remember {
        object : MPVLib.EventObserver {
            override fun event(eventId: Int) {
                if (eventId == MPVLib.MpvEvent.MPV_EVENT_FILE_LOADED) {
                    loaded = true
                }
            }

            override fun eventProperty(property: String, value: Boolean) {
                if (property == "pause") paused = value
            }
        }
    }

    DisposableEffect(mpv) {
        mpv.addObserver(observer)
        onDispose {
            mpv.removeObserver(observer)
            runCatching { mpv.command(arrayOf("stop")) }
            runCatching { mpv.destroy() }
        }
    }

    fun saveProgressNow() {
        val ch = channel ?: return
        if (ch.contentType == ContentType.LIVE) return
        runCatching {
            val pos = ((mpv.getPropertyDouble("time-pos") ?: 0.0) * 1000).toLong()
            val dur = ((mpv.getPropertyDouble("duration") ?: 0.0) * 1000).toLong()
            if (pos > 0) onProgressSaved(ch.id, pos, dur)
        }
    }

    fun togglePause() {
        runCatching { mpv.setPropertyBoolean("pause", !paused) }
    }

    LaunchedEffect(url, surfaceHolder) {
        if (surfaceHolder != null && url.isNotBlank()) {
            loaded = false
            startSeekApplied = false
            runCatching { mpv.command(arrayOf("loadfile", url)) }
        }
    }

    LaunchedEffect(loaded) {
        if (loaded && !startSeekApplied) {
            startSeekApplied = true
            val resumeSec = (channel?.takeIf { it.contentType != ContentType.LIVE }?.resumePositionMs ?: 0L) / 1000L
            if (resumeSec > 1L) {
                runCatching { mpv.command(arrayOf("seek", resumeSec.toString(), "absolute")) }
            }
        }
    }

    // Watchdog: fall back to ExoPlayer when MPV cannot start the stream.
    LaunchedEffect(url) {
        delay(9_000L)
        if (!loaded) onFallbackToExo()
    }

    LaunchedEffect(channel?.id, loaded) {
        val ch = channel ?: return@LaunchedEffect
        if (ch.contentType == ContentType.LIVE) return@LaunchedEffect
        while (true) {
            delay(5_000L)
            saveProgressNow()
        }
    }

    LaunchedEffect(sleepTimerMinutes) {
        if (sleepTimerMinutes > 0) {
            delay(sleepTimerMinutes * 60_000L)
            runCatching { mpv.setPropertyBoolean("pause", true) }
        }
    }

    BackHandler {
        saveProgressNow()
        onBack()
    }

    LaunchedEffect(Unit) { runCatching { rootFocus.requestFocus() } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocus)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyUp) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionCenter, Key.Enter, Key.MediaPlayPause, Key.Spacebar -> {
                        togglePause()
                        true
                    }
                    Key.DirectionLeft -> {
                        runCatching { mpv.command(arrayOf("seek", "-10", "relative")) }
                        true
                    }
                    Key.DirectionRight -> {
                        runCatching { mpv.command(arrayOf("seek", "10", "relative")) }
                        true
                    }
                    else -> false
                }
            }
    ) {
        AndroidView(
            factory = { ctx ->
                SurfaceView(ctx).apply {
                    holder.addCallback(object : SurfaceHolder.Callback {
                        override fun surfaceCreated(holder: SurfaceHolder) {
                            surfaceHolder = holder
                            runCatching { mpv.attachSurface(holder.surface) }
                        }

                        override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) = Unit

                        override fun surfaceDestroyed(holder: SurfaceHolder) {
                            runCatching { mpv.detachSurface() }
                            if (surfaceHolder === holder) surfaceHolder = null
                        }
                    })
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        if (!loaded) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "MPV lädt Stream…",
                    color = HerthaWhite,
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Falls das Bild nicht erscheint, wechselt die App automatisch zu ExoPlayer.",
                    color = HerthaTextMuted,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        Column(
            modifier = Modifier.align(Alignment.BottomCenter).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                color = HerthaWhite,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TvActionButton(
                    label = if (paused) "Weiter" else "Pause",
                    icon = if (paused) Icons.Default.PlayArrow else Icons.Default.Pause,
                    selected = true,
                    onClick = { togglePause() }
                )
                TvActionButton(
                    label = "Schlaf-Timer: ${if (sleepTimerMinutes == 0) "Aus" else "${sleepTimerMinutes} Min."}",
                    compact = true,
                    selected = sleepTimerMinutes > 0,
                    onClick = {
                        val opts = listOf(0, 15, 30, 60)
                        sleepTimerMinutes = opts[(opts.indexOf(sleepTimerMinutes) + 1) % opts.size]
                    }
                )
                TvActionButton(
                    label = "ExoPlayer",
                    compact = true,
                    onClick = {
                        saveProgressNow()
                        onFallbackToExo()
                    }
                )
                TvActionButton(
                    label = "Zurück",
                    compact = true,
                    onClick = {
                        saveProgressNow()
                        onBack()
                    }
                )
            }
            Text(
                text = "OK = Pause/Weiter · ←/→ = −10s/+10s · Zurück = Beenden" + if (isLive) " · LIVE" else "",
                color = HerthaTextMuted,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
