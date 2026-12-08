package com.example.ui.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.os.Message
import android.view.KeyEvent as AndroidKeyEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ClosedCaptionOff
import androidx.compose.material.icons.rounded.List
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.model.EpisodeItem
import com.example.data.model.MediaType
import com.example.player.CineSrcShield
import com.example.ui.theme.CinemaObsidian
import com.example.ui.theme.CinemaSurface
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.TextSecondary
import com.example.ui.tv.tvFocusHighlight
import kotlinx.coroutines.delay

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PlayerScreen(
    tmdbId: Int,
    mediaType: MediaType,
    title: String,
    initialSeason: Int,
    initialEpisode: Int,
    episodes: List<EpisodeItem>,
    isTv: Boolean = false,
    onEpisodeChanged: (Int, Int, String?) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val activity = context as? Activity

    var currentSeason by remember(tmdbId, initialSeason) { mutableIntStateOf(initialSeason.coerceAtLeast(1)) }
    var currentEpisode by remember(tmdbId, initialEpisode) { mutableIntStateOf(initialEpisode.coerceAtLeast(1)) }
    var captionsEnabled by remember { mutableStateOf(false) }
    var isLandscape by remember { mutableStateOf(true) }
    var controlsVisible by remember { mutableStateOf(true) }
    var showEpisodeDrawer by remember { mutableStateOf(false) }
    var isPageLoading by remember { mutableStateOf(true) }
    var clickGuardActive by remember { mutableStateOf(true) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val controlsFocusRequester = remember { FocusRequester() }

    val streamUrl = remember(tmdbId, mediaType, currentSeason, currentEpisode) {
        CineSrcShield.buildEmbedUrl(tmdbId, mediaType, currentSeason, currentEpisode)
    }

    val nextEpisode = remember(episodes, currentEpisode) {
        if (mediaType == MediaType.TV) {
            episodes.firstOrNull { it.episodeNumber == currentEpisode + 1 }
        } else null
    }

    fun toggleVideoPlayPause() {
        webViewRef?.evaluateJavascript(
            """
            (function() {
                var v = document.querySelector('video');
                if (v) { if (v.paused) v.play(); else v.pause(); }
            })();
            """.trimIndent(),
            null
        )
    }

    fun seekVideoBy(seconds: Int) {
        webViewRef?.evaluateJavascript(
            """
            (function() {
                var v = document.querySelector('video');
                if (v && !isNaN(v.currentTime)) { v.currentTime = Math.max(0, v.currentTime + ($seconds)); }
            })();
            """.trimIndent(),
            null
        )
    }

    // Back button closes episode drawer first, or exits player to Details screen
    BackHandler {
        if (showEpisodeDrawer) {
            showEpisodeDrawer = false
        } else {
            onClose()
        }
    }

    // Pause WebView playback during TV low-power / background ON_STOP per Android TV guidelines
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP, Lifecycle.Event.ON_PAUSE -> {
                    webViewRef?.evaluateJavascript(
                        "document.querySelectorAll('video').forEach(function(v){ try{v.pause();}catch(e){} });",
                        null
                    )
                    webViewRef?.onPause()
                }
                Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> {
                    webViewRef?.onResume()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Immersive full-screen mode & orientation management
    DisposableEffect(activity, isTv) {
        val window = activity?.window
        val controller = if (window != null) {
            WindowCompat.getInsetsController(window, view)
        } else null

        controller?.apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
        if (!isTv) {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }

        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            if (!isTv) {
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    LaunchedEffect(isLandscape, isTv) {
        if (!isTv) {
            activity?.requestedOrientation = if (isLandscape) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    // Auto-hide top playback bar after 4 seconds of inactivity
    LaunchedEffect(controlsVisible, showEpisodeDrawer) {
        if (controlsVisible && !showEpisodeDrawer) {
            delay(4000L)
            controlsVisible = false
        }
    }

    // Auto-release initial Click-Guard absorption window shortly after page finishes loading
    LaunchedEffect(streamUrl, isPageLoading) {
        if (!isPageLoading) {
            delay(2500L)
            clickGuardActive = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (keyEvent.nativeKeyEvent.keyCode) {
                    AndroidKeyEvent.KEYCODE_DPAD_UP,
                    AndroidKeyEvent.KEYCODE_MENU,
                    AndroidKeyEvent.KEYCODE_INFO -> {
                        controlsVisible = true
                        runCatching { controlsFocusRequester.requestFocus() }
                        false
                    }
                    AndroidKeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                    AndroidKeyEvent.KEYCODE_MEDIA_PLAY,
                    AndroidKeyEvent.KEYCODE_MEDIA_PAUSE,
                    AndroidKeyEvent.KEYCODE_SPACE -> {
                        toggleVideoPlayPause()
                        controlsVisible = true
                        true
                    }
                    AndroidKeyEvent.KEYCODE_MEDIA_NEXT -> {
                        if (nextEpisode != null) {
                            currentEpisode = nextEpisode.episodeNumber
                            onEpisodeChanged(currentSeason, nextEpisode.episodeNumber, nextEpisode.name)
                            controlsVisible = true
                            true
                        } else false
                    }
                    AndroidKeyEvent.KEYCODE_DPAD_LEFT -> {
                        if (!controlsVisible && !showEpisodeDrawer) {
                            seekVideoBy(-10)
                            controlsVisible = true
                            true
                        } else false
                    }
                    AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> {
                        if (!controlsVisible && !showEpisodeDrawer) {
                            seekVideoBy(10)
                            controlsVisible = true
                            true
                        } else false
                    }
                    AndroidKeyEvent.KEYCODE_DPAD_CENTER,
                    AndroidKeyEvent.KEYCODE_ENTER -> {
                        if (!controlsVisible && !showEpisodeDrawer) {
                            if (clickGuardActive) {
                                clickGuardActive = false
                            }
                            toggleVideoPlayPause()
                            controlsVisible = true
                            runCatching { controlsFocusRequester.requestFocus() }
                            true
                        } else false
                    }
                    else -> false
                }
            }
    ) {
        // Fullscreen WebView Player + Native Fullscreen CustomView Container
        val fullscreenContainer = remember { FrameLayout(context) }

        AndroidView(
            factory = { ctx ->
                val root = FrameLayout(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(android.graphics.Color.BLACK)
                }

                val webView = WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(android.graphics.Color.BLACK)
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        mediaPlaybackRequiresUserGesture = false
                        setSupportMultipleWindows(false)
                        javaScriptCanOpenWindowsAutomatically = false
                        loadWithOverviewMode = true
                        useWideViewPort = true
                        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    }

                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val req = request ?: return true
                            if (req.isForMainFrame) {
                                return !CineSrcShield.isAllowedMainFrame(req.url)
                            }
                            return CineSrcShield.isBlockedRequest(req.url)
                        }

                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): WebResourceResponse? {
                            val url = request?.url
                            if (CineSrcShield.isBlockedRequest(url)) {
                                return CineSrcShield.emptyBlockedResponse()
                            }
                            return super.shouldInterceptRequest(view, request)
                        }

                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            super.onPageStarted(view, url, favicon)
                            isPageLoading = true
                            clickGuardActive = true
                            view?.evaluateJavascript(CineSrcShield.INJECTED_SHIELD_JS, null)
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            isPageLoading = false
                            view?.evaluateJavascript(CineSrcShield.INJECTED_SHIELD_JS, null)
                        }
                    }

                    webChromeClient = object : WebChromeClient() {
                        private var customView: View? = null
                        private var customViewCallback: CustomViewCallback? = null

                        // Always block window.open / target="_blank" popup windows
                        override fun onCreateWindow(
                            view: WebView?,
                            isDialog: Boolean,
                            isUserGesture: Boolean,
                            resultMsg: Message?
                        ): Boolean = false

                        override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                            if (customView != null) {
                                callback?.onCustomViewHidden()
                                return
                            }
                            customView = view
                            customViewCallback = callback
                            fullscreenContainer.addView(
                                view,
                                ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            )
                            fullscreenContainer.visibility = View.VISIBLE
                        }

                        override fun onHideCustomView() {
                            customView?.let { fullscreenContainer.removeView(it) }
                            customView = null
                            fullscreenContainer.visibility = View.GONE
                            customViewCallback?.onCustomViewHidden()
                            customViewCallback = null
                        }
                    }
                }

                fullscreenContainer.visibility = View.GONE
                root.addView(webView)
                root.addView(
                    fullscreenContainer,
                    ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                )
                webViewRef = webView
                webView.loadUrl(streamUrl)
                root
            },
            update = { _ ->
                val wv = webViewRef
                if (wv != null && wv.tag != streamUrl) {
                    wv.tag = streamUrl
                    wv.loadUrl(streamUrl)
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        DisposableEffect(Unit) {
            onDispose {
                webViewRef?.apply {
                    stopLoading()
                    loadUrl("about:blank")
                    destroy()
                }
                webViewRef = null
            }
        }

        // Always-on invisible Click-Guard overlay absorbs suspicious initial overlay trap tap
        if (clickGuardActive && !isPageLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        clickGuardActive = false
                        controlsVisible = true
                    }
            )
        }

        // Slim top edge tap zone to reveal auto-hidden playback controls at any time
        if (!controlsVisible) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .align(Alignment.TopCenter)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        controlsVisible = true
                    }
            )
        }

        if (isPageLoading) {
            CircularProgressIndicator(
                color = CrimsonPrimary,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Auto-hiding top bar containing ONLY playback controls
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.85f),
                                Color.Black.copy(alpha = 0.45f),
                                Color.Transparent
                            )
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = if (isTv) 32.dp else 12.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(48.dp)
                            .focusRequester(controlsFocusRequester)
                            .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                            .testTag("player_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                            tint = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (mediaType == MediaType.TV) {
                            Text(
                                text = "Season $currentSeason • Episode $currentEpisode",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Playback-only actions
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (mediaType == MediaType.TV && episodes.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                showEpisodeDrawer = !showEpisodeDrawer
                                controlsVisible = true
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                                .testTag("player_episodes_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.List,
                                contentDescription = stringResource(id = R.string.action_episodes),
                                tint = Color.White
                            )
                        }
                    }

                    if (nextEpisode != null) {
                        TextButton(
                            onClick = {
                                currentEpisode = nextEpisode.episodeNumber
                                onEpisodeChanged(currentSeason, nextEpisode.episodeNumber, nextEpisode.name)
                                controlsVisible = true
                            },
                            modifier = Modifier
                                .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                                .testTag("player_next_episode_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(id = R.string.action_next_episode),
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            captionsEnabled = !captionsEnabled
                            webViewRef?.evaluateJavascript(
                                CineSrcShield.buildCaptionsToggleJs(captionsEnabled),
                                null
                            )
                            controlsVisible = true
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                            .testTag("player_captions_button")
                    ) {
                        Icon(
                            imageVector = if (captionsEnabled) Icons.Rounded.ClosedCaption else Icons.Rounded.ClosedCaptionOff,
                            contentDescription = stringResource(id = R.string.action_captions),
                            tint = if (captionsEnabled) CrimsonPrimary else Color.White
                        )
                    }

                    IconButton(
                        onClick = {
                            clickGuardActive = true
                            webViewRef?.reload()
                            controlsVisible = true
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                            .testTag("player_reload_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(id = R.string.action_reload),
                            tint = Color.White
                        )
                    }

                    if (!isTv) {
                        IconButton(
                            onClick = {
                                isLandscape = !isLandscape
                                controlsVisible = true
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                                .testTag("player_fullscreen_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ScreenRotation,
                                contentDescription = stringResource(id = R.string.action_fullscreen),
                                tint = Color.White
                            )
                        }
                    }

                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(48.dp)
                            .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                            .testTag("player_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(id = R.string.action_close),
                            tint = Color.White
                        )
                    }
                }
            }
        }

        // Inline TV Episode Selector Drawer
        AnimatedVisibility(
            visible = showEpisodeDrawer && episodes.isNotEmpty(),
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            Surface(
                color = CinemaObsidian.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, OutlineSubtle),
                shape = RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp),
                modifier = Modifier
                    .width(340.dp)
                    .fillMaxHeight()
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = "Season $currentSeason Episodes",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = { showEpisodeDrawer = false },
                            modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(8.dp))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close episodes",
                                tint = Color.White
                            )
                        }
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(episodes, key = { it.episodeNumber }) { ep ->
                            val selected = ep.episodeNumber == currentEpisode
                            Surface(
                                color = if (selected) CrimsonPrimary.copy(alpha = 0.22f) else CinemaSurface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) CrimsonPrimary else OutlineSubtle
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .tvFocusHighlight(shape = RoundedCornerShape(10.dp), focusedScale = 1.02f)
                                    .clickable {
                                        currentEpisode = ep.episodeNumber
                                        showEpisodeDrawer = false
                                        onEpisodeChanged(currentSeason, ep.episodeNumber, ep.name)
                                    }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "${ep.episodeNumber}. ${ep.name}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (ep.overview.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = ep.overview,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
