package com.example.data

import android.net.Uri

enum class AppTab(val route: String, val label: String) {
    HOME("home", "Home"),
    AUTO_MT5("auto_mt5", "Auto MT5"),
    AI_SCAN("ai_scan", "AI Scan"),
    SETTINGS("settings", "Settings")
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
    REAL("Real", "LIVE / REAL ACCOUNT", "Real"),
    DEMO("Demo", "DEMO ACCOUNT", "Demo")
}

enum class BridgeArchitecture(
    val key: String,
    val label: String,
    val field1Label: String,
    val field1Placeholder: String,
    val field2Label: String,
    val field2Placeholder: String
) {
    META_API(
        key = "metaapi",
        label = "1. MetaApi Cloud REST/WS (Best for Mobile)",
        field1Label = "MetaApi Account ID",
        field1Placeholder = "e.g. 5f8a9c2b-...",
        field2Label = "MetaApi Auth Token",
        field2Placeholder = "Bearer Token"
    ),
    TRADE_LOCKER(
        key = "tradelocker",
        label = "2. TradeLocker Mobile REST API (JWT)",
        field1Label = "TradeLocker Acc Num",
        field1Placeholder = "e.g. 1049281",
        field2Label = "JWT Access Token",
        field2Placeholder = "TradeLocker JWT"
    ),
    WEBHOOK(
        key = "webhook",
        label = "3. Local Webhook / MT5 EA Bridge (VPS)",
        field1Label = "EA Webhook URL",
        field1Placeholder = "https://your-vps.com/mt5",
        field2Label = "Bridge Secret Key",
        field2Placeholder = "Secret Key"
    ),
    SANDBOX(
        key = "sandbox",
        label = "4. Instant Sandbox Simulator (Test Now)",
        field1Label = "",
        field1Placeholder = "",
        field2Label = "",
        field2Placeholder = ""
    );

    companion object {
        fun fromKey(key: String?): BridgeArchitecture =
            entries.firstOrNull { it.key == key } ?: META_API
    }
}

data class Mt5BrokerOption(
    val id: String,
    val displayName: String,
    val defaultServer: String
)

val MT5_BROKERS: List<Mt5BrokerOption> = listOf(
    Mt5BrokerOption("Exness", "Exness (Gold ECN)", "Exness-MT5Real14"),
    Mt5BrokerOption("ICMarkets", "IC Markets Global", "ICMarketsSC-MT5-4"),
    Mt5BrokerOption("Pepperstone", "Pepperstone", "Pepperstone-MT5-Live01"),
    Mt5BrokerOption("Deriv", "Deriv (Synthetics & FX)", "Deriv-Server"),
    Mt5BrokerOption("XM", "XM Global", "XMGlobal-MT5 7"),
    Mt5BrokerOption("FBS", "FBS Markets", "FBS-Real-4"),
    Mt5BrokerOption("OctaFX", "Octa (OctaFX)", "OctaFX-Real"),
    Mt5BrokerOption("HFM", "HFM (HotForex)", "HFMarketsSV-Live3"),
    Mt5BrokerOption("FTMO", "FTMO Prop Firm", "FTMO-Server3"),
    Mt5BrokerOption("FundedNext", "FundedNext", "FundedNext-Server"),
    Mt5BrokerOption("Custom", "+ Custom MT5 Broker", "")
)

val SCALPER_SYMBOLS: List<String> = listOf(
    "XAUUSD", "EURUSD", "GBPUSD", "US30", "NAS100", "BTCUSD", "V75"
)

val ANALYZER_PAIRS: List<String> = listOf(
    "XAUUSD (Gold)",
    "EURUSD",
    "GBPUSD",
    "BTCUSD",
    "US30 (Dow Jones)",
    "NAS100",
    "Volatility 75 Index (Deriv)"
)

val ANALYZER_TIMEFRAMES: List<String> = listOf("1M", "5M", "15M", "1H", "4H")

data class Mt5CredentialProfile(
    val broker: String,
    val server: String,
    val loginId: String,
    val password: String,
    val bridgeArchitecture: BridgeArchitecture,
    val bridgeAccountOrUrl: String = "",
    val bridgeToken: String = ""
) {
    companion object {
        fun defaultReal() = Mt5CredentialProfile(
            broker = "Exness",
            server = "Exness-MT5Real14",
            loginId = "",
            password = "",
            bridgeArchitecture = BridgeArchitecture.META_API
        )

        fun defaultDemo() = Mt5CredentialProfile(
            broker = "Exness",
            server = "Exness-MT5Trial9",
            loginId = "20491832",
            password = "",
            bridgeArchitecture = BridgeArchitecture.SANDBOX
        )
    }
}

enum class TradeSide { BUY, SELL }

data class OpenPosition(
    val id: String,
    val ticket: Long,
    val symbol: String,
    val side: TradeSide,
    val lot: Double,
    val entryPrice: Double,
    val pnl: Double
)

enum class LogTone { NEUTRAL, SUCCESS, WARNING, ERROR }

data class ExecutionLogEntry(
    val id: Long,
    val timestamp: String,
    val message: String,
    val tone: LogTone = LogTone.NEUTRAL
)

sealed interface DownloadUiState {
    data object Idle : DownloadUiState
    data class CheckingLink(val url: String) : DownloadUiState
    data class LinkVerified(
        val resolvedUrl: String,
        val contentType: String,
        val contentLengthBytes: Long,
        val isDirectDownloadable: Boolean
    ) : DownloadUiState
    data class Downloading(
        val fileName: String,
        val bytesDownloaded: Long,
        val totalBytes: Long
    ) : DownloadUiState {
        val progress: Float?
            get() = if (totalBytes > 0L) (bytesDownloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else null
    }
    data class Completed(
        val fileName: String,
        val savedLocationLabel: String,
        val fileUri: Uri?,
        val shareUri: Uri?,
        val mimeType: String,
        val sizeBytes: Long
    ) : DownloadUiState
    data class Error(val message: String) : DownloadUiState
}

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
