package com.example

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.AxuUsdScalperTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private const val LIVE_WEB_APP_URL = "https://hommiebrian23-ctrl.github.io/AXUUSD-SCALPER/?app=1"
private const val LOCAL_ASSET_APP_URL = "file:///android_asset/index.html?app=1"

class MainActivity : ComponentActivity() {

    private val _pendingOAuthQuery = MutableStateFlow<String?>(null)
    private val pendingOAuthQuery = _pendingOAuthQuery.asStateFlow()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or Firebase calls
        configureAppCheck(this, intent)

        // STEP 2: Capture any incoming Deriv OAuth deep-link callback tokens and strip them from intent
        consumeOAuthCallbackIntent(intent)

        // STEP 3: Enable edge-to-edge layout with dark ocean system bars
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.parseColor("#070B14")),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.parseColor("#070B14"))
        )

        setContent {
            AxuUsdScalperTheme(darkTheme = true) {
                val oauthQuery by pendingOAuthQuery.collectAsStateWithLifecycle()
                UnifiedAxuUsdWebViewScreen(
                    oauthCallbackQuery = oauthQuery,
                    onConsumeOAuthQuery = { _pendingOAuthQuery.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeOAuthCallbackIntent(intent)
    }

    private fun consumeOAuthCallbackIntent(incomingIntent: Intent?) {
        val data: Uri = incomingIntent?.data ?: return
        if (data.getQueryParameter("token1") != null || data.getQueryParameter("acct1") != null) {
            _pendingOAuthQuery.value = data.encodedQuery
            val cleanedIntent = Intent(incomingIntent).apply { setData(null) }
            setIntent(cleanedIntent)
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun UnifiedAxuUsdWebViewScreen(
    oauthCallbackQuery: String?,
    onConsumeOAuthQuery: () -> Unit
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var canGoBack by remember { mutableStateOf(false) }
    var isInitialLoading by remember { mutableStateOf(true) }
    var hasFallenBackToLocal by remember { mutableStateOf(false) }
    var filePathCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }

    // Zero-permission Android Photo Picker for AI Scan chart screenshot uploads
    val chartPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val callback = filePathCallback
        filePathCallback = null
        callback?.onReceiveValue(if (uri != null) arrayOf(uri) else null)
    }

    BackHandler(enabled = canGoBack) {
        webViewRef?.goBack()
    }

    // Forward deep-link Deriv OAuth callback tokens directly into the WebView if received
    LaunchedEffect(oauthCallbackQuery, webViewRef) {
        val query = oauthCallbackQuery ?: return@LaunchedEffect
        val wv = webViewRef ?: return@LaunchedEffect
        val baseUrl = if (hasFallenBackToLocal) LOCAL_ASSET_APP_URL else LIVE_WEB_APP_URL
        wv.loadUrl("$baseUrl&$query")
        onConsumeOAuthQuery()
    }

    DisposableEffect(Unit) {
        onDispose {
            filePathCallback?.onReceiveValue(null)
            filePathCallback = null
            webViewRef?.apply {
                stopLoading()
                destroy()
            }
            webViewRef = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF070B14))
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("axuusd_unified_webview_container")
    ) {
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .testTag("axuusd_webview"),
            factory = { ctx ->
                WebView(ctx).apply {
                    setBackgroundColor(AndroidColor.parseColor("#070B14"))

                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.databaseEnabled = true
                    settings.cacheMode = WebSettings.LOAD_NO_CACHE
                    settings.allowFileAccess = true
                    settings.allowContentAccess = true
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    settings.setSupportZoom(false)
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = true

                    webChromeClient = object : WebChromeClient() {
                        override fun onShowFileChooser(
                            webView: WebView?,
                            callback: ValueCallback<Array<Uri>>?,
                            fileChooserParams: FileChooserParams?
                        ): Boolean {
                            filePathCallback?.onReceiveValue(null)
                            filePathCallback = callback
                            return try {
                                chartPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                                true
                            } catch (_: Exception) {
                                filePathCallback?.onReceiveValue(null)
                                filePathCallback = null
                                false
                            }
                        }
                    }

                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            canGoBack = view?.canGoBack() == true
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            canGoBack = view?.canGoBack() == true
                            isInitialLoading = false
                        }

                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val targetUri = request?.url ?: return false
                            val scheme = targetUri.scheme?.lowercase().orEmpty()
                            val host = targetUri.host?.lowercase().orEmpty()

                            // Handle custom OAuth deep-link redirects seamlessly inside WebView
                            if (scheme == "axuusdscalper") {
                                val query = targetUri.encodedQuery
                                if (!query.isNullOrBlank()) {
                                    val base = if (hasFallenBackToLocal) LOCAL_ASSET_APP_URL else LIVE_WEB_APP_URL
                                    view?.loadUrl("$base&$query")
                                }
                                return true
                            }

                            // Keep app pages and official Deriv OAuth / login flows inside WebView
                            if (
                                scheme == "file" ||
                                scheme == "about" ||
                                host == "hommiebrian23-ctrl.github.io" ||
                                host == "deriv.com" ||
                                host.endsWith(".deriv.com")
                            ) {
                                return false
                            }

                            // Open unrelated external links in the system browser
                            return try {
                                ctx.startActivity(Intent(Intent.ACTION_VIEW, targetUri))
                                true
                            } catch (_: Exception) {
                                false
                            }
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?
                        ) {
                            if (request?.isForMainFrame == true && !hasFallenBackToLocal) {
                                hasFallenBackToLocal = true
                                view?.loadUrl(LOCAL_ASSET_APP_URL)
                            }
                        }

                        override fun onReceivedHttpError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            errorResponse: WebResourceResponse?
                        ) {
                            val code = errorResponse?.statusCode ?: 0
                            if (request?.isForMainFrame == true && code >= 400 && !hasFallenBackToLocal) {
                                hasFallenBackToLocal = true
                                view?.loadUrl(LOCAL_ASSET_APP_URL)
                            }
                        }
                    }

                    clearCache(true)
                    val initialQuery = oauthCallbackQuery
                    val startUrl = if (!initialQuery.isNullOrBlank()) {
                        "$LIVE_WEB_APP_URL&$initialQuery"
                    } else {
                        LIVE_WEB_APP_URL
                    }
                    loadUrl(startUrl)
                    webViewRef = this
                }
            }
        )

        // Sleek Dark Ocean Splash Overlay while WebView initializes
        AnimatedVisibility(
            visible = isInitialLoading,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF070B14)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        Color(0xFFF09433),
                                        Color(0xFFDC2743),
                                        Color(0xFFBC1888)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = stringResource(R.string.brand_title),
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "${stringResource(R.string.brand_title)} ${stringResource(R.string.brand_pro_badge)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFF1F5F9),
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    CircularProgressIndicator(
                        modifier = Modifier.size(26.dp),
                        strokeWidth = 2.5.dp,
                        color = Color(0xFFFF2E93)
                    )
                }
            }
        }
    }
}
