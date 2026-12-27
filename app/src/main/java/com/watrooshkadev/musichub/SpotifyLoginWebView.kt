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
import androidx.compose.runtime.key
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
    var rendererGeneration by remember { mutableStateOf(0) }

    DisposableEffect(Unit) {
        onDispose {
            webView?.stopLoading()
            webView?.loadUrl("about:blank")
            webView?.destroy()
            webView = null
        }
    }

    key(rendererGeneration) {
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
                        view.evaluateJavascript(
                            """
                            (function(){
                              const selectors=['main','#__next','form','input','button','[role=main]'];
                              const nodes=selectors.flatMap(s=>Array.from(document.querySelectorAll(s)).slice(0,4));
                              const describe=el=>{
                                const r=el.getBoundingClientRect(),cs=getComputedStyle(el);
                                return {tag:el.tagName,id:el.id,cls:String(el.className||'').slice(0,100),
                                  rect:[Math.round(r.x),Math.round(r.y),Math.round(r.width),Math.round(r.height)],
                                  display:cs.display,visibility:cs.visibility,opacity:cs.opacity,
                                  position:cs.position,overflow:cs.overflow,scrollHeight:el.scrollHeight};
                              };
                              return JSON.stringify({
                                viewport:[innerWidth,innerHeight],document:[document.documentElement.scrollWidth,document.documentElement.scrollHeight],
                                body:document.body&&describe(document.body),
                                chain:(()=>{let a=document.querySelector('main'),out=[];while(a&&out.length<6){out.push(describe(a));a=a.parentElement;}return out;})(),
                                elements:nodes.map(describe)
                              });
                            })()
                            """.trimIndent()
                        ) { result ->
                            Log.d("SpotifyWebView", "Spotify DOM diagnostics: $result")
                        }
                        // Spotify's main container collapses to 48px in Android WebView.
                        // Give only that container the available viewport height; leave its contents/styles intact.
                        view.evaluateJavascript(
                            """
                            (function(){
                              const main=document.querySelector('main');
                              if(!main)return 'main not found';
                              main.getAnimations().forEach(animation=>animation.cancel());
                              main.style.setProperty('transition','none','important');
                              main.style.setProperty('animation','none','important');
                              main.style.setProperty('position','fixed','important');
                              main.style.setProperty('top','0px','important');
                              main.style.setProperty('right','0px','important');
                              main.style.setProperty('bottom','auto','important');
                              main.style.setProperty('left','0px','important');
                              main.style.setProperty('width',window.innerWidth+'px','important');
                              main.style.setProperty('height',window.innerHeight+'px','important');
                              main.style.setProperty('min-height',window.innerHeight+'px','important');
                              main.style.setProperty('max-height',window.innerHeight+'px','important');
                              main.style.setProperty('overflow-y','auto','important');
                              main.style.setProperty('overflow-x','hidden','important');
                              const r=main.getBoundingClientRect(),cs=getComputedStyle(main);
                              return JSON.stringify({height:cs.height,minHeight:cs.minHeight,position:cs.position,inlineHeight:main.style.getPropertyValue('height'),priority:main.style.getPropertyPriority('height'),rect:[r.width,r.height],scrollHeight:main.scrollHeight});
                            })()
                            """.trimIndent()
                        ) { result ->
                            Log.d("SpotifyWebView", "Spotify main size fix: $result")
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
                        Log.e(
                            "SpotifyWebView",
                            "Renderer process gone: crashed=${detail.didCrash()}, priority=${detail.rendererPriorityAtExit()}",
                        )
                        // A dead Chromium renderer must be handled by the host app.
                        // Returning false lets WebView propagate the renderer failure and can terminate the app.
                        webView = null
                        view.post {
                            (view.parent as? android.view.ViewGroup)?.removeView(view)
                            runCatching { view.destroy() }
                            captured = false
                            rendererGeneration += 1
                        }
                        return true
                    }
                }
                webView = this
                loadUrl(SPOTIFY_LOGIN_URL)
            }
        },
        update = { webView = it },
    )
    }
}
