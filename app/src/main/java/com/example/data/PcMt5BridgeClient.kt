package com.example.data

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

sealed interface Mt5ConnectResult {
    data class Success(val account: Mt5AccountInfo, val latencyMs: Int) : Mt5ConnectResult
    data class Error(val message: String) : Mt5ConnectResult
}

sealed interface Mt5TradeResult {
    data class Success(
        val ticket: Long,
        val symbol: String,
        val side: TradeSide,
        val volume: Double,
        val fillPrice: Double,
        val message: String
    ) : Mt5TradeResult

    data class Error(val message: String) : Mt5TradeResult
}

sealed interface Mt5HistoryResult {
    data class Success(val trades: List<ClosedTradeReportItem>) : Mt5HistoryResult
    data class Error(val message: String) : Mt5HistoryResult
}

class PcMt5BridgeClient {

    companion object {
        private const val TAG = "PcMt5BridgeClient"
    }

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val dateFormatter = SimpleDateFormat("MMM dd, HH:mm:ss", Locale.US)

    private fun cleanBaseUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim().trimEnd('/')
        if (trimmed.isEmpty()) return ""
        return if (!trimmed.startsWith("http://", ignoreCase = true) &&
            !trimmed.startsWith("https://", ignoreCase = true)
        ) {
            "https://$trimmed"
        } else {
            trimmed
        }
    }

    /**
     * POST ${bridgeUrl}/connect with {login, password, server}, omitting empty fields
     * so the PC bridge uses the active MT5 terminal session when credentials are left blank.
     */
    suspend fun connect(
        rawBridgeUrl: String,
        login: String,
        password: String,
        server: String,
        fallbackIsDemo: Boolean
    ): Mt5ConnectResult = withContext(Dispatchers.IO) {
        val baseUrl = cleanBaseUrl(rawBridgeUrl)
        if (baseUrl.isEmpty()) {
            return@withContext Mt5ConnectResult.Error("Enter your PC MT5 Bridge HTTPS URL first.")
        }

        val payload = JSONObject().apply {
            val cleanLogin = login.trim()
            val cleanPassword = password.trim()
            val cleanServer = server.trim()
            if (cleanLogin.isNotEmpty()) {
                val numericLogin = cleanLogin.toLongOrNull()
                if (numericLogin != null) put("login", numericLogin) else put("login", cleanLogin)
            }
            if (cleanPassword.isNotEmpty()) put("password", cleanPassword)
            if (cleanServer.isNotEmpty()) put("server", cleanServer)
        }

        val startMs = System.currentTimeMillis()
        try {
            val request = Request.Builder()
                .url("$baseUrl/connect")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                val latencyMs = (System.currentTimeMillis() - startMs).toInt().coerceAtLeast(1)
                val bodyText = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val errMsg = extractErrorMessage(bodyText)
                        ?: "Bridge /connect returned HTTP ${response.code}"
                    return@withContext Mt5ConnectResult.Error(errMsg)
                }

                val root = if (bodyText.isNotBlank()) JSONObject(bodyText) else JSONObject()
                val data = root.optJSONObject("account") ?: root.optJSONObject("data") ?: root

                val returnedLogin = data.optString("login", "").ifBlank {
                    data.optLong("login", 0L).takeIf { it > 0L }?.toString()
                        ?: login.trim().ifBlank { "Terminal" }
                }
                val returnedServer = data.optString("server", "").ifBlank {
                    server.trim().ifBlank { "PC MT5" }
                }
                val balance = data.optDouble("balance", 0.0)
                val equity = if (data.has("equity")) data.optDouble("equity", balance) else balance
                val currency = data.optString("currency", "USD").ifBlank { "USD" }
                val isDemo = parseIsDemo(data, returnedServer, fallbackIsDemo)

                Mt5ConnectResult.Success(
                    account = Mt5AccountInfo(
                        login = returnedLogin,
                        server = returnedServer,
                        balance = balance,
                        equity = equity,
                        currency = currency,
                        isDemo = isDemo
                    ),
                    latencyMs = latencyMs
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "POST /connect failed", e)
            Mt5ConnectResult.Error(e.localizedMessage ?: "Unable to reach PC MT5 Bridge.")
        }
    }

    /**
     * GET ${bridgeUrl}/tick/${symbol} — polled every 1 second for live Bid/Ask quotes.
     */
    suspend fun fetchTick(rawBridgeUrl: String, symbol: String): Mt5TickQuote? =
        withContext(Dispatchers.IO) {
            val baseUrl = cleanBaseUrl(rawBridgeUrl)
            if (baseUrl.isEmpty()) return@withContext null
            try {
                val encodedSymbol = URLEncoder.encode(symbol.trim(), "UTF-8").replace("+", "%20")
                val request = Request.Builder()
                    .url("$baseUrl/tick/$encodedSymbol")
                    .get()
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext null
                    val bodyText = response.body?.string().orEmpty()
                    if (bodyText.isBlank()) return@withContext null
                    val json = JSONObject(bodyText)
                    val tickObj = json.optJSONObject("tick") ?: json.optJSONObject("data") ?: json
                    val bid = tickObj.optDouble("bid", Double.NaN)
                    val ask = tickObj.optDouble("ask", Double.NaN)
                    if (bid.isNaN() && ask.isNaN()) return@withContext null
                    Mt5TickQuote(
                        symbol = tickObj.optString("symbol", symbol),
                        bid = if (bid.isNaN()) ask else bid,
                        ask = if (ask.isNaN()) bid else ask
                    )
                }
            } catch (e: Exception) {
                Log.w(TAG, "GET /tick/$symbol failed: ${e.message}")
                null
            }
        }

    /**
     * POST ${bridgeUrl}/trade with {symbol, side, volume}.
     */
    suspend fun placeTrade(
        rawBridgeUrl: String,
        symbol: String,
        side: TradeSide,
        volume: Double
    ): Mt5TradeResult = withContext(Dispatchers.IO) {
        val baseUrl = cleanBaseUrl(rawBridgeUrl)
        if (baseUrl.isEmpty()) {
            return@withContext Mt5TradeResult.Error("PC MT5 Bridge URL is missing.")
        }

        val payload = JSONObject()
            .put("symbol", symbol)
            .put("side", side.displayLabel)
            .put("volume", volume)

        try {
            val request = Request.Builder()
                .url("$baseUrl/trade")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                val bodyText = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val errMsg = extractErrorMessage(bodyText)
                        ?: "Trade rejected (HTTP ${response.code})"
                    return@withContext Mt5TradeResult.Error(errMsg)
                }

                val root = if (bodyText.isNotBlank()) JSONObject(bodyText) else JSONObject()
                val data = root.optJSONObject("order") ?: root.optJSONObject("data") ?: root
                val ticket = data.optLong("ticket", data.optLong("order", System.currentTimeMillis() % 10_000_000L))
                val fillPrice = data.optDouble("price", data.optDouble("open_price", 0.0))
                val msg = root.optString("message", "").ifBlank {
                    "Executed ${side.displayLabel} $volume $symbol (#$ticket)"
                }
                Mt5TradeResult.Success(
                    ticket = ticket,
                    symbol = symbol,
                    side = side,
                    volume = volume,
                    fillPrice = fillPrice,
                    message = msg
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "POST /trade failed", e)
            Mt5TradeResult.Error(e.localizedMessage ?: "Trade request failed.")
        }
    }

    /**
     * GET ${bridgeUrl}/history — fetches closed MT5 deals for Trading Account Reports.
     */
    suspend fun fetchHistory(rawBridgeUrl: String, currency: String = "USD"): Mt5HistoryResult =
        withContext(Dispatchers.IO) {
            val baseUrl = cleanBaseUrl(rawBridgeUrl)
            if (baseUrl.isEmpty()) {
                return@withContext Mt5HistoryResult.Error("Bridge URL not configured.")
            }

            try {
                val request = Request.Builder()
                    .url("$baseUrl/history")
                    .get()
                    .build()

                client.newCall(request).execute().use { response ->
                    val bodyText = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        val errMsg = extractErrorMessage(bodyText)
                            ?: "History fetch failed (HTTP ${response.code})"
                        return@withContext Mt5HistoryResult.Error(errMsg)
                    }

                    val array = parseDealsArray(bodyText)
                    val trades = mutableListOf<ClosedTradeReportItem>()
                    for (i in 0 until array.length()) {
                        val deal = array.optJSONObject(i) ?: continue
                        val symbol = deal.optString("symbol", "MT5").ifBlank { "MT5" }
                        val sideRaw = deal.optString("side", deal.optString("type", "")).uppercase(Locale.US)
                        val isBuy = when {
                            sideRaw.contains("BUY") || sideRaw == "0" -> true
                            sideRaw.contains("SELL") || sideRaw == "1" -> false
                            else -> true
                        }
                        val sideLabel = if (isBuy) "BUY" else "SELL"
                        val buyPrice = firstFiniteDouble(deal, "buy_price", "open_price", "price_open", "price", "volume")
                        val sellPrice = firstFiniteDouble(deal, "sell_price", "close_price", "price_close", "payout")
                        val profit = firstFiniteDouble(
                            deal,
                            "profit",
                            "net_pnl",
                            "pnl",
                            defaultVal = if (sellPrice != 0.0 || buyPrice != 0.0) sellPrice - buyPrice else 0.0
                        )
                        val epochRaw = deal.optLong("time", deal.optLong("timestamp", deal.optLong("close_time", 0L)))
                        val epochSec = if (epochRaw > 10_000_000_000L) epochRaw / 1000L else epochRaw
                        val timeText = deal.optString("time_str", "").ifBlank {
                            if (epochSec > 0L) {
                                synchronized(dateFormatter) { dateFormatter.format(Date(epochSec * 1000L)) }
                            } else {
                                deal.optString("time", "--").take(19)
                            }
                        }

                        trades.add(
                            ClosedTradeReportItem(
                                transactionId = deal.optLong("ticket", deal.optLong("deal", i.toLong() + 1L)),
                                contractId = deal.optLong("position_id", deal.optLong("order", i.toLong() + 1L)),
                                symbol = symbol,
                                sideLabel = sideLabel,
                                isBuySide = isBuy,
                                buyPrice = buyPrice,
                                sellPrice = sellPrice,
                                netPnl = profit,
                                timestampEpochSec = epochSec,
                                formattedTime = timeText,
                                currency = deal.optString("currency", currency).ifBlank { currency }
                            )
                        )
                    }
                    Mt5HistoryResult.Success(trades)
                }
            } catch (e: Exception) {
                Log.e(TAG, "GET /history failed", e)
                Mt5HistoryResult.Error(e.localizedMessage ?: "Failed to load MT5 history.")
            }
        }

    private fun parseDealsArray(bodyText: String): JSONArray {
        val trimmed = bodyText.trim()
        if (trimmed.isEmpty()) return JSONArray()
        if (trimmed.startsWith("[")) return JSONArray(trimmed)
        val root = JSONObject(trimmed)
        return root.optJSONArray("deals")
            ?: root.optJSONArray("history")
            ?: root.optJSONArray("trades")
            ?: root.optJSONArray("transactions")
            ?: root.optJSONArray("data")
            ?: JSONArray()
    }

    private fun parseIsDemo(data: JSONObject, server: String, fallback: Boolean): Boolean {
        if (data.has("is_demo")) return data.optBoolean("is_demo", fallback)
        if (data.has("demo")) return data.optBoolean("demo", fallback)
        val mode = data.optString("account_type", data.optString("trade_mode", data.optString("mode", "")))
            .uppercase(Locale.US)
        return when {
            mode.contains("DEMO") || mode.contains("VIRTUAL") || mode == "0" -> true
            mode.contains("REAL") || mode.contains("LIVE") || mode == "2" -> false
            server.contains("demo", ignoreCase = true) || server.contains("trial", ignoreCase = true) -> true
            server.contains("real", ignoreCase = true) || server.contains("live", ignoreCase = true) -> false
            else -> fallback
        }
    }

    private fun firstFiniteDouble(obj: JSONObject, vararg keys: String, defaultVal: Double = 0.0): Double {
        for (key in keys) {
            if (obj.has(key) && !obj.isNull(key)) {
                val value = obj.optDouble(key, Double.NaN)
                if (!value.isNaN()) return value
            }
        }
        return defaultVal
    }

    private fun extractErrorMessage(bodyText: String): String? {
        return try {
            if (bodyText.isBlank()) null
            else {
                val json = JSONObject(bodyText)
                json.optString("error", json.optString("detail", json.optString("message", "")))
                    .takeIf { it.isNotBlank() }
            }
        } catch (_: Exception) {
            bodyText.take(120).takeIf { it.isNotBlank() }
        }
    }
}
