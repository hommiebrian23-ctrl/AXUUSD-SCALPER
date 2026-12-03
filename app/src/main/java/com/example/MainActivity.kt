package com.example

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AccountRiskSettings
import com.example.data.TradingFirestoreRepository
import com.example.data.VerificationRun
import com.example.ui.auth.GoogleAuthScreen
import com.example.ui.auth.signOutGoogleAccount
import com.example.ui.theme.AxuUsdScalperTheme
import com.example.viewmodel.FirestoreUiState
import com.example.viewmodel.TradingAccountViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import org.json.JSONArray
import org.json.JSONObject

private const val LIVE_WEB_APP_URL = "https://hommiebrian23-ctrl.github.io/AXUUSD-SCALPER/?app=1"
private const val LOCAL_ASSET_APP_URL = "file:///android_asset/index.html?app=1"

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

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
                AppNavigation(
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

@Composable
private fun AppNavigation(
    oauthCallbackQuery: String?,
    onConsumeOAuthQuery: () -> Unit,
    auth: FirebaseAuth = Firebase.auth,
) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser
    if (user == null) {
        GoogleAuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedScalperHost(
                currentUser = user,
                oauthCallbackQuery = oauthCallbackQuery,
                onConsumeOAuthQuery = onConsumeOAuthQuery,
            )
        }
    }
}

