package com.example.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ANALYZER_PAIRS
import com.example.data.ANALYZER_TIMEFRAMES
import com.example.data.AccountProfileType
import com.example.data.AccountReportSummary
import com.example.data.AiScanUiState
import com.example.data.AppTab
import com.example.data.CopilotMessage
import com.example.data.DERIV_SYMBOLS
import com.example.data.DerivAccountInfo
import com.example.data.DerivContractMode
import com.example.data.DerivSymbolOption
import com.example.data.DerivWebSocketClient
import com.example.data.DerivWsEvent
import com.example.data.EngineMode
import com.example.data.ExecutionLogEntry
import com.example.data.GeminiTradingRepository
import com.example.data.LogTone
import com.example.data.LuminousThemeId
import com.example.data.MT5_SYMBOLS
import com.example.data.Mt5AccountInfo
import com.example.data.Mt5ConnectResult
import com.example.data.Mt5HistoryResult
import com.example.data.Mt5TickQuote
import com.example.data.Mt5TradeResult
import com.example.data.OpenContract
import com.example.data.PcMt5BridgeClient
import com.example.data.PcMt5CredentialProfile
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
import kotlin.random.Random

private const val TAG = "ScalperViewModel"

data class ScalperUiState(
    val activeTab: AppTab = AppTab.AUTO_TRADER,
    val isDarkMode: Boolean = true,
    val themeId: LuminousThemeId = LuminousThemeId.SUNSET,

    // Dual-Engine Connection Mode & Shared Profile Switcher
    val engineMode: EngineMode = EngineMode.DERIV_DIRECT,
    val activeProfileType: AccountProfileType = AccountProfileType.DEMO,
    val autoScalpOnConnect: Boolean = false,
    val isConnecting: Boolean = false,
    val pingMs: Int = 0,

    // Mode 1: Deriv Direct (Mobile)
    val derivAppId: String = DerivWebSocketClient.DEFAULT_APP_ID,
    val derivDemoToken: String = "",
    val derivRealToken: String = "",
    val showApiToken: Boolean = false,
    val isDerivConnected: Boolean = false,
    val authorizedAccount: DerivAccountInfo? = null,
    val derivContractMode: DerivContractMode = DerivContractMode.MULTIPLIER,
    val selectedSymbol: DerivSymbolOption = DERIV_SYMBOLS.first(),
    val latestQuote: Double? = null,
    val stakeInput: String = "5.00",
    val multiplierInput: String = "100",
    val durationTicksInput: String = "5",
    val openContracts: List<OpenContract> = emptyList(),

    // Mode 2: PC MT5 Bridge (All Brokers)
    val mt5DemoProfile: PcMt5CredentialProfile = PcMt5CredentialProfile(),
    val mt5RealProfile: PcMt5CredentialProfile = PcMt5CredentialProfile(),
    val showMt5Password: Boolean = false,
    val isMt5Connected: Boolean = false,
    val mt5Account: Mt5AccountInfo? = null,
    val selectedMt5Symbol: String = MT5_SYMBOLS.first(),
    val mt5VolumeInput: String = "0.10",
    val mt5Tick: Mt5TickQuote? = null,
    val isMt5OrderSubmitting: Boolean = false,

    // Shared Execution & Reports State
    val isEaRunning: Boolean = false,
    val sessionPnl: Double = 0.0,
    val executionLogs: List<ExecutionLogEntry> = listOf(
        ExecutionLogEntry(
            id = 1L,
            timestamp = "SYS",
            message = "Dual-Engine ready. Choose Deriv Direct (Mobile) or PC MT5 Bridge (All Brokers) to connect.",
            tone = LogTone.NEUTRAL
        )
    ),
    val accountReport: AccountReportSummary = AccountReportSummary(),

    // AI Chart Analyzer state
    val analyzerPair: String = ANALYZER_PAIRS.first(),
    val analyzerTimeframe: String = ANALYZER_TIMEFRAMES[3],
    val pickedChartUri: Uri? = null,
    val pickedChartName: String? = null,
    val aiScanState: AiScanUiState = AiScanUiState.Idle,

    // Copilot & Support dialogs
    val showCopilotSheet: Boolean = false,
    val copilotMessages: List<CopilotMessage> = listOf(
        CopilotMessage(
            id = 1L,
            isUser = false,
            text = "Welcome to AXUUSD_SCALPER! Connect via Deriv Direct (OAuth or API Token) or PC MT5 Bridge (All Brokers), view Trading Account Reports in Settings, or scan charts with Gemini AI."
        )
    ),
    val isCopilotReplying: Boolean = false,
    val showSupportDialog: Boolean = false,
    val toastMessage: String? = null
) {
    val activeDerivToken: String
        get() = if (activeProfileType == AccountProfileType.DEMO) derivDemoToken else derivRealToken

    val activeMt5Profile: PcMt5CredentialProfile
        get() = if (activeProfileType == AccountProfileType.DEMO) mt5DemoProfile else mt5RealProfile

    val isActiveEngineConnected: Boolean
        get() = when (engineMode) {
            EngineMode.DERIV_DIRECT -> isDerivConnected
            EngineMode.PC_MT5_BRIDGE -> isMt5Connected
        }

    val isActiveAccountDemo: Boolean
        get() = when (engineMode) {
            EngineMode.DERIV_DIRECT -> authorizedAccount?.isVirtual ?: (activeProfileType == AccountProfileType.DEMO)
            EngineMode.PC_MT5_BRIDGE -> mt5Account?.isDemo ?: (activeProfileType == AccountProfileType.DEMO)
        }

    val activeCurrency: String
        get() = when (engineMode) {
            EngineMode.DERIV_DIRECT -> authorizedAccount?.currency ?: "USD"
            EngineMode.PC_MT5_BRIDGE -> mt5Account?.currency ?: "USD"
        }

    val reportAccountBadgeText: String
        get() = when (engineMode) {
            EngineMode.DERIV_DIRECT -> {
                val auth = authorizedAccount
                when {
                    auth != null && auth.isVirtual -> "DEMO REPORT • ${auth.loginId}"
                    auth != null && !auth.isVirtual -> "REAL LIVE REPORT • ${auth.loginId}"
                    activeProfileType == AccountProfileType.DEMO -> "DEMO REPORT • VRTC (OFFLINE)"
                    else -> "REAL LIVE REPORT • CR (OFFLINE)"
                }
            }
            EngineMode.PC_MT5_BRIDGE -> {
                val mt5 = mt5Account
                when {
                    mt5 != null && mt5.isDemo -> "MT5 DEMO REPORT • #${mt5.login} (${mt5.server})"
                    mt5 != null && !mt5.isDemo -> "MT5 LIVE REPORT • #${mt5.login} (${mt5.server})"
                    activeProfileType == AccountProfileType.DEMO -> "MT5 DEMO REPORT • BRIDGE OFFLINE"
                    else -> "MT5 LIVE REPORT • BRIDGE OFFLINE"
                }
            }
        }

    val headerStatusText: String
        get() = when (engineMode) {
            EngineMode.DERIV_DIRECT -> {
                val auth = authorizedAccount
                if (isDerivConnected && auth != null) {
                    val prefix = if (auth.isVirtual) "Demo" else "Real"
                    "$prefix: ${auth.loginId}"
                } else {
                    "Offline"
                }
            }
            EngineMode.PC_MT5_BRIDGE -> {
                val mt5 = mt5Account
                if (isMt5Connected && mt5 != null) {
                    val prefix = if (mt5.isDemo) "MT5 Demo" else "MT5 Live"
                    "$prefix: #${mt5.login}"
                } else {
                    "MT5 Offline"
                }
            }
        }
}

class ScalperViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = PreferencesRepository(application.applicationContext)
    private val geminiRepo = GeminiTradingRepository()
    private val derivClient = DerivWebSocketClient(onEvent = ::handleDerivEvent)
    private val pcMt5Client = PcMt5BridgeClient()

    private val _uiState = MutableStateFlow(ScalperUiState())
    val uiState: StateFlow<ScalperUiState> = _uiState.asStateFlow()

    private var pingJob: Job? = null
    private var mt5TickJob: Job? = null
    private var eaJob: Job? = null
    private var toastJob: Job? = null
    private var nextId = 100L
    private val timeFormatter = SimpleDateFormat("HH:mm:ss", Locale.US)

    init {
        viewModelScope.launch {
            val stored = prefsRepo.settingsFlow.first()
            _uiState.update {
                it.copy(
                    isDarkMode = stored.isDarkMode,
                    themeId = stored.themeId,
                    engineMode = stored.engineMode,
                    derivAppId = stored.derivAppId,
                    derivDemoToken = stored.derivDemoToken,
                    derivRealToken = stored.derivRealToken,
                    mt5DemoProfile = stored.mt5DemoProfile,
                    mt5RealProfile = stored.mt5RealProfile
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        pingJob?.cancel()
        mt5TickJob?.cancel()
        eaJob?.cancel()
        derivClient.disconnect(notify = false)
    }

    // --- Navigation & Appearance ---

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
        if (tab == AppTab.SETTINGS && _uiState.value.isActiveEngineConnected) {
            refreshAccountReport()
        }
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

    // --- Dual-Engine Mode & Profile Switching ---

    fun selectEngineMode(mode: EngineMode) {
        if (_uiState.value.engineMode == mode) return

        // Cleanly disconnect whichever engine is currently running
        if (_uiState.value.isDerivConnected || _uiState.value.isConnecting) {
            disconnectDeriv(silent = true)
        }
        if (_uiState.value.isMt5Connected) {
            disconnectPcMt5(silent = true)
        }

        _uiState.update {
            it.copy(
                engineMode = mode,
                isConnecting = false,
                pingMs = 0,
                sessionPnl = 0.0,
                accountReport = AccountReportSummary()
            )
        }
        viewModelScope.launch { prefsRepo.setEngineMode(mode) }
        appendLog("Switched engine to ${mode.fullLabel}.", LogTone.NEUTRAL)
        showToast("Mode: ${mode.fullLabel}")
    }

    fun switchProfile(type: AccountProfileType) {
        if (_uiState.value.activeProfileType == type) return

        when (_uiState.value.engineMode) {
            EngineMode.DERIV_DIRECT -> {
                val wasConnected = _uiState.value.isDerivConnected || _uiState.value.isConnecting
                if (wasConnected) disconnectDeriv(silent = true)

                _uiState.update {
                    it.copy(
                        activeProfileType = type,
                        authorizedAccount = null,
                        openContracts = emptyList(),
                        sessionPnl = 0.0,
                        accountReport = AccountReportSummary()
                    )
                }

                val tokenForType = _uiState.value.activeDerivToken.trim()
                if (tokenForType.isNotEmpty()) {
                    showToast("Switched to ${type.label} — authorizing Deriv WebSocket...")
                    connectDeriv()
                } else {
                    showToast("Switched to ${type.label} — enter your Deriv API token")
                }
            }

            EngineMode.PC_MT5_BRIDGE -> {
                val wasConnected = _uiState.value.isMt5Connected || _uiState.value.isConnecting
                if (wasConnected) disconnectPcMt5(silent = true)

                _uiState.update {
                    it.copy(
                        activeProfileType = type,
                        mt5Account = null,
                        mt5Tick = null,
                        sessionPnl = 0.0,
                        accountReport = AccountReportSummary()
                    )
                }

                val urlForType = _uiState.value.activeMt5Profile.bridgeUrl.trim()
                if (urlForType.isNotEmpty()) {
                    showToast("Switched to MT5 ${type.label} — connecting PC Bridge...")
                    connectPcMt5()
                } else {
                    showToast("Switched to MT5 ${type.label} — enter your Bridge HTTPS URL")
                }
            }
        }
    }

    fun setAutoScalpOnConnect(enabled: Boolean) {
        _uiState.update { it.copy(autoScalpOnConnect = enabled) }
    }

    // --- Mode 1: Deriv Direct (Mobile) ---

    fun updateDerivAppId(appId: String) {
        val cleaned = appId.filter { it.isDigit() }.take(10)
        _uiState.update { it.copy(derivAppId = cleaned) }
        viewModelScope.launch {
            prefsRepo.setDerivAppId(cleaned.ifBlank { DerivWebSocketClient.DEFAULT_APP_ID })
        }
    }

    fun updateActiveDerivToken(token: String) {
        val type = _uiState.value.activeProfileType
        _uiState.update { state ->
            when (type) {
                AccountProfileType.DEMO -> state.copy(derivDemoToken = token)
                AccountProfileType.REAL -> state.copy(derivRealToken = token)
            }
        }
        viewModelScope.launch { prefsRepo.saveDerivToken(type, token) }
    }

    fun toggleTokenVisibility() {
        _uiState.update { it.copy(showApiToken = !it.showApiToken) }
    }

    fun selectDerivContractMode(mode: DerivContractMode) {
        _uiState.update { it.copy(derivContractMode = mode) }
    }

    fun updateMultiplier(value: String) {
        _uiState.update { it.copy(multiplierInput = value.filter { ch -> ch.isDigit() }.take(4)) }
    }

    fun toggleDerivConnection() {
        if (_uiState.value.isDerivConnected || _uiState.value.isConnecting) {
            disconnectDeriv(silent = false)
        } else {
            connectDeriv()
        }
    }

    private fun connectDeriv() {
        val state = _uiState.value
        val token = state.activeDerivToken.trim()
        val appId = state.derivAppId.trim().ifBlank { DerivWebSocketClient.DEFAULT_APP_ID }
        if (token.isEmpty()) {
            showToast("Enter your ${state.activeProfileType.label} Deriv API token")
            return
        }
        appendLog(
            "Connecting to Deriv WS (app_id=$appId, ${state.activeProfileType.label})...",
            LogTone.WARNING
        )
        _uiState.update {
            it.copy(
                isConnecting = true,
                accountReport = it.accountReport.copy(isLoading = true, errorMessage = null)
            )
        }
        derivClient.connect(apiToken = token, appId = appId)
    }

    private fun disconnectDeriv(silent: Boolean) {
        pingJob?.cancel()
        stopScalpingEa(silent = true)
        derivClient.disconnect(notify = false)
        _uiState.update {
            it.copy(
                isConnecting = false,
                isDerivConnected = false,
                authorizedAccount = null,
                latestQuote = null,
                pingMs = 0,
                accountReport = it.accountReport.copy(isLoading = false)
            )
        }
        if (!silent) {
            appendLog("Disconnected from Deriv Direct WebSocket.", LogTone.WARNING)
            showToast("Deriv WebSocket Disconnected")
        }
    }

    private fun handleDerivEvent(event: DerivWsEvent) {
        viewModelScope.launch {
            when (event) {
                DerivWsEvent.Connecting -> {
                    _uiState.update { it.copy(isConnecting = true) }
                }

                is DerivWsEvent.Authorized -> {
                    val detectedType = if (event.account.isVirtual) {
                        AccountProfileType.DEMO
                    } else {
                        AccountProfileType.REAL
                    }
                    _uiState.update {
                        it.copy(
                            isConnecting = false,
                            isDerivConnected = true,
                            activeProfileType = detectedType,
                            authorizedAccount = event.account,
                            accountReport = it.accountReport.copy(isLoading = true, errorMessage = null)
                        )
                    }
                    val accountLabel = if (event.account.isVirtual) "DEMO" else "REAL LIVE"
                    appendLog(
                        "Authorized $accountLabel ${event.account.loginId} (${event.account.currency} ${String.format(Locale.US, "%.2f", event.account.balance)})",
                        LogTone.SUCCESS
                    )
                    showToast("Authorized ${event.account.loginId} ($accountLabel)")

                    derivClient.subscribeBalance()
                    derivClient.subscribeTicks(_uiState.value.selectedSymbol.code)
                    derivClient.fetchProfitTable()
                    startPingLoop()

                    if (_uiState.value.autoScalpOnConnect && !_uiState.value.isEaRunning) {
                        startScalpingEa()
                    }
                }

                is DerivWsEvent.BalanceUpdated -> {
                    _uiState.update { state ->
                        val updatedAuth = state.authorizedAccount?.copy(
                            balance = event.balance,
                            currency = event.currency
                        )
                        state.copy(authorizedAccount = updatedAuth)
                    }
                }

                is DerivWsEvent.TickReceived -> {
                    if (event.symbol.equals(_uiState.value.selectedSymbol.code, ignoreCase = true)) {
                        _uiState.update { it.copy(latestQuote = event.quote) }
                    }
                }

                is DerivWsEvent.Pong -> {
                    _uiState.update { it.copy(pingMs = event.latencyMs) }
                }

                is DerivWsEvent.ContractOpened -> {
                    _uiState.update { state ->
                        val withoutDup = state.openContracts.filterNot { it.contractId == event.contract.contractId }
                        state.copy(openContracts = listOf(event.contract) + withoutDup)
                    }
                    appendLog(
                        "Opened #${event.contract.contractId} ${event.contract.side.displayLabel} ${event.contract.symbolName} (${event.contract.currency} ${String.format(Locale.US, "%.2f", event.contract.stake)})",
                        if (event.contract.side == TradeSide.BUY) LogTone.SUCCESS else LogTone.ERROR
                    )
                }

                is DerivWsEvent.ContractUpdated -> {
                    _uiState.update { state ->
                        val exists = state.openContracts.any { it.contractId == event.contract.contractId }
                        val nextList = if (exists) {
                            state.openContracts.map {
                                if (it.contractId == event.contract.contractId) event.contract else it
                            }
                        } else {
                            listOf(event.contract) + state.openContracts
                        }
                        state.copy(openContracts = nextList)
                    }
                }

                is DerivWsEvent.ContractSettled -> {
                    _uiState.update { state ->
                        val settled = state.openContracts.firstOrNull { it.contractId == event.contractId }
                        val computedProfit = if (event.profit != 0.0 || settled == null) {
                            event.profit
                        } else {
                            event.sellPrice - settled.stake
                        }
                        state.copy(
                            openContracts = state.openContracts.filterNot { it.contractId == event.contractId },
                            sessionPnl = state.sessionPnl + computedProfit
                        )
                    }
                    val sign = if (event.profit >= 0) "+" else ""
                    appendLog(
                        "Settled #${event.contractId} Net P&L: $sign${String.format(Locale.US, "%.2f", event.profit)}",
                        if (event.profit >= 0) LogTone.SUCCESS else LogTone.ERROR
                    )
                    derivClient.fetchProfitTable()
                }

                is DerivWsEvent.ProfitTableReceived -> {
                    _uiState.update {
                        it.copy(
                            accountReport = AccountReportSummary(
                                isLoading = false,
                                errorMessage = null,
                                trades = event.trades
                            )
                        )
                    }
                    appendLog(
                        "Loaded ${event.trades.size} Deriv closed contracts into Reports.",
                        LogTone.NEUTRAL
                    )
                }

                is DerivWsEvent.ApiError -> {
                    appendLog("Deriv [${event.msgType}]: ${event.message}", LogTone.ERROR)
                    showToast(event.message)
                    if (event.msgType == "authorize") {
                        disconnectDeriv(silent = true)
                    }
                    if (event.msgType == "profit_table") {
                        _uiState.update {
                            it.copy(
                                accountReport = it.accountReport.copy(
                                    isLoading = false,
                                    errorMessage = event.message
                                )
                            )
                        }
                    }
                }

                is DerivWsEvent.Disconnected -> {
                    pingJob?.cancel()
                    stopScalpingEa(silent = true)
                    val wasConnected = _uiState.value.isDerivConnected || _uiState.value.isConnecting
                    _uiState.update {
                        it.copy(
                            isConnecting = false,
                            isDerivConnected = false,
                            authorizedAccount = null,
                            latestQuote = null,
                            pingMs = 0,
                            accountReport = it.accountReport.copy(isLoading = false)
                        )
                    }
                    if (wasConnected) {
                        appendLog("Deriv WebSocket closed: ${event.reason}", LogTone.WARNING)
                    }
                }
            }
        }
    }

    private fun startPingLoop() {
        pingJob?.cancel()
        pingJob = viewModelScope.launch {
            while (isActive && _uiState.value.isDerivConnected) {
                derivClient.sendPing()
                delay(15_000L)
            }
        }
    }

    // --- Mode 2: PC MT5 Bridge (All Brokers) ---

    fun updateMt5BridgeUrl(url: String) = updateActiveMt5Profile { it.copy(bridgeUrl = url) }
    fun updateMt5Server(server: String) = updateActiveMt5Profile { it.copy(server = server) }
    fun updateMt5LoginId(loginId: String) = updateActiveMt5Profile { it.copy(loginId = loginId) }
    fun updateMt5Password(password: String) = updateActiveMt5Profile { it.copy(password = password) }

    fun toggleMt5PasswordVisibility() {
        _uiState.update { it.copy(showMt5Password = !it.showMt5Password) }
    }

    private fun updateActiveMt5Profile(transform: (PcMt5CredentialProfile) -> PcMt5CredentialProfile) {
        val type = _uiState.value.activeProfileType
        val updated = transform(_uiState.value.activeMt5Profile)
        _uiState.update { state ->
            when (type) {
                AccountProfileType.DEMO -> state.copy(mt5DemoProfile = updated)
                AccountProfileType.REAL -> state.copy(mt5RealProfile = updated)
            }
        }
        viewModelScope.launch { prefsRepo.saveMt5Profile(type, updated) }
    }

    fun selectMt5Symbol(symbol: String) {
        _uiState.update { it.copy(selectedMt5Symbol = symbol, mt5Tick = null) }
        if (_uiState.value.isMt5Connected) {
            viewModelScope.launch {
                val quote = pcMt5Client.fetchTick(_uiState.value.activeMt5Profile.bridgeUrl, symbol)
                if (quote != null) {
                    _uiState.update { it.copy(mt5Tick = quote) }
                }
            }
        }
    }

    fun updateMt5Volume(volume: String) {
        _uiState.update { it.copy(mt5VolumeInput = volume) }
    }

    fun togglePcMt5Connection() {
        if (_uiState.value.isMt5Connected || _uiState.value.isConnecting) {
            disconnectPcMt5(silent = false)
        } else {
            connectPcMt5()
        }
    }

    private fun connectPcMt5() {
        val state = _uiState.value
        val profile = state.activeMt5Profile
        if (profile.bridgeUrl.trim().isEmpty()) {
            showToast("Enter your PC MT5 Bridge HTTPS URL (e.g. https://xxxx.trycloudflare.com)")
            return
        }

        _uiState.update {
            it.copy(
                isConnecting = true,
                accountReport = it.accountReport.copy(isLoading = true, errorMessage = null)
            )
        }
        appendLog(
            "POST /connect -> ${profile.bridgeUrl.trim()} (${state.activeProfileType.label})...",
            LogTone.WARNING
        )

        viewModelScope.launch {
            val result = pcMt5Client.connect(
                rawBridgeUrl = profile.bridgeUrl,
                login = profile.loginId,
                password = profile.password,
                server = profile.server,
                fallbackIsDemo = state.activeProfileType == AccountProfileType.DEMO
            )
            when (result) {
                is Mt5ConnectResult.Success -> {
                    val acct = result.account
                    _uiState.update {
                        it.copy(
                            isConnecting = false,
                            isMt5Connected = true,
                            mt5Account = acct,
                            pingMs = result.latencyMs
                        )
                    }
                    val badge = if (acct.isDemo) "DEMO" else "LIVE"
                    appendLog(
                        "MT5 Connected [$badge] #${acct.login} @ ${acct.server} • Bal ${acct.currency} ${String.format(Locale.US, "%.2f", acct.balance)} | Eq ${String.format(Locale.US, "%.2f", acct.equity)}",
                        LogTone.SUCCESS
                    )
                    showToast("MT5 Bridge Connected (#${acct.login} • $badge)")

                    startMt5TickPolling()
                    fetchMt5HistoryInternal()

                    if (_uiState.value.autoScalpOnConnect && !_uiState.value.isEaRunning) {
                        startScalpingEa()
                    }
                }

                is Mt5ConnectResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isConnecting = false,
                            isMt5Connected = false,
                            mt5Account = null,
                            accountReport = it.accountReport.copy(isLoading = false, errorMessage = result.message)
                        )
                    }
                    appendLog("PC MT5 Bridge Error: ${result.message}", LogTone.ERROR)
                    showToast(result.message)
                }
            }
        }
    }

    private fun disconnectPcMt5(silent: Boolean) {
        mt5TickJob?.cancel()
        stopScalpingEa(silent = true)
        _uiState.update {
            it.copy(
                isConnecting = false,
                isMt5Connected = false,
                mt5Account = null,
                mt5Tick = null,
                pingMs = 0,
                accountReport = it.accountReport.copy(isLoading = false)
            )
        }
        if (!silent) {
            appendLog("Disconnected from PC MT5 Bridge.", LogTone.WARNING)
            showToast("PC MT5 Bridge Disconnected")
        }
    }

    /**
     * Polls GET ${bridgeUrl}/tick/${symbol} every 1 second while PC MT5 Bridge is connected.
     */
    private fun startMt5TickPolling() {
        mt5TickJob?.cancel()
        mt5TickJob = viewModelScope.launch {
            while (isActive && _uiState.value.isMt5Connected && _uiState.value.engineMode == EngineMode.PC_MT5_BRIDGE) {
                val url = _uiState.value.activeMt5Profile.bridgeUrl
                val symbol = _uiState.value.selectedMt5Symbol
                val quote = pcMt5Client.fetchTick(url, symbol)
                if (quote != null && _uiState.value.isMt5Connected) {
                    _uiState.update { it.copy(mt5Tick = quote) }
                }
                delay(1000L)
            }
        }
    }

    private fun fetchMt5HistoryInternal() {
        val state = _uiState.value
        val url = state.activeMt5Profile.bridgeUrl
        val currency = state.mt5Account?.currency ?: "USD"
        if (!state.isMt5Connected || url.isBlank()) return

        _uiState.update {
            it.copy(accountReport = it.accountReport.copy(isLoading = true, errorMessage = null))
        }

        viewModelScope.launch {
            when (val res = pcMt5Client.fetchHistory(url, currency)) {
                is Mt5HistoryResult.Success -> {
                    _uiState.update {
                        it.copy(
                            accountReport = AccountReportSummary(
                                isLoading = false,
                                errorMessage = null,
                                trades = res.trades
                            )
                        )
                    }
                    appendLog("Loaded ${res.trades.size} MT5 closed deals from /history.", LogTone.NEUTRAL)
                }

                is Mt5HistoryResult.Error -> {
                    _uiState.update {
                        it.copy(
                            accountReport = it.accountReport.copy(
                                isLoading = false,
                                errorMessage = res.message
                            )
                        )
                    }
                    appendLog("MT5 /history error: ${res.message}", LogTone.WARNING)
                }
            }
        }
    }

    private fun refreshMt5AccountSnapshot() {
        val state = _uiState.value
        if (!state.isMt5Connected) return
        val profile = state.activeMt5Profile
        viewModelScope.launch {
            val res = pcMt5Client.connect(
                rawBridgeUrl = profile.bridgeUrl,
                login = profile.loginId,
                password = profile.password,
                server = profile.server,
                fallbackIsDemo = state.activeProfileType == AccountProfileType.DEMO
            )
            if (res is Mt5ConnectResult.Success) {
                _uiState.update { it.copy(mt5Account = res.account, pingMs = res.latencyMs) }
            }
        }
    }

    // --- Trading Account Reports (Dual-Engine) ---

    fun refreshAccountReport() {
        when (_uiState.value.engineMode) {
            EngineMode.DERIV_DIRECT -> {
                if (!_uiState.value.isDerivConnected) {
                    showToast("Connect your Deriv account to load Trading Account Reports")
                    return
                }
                _uiState.update {
                    it.copy(accountReport = it.accountReport.copy(isLoading = true, errorMessage = null))
                }
                derivClient.fetchProfitTable()
            }

            EngineMode.PC_MT5_BRIDGE -> {
                if (!_uiState.value.isMt5Connected) {
                    showToast("Connect your PC MT5 Bridge to load MT5 History Reports")
                    return
                }
                fetchMt5HistoryInternal()
            }
        }
    }

    // --- Scalping EA & Order Execution (Both Engines) ---

    fun selectSymbol(symbol: DerivSymbolOption) {
        _uiState.update { it.copy(selectedSymbol = symbol, latestQuote = null) }
        if (_uiState.value.isDerivConnected) {
            derivClient.subscribeTicks(symbol.code)
        }
    }

    fun updateStake(value: String) {
        _uiState.update { it.copy(stakeInput = value) }
    }

    fun updateDurationTicks(value: String) {
        _uiState.update { it.copy(durationTicksInput = value.filter { ch -> ch.isDigit() }) }
    }

    fun toggleScalpingEa() {
        if (_uiState.value.isEaRunning) {
            stopScalpingEa(silent = false)
        } else {
            startScalpingEa()
        }
    }

    private fun startScalpingEa() {
        val state = _uiState.value
        if (!state.isActiveEngineConnected) {
            showToast(
                if (state.engineMode == EngineMode.DERIV_DIRECT) {
                    "Connect your Deriv Direct account first"
                } else {
                    "Connect your PC MT5 Bridge first"
                }
            )
            return
        }

        _uiState.update { it.copy(isEaRunning = true) }
        val activeSymbol = if (state.engineMode == EngineMode.DERIV_DIRECT) {
            state.selectedSymbol.displayName
        } else {
            state.selectedMt5Symbol
        }
        appendLog("AXUUSD Auto EA active on $activeSymbol (${state.engineMode.shortLabel})", LogTone.SUCCESS)
        showToast("Auto Scalping EA Running")

        placeManualOrder(if (Random.nextBoolean()) TradeSide.BUY else TradeSide.SELL)
        eaJob?.cancel()
        eaJob = viewModelScope.launch {
            while (isActive && _uiState.value.isEaRunning && _uiState.value.isActiveEngineConnected) {
                delay(7000L)
                val current = _uiState.value
                val side = if (Random.nextBoolean()) TradeSide.BUY else TradeSide.SELL
                when (current.engineMode) {
                    EngineMode.DERIV_DIRECT -> {
                        if (current.openContracts.size < 2) {
                            placeManualOrder(side)
                        }
                    }
                    EngineMode.PC_MT5_BRIDGE -> {
                        if (!current.isMt5OrderSubmitting) {
                            placeManualOrder(side)
                        }
                    }
                }
            }
        }
    }

    private fun stopScalpingEa(silent: Boolean) {
        eaJob?.cancel()
        if (_uiState.value.isEaRunning) {
            _uiState.update { it.copy(isEaRunning = false) }
            if (!silent) {
                appendLog("Auto Scalping EA paused.", LogTone.NEUTRAL)
            }
        }
    }

    fun placeManualOrder(side: TradeSide) {
        when (_uiState.value.engineMode) {
            EngineMode.DERIV_DIRECT -> placeDerivOrder(side)
            EngineMode.PC_MT5_BRIDGE -> placeMt5Order(side)
        }
    }

    private fun placeDerivOrder(side: TradeSide) {
        val state = _uiState.value
        val account = state.authorizedAccount
        if (!state.isDerivConnected || account == null) {
            showToast("Connect your Deriv Direct account first")
            return
        }
        val stake = state.stakeInput.toDoubleOrNull()?.coerceIn(0.35, 50_000.0) ?: 5.0
        when (state.derivContractMode) {
            DerivContractMode.MULTIPLIER -> {
                val multiplier = state.multiplierInput.toIntOrNull()?.coerceIn(10, 1000) ?: 100
                derivClient.placeMultiplierOrder(
                    symbolCode = state.selectedSymbol.code,
                    side = side,
                    stake = stake,
                    currency = account.currency,
                    multiplier = multiplier
                )
                appendLog(
                    "Sending ${side.displayLabel} (${side.derivMultiplierType} x$multiplier) ${state.selectedSymbol.code} • ${account.currency} ${String.format(Locale.US, "%.2f", stake)}...",
                    LogTone.NEUTRAL
                )
            }

            DerivContractMode.RISE_FALL -> {
                val ticks = state.durationTicksInput.toIntOrNull()?.coerceIn(1, 10) ?: 5
                derivClient.placeRiseFallOrder(
                    symbolCode = state.selectedSymbol.code,
                    side = side,
                    stake = stake,
                    currency = account.currency,
                    durationTicks = ticks
                )
                appendLog(
                    "Sending ${side.displayLabel} (${side.derivRiseFallType} ${ticks}t) ${state.selectedSymbol.code} • ${account.currency} ${String.format(Locale.US, "%.2f", stake)}...",
                    LogTone.NEUTRAL
                )
            }
        }
    }

    private fun placeMt5Order(side: TradeSide) {
        val state = _uiState.value
        if (!state.isMt5Connected) {
            showToast("Connect your PC MT5 Bridge first")
            return
        }
        val bridgeUrl = state.activeMt5Profile.bridgeUrl
        val symbol = state.selectedMt5Symbol
        val volume = state.mt5VolumeInput.toDoubleOrNull()?.coerceIn(0.01, 100.0) ?: 0.10

        _uiState.update { it.copy(isMt5OrderSubmitting = true) }
        appendLog(
            "POST /trade -> ${side.displayLabel} $volume $symbol via PC MT5 Bridge...",
            LogTone.NEUTRAL
        )

        viewModelScope.launch {
            val result = pcMt5Client.placeTrade(
                rawBridgeUrl = bridgeUrl,
                symbol = symbol,
                side = side,
                volume = volume
            )
            _uiState.update { it.copy(isMt5OrderSubmitting = false) }
            when (result) {
                is Mt5TradeResult.Success -> {
                    val priceSuffix = if (result.fillPrice > 0.0) {
                        " @ ${String.format(Locale.US, "%.2f", result.fillPrice)}"
                    } else ""
                    appendLog(
                        "MT5 Filled #${result.ticket} ${result.side.displayLabel} ${result.volume} ${result.symbol}$priceSuffix",
                        if (side == TradeSide.BUY) LogTone.SUCCESS else LogTone.WARNING
                    )
                    showToast(result.message)
                    refreshMt5AccountSnapshot()
                    fetchMt5HistoryInternal()
                }

                is Mt5TradeResult.Error -> {
                    appendLog("MT5 Trade Rejected: ${result.message}", LogTone.ERROR)
                    showToast(result.message)
                }
            }
        }
    }

    fun sellOpenContract(contractId: Long) {
        if (!_uiState.value.isDerivConnected) return
        derivClient.sellContract(contractId)
        appendLog("Requested early close for contract #$contractId", LogTone.WARNING)
    }

    fun closeAllContracts() {
        val contracts = _uiState.value.openContracts
        if (contracts.isEmpty()) return
        contracts.forEach { derivClient.sellContract(it.contractId) }
        showToast("Sell requested for ${contracts.size} open contract(s)")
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
