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
import com.example.data.CUSTOM_MT5_SERVER_OPTION
import com.example.data.CopilotMessage
import com.example.data.DERIV_MT5_SERVERS
import com.example.data.DERIV_SYMBOLS
import com.example.data.DerivAccountInfo
import com.example.data.DerivContractMode
import com.example.data.DerivOAuthAccount
import com.example.data.DerivSymbolOption
import com.example.data.DerivWebSocketClient
import com.example.data.DerivWsEvent
import com.example.data.ExecutionLogEntry
import com.example.data.GeminiTradingRepository
import com.example.data.LinkedDerivMt5Account
import com.example.data.LogTone
import com.example.data.LuminousThemeId
import com.example.data.OpenContract
import com.example.data.PreferencesRepository
import com.example.data.SavedDerivMt5Profile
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

    // Deriv OAuth & WebSocket Account State
    val activeProfileType: AccountProfileType = AccountProfileType.DEMO,
    val derivDemoToken: String = "",
    val derivRealToken: String = "",
    val oauthAccounts: List<DerivOAuthAccount> = emptyList(),
    val showApiToken: Boolean = false,
    val autoScalpOnConnect: Boolean = false,
    val isConnecting: Boolean = false,
    val isDerivConnected: Boolean = false,
    val authorizedAccount: DerivAccountInfo? = null,
    val pingMs: Int = 0,

    // Linked Deriv MT5 Accounts (auto-detected via {"mt5_login_list": 1})
    val linkedMt5Accounts: List<LinkedDerivMt5Account> = emptyList(),
    val isLoadingLinkedMt5: Boolean = false,

    // Add Deriv MT5 Account (Demo / Live) Form & Saved Profiles
    val mt5FormMode: AccountProfileType = AccountProfileType.DEMO,
    val mt5FormLoginId: String = "",
    val mt5FormPassword: String = "",
    val mt5FormShowPassword: Boolean = false,
    val mt5FormSelectedServer: String = DERIV_MT5_SERVERS.first(),
    val mt5FormCustomServer: String = "",
    val savedMt5Profiles: List<SavedDerivMt5Profile> = emptyList(),
    val selectedMt5ProfileId: String? = null,

    // Deriv Trading Engine state
    val derivContractMode: DerivContractMode = DerivContractMode.MULTIPLIER,
    val isEaRunning: Boolean = false,
    val selectedSymbol: DerivSymbolOption = DERIV_SYMBOLS.first(),
    val latestQuote: Double? = null,
    val stakeInput: String = "5.00",
    val multiplierInput: String = "100",
    val durationTicksInput: String = "5",
    val sessionPnl: Double = 0.0,
    val openContracts: List<OpenContract> = emptyList(),
    val executionLogs: List<ExecutionLogEntry> = listOf(
        ExecutionLogEntry(
            id = 1L,
            timestamp = "SYS",
            message = "Deriv Scalper Engine ready. Sign in with Deriv OAuth or enter your Demo/Live token to connect.",
            tone = LogTone.NEUTRAL
        )
    ),

    // Trading Account Reports (Deriv profit_table)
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
            text = "Welcome to AXUUSD_SCALPER! Sign in with Deriv to auto-detect your Deriv MT5 accounts, save Demo/Live MT5 profiles, execute Multiplier or Rise/Fall scalps, or scan charts with Gemini AI."
        )
    ),
    val isCopilotReplying: Boolean = false,
    val showSupportDialog: Boolean = false,
    val toastMessage: String? = null
) {
    val activeDerivToken: String
        get() = if (activeProfileType == AccountProfileType.DEMO) derivDemoToken else derivRealToken

    val activeMt5Profile: SavedDerivMt5Profile?
        get() = savedMt5Profiles.firstOrNull { it.id == selectedMt5ProfileId }

    val isActiveAccountDemo: Boolean
        get() = authorizedAccount?.isVirtual ?: (activeProfileType == AccountProfileType.DEMO)

    val activeCurrency: String
        get() = authorizedAccount?.currency ?: "USD"

    val reportAccountBadgeText: String
        get() {
            val auth = authorizedAccount
            return when {
                auth != null && auth.isVirtual -> "DEMO REPORT • ${auth.loginId}"
                auth != null && !auth.isVirtual -> "REAL LIVE REPORT • ${auth.loginId}"
                activeProfileType == AccountProfileType.DEMO -> "DEMO REPORT • VRTC (OFFLINE)"
                else -> "REAL LIVE REPORT • CR (OFFLINE)"
            }
        }

    val headerStatusText: String
        get() {
            val auth = authorizedAccount
            return when {
                isDerivConnected && auth != null -> {
                    val prefix = if (auth.isVirtual) "Demo" else "Live"
                    "$prefix: ${auth.loginId}"
                }
                activeMt5Profile != null -> {
                    val mt5 = activeMt5Profile!!
                    val prefix = if (mt5.isDemo) "MT5 Demo" else "MT5 Live"
                    "$prefix: ${mt5.loginId}"
                }
                else -> "Offline"
            }
        }
}

class ScalperViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = PreferencesRepository(application.applicationContext)
    private val geminiRepo = GeminiTradingRepository()
    private val derivClient = DerivWebSocketClient(onEvent = ::handleDerivEvent)

    private val _uiState = MutableStateFlow(ScalperUiState())
    val uiState: StateFlow<ScalperUiState> = _uiState.asStateFlow()

    private var pingJob: Job? = null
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
                    derivDemoToken = stored.derivDemoToken,
                    derivRealToken = stored.derivRealToken,
                    oauthAccounts = stored.oauthAccounts,
                    savedMt5Profiles = stored.savedMt5Profiles,
                    selectedMt5ProfileId = stored.selectedMt5ProfileId
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        pingJob?.cancel()
        eaJob?.cancel()
        derivClient.disconnect(notify = false)
    }

    // --- Navigation & Appearance ---

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
        if (tab == AppTab.SETTINGS && _uiState.value.isDerivConnected) {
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

    // --- Deriv OAuth Callback & Account Switching ---

    fun handleOAuthCallbackUri(uri: Uri?) {
        val parsedAccounts = DerivWebSocketClient.parseOAuthCallbackUri(uri)
        if (parsedAccounts.isEmpty()) return

        val demoAcct = parsedAccounts.firstOrNull { it.isDemo }
        val realAcct = parsedAccounts.firstOrNull { !it.isDemo }
        val primary = demoAcct ?: realAcct ?: parsedAccounts.first()

        _uiState.update { state ->
            state.copy(
                oauthAccounts = parsedAccounts,
                derivDemoToken = demoAcct?.token ?: state.derivDemoToken,
                derivRealToken = realAcct?.token ?: state.derivRealToken,
                activeProfileType = if (primary.isDemo) AccountProfileType.DEMO else AccountProfileType.REAL
            )
        }

        viewModelScope.launch { prefsRepo.saveOAuthAccounts(parsedAccounts) }
        appendLog(
            "Deriv OAuth received ${parsedAccounts.size} account(s). Authorizing ${primary.acct}...",
            LogTone.SUCCESS
        )
        showToast("Deriv OAuth signed in (${parsedAccounts.size} account(s) saved)")
        connectDerivWithToken(primary.token)
    }

    fun selectOAuthAccount(account: DerivOAuthAccount) {
        val type = if (account.isDemo) AccountProfileType.DEMO else AccountProfileType.REAL
        _uiState.update { state ->
            state.copy(
                activeProfileType = type,
                derivDemoToken = if (account.isDemo) account.token else state.derivDemoToken,
                derivRealToken = if (!account.isDemo) account.token else state.derivRealToken,
                openContracts = emptyList(),
                sessionPnl = 0.0,
                accountReport = AccountReportSummary()
            )
        }
        viewModelScope.launch { prefsRepo.saveDerivToken(type, account.token) }
        appendLog("Switching Deriv account to ${account.acct} (${type.label})...", LogTone.WARNING)
        connectDerivWithToken(account.token)
    }

    fun switchProfile(type: AccountProfileType) {
        if (_uiState.value.activeProfileType == type) return

        val wasConnected = _uiState.value.isDerivConnected || _uiState.value.isConnecting
        if (wasConnected) {
            disconnectDeriv(silent = true)
        }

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
            showToast("Switched to ${type.label} — authorizing Deriv...")
            connectDerivWithToken(tokenForType)
        } else {
            showToast("Switched to ${type.label} — sign in with Deriv or enter token")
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

    fun setAutoScalpOnConnect(enabled: Boolean) {
        _uiState.update { it.copy(autoScalpOnConnect = enabled) }
    }

    fun toggleDerivConnection() {
        if (_uiState.value.isDerivConnected || _uiState.value.isConnecting) {
            disconnectDeriv(silent = false)
        } else {
            val token = _uiState.value.activeDerivToken.trim()
            if (token.isEmpty()) {
                showToast("Tap Sign in with Deriv or enter your ${_uiState.value.activeProfileType.label} API token")
                return
            }
            connectDerivWithToken(token)
        }
    }

    private fun connectDerivWithToken(token: String) {
        val clean = token.trim()
        if (clean.isEmpty()) return
        appendLog(
            "Authorizing Deriv WebSocket (${_uiState.value.activeProfileType.label})...",
            LogTone.WARNING
        )
        _uiState.update {
            it.copy(
                isConnecting = true,
                isLoadingLinkedMt5 = true,
                accountReport = it.accountReport.copy(isLoading = true, errorMessage = null)
            )
        }
        derivClient.connect(clean)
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
                isLoadingLinkedMt5 = false,
                latestQuote = null,
                pingMs = 0,
                accountReport = it.accountReport.copy(isLoading = false)
            )
        }
        if (!silent) {
            appendLog("Disconnected from Deriv WebSocket.", LogTone.WARNING)
            showToast("Deriv Disconnected")
        }
    }

    // --- Add Deriv MT5 Account (Demo / Live) Form & Saved Profiles ---

    fun setMt5FormMode(mode: AccountProfileType) {
        val defaultServer = if (mode == AccountProfileType.DEMO) "Deriv-Demo" else "Deriv-Server"
        _uiState.update {
            it.copy(
                mt5FormMode = mode,
                mt5FormSelectedServer = if (it.mt5FormSelectedServer == CUSTOM_MT5_SERVER_OPTION) {
                    CUSTOM_MT5_SERVER_OPTION
                } else {
                    defaultServer
                }
            )
        }
    }

    fun updateMt5FormLoginId(value: String) {
        _uiState.update { it.copy(mt5FormLoginId = value.trim()) }
    }

    fun updateMt5FormPassword(value: String) {
        _uiState.update { it.copy(mt5FormPassword = value) }
    }

    fun toggleMt5FormPasswordVisibility() {
        _uiState.update { it.copy(mt5FormShowPassword = !it.mt5FormShowPassword) }
    }

    fun selectMt5FormServer(server: String) {
        _uiState.update { it.copy(mt5FormSelectedServer = server) }
    }

    fun updateMt5FormCustomServer(server: String) {
        _uiState.update { it.copy(mt5FormCustomServer = server) }
    }

    fun saveDerivMt5Profile() {
        val state = _uiState.value
        val loginId = state.mt5FormLoginId.trim()
        val password = state.mt5FormPassword
        val resolvedServer = if (state.mt5FormSelectedServer == CUSTOM_MT5_SERVER_OPTION) {
            state.mt5FormCustomServer.trim()
        } else {
            state.mt5FormSelectedServer
        }

        if (loginId.isEmpty()) {
            showToast("Enter your Deriv MT5 Login ID (e.g. 12345678)")
            return
        }
        if (password.isEmpty()) {
            showToast("Enter your Deriv MT5 Trading Password")
            return
        }
        if (resolvedServer.isEmpty()) {
            showToast("Enter a custom Deriv MT5 Server name")
            return
        }

        val isDemo = state.mt5FormMode == AccountProfileType.DEMO
        val existingId = state.savedMt5Profiles
            .firstOrNull { it.loginId == loginId && it.server.equals(resolvedServer, ignoreCase = true) }
            ?.id
        val newProfile = SavedDerivMt5Profile(
            id = existingId ?: "mt5_${System.currentTimeMillis()}",
            loginId = loginId,
            password = password,
            server = resolvedServer,
            isDemo = isDemo
        )
        val updatedList = listOf(newProfile) + state.savedMt5Profiles.filterNot { it.id == newProfile.id }

        _uiState.update {
            it.copy(
                savedMt5Profiles = updatedList,
                selectedMt5ProfileId = newProfile.id,
                mt5FormLoginId = "",
                mt5FormPassword = "",
                mt5FormShowPassword = false,
                mt5FormCustomServer = ""
            )
        }
        viewModelScope.launch { prefsRepo.saveMt5Profiles(updatedList, newProfile.id) }

        val badge = if (isDemo) "DEMO" else "LIVE"
        appendLog("Saved Deriv MT5 [$badge] #$loginId @ $resolvedServer", LogTone.SUCCESS)
        showToast("Saved Deriv MT5 $badge #$loginId")
    }

    fun selectSavedMt5Profile(profile: SavedDerivMt5Profile) {
        _uiState.update { it.copy(selectedMt5ProfileId = profile.id) }
        viewModelScope.launch { prefsRepo.setSelectedMt5ProfileId(profile.id) }

        val targetType = if (profile.isDemo) AccountProfileType.DEMO else AccountProfileType.REAL
        val badge = if (profile.isDemo) "DEMO" else "LIVE"
        appendLog("Selected Deriv MT5 [$badge] #${profile.loginId} (${profile.server})", LogTone.SUCCESS)
        showToast("Active MT5: #${profile.loginId} ($badge • ${profile.server})")

        if (_uiState.value.activeProfileType != targetType) {
            switchProfile(targetType)
        }
    }

    fun deleteSavedMt5Profile(profileId: String) {
        val state = _uiState.value
        val updated = state.savedMt5Profiles.filterNot { it.id == profileId }
        val nextSelected = if (state.selectedMt5ProfileId == profileId) {
            updated.firstOrNull()?.id
        } else {
            state.selectedMt5ProfileId
        }
        _uiState.update {
            it.copy(savedMt5Profiles = updated, selectedMt5ProfileId = nextSelected)
        }
        viewModelScope.launch { prefsRepo.saveMt5Profiles(updated, nextSelected) }
        showToast("Removed saved Deriv MT5 profile")
    }

    fun refreshLinkedMt5Accounts() {
        if (!_uiState.value.isDerivConnected) {
            showToast("Sign in with Deriv first to sync linked MT5 accounts")
            return
        }
        _uiState.update { it.copy(isLoadingLinkedMt5 = true) }
        derivClient.fetchMt5LoginList()
    }

    // --- Trading Account Reports (Deriv profit_table) ---

    fun refreshAccountReport() {
        if (!_uiState.value.isDerivConnected) {
            showToast("Authorize your Deriv account to load Trading Account Reports")
            return
        }
        _uiState.update {
            it.copy(accountReport = it.accountReport.copy(isLoading = true, errorMessage = null))
        }
        derivClient.fetchProfitTable()
    }

    // --- Deriv WebSocket Event Handler ---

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
                            isLoadingLinkedMt5 = true,
                            accountReport = it.accountReport.copy(isLoading = true, errorMessage = null)
                        )
                    }
                    val accountLabel = if (event.account.isVirtual) "DEMO" else "LIVE"
                    appendLog(
                        "Authorized Deriv $accountLabel ${event.account.loginId} (${event.account.currency} ${String.format(Locale.US, "%.2f", event.account.balance)})",
                        LogTone.SUCCESS
                    )
                    showToast("Authorized ${event.account.loginId} ($accountLabel)")

                    // Subscribe to balance, live portfolio, ticks, linked MT5 accounts (mt5_login_list), and profit_table
                    derivClient.subscribeBalance()
                    derivClient.subscribePortfolio()
                    derivClient.subscribeTicks(_uiState.value.selectedSymbol.code)
                    derivClient.fetchMt5LoginList()
                    derivClient.fetchProfitTable()
                    startPingLoop()

                    if (_uiState.value.autoScalpOnConnect && !_uiState.value.isEaRunning) {
                        startScalpingEa()
                    }
                }

                is DerivWsEvent.Mt5LoginListReceived -> {
                    _uiState.update {
                        it.copy(
                            linkedMt5Accounts = event.accounts,
                            isLoadingLinkedMt5 = false
                        )
                    }
                    appendLog(
                        "Auto-detected ${event.accounts.size} linked Deriv MT5 account(s).",
                        LogTone.SUCCESS
                    )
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

                is DerivWsEvent.PortfolioReceived -> {
                    _uiState.update { state ->
                        val existingById = state.openContracts.associateBy { it.contractId }
                        val merged = event.contracts.map { incoming ->
                            existingById[incoming.contractId]?.let { existing ->
                                incoming.copy(
                                    entrySpot = existing.entrySpot,
                                    currentSpot = existing.currentSpot,
                                    profit = existing.profit,
                                    isValidToSell = existing.isValidToSell
                                )
                            } ?: incoming
                        }
                        state.copy(openContracts = merged)
                    }
                    if (event.contracts.isNotEmpty()) {
                        appendLog(
                            "Synced ${event.contracts.size} open Deriv portfolio trade(s).",
                            LogTone.NEUTRAL
                        )
                    }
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
                        "Loaded ${event.trades.size} closed Deriv contracts into Trading Account Reports.",
                        LogTone.NEUTRAL
                    )
                }

                is DerivWsEvent.ApiError -> {
                    appendLog("Deriv [${event.msgType}]: ${event.message}", LogTone.ERROR)
                    if (event.msgType == "authorize") {
                        showToast(event.message)
                        disconnectDeriv(silent = true)
                    } else if (event.msgType == "mt5_login_list") {
                        _uiState.update { it.copy(isLoadingLinkedMt5 = false) }
                    } else if (event.msgType == "profit_table") {
                        _uiState.update {
                            it.copy(
                                accountReport = it.accountReport.copy(
                                    isLoading = false,
                                    errorMessage = event.message
                                )
                            )
                        }
                    } else {
                        showToast(event.message)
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
                            isLoadingLinkedMt5 = false,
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

    // --- Deriv Scalping EA & Order Execution ---

    fun selectDerivContractMode(mode: DerivContractMode) {
        _uiState.update { it.copy(derivContractMode = mode) }
    }

    fun selectSymbol(symbol: DerivSymbolOption) {
        _uiState.update { it.copy(selectedSymbol = symbol, latestQuote = null) }
        if (_uiState.value.isDerivConnected) {
            derivClient.subscribeTicks(symbol.code)
        }
    }

    fun updateStake(value: String) {
        _uiState.update { it.copy(stakeInput = value) }
    }

    fun updateMultiplier(value: String) {
        _uiState.update { it.copy(multiplierInput = value.filter { ch -> ch.isDigit() }.take(4)) }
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
        if (!state.isDerivConnected) {
            showToast("Sign in with Deriv or connect your API token first")
            return
        }
        _uiState.update { it.copy(isEaRunning = true) }
        appendLog("AXUUSD Deriv Auto EA active on ${state.selectedSymbol.displayName}", LogTone.SUCCESS)
        showToast("Deriv Auto Scalper Running")

        placeManualOrder(if (Random.nextBoolean()) TradeSide.BUY else TradeSide.SELL)
        eaJob?.cancel()
        eaJob = viewModelScope.launch {
            while (isActive && _uiState.value.isEaRunning && _uiState.value.isDerivConnected) {
                delay(7000L)
                if (_uiState.value.openContracts.size < 2) {
                    val side = if (Random.nextBoolean()) TradeSide.BUY else TradeSide.SELL
                    placeManualOrder(side)
                }
            }
        }
    }

    private fun stopScalpingEa(silent: Boolean) {
        eaJob?.cancel()
        if (_uiState.value.isEaRunning) {
            _uiState.update { it.copy(isEaRunning = false) }
            if (!silent) {
                appendLog("Deriv Auto Scalper paused.", LogTone.NEUTRAL)
            }
        }
    }

    fun placeManualOrder(side: TradeSide) {
        val state = _uiState.value
        val account = state.authorizedAccount
        if (!state.isDerivConnected || account == null) {
            showToast("Sign in with Deriv or connect your token first")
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
