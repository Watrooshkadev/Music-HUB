/*
 * Adapted from the vivizzz007/vivi-music Spotify login flow.
 * Copyright (C) 2026 Vivi Music contributors.
 * Licensed under GPL-3.0-or-later. See LICENSE.
 */
package com.watrooshkadev.musichub

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.weight
import androidx.compose.ui.viewinterop.AndroidView

private const val SPOTIFY_LOGIN_URL =
    "https://accounts.spotify.com/login?continue=https%3A%2F%2Fopen.spotify.com%2F"

private const val SPOTIFY_LOGIN_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/129.0.0.0 Mobile Safari/537.36"

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun SpotifyLoginWebView(
    modifier: Modifier = Modifier,
    onCookiesCaptured: (String, String) -> Unit,
) {
    var webView by remember { mutableStateOf<WebView?>(null) }
    var captured by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            webView?.stopLoading()
            webView?.loadUrl("about:blank")
            webView?.destroy()
            webView = null
        }
    }

    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { context ->
            val cookies = CookieManager.getInstance()
            cookies.setAcceptCookie(true)
            cookies.removeAllCookies(null)
            cookies.flush()

            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.userAgentString = SPOTIFY_LOGIN_USER_AGENT
                cookies.setAcceptThirdPartyCookies(this, true)

                webViewClient = object : WebViewClient() {
                    private fun capture() {
                        if (captured) return
                        cookies.flush()
                        val raw = cookies.getCookie("https://open.spotify.com") ?: return
                        val values = raw.split(";").mapNotNull { item ->
                            val split = item.trim().split("=", limit = 2)
                            if (split.size == 2) split[0] to split[1] else null
                        }.toMap()
                        val spDc = values["sp_dc"].orEmpty()
                        if (spDc.isBlank()) return
                        captured = true
                        onCookiesCaptured(spDc, values["sp_key"].orEmpty())
                    }

                    override fun shouldOverrideUrlLoading(
                        view: WebView,
                        request: WebResourceRequest,
                    ): Boolean {
                        capture()
                        return false
                    }

                    override fun onPageStarted(
                        view: WebView,
                        url: String?,
                        favicon: android.graphics.Bitmap?,
                    ) {
                        capture()
                    }

                    override fun onPageFinished(view: WebView, url: String?) {
                        capture()
                    }
                }
                webView = this
                loadUrl(SPOTIFY_LOGIN_URL)
            }
        },
        update = { webView = it },
    )
}
