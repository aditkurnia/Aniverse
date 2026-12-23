package id.aniverse.app

import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.addCallback
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import id.aniverse.app.data.OfficialData
import id.aniverse.app.ui.AniVerseApp
import id.aniverse.app.ui.theme.AniVerseTheme

interface FullscreenHost {
    fun show(view: View, callback: WebChromeClient.CustomViewCallback)
    fun hide()
}

class MainActivity : ComponentActivity(), FullscreenHost {
    private lateinit var overlay: FrameLayout
    private var insetsController: WindowInsetsControllerCompat? = null
    private var customView: View? = null
    private var customCallback: WebChromeClient.CustomViewCallback? = null
    private val fullscreenActive = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        OfficialData.init(applicationContext)
        if ((applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
            WebView.setWebContentsDebuggingEnabled(true)
        }

        SingletonImageLoader.setSafe { context ->
            ImageLoader.Builder(context)
                .components { add(OkHttpNetworkFetcherFactory()) }
                .crossfade(true)
                .build()
        }

        val bg = Color.parseColor("#07070B")
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        insetsController = WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        val root = FrameLayout(this)
        root.setBackgroundColor(bg)

        val composeView = ComposeView(this).apply {
            setContent {
                AniVerseTheme {
                    AniVerseApp(
                        fullscreenHost = this@MainActivity,
                        fullscreenActive = fullscreenActive,
                    )
                }
            }
        }
        root.addView(
            composeView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )

        overlay = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            visibility = View.GONE
        }
        root.addView(
            overlay,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )

        setContentView(root)

        onBackPressedDispatcher.addCallback(this) {
            if (customView != null) {
                hide()
            } else {
                isEnabled = false
                onBackPressedDispatcher.onBackPressed()
                isEnabled = true
            }
        }
    }

    override fun show(view: View, callback: WebChromeClient.CustomViewCallback) {
        if (customView != null) {
            callback.onCustomViewHidden()
            return
        }
        customView = view
        customCallback = callback
        (view.parent as? ViewGroup)?.removeView(view)
        overlay.removeAllViews()
        overlay.addView(
            view,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )
        overlay.visibility = View.VISIBLE
        overlay.bringToFront()
        insetsController?.hide(WindowInsetsCompat.Type.systemBars())
        // Media player fullscreen selalu dikunci vertikal.
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        fullscreenActive.value = true
    }

    override fun hide() {
        val view = customView ?: return
        (view.parent as? ViewGroup)?.removeView(view)
        customView = null
        overlay.visibility = View.GONE
        overlay.removeAllViews()
        insetsController?.show(WindowInsetsCompat.Type.systemBars())
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        fullscreenActive.value = false
        customCallback?.onCustomViewHidden()
        customCallback = null
    }

    override fun onDestroy() {
        if (customView != null) {
            overlay.removeAllViews()
            customView = null
        }
        super.onDestroy()
    }
}
