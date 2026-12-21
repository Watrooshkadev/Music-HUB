package com.watrooshkadev.musichub

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import org.json.JSONObject

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeMusicLoginDialog(
    onDismiss: () -> Unit,
    onAuthenticated: suspend (cookie: String, visitorData: String, dataSyncId: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var webView by remember { mutableStateOf<WebView?>(null) }
    var ready by remember { mutableStateOf(false) }
    var confirming by remember { mutableStateOf(false) }
    var visitorData by remember { mutableStateOf("") }
    var dataSyncId by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    fun confirm() {
        if (confirming) return
        val cookie = CookieManager.getInstance().getCookie("https://music.youtube.com").orEmpty()
        val hasAuthCookie = cookie.split(';').any {
            val name = it.trim().substringBefore('=')
            name == "SAPISID" || name == "__Secure-3PAPISID" || name == "__Secure-1PAPISID"
        }
        if (!hasAuthCookie) {
            error = "Не найдена активная сессия YouTube Music. Убедись, что вход завершён."
            return
        }
        confirming = true
        error = null
        scope.launch {
            runCatching { onAuthenticated(cookie, visitorData, dataSyncId) }
                .onFailure {
                    error = it.message ?: "Не удалось проверить аккаунт."
                    confirming = false
                }
        }
    }

    LaunchedEffect(ready) {
        if (ready && !confirming) confirm()
    }

    Dialog(
        onDismissRequest = { if (!confirming) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = onDismiss, enabled = !confirming) { Text("Отмена") }
                    Text("Вход в Google", style = MaterialTheme.typography.titleMedium)
                    if (confirming || ready) {
                        CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                    }
                }
                if (error != null) {
                    Text(
                        text = error.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
                AndroidView(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    factory = { webContext ->
                        CookieManager.getInstance().apply {
                            setAcceptCookie(true)
                        }
                        WebView(webContext).apply {
                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView, url: String?) {
                                    view.evaluateJavascript(
                                        "(function(){try{var y=window.yt&&window.yt.config_?window.yt.config_:{ };var c=window.ytcfg&&window.ytcfg.get?window.ytcfg.get.bind(window.ytcfg):function(){return null};var d=c('DATASYNC_ID')||y.DATASYNC_ID||'';var v=c('VISITOR_DATA')||y.VISITOR_DATA||'';var s=c('DELEGATED_SESSION_ID')||'';window.MusicHubBridge.onConfig(JSON.stringify({visitorData:v,dataSyncId:d,delegatedSessionId:s}));}catch(e){}})();",
                                        null
                                    )
                                    if (url?.startsWith("https://music.youtube.com") == true) {
                                        ready = false
                                    }
                                }
                            }
                            webChromeClient = WebChromeClient()
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.databaseEnabled = true
                            settings.javaScriptCanOpenWindowsAutomatically = true
                            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                            addJavascriptInterface(object {
                                @JavascriptInterface
                                fun onConfig(json: String?) {
                                    val data = runCatching { JSONObject(json.orEmpty()) }.getOrNull() ?: return
                                    post {
                                        visitorData = data.optString("visitorData")
                                        val rawSyncId = data.optString("delegatedSessionId")
                                            .ifBlank { data.optString("dataSyncId") }
                                        dataSyncId = rawSyncId.substringAfter("||", rawSyncId).ifBlank { rawSyncId.substringBefore("||") }
                                        ready = visitorData.isNotBlank() && webView?.url?.startsWith("https://music.youtube.com") == true
                                    }
                                }
                            }, "MusicHubBridge")
                            webView = this
                            loadUrl("https://accounts.google.com/ServiceLogin?continue=https%3A%2F%2Fmusic.youtube.com")
                        }
                    },
                    update = { webView = it },
                    onRelease = {
                        it.stopLoading()
                        it.removeJavascriptInterface("MusicHubBridge")
                        it.destroy()
                    }
                )
            }
        }
    }
}
