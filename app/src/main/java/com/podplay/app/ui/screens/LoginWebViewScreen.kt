package com.podplay.app.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.podplay.app.data.auth.YtAuthManager
import com.podplay.app.ui.theme.GlassCircleButton
import com.podplay.app.ui.theme.PodPlayColors
import com.podplay.app.ui.theme.frostedGlass

private const val YT_MUSIC_LOGIN_URL =
    "https://accounts.google.com/ServiceLogin?service=youtube&continue=https%3A%2F%2Fmusic.youtube.com%2F"
private const val YT_MUSIC_HOST = "music.youtube.com"
private val loginHosts = setOf("accounts.google.com", "consent.google.com", "consent.youtube.com", YT_MUSIC_HOST)

private fun Uri.isLoginOrigin(): Boolean =
    scheme == "https" && host in loginHosts && (port == -1 || port == 443) && userInfo == null

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LoginWebViewScreen(
    onCookiesCaptured: (String) -> Boolean,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    var statusText by remember { mutableStateOf("Sign in to your Google / YouTube Music account") }
    var captured by remember { mutableStateOf(false) }

    fun tryExtractCookies() {
        if (captured) return
        val cookies = CookieManager.getInstance().getCookie(YtAuthManager.YT_MUSIC_ORIGIN).orEmpty()
        if (YtAuthManager.sessionCookie(cookies) != null) {
            captured = onCookiesCaptured(cookies)
            if (!captured) statusText = "Could not store the YouTube Music session"
        } else {
            statusText = "Waiting for YouTube Music session cookie…"
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            GlassCircleButton(onClick = onCancel, size = 42.dp) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close",
                    tint = PodPlayColors.TextPrimary
                )
            }

            Text(
                text = "YouTube Music Sign In",
                style = MaterialTheme.typography.titleMedium
            )

            Box(
                modifier = Modifier
                    .frostedGlass(shape = CircleShape, strong = true)
                    .clickable { tryExtractCookies() }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Done",
                    style = MaterialTheme.typography.labelMedium,
                    color = PodPlayColors.AccentIce
                )
            }
        }

        Text(
            text = statusText,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(26.dp))
                .frostedGlass(shape = RoundedCornerShape(26.dp))
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    CookieManager.getInstance().setAcceptCookie(true)
                    WebView(context).apply {
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                                if (request.url.isLoginOrigin()) return false
                                if (request.isForMainFrame) statusText = "This page is outside the sign-in flow"
                                return true
                            }

                            override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                                if (!Uri.parse(url).isLoginOrigin()) view.stopLoading()
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                val page = url?.let(Uri::parse)
                                if (page?.isLoginOrigin() == true && page.host == YT_MUSIC_HOST) {
                                    tryExtractCookies()
                                }
                            }
                        }
                        loadUrl(YT_MUSIC_LOGIN_URL)
                    }
                },
                onRelease = { webView ->
                    webView.stopLoading()
                    webView.webViewClient = WebViewClient()
                    webView.destroy()
                }
            )
        }
    }
}
