package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import org.json.JSONObject

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String? = null,
    val email: String? = null,
    val activeProvider: String = "DERIV",
    val activeMt5AccountId: String? = null,
    val mt5BackendUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(): Map<String, Any> {
        val safeProvider = when (activeProvider.uppercase()) {
            "TICKERALL", "MT5" -> "TICKERALL"
            else -> "DERIV"
        }
        val raw = mutableMapOf<String, Any?>(
            "userId" to userId,
            "displayName" to displayName?.take(100),
            "email" to email?.take(180),
            "activeProvider" to safeProvider,
            "activeMt5AccountId" to activeMt5AccountId?.takeIf { it.isNotBlank() }?.take(128),
            "mt5BackendUrl" to mt5BackendUrl?.takeIf { it.isNotBlank() }?.take(300),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("userId", userId)
        put("displayName", displayName ?: "")
        put("email", email ?: "")
        put("activeProvider", activeProvider)
        put("activeMt5AccountId", activeMt5AccountId ?: "")
        put("mt5BackendUrl", mt5BackendUrl ?: "")
    }
}

@Keep
@IgnoreExtraProperties
data class Mt5AccountMetadata(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tickerallAccountId: String? = null,
    val platform: String = "mt5",
    val terminalType: String = "MOBILE",
    val brokerName: String = "",
    val accountNumberMasked: String = "",
    val accountNumberLast4: String = "",
    val server: String = "",
    val environment: String = "DEMO",
    val connectionStatus: String = "DISCONNECTED",
    val lastError: String? = null,
    val testModePassed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> {
        val env = if (environment.uppercase() == "LIVE") "LIVE" else "DEMO"
        val status = when (connectionStatus.uppercase()) {
            "CONNECTED", "ERROR" -> connectionStatus.uppercase()
            else -> "DISCONNECTED"
        }
        val safePlatform = if (platform.lowercase() == "mt4") "mt4" else "mt5"
        val raw = mutableMapOf<String, Any?>(
            "userId" to ownerUid,
            "tickerallAccountId" to tickerallAccountId?.takeIf { it.isNotBlank() }?.take(128),
            "platform" to safePlatform,
            "terminalType" to "MOBILE",
            "brokerName" to brokerName.trim().take(80),
            "accountNumberMasked" to accountNumberMasked.trim().take(32),
            "accountNumberLast4" to accountNumberLast4.trim().take(6),
            "server" to server.trim().take(120),
            "environment" to env,
            "connectionStatus" to status,
            "lastError" to lastError?.takeIf { it.isNotBlank() }?.take(300),
            "testModePassed" to testModePassed,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("tickerallAccountId", tickerallAccountId ?: "")
        put("platform", platform)
        put("terminalType", terminalType)
        put("brokerName", brokerName)
        put("accountNumberMasked", accountNumberMasked)
        put("accountNumberLast4", accountNumberLast4)
        put("server", server)
        put("environment", environment)
        put("connectionStatus", connectionStatus)
        put("lastError", lastError ?: "")
        put("testModePassed", testModePassed)
    }
}

@Keep
@IgnoreExtraProperties
data class AccountRiskSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val provider: String = "TICKERALL",
    val accountKey: String = "",
    val maxDailyLoss: Double = 50.0,
    val dailyProfitTarget: Double = 150.0,
    val riskPercent: Double = 1.0,
    val maxOpenPositions: Long = 3L,
    val defaultLotSize: Double = 0.01,
    val stopLossPoints: Double = 250.0,
    val takeProfitPoints: Double = 500.0,
    val trailingStopPoints: Double = 0.0,
    val emergencyStopActive: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(ownerUid: String, safeKey: String): Map<String, Any> {
        val safeProvider = if (provider.uppercase() == "DERIV") "DERIV" else "TICKERALL"
        return mapOf(
            "userId" to ownerUid,
            "provider" to safeProvider,
            "accountKey" to safeKey,
            "maxDailyLoss" to maxDailyLoss.coerceIn(0.0, 10_000_000.0),
            "dailyProfitTarget" to dailyProfitTarget.coerceIn(0.0, 10_000_000.0),
            "riskPercent" to riskPercent.coerceIn(0.0, 100.0),
            "maxOpenPositions" to maxOpenPositions.coerceIn(1L, 100L),
            "defaultLotSize" to defaultLotSize.coerceIn(0.01, 500.0),
            "stopLossPoints" to stopLossPoints.coerceIn(0.0, 1_000_000.0),
            "takeProfitPoints" to takeProfitPoints.coerceIn(0.0, 1_000_000.0),
            "trailingStopPoints" to trailingStopPoints.coerceIn(0.0, 1_000_000.0),
            "emergencyStopActive" to emergencyStopActive,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
    }

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "maxDailyLoss" to maxDailyLoss.coerceIn(0.0, 10_000_000.0),
        "dailyProfitTarget" to dailyProfitTarget.coerceIn(0.0, 10_000_000.0),
        "riskPercent" to riskPercent.coerceIn(0.0, 100.0),
        "maxOpenPositions" to maxOpenPositions.coerceIn(1L, 100L),
        "defaultLotSize" to defaultLotSize.coerceIn(0.01, 500.0),
        "stopLossPoints" to stopLossPoints.coerceIn(0.0, 1_000_000.0),
        "takeProfitPoints" to takeProfitPoints.coerceIn(0.0, 1_000_000.0),
        "trailingStopPoints" to trailingStopPoints.coerceIn(0.0, 1_000_000.0),
        "emergencyStopActive" to emergencyStopActive,
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("provider", provider)
        put("accountKey", accountKey)
        put("maxDailyLoss", maxDailyLoss)
        put("dailyProfitTarget", dailyProfitTarget)
        put("riskPercent", riskPercent)
        put("maxOpenPositions", maxOpenPositions)
        put("defaultLotSize", defaultLotSize)
        put("stopLossPoints", stopLossPoints)
        put("takeProfitPoints", takeProfitPoints)
        put("trailingStopPoints", trailingStopPoints)
        put("emergencyStopActive", emergencyStopActive)
    }
}

