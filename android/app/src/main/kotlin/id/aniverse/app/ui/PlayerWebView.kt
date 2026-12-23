package id.aniverse.app.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.util.Log
import android.view.View
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.RotateLeft
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import id.aniverse.app.FullscreenHost
import id.aniverse.app.data.AppStorage
import id.aniverse.app.data.HistoryItem
import id.aniverse.app.data.formatClock
import id.aniverse.app.ui.theme.AmberBg
import id.aniverse.app.ui.theme.AmberBorder
import id.aniverse.app.ui.theme.AmberText
import id.aniverse.app.ui.theme.BorderColor
import id.aniverse.app.ui.theme.Rose
import id.aniverse.app.ui.theme.TextDim
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.delay
import kotlin.math.floor
import kotlin.math.max

/**
 * Perbaikan untuk halaman pemutar pihak ketiga (mis. video.g milik Blogger):
 * WebView ini menghitung `100vh` sebagai 0 px, sehingga kontainer pemutar
 * tingginya 0 dan hanya tampak hitam. Posisi `fixed`/`inset:0` tetap benar,
 * jadi kita paksa rantai kontainer memakai tinggi penuh viewport.
 */
private val PLAYER_PAGE_FIX_JS = """
(function(){
  try {
    var head = document.head || document.documentElement;
    if (!head) return;
    var meta = document.querySelector('meta[name="viewport"]');
    if (!meta) {
      meta = document.createElement('meta');
      meta.setAttribute('name', 'viewport');
      head.appendChild(meta);
    }
    meta.setAttribute('content', 'width=device-width, initial-scale=1, maximum-scale=1');
    if (!document.getElementById('aniverse-player-fix')) {
      var s = document.createElement('style');
      s.id = 'aniverse-player-fix';
      s.textContent = 'html{position:fixed!important;inset:0!important;width:100%!important;height:100%!important;margin:0!important;overflow:hidden!important}'
        + 'body{position:fixed!important;inset:0!important;width:100%!important;height:100%!important;margin:0!important;overflow:hidden!important}'
        + '.SSPGKf{position:absolute!important;top:0!important;left:0!important;right:0!important;bottom:0!important;width:100%!important;height:100%!important;min-height:0!important;overflow:hidden!important}'
        + '.T4LgNb,.kFwPee,.ZHnjvd,.eB2ejb,.iLXc1d,.fWUOAc,.ppVepb,.zPl7rf{height:100%!important;min-height:0!important;width:100%!important;position:relative!important}'
        + '.fWUOAc,.ppVepb{position:absolute!important;top:0!important;left:0!important}';
      head.appendChild(s);
    }
  } catch (e) {}
})();
""".trimIndent()

@SuppressLint("SetJavaScriptEnabled")
private fun buildPlayerWebView(
    context: Context,
    host: FullscreenHost,
    onFinished: () -> Unit,
    onError: () -> Unit,
    onProgress: (Int) -> Unit = {},
    pageFix: Boolean = false,
): WebView {
    val webView = WebView(context)
    webView.setBackgroundColor(Color.BLACK)

    val settings = webView.settings
    settings.javaScriptEnabled = true
    settings.domStorageEnabled = true
    settings.databaseEnabled = true
    settings.mediaPlaybackRequiresUserGesture = false
    settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
    settings.loadWithOverviewMode = true
    settings.useWideViewPort = true
    settings.javaScriptCanOpenWindowsAutomatically = false
    settings.setSupportMultipleWindows(false)

    CookieManager.getInstance().setAcceptCookie(true)
    CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)

    webView.webChromeClient = object : WebChromeClient() {
        override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
            if (view != null && callback != null) {
                host.show(view, callback)
            } else {
                callback?.onCustomViewHidden()
            }
        }

        override fun onHideCustomView() {
            host.hide()
        }

        override fun onProgressChanged(view: WebView?, newProgress: Int) {
            onProgress(newProgress)
        }
    }

    webView.webViewClient = object : WebViewClient() {
        override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
            Log.i("AniVersePlayer", "onPageStarted: $url")
        }

        override fun onPageCommitVisible(view: WebView?, url: String?) {
            Log.i("AniVersePlayer", "onPageCommitVisible: $url")
            if (pageFix) view?.evaluateJavascript(PLAYER_PAGE_FIX_JS, null)
            onFinished()
        }

        override fun onPageFinished(view: WebView?, url: String?) {
            Log.i("AniVersePlayer", "onPageFinished: $url")
            if (pageFix) view?.evaluateJavascript(PLAYER_PAGE_FIX_JS, null)
            onFinished()
        }

        override fun onReceivedError(
            view: WebView?,
            request: WebResourceRequest?,
            error: WebResourceError?,
        ) {
            Log.e("AniVersePlayer", "onReceivedError main=${request?.isForMainFrame} code=${error?.errorCode} ${error?.description} url=${request?.url}")
            if (request?.isForMainFrame == true) onError()
        }

        override fun onReceivedHttpError(
            view: WebView?,
            request: WebResourceRequest?,
            errorResponse: android.webkit.WebResourceResponse?,
        ) {
            Log.e("AniVersePlayer", "onReceivedHttpError main=${request?.isForMainFrame} status=${errorResponse?.statusCode} url=${request?.url}")
            if (request?.isForMainFrame == true && (errorResponse?.statusCode ?: 0) >= 400) onError()
        }

        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
            val uri = request?.url ?: return false
            Log.i("AniVersePlayer", "shouldOverrideUrlLoading: $uri main=${request.isForMainFrame}")
            val scheme = uri.scheme?.lowercase()
            if (scheme == "http" || scheme == "https") return false
            context.openUrl(uri.toString())
            return true
        }
    }
    return webView
}

