package com.nuvioyt.app.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.nuvioyt.app.data.YouTubeCookieStore
import com.nuvioyt.app.ui.components.VisionIcons
import com.nuvioyt.app.ui.nuvio.theme.NuvioRadius
import com.nuvioyt.app.ui.nuvio.theme.nuvioPalette

private const val YT_LOGIN_URL =
    "https://accounts.google.com/ServiceLogin?service=youtube&uilel=3&passive=true&continue=https%3A%2F%2Fwww.youtube.com%2Fsignin%3Faction_handle_signin%3Dtrue%26app%3Ddesktop%26hl%3Den%26next%3D%252F&hl=en"

/**
 * Full-screen in-app WebView for optional YouTube login.
 * Captures read-only session cookies into encrypted Android Keystore storage, then immediately
 * destroys the WebView so VISION stays at 0 WebViews during normal browsing & playback.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeLoginScreen(
    onConnected: () -> Unit,
    onClose: () -> Unit,
) {
    val palette = MaterialTheme.nuvioPalette
    var progress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var currentHost by remember { mutableStateOf("accounts.google.com") }
    var captured by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    fun tryCaptureCookies(url: String?, allowAutoFinish: Boolean) {
        if (captured) return
        val cm = CookieManager.getInstance()
        cm.flush()
        val ytCookies = cm.getCookie("https://www.youtube.com").orEmpty()
        val mCookies = cm.getCookie("https://m.youtube.com").orEmpty()
        val best = when {
            YouTubeCookieStore.hasRequiredAuthCookies(ytCookies) -> ytCookies
            YouTubeCookieStore.hasRequiredAuthCookies(mCookies) -> mCookies
            else -> ""
        }
        val onYouTube = url != null && (
            url.startsWith("https://www.youtube.com") || url.startsWith("https://m.youtube.com")
            )
        if (best.isNotEmpty() && (!allowAutoFinish || onYouTube)) {
            if (YouTubeCookieStore.saveCookies(best)) {
                captured = true
                onConnected()
            }
        }
    }

    BackHandler {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            onClose()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                webViewRef?.apply {
                    stopLoading()
                    clearHistory()
                    clearCache(true)
                    removeAllViews()
                    destroy()
                }
            }
            webViewRef = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                onClick = onClose,
                shape = RoundedCornerShape(NuvioRadius.lg),
                color = palette.surface,
                border = BorderStroke(0.5.dp, palette.borderSubtle),
                modifier = Modifier.size(36.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = VisionIcons.ArrowBack,
                        contentDescription = "Back",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Connect YouTube",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "$currentHost · Read-only feed",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Surface(
                onClick = { tryCaptureCookies(webViewRef?.url, allowAutoFinish = false) },
                shape = RoundedCornerShape(40.dp),
                color = palette.accent,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = VisionIcons.Check,
                        contentDescription = null,
                        tint = palette.onAccent,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Save",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.onAccent,
                    )
                }
            }
        }

        if (isLoading && progress < 100) {
            LinearProgressIndicator(
                progress = { (progress / 100f).coerceIn(0.05f, 1f) },
                color = palette.accent,
                trackColor = palette.surfaceCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
            )
        }

        Surface(
            color = palette.surface,
            border = BorderStroke(0.5.dp, palette.borderSubtle),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Sign in with a secondary Google account. Cookies stay encrypted on this device and are never sent to video streams.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textMuted,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }

        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    val cm = CookieManager.getInstance()
                    cm.setAcceptCookie(true)
                    cm.setAcceptThirdPartyCookies(this, true)

                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        cacheMode = WebSettings.LOAD_DEFAULT
                        useWideViewPort = true
                        loadWithOverviewMode = true
                        setSupportZoom(true)
                        builtInZoomControls = true
                        displayZoomControls = false
                        // Standard Chrome Android token without "; wv" so Google Sign-In renders cleanly
                        userAgentString = userAgentString
                            .replace("; wv", "")
                            .replace(Regex("""Version/\d+\.\d+\s"""), "")
                    }

                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            progress = newProgress
                            isLoading = newProgress < 100
                        }
                    }

                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?,
                        ): Boolean = false

                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            isLoading = true
                            url?.let {
                                currentHost = runCatching { android.net.Uri.parse(it).host.orEmpty() }
                                    .getOrDefault("").ifBlank { currentHost }
                            }
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            isLoading = false
                            url?.let {
                                currentHost = runCatching { android.net.Uri.parse(it).host.orEmpty() }
                                    .getOrDefault("").ifBlank { currentHost }
                            }
                            tryCaptureCookies(url, allowAutoFinish = true)
                        }
                    }

                    webViewRef = this
                    loadUrl(YT_LOGIN_URL)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        )
    }
}
