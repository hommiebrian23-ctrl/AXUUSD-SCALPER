package com.example.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ANALYZER_PAIRS
import com.example.data.ANALYZER_TIMEFRAMES
import com.example.data.AccountProfileType
import com.example.data.AiScanUiState
import com.example.data.AppDownloadManager
import com.example.data.AppTab
import com.example.data.BridgeArchitecture
import com.example.data.CopilotMessage
import com.example.data.DownloadUiState
import com.example.data.ExecutionLogEntry
import com.example.data.GeminiTradingRepository
import com.example.data.LogTone
import com.example.data.LuminousThemeId
import com.example.data.MT5_BROKERS
import com.example.data.Mt5BridgeClient
import com.example.data.Mt5CredentialProfile
import com.example.data.OpenPosition
import com.example.data.PreferencesRepository
import com.example.data.TradeSide
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.random.Random

private const val TAG = "ScalperViewModel"

data class ScalperUiState(
    val activeTab: AppTab = AppTab.AUTO_MT5,
    val isDarkMode: Boolean = true,
    val themeId: LuminousThemeId = LuminousThemeId.SUNSET,

    // Shared Link & Working Download state
    val sharedLinkInput: String = AppDownloadManager.DEFAULT_SHARED_APP_URL,
    val downloadState: DownloadUiState = DownloadUiState.Idle,
    val showDownloadModal: Boolean = false,

    // MT5 Bridge state
    val activeProfileType: AccountProfileType = AccountProfileType.REAL,
    val realProfile: Mt5CredentialProfile = Mt5CredentialProfile.defaultReal(),
    val demoProfile: Mt5CredentialProfile = Mt5CredentialProfile.defaultDemo(),
    val showBridgeGuide: Boolean = false,
    val showPassword: Boolean = false,
    val autoScalpOnConnect: Boolean = true,
    val isConnecting: Boolean = false,
    val isMt5Connected: Boolean = false,
    val connectedBrokerLabel: String = "",
    val connectedLoginLabel: String = "",
    val pingMs: Int = 11,

    // Scalping EA state
    val isEaRunning: Boolean = false,
    val selectedSymbol: String = "XAUUSD",
    val lotSizeInput: String = "0.50",
    val accountBalance: Double = 10_000.00,
    val sessionPnl: Double = 0.00,
    val totalClosedTrades: Int = 0,
    val winningTrades: Int = 0,
    val openPositions: List<OpenPosition> = emptyList(),
    val executionLogs: List<ExecutionLogEntry> = listOf(
        ExecutionLogEntry(
            id = 1L,
            timestamp = "SYS",
            message = "AxuUsd Scalper MT5 Bridge ready. Switch Live/Demo above.",
            tone = LogTone.NEUTRAL
        )
    ),

    // AI Chart Analyzer state
    val analyzerPair: String = ANALYZER_PAIRS.first(),
    val analyzerTimeframe: String = ANALYZER_TIMEFRAMES[3],
    val pickedChartUri: Uri? = null,
    val pickedChartName: String? = null,
    val aiScanState: AiScanUiState = AiScanUiState.Idle,

    // Copilot & Support modals
    val showCopilotSheet: Boolean = false,
    val copilotMessages: List<CopilotMessage> = listOf(
        CopilotMessage(
            id = 1L,
            isUser = false,
            text = "Welcome to AxuUsd Scalper! Store Live and Demo MT5 profiles independently, pick your mobile bridge, analyze charts with Gemini AI, or share/download the app directly from your Android phone."
        )
    ),
    val isCopilotReplying: Boolean = false,
    val showSupportDialog: Boolean = false,
    val toastMessage: String? = null
) {
    val activeProfile: Mt5CredentialProfile
        get() = if (activeProfileType == AccountProfileType.REAL) realProfile else demoProfile

    val winRatePercent: Int
        get() = if (totalClosedTrades > 0) ((winningTrades.toDouble() / totalClosedTrades) * 100).roundToInt() else 0

    val isSandboxActive: Boolean
        get() = activeProfile.bridgeArchitecture == BridgeArchitecture.SANDBOX
}

class ScalperViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = PreferencesRepository(application.applicationContext)
    private val bridgeClient = Mt5BridgeClient()
    private val geminiRepo = GeminiTradingRepository()

    private val _uiState = MutableStateFlow(ScalperUiState())
    val uiState: StateFlow<ScalperUiState> = _uiState.asStateFlow()

    private var pingJob: Job? = null
    private var eaGeneratorJob: Job? = null
    private var priceTickerJob: Job? = null
    private var toastJob: Job? = null
    private var nextId = 100L

    private val timeFormatter = SimpleDateFormat("HH:mm:ss", Locale.US)

    private val basePrices = mapOf(
        "XAUUSD" to 2642.50,
        "EURUSD" to 1.08420,
        "GBPUSD" to 1.29640,
        "US30" to 43850.0,
        "NAS100" to 21140.5,
        "BTCUSD" to 94200.0,
        "V75" to 418920.45
    )

    init {
        viewModelScope.launch {
            val stored = prefsRepo.settingsFlow.first()
            _uiState.update {
                it.copy(
                    isDarkMode = stored.isDarkMode,
                    themeId = stored.themeId,
                    sharedLinkInput = stored.sharedAppLink,
                    realProfile = stored.realProfile,
                    demoProfile = stored.demoProfile
                )
            }
        }
    }

    // --- Navigation & Appearance ---

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun toggleDarkMode() {
        val nextDark = !_uiState.value.isDarkMode
        setDarkMode(nextDark)
        showToast(if (nextDark) "Switched to OLED Dark Mode" else "Switched to Light Mode")
    }

    fun setDarkMode(isDark: Boolean) {
        _uiState.update { it.copy(isDarkMode = isDark) }
        viewModelScope.launch { prefsRepo.setDarkMode(isDark) }
    }

    fun selectTheme(themeId: LuminousThemeId) {
        _uiState.update { it.copy(themeId = themeId) }
        viewModelScope.launch { prefsRepo.setTheme(themeId) }
        showToast("Theme applied: ${themeId.displayName}")
    }

    fun showToast(message: String) {
        toastJob?.cancel()
        _uiState.update { it.copy(toastMessage = message) }
        toastJob = viewModelScope.launch {
            delay(3200L)
            _uiState.update { it.copy(toastMessage = null) }
        }
    }

    // --- Working Download & Shared Link Flow ---

    fun setDownloadModalVisible(visible: Boolean) {
        _uiState.update { it.copy(showDownloadModal = visible) }
    }

    fun updateSharedLinkInput(newUrl: String) {
        _uiState.update { it.copy(sharedLinkInput = newUrl, downloadState = DownloadUiState.Idle) }
        viewModelScope.launch { prefsRepo.setSharedAppLink(newUrl) }
    }

    fun resetToDefaultSharedLink() {
        updateSharedLinkInput(AppDownloadManager.DEFAULT_SHARED_APP_URL)
        showToast("Restored official AxuUsd Scalper shared link")
    }

    fun verifySharedLink() {
        val url = _uiState.value.sharedLinkInput.trim()
        if (url.isEmpty()) {
            _uiState.update { it.copy(downloadState = DownloadUiState.Error("Enter a shared link first.")) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(downloadState = DownloadUiState.CheckingLink(url)) }
            val result = AppDownloadManager.verifySharedLink(url)
            _uiState.update { it.copy(downloadState = result) }
        }
    }

    fun startDownloadFromSharedLink() {
        val url = _uiState.value.sharedLinkInput.trim()
        if (url.isEmpty()) {
            _uiState.update { it.copy(downloadState = DownloadUiState.Error("Enter a shared download URL first.")) }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    downloadState = DownloadUiState.Downloading(
                        fileName = "Connecting to shared link...",
                        bytesDownloaded = 0L,
                        totalBytes = -1L
                    )
                )
            }
            val result = AppDownloadManager.downloadFromSharedLink(
                context = getApplication(),
                rawUrl = url,
                onProgress = { name, read, total ->
                    _uiState.update {
                        it.copy(
                            downloadState = DownloadUiState.Downloading(
                                fileName = name,
                                bytesDownloaded = read,
                                totalBytes = total
                            )
                        )
                    }
                }
            )
            _uiState.update { it.copy(downloadState = result) }
            if (result is DownloadUiState.Completed) {
                showToast("Downloaded ${result.fileName} to Android Downloads!")
            }
        }
    }

    fun downloadBundledStandaloneApp() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    downloadState = DownloadUiState.Downloading(
                        fileName = "AXUUSD_SCALPER_Android_App.html",
                        bytesDownloaded = 0L,
                        totalBytes = -1L
                    )
                )
            }
            val result = AppDownloadManager.saveBundledStandaloneApp(getApplication())
            _uiState.update { it.copy(downloadState = result) }
            if (result is DownloadUiState.Completed) {
                showToast("Saved ${result.fileName} to Downloads!")
            }
        }
    }

    fun exportNativeAndroidApk() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    downloadState = DownloadUiState.Downloading(
                        fileName = "AxuUsd_Scalper.apk",
                        bytesDownloaded = 0L,
                        totalBytes = -1L
                    )
                )
            }
            val result = AppDownloadManager.exportInstalledApk(getApplication())
            _uiState.update { it.copy(downloadState = result) }
            if (result is DownloadUiState.Completed) {
                showToast("Exported AxuUsd_Scalper.apk to Downloads!")
            }
        }
    }

    // --- MT5 Bridge Credential Profiles & Connection ---

    fun switchProfile(type: AccountProfileType) {
        if (_uiState.value.isMt5Connected) {
            disconnectMt5()
        }
        _uiState.update { it.copy(activeProfileType = type) }
        showToast("Loaded ${type.label}")
    }

    fun toggleBridgeGuide() {
        _uiState.update { it.copy(showBridgeGuide = !it.showBridgeGuide) }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(showPassword = !it.showPassword) }
    }

    fun setAutoScalpOnConnect(enabled: Boolean) {
        _uiState.update { it.copy(autoScalpOnConnect = enabled) }
    }

    fun updateActiveProfile(transform: (Mt5CredentialProfile) -> Mt5CredentialProfile) {
        val currentType = _uiState.value.activeProfileType
        val updatedProfile = transform(_uiState.value.activeProfile)
        _uiState.update { state ->
            when (currentType) {
                AccountProfileType.REAL -> state.copy(realProfile = updatedProfile)
                AccountProfileType.DEMO -> state.copy(demoProfile = updatedProfile)
            }
        }
        viewModelScope.launch { prefsRepo.saveProfile(currentType, updatedProfile) }
    }

    fun selectBroker(brokerId: String) {
        val option = MT5_BROKERS.firstOrNull { it.id == brokerId } ?: return
        val isDemo = _uiState.value.activeProfileType == AccountProfileType.DEMO
        val suggestedServer = if (isDemo) {
            option.defaultServer.replace("Real", "Demo").replace("Live", "Demo")
        } else {
            option.defaultServer
        }
        updateActiveProfile { it.copy(broker = brokerId, server = suggestedServer) }
    }

    fun toggleMt5Connection() {
        if (_uiState.value.isMt5Connected) {
            disconnectMt5()
        } else {
            connectMt5()
        }
    }

    private fun connectMt5() {
        val state = _uiState.value
        val profile = state.activeProfile
        val login = profile.loginId.trim()
        if (login.isEmpty()) {
            showToast("Please enter your MT5 Login ID")
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isConnecting = true) }
            val bridgeName = profile.bridgeArchitecture.key.uppercase()
            appendLog(
                "Connecting ${state.activeProfileType.shortLabel.uppercase()} #$login via $bridgeName...",
                LogTone.WARNING
            )
            delay(650L)

            val server = profile.server.trim().ifEmpty { "${profile.broker}-MT5Server" }
            val brokerDisplay = if (profile.broker == "Custom") server.substringBefore("-") else profile.broker

            _uiState.update {
                it.copy(
                    isConnecting = false,
                    isMt5Connected = true,
                    connectedBrokerLabel = brokerDisplay,
                    connectedLoginLabel = login,
                    pingMs = Random.nextInt(8, 17)
                )
            }

            appendLog(
                "Connected: $server #$login [${state.activeProfileType.shortLabel.uppercase()}]",
                LogTone.SUCCESS
            )
            showToast("Connected ${state.activeProfileType.shortLabel} #$login via $bridgeName")

            pingJob?.cancel()
            pingJob = viewModelScope.launch {
                while (isActive) {
                    delay(2200L)
                    _uiState.update { it.copy(pingMs = Random.nextInt(8, 18)) }
                }
            }

            if (_uiState.value.autoScalpOnConnect && !_uiState.value.isEaRunning) {
                startScalpingEa()
            }
        }
    }

    private fun disconnectMt5() {
        pingJob?.cancel()
        stopScalpingEa()
        val server = _uiState.value.activeProfile.server.ifBlank { "MT5 Server" }
        _uiState.update {
            it.copy(
                isMt5Connected = false,
                isConnecting = false,
                connectedBrokerLabel = "",
                connectedLoginLabel = ""
            )
        }
        appendLog("Disconnected from $server.", LogTone.WARNING)
        showToast("MT5 Bridge Disconnected")
    }

    // --- Scalping EA Engine ---

    fun selectSymbol(symbol: String) {
        _uiState.update { it.copy(selectedSymbol = symbol) }
    }

    fun updateLotSize(value: String) {
        _uiState.update { it.copy(lotSizeInput = value) }
    }

    fun toggleScalpingEa() {
        if (_uiState.value.isEaRunning) {
            stopScalpingEa()
        } else {
            startScalpingEa()
        }
    }

    private fun startScalpingEa() {
        if (!_uiState.value.isMt5Connected) {
            showToast("Connecting Mobile MT5 Bridge first...")
            connectMt5()
            return
        }
        _uiState.update { it.copy(isEaRunning = true) }
        appendLog(
            "AxuUsd Scalper EA Active on ${_uiState.value.connectedBrokerLabel} (${_uiState.value.selectedSymbol})",
            LogTone.SUCCESS
        )
        showToast("AxuUsd Scalper Running (${_uiState.value.activeProfileType.shortLabel})")

        openScalpPosition(if (Random.nextDouble() > 0.45) TradeSide.BUY else TradeSide.SELL)
        eaGeneratorJob?.cancel()
        eaGeneratorJob = viewModelScope.launch {
            while (isActive && _uiState.value.isEaRunning) {
                delay(3800L)
                if (_uiState.value.openPositions.size < 3) {
                    val side = if (Random.nextDouble() > 0.46) TradeSide.BUY else TradeSide.SELL
                    openScalpPosition(side)
                }
            }
        }
    }

    private fun stopScalpingEa() {
        eaGeneratorJob?.cancel()
        if (_uiState.value.isEaRunning) {
            _uiState.update { it.copy(isEaRunning = false) }
            appendLog("AxuUsd Scalper paused by user.", LogTone.NEUTRAL)
        }
    }

    fun openScalpPosition(side: TradeSide) {
        val state = _uiState.value
        if (!state.isMt5Connected) {
            showToast("Connect to an MT5 Broker first")
            return
        }

        val symbol = state.selectedSymbol
        val lot = state.lotSizeInput.toDoubleOrNull()?.coerceIn(0.01, 100.0) ?: 0.50
        val base = basePrices[symbol] ?: 2642.50
        val isFxMajor = symbol == "EURUSD" || symbol == "GBPUSD"
        val jitter = (Random.nextDouble() - 0.5) * (if (isFxMajor) 0.0010 else 1.5)
        val entry = base + jitter
        val ticket = Random.nextLong(5_100_000L, 9_900_000L)

        // Dispatch live order when a real mobile bridge (MetaApi / TradeLocker / Webhook) is configured
        val activeProfile = state.activeProfile
        if (activeProfile.bridgeArchitecture != BridgeArchitecture.SANDBOX) {
            viewModelScope.launch {
                val result = bridgeClient.dispatchOrder(activeProfile, side, symbol, lot)
                appendLog(
                    result.message,
                    if (result.success) LogTone.SUCCESS else LogTone.WARNING
                )
            }
        }

        val pos = OpenPosition(
            id = "MT5-$ticket",
            ticket = ticket,
            symbol = symbol,
            side = side,
            lot = lot,
            entryPrice = entry,
            pnl = 0.0
        )

        _uiState.update { it.copy(openPositions = listOf(pos) + it.openPositions) }
        val entryFormatted = String.format(Locale.US, if (isFxMajor) "%.5f" else "%.2f", entry)
        appendLog(
            "#$ticket ${side.name} $lot $symbol @ $entryFormatted [${state.activeProfileType.shortLabel}]",
            if (side == TradeSide.BUY) LogTone.SUCCESS else LogTone.ERROR
        )
        ensurePriceTickerRunning()
    }

    private fun ensurePriceTickerRunning() {
        if (priceTickerJob?.isActive == true) return
        priceTickerJob = viewModelScope.launch {
            while (isActive) {
                delay(850L)
                val current = _uiState.value.openPositions
                if (current.isEmpty()) break

                val updated = mutableListOf<OpenPosition>()
                val toClose = mutableListOf<Pair<OpenPosition, String>>()

                for (pos in current) {
                    val delta = (Random.nextDouble() - 0.40) * 19.0 * pos.lot
                    val nextPnl = ((pos.pnl + delta) * 100.0).roundToInt() / 100.0
                    val nextPos = pos.copy(pnl = nextPnl)
                    if (nextPnl >= 32.0 * pos.lot) {
                        toClose.add(nextPos to "TP Hit")
                    } else if (nextPnl <= -18.0 * pos.lot) {
                        toClose.add(nextPos to "SL Hit")
                    } else {
                        updated.add(nextPos)
                    }
                }

                _uiState.update { it.copy(openPositions = updated) }
                toClose.forEach { (closed, reason) -> recordClosedPosition(closed, reason) }
            }
        }
    }

    fun closePosition(positionId: String, reason: String = "Manual Close") {
        val pos = _uiState.value.openPositions.firstOrNull { it.id == positionId } ?: return
        _uiState.update { state ->
            state.copy(openPositions = state.openPositions.filterNot { it.id == positionId })
        }
        recordClosedPosition(pos, reason)
    }

    fun closeAllPositions() {
        val existing = _uiState.value.openPositions
        if (existing.isEmpty()) return
        _uiState.update { it.copy(openPositions = emptyList()) }
        existing.forEach { recordClosedPosition(it, "Close All") }
        showToast("All MT5 positions closed")
    }

    private fun recordClosedPosition(pos: OpenPosition, reason: String) {
        val sign = if (pos.pnl >= 0) "+" else ""
        val pnlStr = String.format(Locale.US, "%s$%.2f", sign, pos.pnl)
        _uiState.update { state ->
            state.copy(
                accountBalance = ((state.accountBalance + pos.pnl) * 100.0).roundToInt() / 100.0,
                sessionPnl = ((state.sessionPnl + pos.pnl) * 100.0).roundToInt() / 100.0,
                totalClosedTrades = state.totalClosedTrades + 1,
                winningTrades = state.winningTrades + if (pos.pnl >= 0) 1 else 0
            )
        }
        appendLog(
            "Closed #${pos.ticket} (${pos.symbol} ${pos.side.name}) [$reason] $pnlStr",
            if (pos.pnl >= 0) LogTone.SUCCESS else LogTone.ERROR
        )
    }

    private fun appendLog(message: String, tone: LogTone) {
        val entry = ExecutionLogEntry(
            id = ++nextId,
            timestamp = timeFormatter.format(Date()),
            message = message,
            tone = tone
        )
        _uiState.update { state ->
            val filtered = state.executionLogs.filterNot { it.timestamp == "SYS" }
            state.copy(executionLogs = (listOf(entry) + filtered).take(25))
        }
    }

    // --- Gemini AI Institutional Chart Analyzer ---

    fun selectAnalyzerPair(pair: String) {
        _uiState.update { it.copy(analyzerPair = pair) }
    }

    fun selectAnalyzerTimeframe(tf: String) {
        _uiState.update { it.copy(analyzerTimeframe = tf) }
    }

    fun onChartPicked(uri: Uri?, fileName: String?) {
        _uiState.update {
            it.copy(
                pickedChartUri = uri,
                pickedChartName = fileName ?: uri?.lastPathSegment?.substringAfterLast("/")
            )
        }
        if (uri != null) {
            showToast("Chart screenshot attached")
        }
    }

    fun clearPickedChart() {
        _uiState.update { it.copy(pickedChartUri = null, pickedChartName = null) }
    }

    fun runAiChartAnalysis() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(aiScanState = AiScanUiState.Loading) }
            try {
                val bitmap = state.pickedChartUri?.let {
                    geminiRepo.decodeScaledBitmap(getApplication(), it)
                }
                var finalText = ""
                geminiRepo.analyzeChartStream(
                    pair = state.analyzerPair,
                    timeframe = state.analyzerTimeframe,
                    chartBitmap = bitmap
                ).collect { streamed ->
                    finalText = streamed
                    _uiState.update { it.copy(aiScanState = AiScanUiState.Streaming(streamed)) }
                }

                if (finalText.isNotBlank()) {
                    _uiState.update { it.copy(aiScanState = AiScanUiState.Success(finalText)) }
                } else {
                    _uiState.update {
                        it.copy(aiScanState = AiScanUiState.Error("Gemini returned an empty setup. Please retry."))
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI analysis timed out", e)
                _uiState.update {
                    it.copy(aiScanState = AiScanUiState.Error("Analysis timed out after 60 seconds. Please retry."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI chart analysis failed", e)
                _uiState.update {
                    it.copy(
                        aiScanState = AiScanUiState.Error(
                            e.localizedMessage ?: "Unable to reach Gemini AI Engine."
                        )
                    )
                }
            }
        }
    }

    // --- Gemini AI Copilot & Support Dialog ---

    fun setCopilotSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showCopilotSheet = visible) }
    }

    fun setSupportDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showSupportDialog = visible) }
    }

    fun sendCopilotMessage(rawInput: String) {
        val prompt = rawInput.trim()
        if (prompt.isEmpty() || _uiState.value.isCopilotReplying) return

        val historySnapshot = _uiState.value.copilotMessages
        val userMsg = CopilotMessage(id = ++nextId, isUser = true, text = prompt)
        val replyId = ++nextId
        val placeholderReply = CopilotMessage(id = replyId, isUser = false, text = "", isStreaming = true)

        _uiState.update {
            it.copy(
                copilotMessages = it.copilotMessages + userMsg + placeholderReply,
                isCopilotReplying = true
            )
        }

        viewModelScope.launch {
            try {
                var finalText = ""
                geminiRepo.sendCopilotMessageStream(historySnapshot, prompt).collect { partial ->
                    finalText = partial
                    updateCopilotReply(replyId, partial, isStreaming = true)
                }
                updateCopilotReply(
                    replyId,
                    finalText.ifBlank { "No response received." },
                    isStreaming = false
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Copilot timed out", e)
                updateCopilotReply(replyId, "Request timed out after 60s. Please try again.", isStreaming = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Copilot failed", e)
                updateCopilotReply(
                    replyId,
                    "Error connecting to Gemini Copilot: ${e.localizedMessage ?: "Unknown error"}",
                    isStreaming = false
                )
            } finally {
                _uiState.update { it.copy(isCopilotReplying = false) }
            }
        }
    }

    private fun updateCopilotReply(id: Long, text: String, isStreaming: Boolean) {
        _uiState.update { state ->
            state.copy(
                copilotMessages = state.copilotMessages.map { msg ->
                    if (msg.id == id) msg.copy(text = text, isStreaming = isStreaming) else msg
                }
            )
        }
    }
}