@Composable
fun IframePlayer(
    url: String,
    reloadKey: Int,
    fullscreenHost: FullscreenHost,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val loadingState = remember { mutableStateOf(true) }
    val errorState = remember { mutableStateOf(false) }
    val stalledState = remember { mutableStateOf(false) }

    val webView = remember {
        buildPlayerWebView(
            context = context.applicationContext,
            host = fullscreenHost,
            onFinished = {
                loadingState.value = false
            },
            onError = {
                loadingState.value = false
                errorState.value = true
            },
            onProgress = { progress ->
                if (progress >= 90) loadingState.value = false
            },
            pageFix = true,
        )
    }

    LaunchedEffect(url, reloadKey) {
        loadingState.value = true
        errorState.value = false
        stalledState.value = false
        Log.i("AniVersePlayer", "loadUrl: $url")
        webView.loadUrl(url)
        delay(12_000)
        if (loadingState.value) {
            loadingState.value = false
            stalledState.value = true
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                webView.loadUrl("about:blank")
                webView.destroy()
            } catch (_: Exception) {
                // Abaikan.
            }
        }
    }

    Box(
        modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(16.dp))
            .background(ComposeColor.Black)
            .border(1.dp, BorderColor, RoundedCornerShape(16.dp)),
    ) {
        AndroidView(factory = { webView }, modifier = Modifier.fillMaxSize())

        if (loadingState.value) {
            Box(
                Modifier.matchParentSize().background(ComposeColor(0x99000000)),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = Rose, strokeWidth = 2.dp, modifier = Modifier.size(26.dp))
                    Text("Memuat player...", color = TextDim, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
                }
            }
        }

        if (errorState.value) {
            Box(
                Modifier.matchParentSize().background(ComposeColor.Black),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Player gagal dimuat.", color = TextDim, fontSize = 13.sp)
                    ActionButton(
                        text = "Muat ulang",
                        onClick = {
                            errorState.value = false
                            loadingState.value = true
                            webView.reload()
                        },
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
            }
        }

        if (stalledState.value && !errorState.value) {
            Box(Modifier.fillMaxSize().padding(10.dp), contentAlignment = Alignment.BottomEnd) {
                ActionButton(
                    text = "Buka di browser",
                    icon = Icons.Default.OpenInNew,
                    onClick = { context.openUrl(url) },
                )
            }
        }
    }
}

private class YouTubeBridge(private val onProgressCallback: (Double) -> Unit) {
    @JavascriptInterface
    fun onProgress(seconds: Double) {
        onProgressCallback(seconds)
    }

    @JavascriptInterface
    fun onReady() {
        // Player siap.
    }
}