@Composable
private fun AuthenticatedScalperHost(
    currentUser: FirebaseUser,
    oauthCallbackQuery: String?,
    onConsumeOAuthQuery: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val tradingViewModel: TradingAccountViewModel = viewModel(
        key = currentUser.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                TradingAccountViewModel(
                    repository = TradingFirestoreRepository(db),
                    currentUserId = currentUser.uid,
                )
            }
        }
    )

    val profileState by tradingViewModel.userProfileState.collectAsStateWithLifecycle()
    val mt5AccountsState by tradingViewModel.mt5AccountsState.collectAsStateWithLifecycle()
    val riskSettingsState by tradingViewModel.riskSettingsState.collectAsStateWithLifecycle()
    val testRunsState by tradingViewModel.testRunsState.collectAsStateWithLifecycle()

    LaunchedEffect(currentUser.uid) {
        tradingViewModel.ensureProfile(currentUser.displayName, currentUser.email)
    }

    val firestoreSyncPayload = remember(profileState, mt5AccountsState, riskSettingsState, testRunsState) {
        val root = JSONObject()
        root.put(
            "user",
            JSONObject().apply {
                put("uid", currentUser.uid)
                put("displayName", currentUser.displayName ?: "")
                put("email", currentUser.email ?: "")
            }
        )
        val profile = (profileState as? FirestoreUiState.Success)?.data
        if (profile != null) {
            root.put("profile", profile.toJson())
        }
        val accounts = (mt5AccountsState as? FirestoreUiState.Success)?.data.orEmpty()
        root.put("mt5Accounts", JSONArray().apply { accounts.forEach { put(it.toJson()) } })

        val risks = (riskSettingsState as? FirestoreUiState.Success)?.data.orEmpty()
        root.put("riskSettings", JSONArray().apply { risks.forEach { put(it.toJson()) } })

        val runs = (testRunsState as? FirestoreUiState.Success)?.data.orEmpty()
        root.put("testRuns", JSONArray().apply { runs.take(5).forEach { put(it.toJson()) } })
        root.toString()
    }

    UnifiedAxuUsdWebViewScreen(
        currentUser = currentUser,
        firestoreSyncPayload = firestoreSyncPayload,
        oauthCallbackQuery = oauthCallbackQuery,
        onConsumeOAuthQuery = onConsumeOAuthQuery,
        onUpdatePreferences = { provider, activeMt5Id, backendUrl ->
            tradingViewModel.updatePreferences(provider, activeMt5Id, backendUrl)
        },
        onSaveRiskSettings = { settings ->
            tradingViewModel.saveRiskSettings(settings)
        },
        onRecordVerificationRun = { run ->
            tradingViewModel.recordVerificationRun(run)
        },
        onDeleteMt5Account = { accountId ->
            tradingViewModel.deleteMt5Account(accountId)
        },
        onSignOutGoogle = {
            signOutGoogleAccount(credentialManager = credentialManager, scope = scope)
        },
    )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun UnifiedAxuUsdWebViewScreen(
    currentUser: FirebaseUser,
    firestoreSyncPayload: String,
    oauthCallbackQuery: String?,
    onConsumeOAuthQuery: () -> Unit,
    onUpdatePreferences: (String?, String?, String?) -> Unit,
    onSaveRiskSettings: (AccountRiskSettings) -> Unit,
    onRecordVerificationRun: (VerificationRun) -> Unit,
    onDeleteMt5Account: (String) -> Unit,
    onSignOutGoogle: () -> Unit,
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

    // Push live Firestore state into the WebView whenever profile, MT5 metadata, risk limits, or test runs change
    LaunchedEffect(firestoreSyncPayload, webViewRef, isInitialLoading) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (!isInitialLoading) {
            val quoted = JSONObject.quote(firestoreSyncPayload)
            wv.evaluateJavascript(
                "window.__onAndroidFirestoreSync && window.__onAndroidFirestoreSync(JSON.parse($quoted));",
                null
            )
        }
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

                    val currentWebView = this
                    CookieManager.getInstance().apply {
                        setAcceptCookie(true)
                        setAcceptThirdPartyCookies(currentWebView, true)
                    }

                    // Secure JS bridge for authenticated Firebase session, ID token refresh, and Firestore sync
                    addJavascriptInterface(
                        object {
                            private fun isTrustedOrigin(): Boolean {
                                val currentUrl = currentWebView.url.orEmpty()
                                return currentUrl.startsWith("https://hommiebrian23-ctrl.github.io/") ||
                                    currentUrl.startsWith("file:///android_asset/")
                            }

                            @JavascriptInterface
                            fun getUserSessionJson(): String {
                                if (!isTrustedOrigin()) return "{}"
                                return JSONObject().apply {
                                    put("uid", currentUser.uid)
                                    put("displayName", currentUser.displayName ?: "")
                                    put("email", currentUser.email ?: "")
                                }.toString()
                            }

                            @JavascriptInterface
                            fun requestFirebaseIdToken(requestId: String) {
                                currentWebView.post {
                                    if (!isTrustedOrigin()) return@post
                                    currentUser.getIdToken(false)
                                        .addOnSuccessListener { result ->
                                            val payload = JSONObject().apply {
                                                put("requestId", requestId)
                                                put("ok", true)
                                                put("token", result.token ?: "")
                                            }.toString()
                                            val quoted = JSONObject.quote(payload)
                                            currentWebView.evaluateJavascript(
                                                "window.__onAndroidIdToken && window.__onAndroidIdToken(JSON.parse($quoted));",
                                                null
                                            )
                                        }
                                        .addOnFailureListener { err ->
                                            val payload = JSONObject().apply {
                                                put("requestId", requestId)
                                                put("ok", false)
                                                put("error", err.localizedMessage ?: "Token refresh failed")
                                            }.toString()
                                            val quoted = JSONObject.quote(payload)
                                            currentWebView.evaluateJavascript(
                                                "window.__onAndroidIdToken && window.__onAndroidIdToken(JSON.parse($quoted));",
                                                null
                                            )
                                        }
                                }
                            }

                            @JavascriptInterface
                            fun updatePreferences(jsonStr: String) {
                                currentWebView.post {
                                    if (!isTrustedOrigin()) return@post
                                    runCatching {
                                        val obj = JSONObject(jsonStr)
                                        onUpdatePreferences(
                                            obj.optString("activeProvider").takeIf { it.isNotBlank() },
                                            obj.optString("activeMt5AccountId").takeIf { it.isNotBlank() },
                                            obj.optString("mt5BackendUrl").takeIf { it.isNotBlank() },
                                        )
                                    }
                                }
                            }

                            @JavascriptInterface
                            fun saveRiskSettings(jsonStr: String) {
                                currentWebView.post {
                                    if (!isTrustedOrigin()) return@post
                                    runCatching {
                                        val obj = JSONObject(jsonStr)
                                        onSaveRiskSettings(
                                            AccountRiskSettings(
                                                userId = currentUser.uid,
                                                provider = obj.optString("provider", "TICKERALL"),
                                                accountKey = obj.optString("accountKey", "default"),
                                                maxDailyLoss = obj.optDouble("maxDailyLoss", 50.0),
                                                dailyProfitTarget = obj.optDouble("dailyProfitTarget", 150.0),
                                                riskPercent = obj.optDouble("riskPercent", 1.0),
                                                maxOpenPositions = obj.optLong("maxOpenPositions", 3L),
                                                defaultLotSize = obj.optDouble("defaultLotSize", 0.01),
                                                stopLossPoints = obj.optDouble("stopLossPoints", 250.0),
                                                takeProfitPoints = obj.optDouble("takeProfitPoints", 500.0),
                                                trailingStopPoints = obj.optDouble("trailingStopPoints", 0.0),
                                                emergencyStopActive = obj.optBoolean("emergencyStopActive", false),
                                            )
                                        )
                                    }
                                }
                            }

                            @JavascriptInterface
                            fun recordVerificationRun(jsonStr: String) {
                                currentWebView.post {
                                    if (!isTrustedOrigin()) return@post
                                    runCatching {
                                        val obj = JSONObject(jsonStr)
                                        onRecordVerificationRun(
                                            VerificationRun(
                                                userId = currentUser.uid,
                                                accountKey = obj.optString("accountKey", "default"),
                                                derivLoginPassed = obj.optBoolean("derivLoginPassed", false),
                                                derivTradePassed = obj.optBoolean("derivTradePassed", false),
                                                mt5DemoConnectPassed = obj.optBoolean("mt5DemoConnectPassed", false),
                                                mt5AccountInfoPassed = obj.optBoolean("mt5AccountInfoPassed", false),
                                                mt5PricePassed = obj.optBoolean("mt5PricePassed", false),
                                                mt5DemoOrderPassed = obj.optBoolean("mt5DemoOrderPassed", false),
                                                mt5PositionMonitorPassed = obj.optBoolean("mt5PositionMonitorPassed", false),
                                                mt5ReconnectPassed = obj.optBoolean("mt5ReconnectPassed", false),
                                                allPassed = obj.optBoolean("allPassed", false),
                                                summary = obj.optString("summary", ""),
                                            )
                                        )
                                    }
                                }
                            }

                            @JavascriptInterface
                            fun deleteMt5Account(accountId: String) {
                                currentWebView.post {
                                    if (!isTrustedOrigin()) return@post
                                    if (accountId.isNotBlank()) onDeleteMt5Account(accountId)
                                }
                            }

                            @JavascriptInterface
                            fun signOutGoogle() {
                                currentWebView.post {
                                    if (!isTrustedOrigin()) return@post
                                    onSignOutGoogle()
                                }
                            }
                        },
                        "AndroidTradingBridge"
                    )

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
                            val quoted = JSONObject.quote(firestoreSyncPayload)
                            view?.evaluateJavascript(
                                "window.__onAndroidFirestoreSync && window.__onAndroidFirestoreSync(JSON.parse($quoted));",
                                null
                            )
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
                    clearHistory()
                    val cacheBuster = System.currentTimeMillis()
                    val initialQuery = oauthCallbackQuery
                    val startUrl = if (!initialQuery.isNullOrBlank()) {
                        "$LIVE_WEB_APP_URL&v=$cacheBuster&$initialQuery"
                    } else {
                        "$LIVE_WEB_APP_URL&v=$cacheBuster"
                    }
                    val noCacheHeaders = mapOf(
                        "Cache-Control" to "no-cache, no-store, must-revalidate",
                        "Pragma" to "no-cache"
                    )
                    loadUrl(startUrl, noCacheHeaders)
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
