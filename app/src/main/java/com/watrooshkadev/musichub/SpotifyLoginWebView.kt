/*
 * Adapted from the vivizzz007/vivi-music Spotify login flow.
 * Copyright (C) 2026 Vivi Music contributors.
 * Licensed under GPL-3.0-or-later. See LICENSE.
 */
package com.watrooshkadev.musichub

import android.annotation.SuppressLint
import android.util.Log
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.view.View
import android.graphics.Color
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

private const val SPOTIFY_LOGIN_URL =
    "https://accounts.spotify.com/login?continue=https%3A%2F%2Fopen.spotify.com%2F"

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

            WebView(context).apply {
                // Work around blank AndroidView/WebView surfaces on some GPU/OS combinations.
                setLayerType(View.LAYER_TYPE_SOFTWARE, null)
                setBackgroundColor(Color.rgb(18, 18, 18))
                isVerticalScrollBarEnabled = true
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                // Keep the installed WebView's current Chromium version, but remove
                // the embedded-WebView marker that some login pages reject.
                settings.userAgentString = settings.userAgentString
                    .replace("; wv", "")
                    .replace("Version/4.0 ", "")
                settings.javaScriptCanOpenWindowsAutomatically = true
                cookies.setAcceptThirdPartyCookies(this, true)
                webChromeClient = object : WebChromeClient() {
                    override fun onConsoleMessage(message: android.webkit.ConsoleMessage): Boolean {
                        Log.d(
                            "SpotifyWebView",
                            "JS ${message.messageLevel()}: ${message.message()} at ${message.sourceId()}:${message.lineNumber()}",
                        )
                        return true
                    }

                    override fun onProgressChanged(view: WebView, newProgress: Int) {
                        Log.d("SpotifyWebView", "Loading progress: $newProgress%")
                    }
                }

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
                        Log.d("SpotifyWebView", "Page started: $url")
                        capture()
                    }

                    override fun onPageCommitVisible(view: WebView, url: String?) {
                        view.post {
                            view.requestLayout()
                            view.invalidate()
                            Log.d(
                                "SpotifyWebView",
                                "Native surface after commit: size=${view.width}x${view.height}, measured=${view.measuredWidth}x${view.measuredHeight}, visibility=${view.visibility}, alpha=${view.alpha}, layerType=${view.layerType}, scroll=${view.scrollX},${view.scrollY}",
                            )
                        }
                    }

                    override fun onPageFinished(view: WebView, url: String?) {
                        Log.d("SpotifyWebView", "Page finished: $url, title=${view.title}")
                        // Spotify's login page can report a zero-height body in Android
                        // WebView even though its form nodes are laid out. Restore a
                        // viewport-sized document so the page is painted and scrollable.
                        view.evaluateJavascript(
                            """
                            (function(){
                              const root=document.documentElement;
                              const body=document.body;
                              const main=document.querySelector('main');
                              [root,body].forEach(el=>{
                                if(!el)return;
                                el.style.setProperty('width','100%','important');
                                el.style.setProperty('height','100%','important');
                                el.style.setProperty('min-height','100%','important');
                                el.style.setProperty('overflow','visible','important');
                              });
                              const next=document.getElementById('__next');
                              if(next){
                                next.style.setProperty('height','100%','important');
                                next.style.setProperty('min-height','100%','important');
                                next.style.setProperty('overflow','visible','important');
                              }
                              if(main){
                                main.style.setProperty('transition','none','important');
                                main.style.setProperty('animation','none','important');
                                main.style.setProperty('position','fixed','important');
                                main.style.setProperty('top','0px','important');
                                main.style.setProperty('right','0px','important');
                                main.style.setProperty('bottom','0px','important');
                                main.style.setProperty('left','0px','important');
                                main.style.setProperty('width',window.innerWidth+'px','important');
                                main.style.setProperty('height',window.innerHeight+'px','important');
                                main.style.setProperty('min-height',window.innerHeight+'px','important');
                                main.style.setProperty('max-height','none','important');
                                main.style.setProperty('overflow-y','auto','important');
                                main.style.setProperty('overflow-x','hidden','important');
                                main.style.setProperty('z-index','2147483647','important');
                                main.style.setProperty('background-color','#121212','important');
                                main.style.setProperty('box-sizing','border-box','important');
                              }
                              return JSON.stringify({
                                forced:!!main,
                                viewport:[window.innerWidth,window.innerHeight],
                                main:main&&{position:getComputedStyle(main).position,height:getComputedStyle(main).height,inlineHeight:main.style.getPropertyValue('height'),inlinePriority:main.style.getPropertyPriority('height'),transition:getComputedStyle(main).transition,rect:(()=>{const r=main.getBoundingClientRect();return [r.x,r.y,r.width,r.height]})()},
                                next:next&&{height:getComputedStyle(next).height},
                                body:body&&{height:getComputedStyle(body).height}
                              });
                            })()
                            """.trimIndent()
                        ) { result ->
                            Log.d("SpotifyWebView", "Spotify layout override: $result")
                            view.post { view.requestLayout(); view.invalidate() }
                        }
                        capture()
                    }

                    override fun onReceivedError(
                        view: WebView,
                        request: WebResourceRequest,
                        error: android.webkit.WebResourceError,
                    ) {
                        Log.e(
                            "SpotifyWebView",
                            "Resource load error: ${request.url}, mainFrame=${request.isForMainFrame}, code=${error.errorCode}, description=${error.description}",
                        )
                    }

                    override fun onReceivedHttpError(
                        view: WebView,
                        request: WebResourceRequest,
                        response: android.webkit.WebResourceResponse,
                    ) {
                        if (request.isForMainFrame) {
                            Log.e(
                                "SpotifyWebView",
                                "Main frame HTTP error: ${request.url}, status=${response.statusCode}, reason=${response.reasonPhrase}",
                            )
                        }
                    }

                    override fun onRenderProcessGone(
                        view: WebView,
                        detail: android.webkit.RenderProcessGoneDetail,
                    ): Boolean {
                        Log.e("SpotifyWebView", "Renderer process gone: crashed=${detail.didCrash()}")
                        return false
                    }
                }
                webView = this
                loadUrl(SPOTIFY_LOGIN_URL)
            }
        },
        update = { webView = it },
    )
}