@Composable
fun YouTubeEmbed(
    videoId: String,
    title: String,
    playlistId: String,
    playlistTitle: String,
    image: String?,
    storage: AppStorage,
    fullscreenHost: FullscreenHost,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val slug = "yt:$videoId"
    val href = "official?playlists=$playlistId&video=$videoId"

    val existingResume = remember(videoId) {
        storage.getHistoryEntry(slug)?.progressSeconds?.let { max(0.0, it) } ?: 0.0
    }
    var resumeSeconds by remember(videoId) { mutableStateOf(existingResume) }
    val lastSeconds = remember(videoId) { AtomicReference(0.0) }
    val loadingState = remember(videoId) { mutableStateOf(true) }
    val errorState = remember(videoId) { mutableStateOf(false) }

    fun persist(seconds: Double) {
        val total = max(0.0, floor(seconds))
        storage.updateHistoryProgress(slug, total)
    }

    LaunchedEffect(videoId, title, playlistTitle, image) {
        val resume = existingResume
        storage.openHistory(
            HistoryItem(
                slug = slug,
                title = title,
                seriesTitle = playlistTitle,
                image = image,
                watchedAt = System.currentTimeMillis(),
                progressSeconds = resume,
                href = href,
            ),
        )
    }

    val webView = remember(videoId) {
        val startSec = if (existingResume >= 30.0) floor(existingResume).toInt() else 0
        val html = buildYouTubeHtml(videoId, startSec)
        val bridge = YouTubeBridge { seconds ->
            lastSeconds.set(seconds)
            if (seconds <= 0.0) {
                storage.updateHistoryProgress(slug, 0.0)
            }
        }
        buildPlayerWebView(
            context = context.applicationContext,
            host = fullscreenHost,
            onFinished = { loadingState.value = false },
            onError = {
                loadingState.value = false
                errorState.value = true
            },
            onProgress = { progress ->
                if (progress >= 90) loadingState.value = false
            },
        ).apply {
            addJavascriptInterface(bridge, "AndroidBridge")
            // Origin netral (bukan youtube.com): embed YouTube menolak
            // (error 152-4) bila halaman induk ber-origin youtube.com.
            loadDataWithBaseURL("https://aniverse.vercel.app", html, "text/html", "utf-8", null)
        }
    }

    LaunchedEffect(videoId) {
        while (true) {
            delay(4000)
            val seconds = lastSeconds.get()
            if (seconds > 0.0) persist(seconds)
        }
    }

    DisposableEffect(videoId) {
        onDispose {
            val seconds = lastSeconds.get()
            if (seconds > 0.0) persist(seconds)
            try {
                webView.loadUrl("about:blank")
                webView.destroy()
            } catch (_: Exception) {
                // Abaikan.
            }
        }
    }

    fun restart() {
        storage.updateHistoryProgress(slug, 0.0)
        lastSeconds.set(0.0)
        resumeSeconds = 0.0
        try {
            webView.evaluateJavascript(
                "if(window.player && player.seekTo){player.seekTo(0,true);}",
                null,
            )
        } catch (_: Exception) {
            // Abaikan.
        }
    }

    Column(modifier) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(16.dp))
                .background(ComposeColor.Black)
                .border(1.dp, BorderColor, RoundedCornerShape(16.dp)),
        ) {
            AndroidView(factory = { webView }, modifier = Modifier.fillMaxSize())

            if (loadingState.value && !errorState.value) {
                Box(
                    Modifier.matchParentSize().background(ComposeColor(0x99000000)),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = Rose, strokeWidth = 2.dp, modifier = Modifier.size(26.dp))
                        Text("Memuat player YouTube...", color = TextDim, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
                    }
                }
            }

            if (errorState.value) {
                Box(
                    Modifier.matchParentSize().background(ComposeColor.Black),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Player YouTube gagal dimuat.", color = TextDim, fontSize = 13.sp)
                        ActionButton(
                            text = "Buka di YouTube",
                            onClick = { context.openUrl("https://www.youtube.com/watch?v=$videoId") },
                            modifier = Modifier.padding(top = 10.dp),
                        )
                    }
                }
            }
        }

        if (resumeSeconds >= 30.0) {
            Row(
                Modifier
                    .padding(top = 10.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(AmberBg)
                    .border(1.dp, AmberBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    "Melanjutkan dari ${formatClock(resumeSeconds)}",
                    color = AmberText,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.size(8.dp))
                Row(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, AmberBorder, RoundedCornerShape(8.dp))
                        .clickable { restart() }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.RotateLeft, null, tint = AmberText, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Mulai dari awal", color = AmberText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}


private fun buildYouTubeHtml(videoId: String, startSec: Int): String = """
<!DOCTYPE html>
<html>
<head>
<meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1">
<style>
html,body{position:fixed;inset:0;width:100%;height:100%;margin:0;padding:0;background:#000;overflow:hidden}
#player{position:fixed;inset:0;width:100%;height:100%}
</style>
</head>
<body>
<div id="player"></div>
<script src="https://www.youtube.com/iframe_api"></script>
<script>
var player;
function onYouTubeIframeAPIReady(){
  player = new YT.Player('player', {
    videoId: '$videoId',
    playerVars: {'autoplay':0,'rel':0,'modestbranding':1,'playsinline':1,'fs':1,'start':$startSec},
    events: {
      'onReady': function(e){
        if($startSec >= 30){ try{ e.target.seekTo($startSec, true); }catch(err){} }
        if(window.AndroidBridge){ AndroidBridge.onReady(); }
      },
      'onStateChange': function(e){
        if(e.data === 0){
          if(window.AndroidBridge){ AndroidBridge.onProgress(0); }
        } else if(e.data === 2){
          try{
            var t = e.target.getCurrentTime();
            if(t > 0 && window.AndroidBridge){ AndroidBridge.onProgress(t); }
          }catch(err){}
        }
      }
    }
  });
}
setInterval(function(){
  try{
    if(player && player.getCurrentTime){
      var t = player.getCurrentTime();
      if(t > 0 && window.AndroidBridge){ AndroidBridge.onProgress(t); }
    }
  }catch(err){}
}, 1000);
</script>
</body>
</html>
""".trimIndent()
