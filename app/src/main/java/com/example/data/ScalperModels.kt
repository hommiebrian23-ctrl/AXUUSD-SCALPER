package com.example.data

enum class AppTab(val route: String, val label: String) {
    HOME("home", "Home"),
    AUTO_TRADER("auto_trader", "Auto EA"),
    AI_SCAN("ai_scan", "AI Scan"),
    SETTINGS("settings", "Settings")
}

enum class EngineMode(val key: String, val shortLabel: String, val fullLabel: String) {
    DERIV_DIRECT("deriv_direct", "1. Deriv Direct", "1. Deriv Direct (Mobile)"),
    PC_MT5_BRIDGE("pc_mt5_bridge", "2. PC MT5 Bridge", "2. PC MT5 Bridge (All Brokers)");

    companion object {
        fun fromKey(key: String?): EngineMode =
            entries.firstOrNull { it.key == key } ?: DERIV_DIRECT
    }
}

enum class LuminousThemeId(val key: String, val displayName: String) {
    SUNSET("sunset", "Sunset Neon"),
    BERRY("berry", "Cyber Berry"),
    AURORA("aurora", "Aurora Mint"),
    GOLD("gold", "Solar Gold"),
    ELECTRIC("electric", "Midnight Electric");

    companion object {
        fun fromKey(key: String?): LuminousThemeId =
            entries.firstOrNull { it.key == key } ?: SUNSET
    }
}

enum class AccountProfileType(val key: String, val label: String, val shortLabel: String) {
    DEMO("Demo", "DEMO", "Demo"),
    REAL("Real", "REAL LIVE", "Real Live")
}

enum class DerivContractMode(val label: String) {
    MULTIPLIER("Multiplier"),
    RISE_FALL("Rise / Fall")
}

data class DerivSymbolOption(
    val code: String,
    val displayName: String,
    val decimals: Int
)

val DERIV_SYMBOLS: List<DerivSymbolOption> = listOf(
    DerivSymbolOption("frxXAUUSD", "XAUUSD (Gold)", 2),
    DerivSymbolOption("R_75", "Volatility 75 Index", 2),
    DerivSymbolOption("R_100", "Volatility 100 Index", 2),
    DerivSymbolOption("R_50", "Volatility 50 Index", 4),
    DerivSymbolOption("frxEURUSD", "EUR/USD", 5),
    DerivSymbolOption("frxGBPUSD", "GBP/USD", 5),
    DerivSymbolOption("cryBTCUSD", "BTC/USD", 2)
)

val MT5_SYMBOLS: List<String> = listOf(
    "XAUUSD",
    "EURUSD",
    "GBPUSD",
    "US30",
    "NAS100",
    "BTCUSD",
    "Volatility 75 Index"
)

val ANALYZER_PAIRS: List<String> = listOf(
    "XAUUSD (Gold)",
    "Volatility 75 Index (Deriv)",
    "Volatility 100 Index (Deriv)",
    "EURUSD",
    "GBPUSD",
    "BTCUSD",
    "US30",
    "NAS100"
)

val ANALYZER_TIMEFRAMES: List<String> = listOf("1M", "5M", "15M", "1H", "4H")

enum class TradeSide(
    val derivMultiplierType: String,
    val derivRiseFallType: String,
    val displayLabel: String
) {
    BUY("MULTUP", "CALL", "BUY"),
    SELL("MULTDOWN", "PUT", "SELL")
}

data class DerivAccountInfo(
    val loginId: String,
    val isVirtual: Boolean,
    val currency: String,
    val balance: Double,
    val email: String = ""
)

data class PcMt5CredentialProfile(
    val bridgeUrl: String = "",
    val server: String = "",
    val loginId: String = "",
    val password: String = ""
)

data class Mt5AccountInfo(
    val login: String,
    val server: String,
    val balance: Double,
    val equity: Double,
    val currency: String,
    val isDemo: Boolean
)

data class Mt5TickQuote(
    val symbol: String,
    val bid: Double,
    val ask: Double
)

data class OpenContract(
    val contractId: Long,
    val symbolCode: String,
    val symbolName: String,
    val side: TradeSide,
    val stake: Double,
    val entrySpot: Double,
    val currentSpot: Double,
    val profit: Double,
    val currency: String,
    val isValidToSell: Boolean = true
)

data class ClosedTradeReportItem(
    val transactionId: Long,
    val contractId: Long,
    val symbol: String,
    val sideLabel: String,
    val isBuySide: Boolean,
    val buyPrice: Double,
    val sellPrice: Double,
    val netPnl: Double,
    val timestampEpochSec: Long,
    val formattedTime: String,
    val currency: String
)

data class AccountReportSummary(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val trades: List<ClosedTradeReportItem> = emptyList()
) {
    val totalTrades: Int get() = trades.size
    val totalStake: Double get() = trades.sumOf { it.buyPrice }
    val totalPayout: Double get() = trades.sumOf { it.sellPrice }
    val netProfitLoss: Double get() = trades.sumOf { it.netPnl }
    val winningTrades: Int get() = trades.count { it.netPnl > 0.0 }
    val winRatePercent: Double
        get() = if (trades.isEmpty()) 0.0 else (winningTrades.toDouble() / trades.size.toDouble()) * 100.0
}

enum class LogTone { NEUTRAL, SUCCESS, WARNING, ERROR }

data class ExecutionLogEntry(
    val id: Long,
    val timestamp: String,
    val message: String,
    val tone: LogTone = LogTone.NEUTRAL
)

sealed interface AiScanUiState {
    data object Idle : AiScanUiState
    data object Loading : AiScanUiState
    data class Streaming(val text: String) : AiScanUiState
    data class Success(val text: String) : AiScanUiState
    data class Error(val message: String) : AiScanUiState
}

data class CopilotMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false
)
