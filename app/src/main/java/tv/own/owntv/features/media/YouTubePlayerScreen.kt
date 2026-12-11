package tv.own.owntv.features.media

import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import tv.own.owntv.core.theme.OwnAbyss
import tv.own.owntv.core.theme.OwnSkyAccent
import tv.own.owntv.core.theme.OwnTextMuted
import tv.own.owntv.core.theme.OwnWhite
import tv.own.owntv.ui.components.TvActionButton

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubePlayerScreen(
    videoId: String,
    title: String,
    channelName: String,
    onBackToHome: () -> Unit
) {
    var loading by remember(videoId) { mutableStateOf(true) }
    BackHandler { onBackToHome() }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OwnAbyss)
            .padding(16.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = OwnWhite
        )
        if (channelName.isNotBlank()) {
            Text(
                text = channelName,
                style = MaterialTheme.typography.bodyMedium,
                color = OwnSkyAccent
            )
        }
        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color.Black)
        ) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.mediaPlaybackRequiresUserGesture = false
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                loading = false
                            }
                        }
                        webChromeClient = WebChromeClient()
                        isFocusable = true
                        isFocusableInTouchMode = false
                        loadUrl("https://www.youtube.com/embed/$videoId?autoplay=1&rel=0&modestbranding=1")
                    }
                },
                onRelease = { it.loadUrl("about:blank") },
                modifier = Modifier.fillMaxSize().focusRequester(focusRequester)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = if (loading) "YouTube lädt…" else "OK startet/pausiert im Playerfenster · Zurück beendet",
            style = MaterialTheme.typography.bodyMedium,
            color = OwnTextMuted
        )
        Spacer(modifier = Modifier.height(10.dp))
        TvActionButton(
            label = "Zurück zum Start",
            selected = true,
            onClick = onBackToHome
        )
    }
}
