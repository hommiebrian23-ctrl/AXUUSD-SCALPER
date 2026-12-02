package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

sealed interface DerivWsEvent {
    data object Connecting : DerivWsEvent
    data class Authorized(val account: DerivAccountInfo) : DerivWsEvent
    data class BalanceUpdated(val balance: Double, val currency: String) : DerivWsEvent
    data class TickReceived(val symbol: String, val quote: Double) : DerivWsEvent
    data class ContractOpened(val contract: OpenContract) : DerivWsEvent
    data class ContractUpdated(val contract: OpenContract) : DerivWsEvent
    data class ContractSettled(val contractId: Long, val profit: Double, val sellPrice: Double, val buyPrice: Double) : DerivWsEvent
    data class ProfitTableReceived(val trades: List<ClosedTradeReportItem>) : DerivWsEvent
    data class Pong(val latencyMs: Int) : DerivWsEvent
    data class ApiError(val msgType: String, val message: String) : DerivWsEvent
    data class Disconnected(val reason: String) : DerivWsEvent
}

class DerivWebSocketClient(
    private val onEvent: (DerivWsEvent) -> Unit
) {
    companion object {
        private const val TAG = "DerivWebSocketClient"
        const val DEFAULT_APP_ID = "1089"

        fun buildWsUrl(appId: String): String {
            val cleanId = appId.trim().ifBlank { DEFAULT_APP_ID }
            return "wss://ws.derivws.com/websockets/v3?app_id=$cleanId"
        }

        fun buildOAuthUrl(appId: String): String {
            val cleanId = appId.trim().ifBlank { DEFAULT_APP_ID }
            return "https://oauth.deriv.com/oauth2/authorize?app_id=$cleanId&l=EN&brand=deriv"
        }

        fun launchDerivOAuth(context: Context, appId: String): Boolean {
            return try {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(buildOAuthUrl(appId))).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                true
            } catch (e: Exception) {
                Log.e(TAG, "Could not launch Deriv OAuth", e)
                false
            }
        }
    }

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(25, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var webSocket: WebSocket? = null
    @Volatile
    private var lastPingSentAtMs: Long = 0L
    @Volatile
    private var activeCurrency: String = "USD"
    @Volatile
    private var currentTickSubId: String? = null
    private val dateFormatter = SimpleDateFormat("MMM dd, HH:mm:ss", Locale.US)

    fun connect(apiToken: String, appId: String = DEFAULT_APP_ID) {
        disconnect(notify = false)
        onEvent(DerivWsEvent.Connecting)

        val request = Request.Builder()
            .url(buildWsUrl(appId))
            .build()

        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                val authPayload = JSONObject().put("authorize", apiToken.trim())
                webSocket.send(authPayload.toString())
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                handleIncomingMessage(text)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                Log.e(TAG, "Deriv WebSocket failure", t)
                this@DerivWebSocketClient.webSocket = null
                onEvent(DerivWsEvent.Disconnected(t.localizedMessage ?: "Connection lost"))
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                this@DerivWebSocketClient.webSocket = null
                onEvent(DerivWsEvent.Disconnected(reason.ifBlank { "Closed ($code)" }))
            }
        })
    }

    fun disconnect(notify: Boolean = true) {
        currentTickSubId = null
        val ws = webSocket
        webSocket = null
        ws?.close(1000, "User disconnected")
        if (notify) {
            onEvent(DerivWsEvent.Disconnected("Disconnected"))
        }
    }

    fun sendPing() {
        lastPingSentAtMs = System.currentTimeMillis()
        sendJson(JSONObject().put("ping", 1))
    }

    fun subscribeBalance() {
        sendJson(JSONObject().put("balance", 1).put("subscribe", 1))
    }

    fun subscribeTicks(symbolCode: String) {
        currentTickSubId?.let { subId ->
            sendJson(JSONObject().put("forget", subId))
            currentTickSubId = null
        }
        sendJson(JSONObject().put("ticks", symbolCode).put("subscribe", 1))
    }

    /**
     * Fetches real historical trade data using Deriv's profit_table contract:
     * {"profit_table": 1, "description": 1, "limit": 25, "sort": "DESC"}
     */
    fun fetchProfitTable() {
        val payload = JSONObject()
            .put("profit_table", 1)
            .put("description", 1)
            .put("limit", 25)
            .put("sort", "DESC")
        sendJson(payload)
    }

    fun placeMultiplierOrder(
        symbolCode: String,
        side: TradeSide,
        stake: Double,
        currency: String,
        multiplier: Int = 100
    ) {
        val params = JSONObject()
            .put("amount", stake)
            .put("basis", "stake")
            .put("contract_type", side.derivMultiplierType)
            .put("currency", currency)
            .put("multiplier", multiplier)
            .put("symbol", symbolCode)

        val buyPayload = JSONObject()
            .put("buy", 1)
            .put("price", stake)
            .put("parameters", params)

        sendJson(buyPayload)
    }

    fun placeRiseFallOrder(
        symbolCode: String,
        side: TradeSide,
        stake: Double,
        currency: String,
        durationTicks: Int = 5
    ) {
        val params = JSONObject()
            .put("amount", stake)
            .put("basis", "stake")
            .put("contract_type", side.derivRiseFallType)
            .put("currency", currency)
            .put("duration", durationTicks)
            .put("duration_unit", "t")
            .put("symbol", symbolCode)

        val buyPayload = JSONObject()
            .put("buy", 1)
            .put("price", stake)
            .put("parameters", params)

        sendJson(buyPayload)
    }

    fun subscribeOpenContract(contractId: Long) {
        val payload = JSONObject()
            .put("proposal_open_contract", 1)
            .put("contract_id", contractId)
            .put("subscribe", 1)
        sendJson(payload)
    }

    fun sellContract(contractId: Long) {
        val payload = JSONObject()
            .put("sell", contractId)
            .put("price", 0)
        sendJson(payload)
    }

    private fun sendJson(json: JSONObject) {
        val ws = webSocket ?: return
        ws.send(json.toString())
    }

    private fun handleIncomingMessage(raw: String) {
        try {
            val json = JSONObject(raw)
            val msgType = json.optString("msg_type", "")

            if (json.has("error")) {
                val errorObj = json.getJSONObject("error")
                val errMsg = errorObj.optString("message", "Deriv API error")
                onEvent(DerivWsEvent.ApiError(msgType, errMsg))
                return
            }

            when (msgType) {
                "authorize" -> {
                    val auth = json.getJSONObject("authorize")
                    val currency = auth.optString("currency", "USD")
                    activeCurrency = currency
                    val account = DerivAccountInfo(
                        loginId = auth.optString("loginid", ""),
                        isVirtual = auth.optInt("is_virtual", 0) == 1,
                        currency = currency,
                        balance = auth.optDouble("balance", 0.0),
                        email = auth.optString("email", "")
                    )
                    onEvent(DerivWsEvent.Authorized(account))
                }

                "balance" -> {
                    val bal = json.getJSONObject("balance")
                    val currency = bal.optString("currency", activeCurrency)
                    activeCurrency = currency
                    onEvent(
                        DerivWsEvent.BalanceUpdated(
                            balance = bal.optDouble("balance", 0.0),
                            currency = currency
                        )
                    )
                }

                "tick" -> {
                    val tick = json.getJSONObject("tick")
                    val subId = json.optJSONObject("subscription")?.optString("id")
                    if (!subId.isNullOrBlank()) {
                        currentTickSubId = subId
                    }
                    onEvent(
                        DerivWsEvent.TickReceived(
                            symbol = tick.optString("symbol", ""),
                            quote = tick.optDouble("quote", 0.0)
                        )
                    )
                }

                "ping" -> {
                    val latency = if (lastPingSentAtMs > 0L) {
                        (System.currentTimeMillis() - lastPingSentAtMs).toInt().coerceAtLeast(1)
                    } else {
                        18
                    }
                    onEvent(DerivWsEvent.Pong(latency))
                }

                "buy" -> {
                    val buy = json.getJSONObject("buy")
                    val contractId = buy.optLong("contract_id", 0L)
                    val buyPrice = buy.optDouble("buy_price", 0.0)
                    val shortcode = buy.optString("shortcode", "")
                    val symbolCode = extractSymbolCodeFromShortcode(shortcode)
                    val side = if (shortcode.startsWith("PUT", ignoreCase = true) ||
                        shortcode.contains("MULTDOWN", ignoreCase = true)
                    ) {
                        TradeSide.SELL
                    } else {
                        TradeSide.BUY
                    }
                    if (contractId > 0L) {
                        val contract = OpenContract(
                            contractId = contractId,
                            symbolCode = symbolCode,
                            symbolName = friendlySymbolName(symbolCode),
                            side = side,
                            stake = buyPrice,
                            entrySpot = 0.0,
                            currentSpot = 0.0,
                            profit = 0.0,
                            currency = activeCurrency
                        )
                        onEvent(DerivWsEvent.ContractOpened(contract))
                        subscribeOpenContract(contractId)
                    }
                }

                "proposal_open_contract" -> {
                    val poc = json.optJSONObject("proposal_open_contract") ?: return
                    val contractId = poc.optLong("contract_id", 0L)
                    if (contractId == 0L) return

                    val isSold = poc.optInt("is_sold", 0) == 1
                    val buyPrice = poc.optDouble("buy_price", 0.0)
                    val sellPrice = poc.optDouble("sell_price", poc.optDouble("bid_price", 0.0))
                    val profit = poc.optDouble("profit", sellPrice - buyPrice)

                    if (isSold) {
                        onEvent(
                            DerivWsEvent.ContractSettled(
                                contractId = contractId,
                                profit = profit,
                                sellPrice = sellPrice,
                                buyPrice = buyPrice
                            )
                        )
                    } else {
                        val underlying = poc.optString("underlying", "")
                        val contractType = poc.optString("contract_type", "MULTUP")
                        val side = if (contractType.contains("PUT", ignoreCase = true) ||
                            contractType.contains("DOWN", ignoreCase = true)
                        ) {
                            TradeSide.SELL
                        } else {
                            TradeSide.BUY
                        }
                        onEvent(
                            DerivWsEvent.ContractUpdated(
                                OpenContract(
                                    contractId = contractId,
                                    symbolCode = underlying,
                                    symbolName = friendlySymbolName(underlying),
                                    side = side,
                                    stake = buyPrice,
                                    entrySpot = poc.optDouble("entry_spot", 0.0),
                                    currentSpot = poc.optDouble("current_spot", 0.0),
                                    profit = profit,
                                    currency = poc.optString("currency", activeCurrency),
                                    isValidToSell = poc.optInt("is_valid_to_sell", 0) == 1
                                )
                            )
                        )
                    }
                }

                "sell" -> {
                    val sellObj = json.optJSONObject("sell") ?: return
                    val contractId = sellObj.optLong("contract_id", 0L)
                    val soldFor = sellObj.optDouble("sold_for", 0.0)
                    if (contractId > 0L) {
                        onEvent(
                            DerivWsEvent.ContractSettled(
                                contractId = contractId,
                                profit = 0.0,
                                sellPrice = soldFor,
                                buyPrice = 0.0
                            )
                        )
                    }
                }

                "profit_table" -> {
                    val tableObj = json.optJSONObject("profit_table")
                    val transactions = tableObj?.optJSONArray("transactions")
                    val parsed = mutableListOf<ClosedTradeReportItem>()
                    if (transactions != null) {
                        for (i in 0 until transactions.length()) {
                            val tx = transactions.optJSONObject(i) ?: continue
                            val buyPrice = tx.optDouble("buy_price", 0.0)
                            val sellPrice = tx.optDouble("sell_price", 0.0)
                            val netPnl = sellPrice - buyPrice
                            val shortcode = tx.optString("shortcode", "")
                            val longcode = tx.optString("longcode", "")
                            val symbolCode = extractSymbolCodeFromShortcode(shortcode)
                            val symbolName = if (symbolCode.isNotBlank()) {
                                friendlySymbolName(symbolCode)
                            } else {
                                longcode.take(20).ifBlank { "Contract" }
                            }
                            val (sideLabel, isBuy) = parseSideFromShortcode(shortcode, longcode)
                            val epochSec = tx.optLong("sell_time", tx.optLong("purchase_time", 0L))
                            val formattedTime = if (epochSec > 0L) {
                                synchronized(dateFormatter) {
                                    dateFormatter.format(Date(epochSec * 1000L))
                                }
                            } else {
                                "--"
                            }

                            parsed.add(
                                ClosedTradeReportItem(
                                    transactionId = tx.optLong("transaction_id", i.toLong()),
                                    contractId = tx.optLong("contract_id", 0L),
                                    symbol = symbolName,
                                    sideLabel = sideLabel,
                                    isBuySide = isBuy,
                                    buyPrice = buyPrice,
                                    sellPrice = sellPrice,
                                    netPnl = netPnl,
                                    timestampEpochSec = epochSec,
                                    formattedTime = formattedTime,
                                    currency = activeCurrency
                                )
                            )
                        }
                    }
                    onEvent(DerivWsEvent.ProfitTableReceived(parsed))
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing Deriv WS message", e)
        }
    }

    private fun extractSymbolCodeFromShortcode(shortcode: String): String {
        if (shortcode.isBlank()) return ""
        val parts = shortcode.split("_")
        if (parts.size < 2) return shortcode
        return if (parts[1] == "R" && parts.size >= 3) {
            "R_${parts[2]}"
        } else if (parts[1] == "1HZ" && parts.size >= 3) {
            "1HZ${parts[2]}"
        } else {
            parts[1]
        }
    }

    private fun parseSideFromShortcode(shortcode: String, longcode: String): Pair<String, Boolean> {
        val upper = shortcode.uppercase(Locale.US)
        return when {
            upper.startsWith("CALL") || upper.startsWith("MULTUP") || upper.startsWith("CALLE") ->
                "BUY" to true
            upper.startsWith("PUT") || upper.startsWith("MULTDOWN") || upper.startsWith("PUTE") ->
                "SELL" to false
            upper.startsWith("DIGITOVER") || upper.startsWith("DIGITMATCH") || upper.startsWith("DIGITEVEN") ->
                "BUY" to true
            upper.startsWith("DIGITUNDER") || upper.startsWith("DIGITDIFF") || upper.startsWith("DIGITODD") ->
                "SELL" to false
            longcode.contains("higher", ignoreCase = true) || longcode.contains("rise", ignoreCase = true) ->
                "BUY" to true
            else ->
                "SELL" to false
        }
    }

    private fun friendlySymbolName(code: String): String {
        DERIV_SYMBOLS.firstOrNull { it.code.equals(code, ignoreCase = true) }?.let {
            return it.displayName
        }
        return when {
            code.startsWith("frx", ignoreCase = true) -> code.removePrefix("frx")
            code.startsWith("cry", ignoreCase = true) -> code.removePrefix("cry")
            else -> code.ifBlank { "Deriv" }
        }
    }
}
