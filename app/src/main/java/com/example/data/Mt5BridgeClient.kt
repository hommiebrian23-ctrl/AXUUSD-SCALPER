package com.example.data

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class BridgeDispatchResult(
    val success: Boolean,
    val message: String,
    val isLiveNetworkCall: Boolean
)

class Mt5BridgeClient {
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun dispatchOrder(
        profile: Mt5CredentialProfile,
        side: TradeSide,
        symbol: String,
        lot: Double
    ): BridgeDispatchResult = withContext(Dispatchers.IO) {
        val bridgeId = profile.bridgeAccountOrUrl.trim()
        val token = profile.bridgeToken.trim()

        when (profile.bridgeArchitecture) {
            BridgeArchitecture.SANDBOX -> {
                BridgeDispatchResult(
                    success = true,
                    message = "[Sandbox] Simulated $side $lot $symbol locally",
                    isLiveNetworkCall = false
                )
            }

            BridgeArchitecture.META_API -> {
                if (bridgeId.isBlank() || token.isBlank()) {
                    return@withContext BridgeDispatchResult(
                        success = false,
                        message = "[MetaApi] Enter Account ID & Auth Token for live execution",
                        isLiveNetworkCall = false
                    )
                }
                try {
                    val encodedId = URLEncoder.encode(bridgeId, "UTF-8")
                    val url = "https://mt-client-api-v1.agiliumtrade.agiliumtrade.ai/users/current/accounts/$encodedId/trade"
                    val payload = JSONObject().apply {
                        put("actionType", if (side == TradeSide.BUY) "ORDER_TYPE_BUY" else "ORDER_TYPE_SELL")
                        put("symbol", symbol)
                        put("volume", lot)
                        put("comment", "AxuUsd Scalper Android")
                    }
                    val request = Request.Builder()
                        .url(url)
                        .addHeader("auth-token", token)
                        .post(payload.toString().toRequestBody(jsonMediaType))
                        .build()

                    httpClient.newCall(request).execute().use { response ->
                        if (response.isSuccessful) {
                            BridgeDispatchResult(
                                success = true,
                                message = "[MetaApi LIVE] Executed $side $lot $symbol (HTTP ${response.code})",
                                isLiveNetworkCall = true
                            )
                        } else {
                            BridgeDispatchResult(
                                success = false,
                                message = "[MetaApi] HTTP ${response.code} — verify Account ID & Token",
                                isLiveNetworkCall = true
                            )
                        }
                    }
                } catch (e: Exception) {
                    Log.e("Mt5BridgeClient", "MetaApi request failed", e)
                    BridgeDispatchResult(
                        success = false,
                        message = "[MetaApi] Network error: ${e.localizedMessage ?: "unreachable"}",
                        isLiveNetworkCall = true
                    )
                }
            }

            BridgeArchitecture.TRADE_LOCKER -> {
                if (bridgeId.isBlank() || token.isBlank()) {
                    return@withContext BridgeDispatchResult(
                        success = false,
                        message = "[TradeLocker] Enter Account Number & JWT Token for live routing",
                        isLiveNetworkCall = false
                    )
                }
                try {
                    val encodedId = URLEncoder.encode(bridgeId, "UTF-8")
                    val url = "https://demo.tradelocker.com/backend-api/trade/accounts/$encodedId/orders"
                    val payload = JSONObject().apply {
                        put("qty", lot)
                        put("side", side.name.lowercase())
                        put("type", "market")
                        put("tradableInstrumentId", symbol)
                    }
                    val request = Request.Builder()
                        .url(url)
                        .addHeader("Authorization", "Bearer $token")
                        .post(payload.toString().toRequestBody(jsonMediaType))
                        .build()
                    httpClient.newCall(request).execute().use { response ->
                        if (response.isSuccessful) {
                            BridgeDispatchResult(
                                success = true,
                                message = "[TradeLocker] Executed $side $lot $symbol (HTTP ${response.code})",
                                isLiveNetworkCall = true
                            )
                        } else {
                            BridgeDispatchResult(
                                success = false,
                                message = "[TradeLocker] HTTP ${response.code} — verify Account & JWT",
                                isLiveNetworkCall = true
                            )
                        }
                    }
                } catch (e: Exception) {
                    Log.e("Mt5BridgeClient", "TradeLocker request failed", e)
                    BridgeDispatchResult(
                        success = false,
                        message = "[TradeLocker] Network error: ${e.localizedMessage ?: "unreachable"}",
                        isLiveNetworkCall = true
                    )
                }
            }

            BridgeArchitecture.WEBHOOK -> {
                if (bridgeId.isBlank() || (!bridgeId.startsWith("https://") && !bridgeId.startsWith("http://"))) {
                    return@withContext BridgeDispatchResult(
                        success = false,
                        message = "[Webhook] Enter a valid https:// EA webhook URL",
                        isLiveNetworkCall = false
                    )
                }
                try {
                    val payload = JSONObject().apply {
                        put("action", side.name)
                        put("symbol", symbol)
                        put("lot", lot)
                        put("magic", 77910)
                    }
                    val reqBuilder = Request.Builder()
                        .url(bridgeId)
                        .post(payload.toString().toRequestBody(jsonMediaType))
                    if (token.isNotBlank()) {
                        reqBuilder.addHeader("Authorization", "Bearer $token")
                    }
                    httpClient.newCall(reqBuilder.build()).execute().use { response ->
                        if (response.isSuccessful) {
                            BridgeDispatchResult(
                                success = true,
                                message = "[Webhook LIVE] Dispatched $side $lot $symbol (HTTP ${response.code})",
                                isLiveNetworkCall = true
                            )
                        } else {
                            BridgeDispatchResult(
                                success = false,
                                message = "[Webhook] HTTP ${response.code} from VPS bridge",
                                isLiveNetworkCall = true
                            )
                        }
                    }
                } catch (e: Exception) {
                    Log.e("Mt5BridgeClient", "Webhook dispatch failed", e)
                    BridgeDispatchResult(
                        success = false,
                        message = "[Webhook] Error: ${e.localizedMessage ?: "unreachable"}",
                        isLiveNetworkCall = true
                    )
                }
            }
        }
    }
}