@Keep
@IgnoreExtraProperties
data class VerificationRun(
    @DocumentId val id: String = "",
    val userId: String = "",
    val accountKey: String = "",
    val derivLoginPassed: Boolean = false,
    val derivTradePassed: Boolean = false,
    val mt5DemoConnectPassed: Boolean = false,
    val mt5AccountInfoPassed: Boolean = false,
    val mt5PricePassed: Boolean = false,
    val mt5DemoOrderPassed: Boolean = false,
    val mt5PositionMonitorPassed: Boolean = false,
    val mt5ReconnectPassed: Boolean = false,
    val allPassed: Boolean = false,
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "accountKey" to accountKey.trim().take(128).ifBlank { "default" },
        "derivLoginPassed" to derivLoginPassed,
        "derivTradePassed" to derivTradePassed,
        "mt5DemoConnectPassed" to mt5DemoConnectPassed,
        "mt5AccountInfoPassed" to mt5AccountInfoPassed,
        "mt5PricePassed" to mt5PricePassed,
        "mt5DemoOrderPassed" to mt5DemoOrderPassed,
        "mt5PositionMonitorPassed" to mt5PositionMonitorPassed,
        "mt5ReconnectPassed" to mt5ReconnectPassed,
        "allPassed" to allPassed,
        "summary" to summary.take(500),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("accountKey", accountKey)
        put("derivLoginPassed", derivLoginPassed)
        put("derivTradePassed", derivTradePassed)
        put("mt5DemoConnectPassed", mt5DemoConnectPassed)
        put("mt5AccountInfoPassed", mt5AccountInfoPassed)
        put("mt5PricePassed", mt5PricePassed)
        put("mt5DemoOrderPassed", mt5DemoOrderPassed)
        put("mt5PositionMonitorPassed", mt5PositionMonitorPassed)
        put("mt5ReconnectPassed", mt5ReconnectPassed)
        put("allPassed", allPassed)
        put("summary", summary)
    }
}
