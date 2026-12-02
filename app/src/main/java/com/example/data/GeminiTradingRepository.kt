package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiTradingRepo"
private const val MODEL_NAME = "gemini-3.8-flash"
private const val MAX_CHART_DIMENSION = 1440

class GeminiTradingRepository {

    private val analyzerModel by lazy {
        Firebase.ai.generativeModel(modelName = MODEL_NAME)
    }

    private val copilotModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            systemInstruction = content {
                text(
                    "You are AxuUsd Scalper Copilot, an expert institutional XAUUSD (Gold), " +
                        "MetaTrader 5 (MT5) mobile bridge (MetaApi Cloud, TradeLocker, Webhook EA), " +
                        "and Smart Money Concepts scalping assistant. Give concise, practical, " +
                        "structured answers."
                )
            }
        )
    }

    fun analyzeChartStream(
        pair: String,
        timeframe: String,
        chartBitmap: Bitmap?
    ): Flow<String> = flow {
        val prompt = buildString {
            append("Provide a concise, structured institutional SMC (Smart Money Concepts) scalp setup for ")
            append(pair)
            append(" on the ")
            append(timeframe)
            append(" timeframe. ")
            if (chartBitmap != null) {
                append("Analyze the attached chart screenshot price structure directly. ")
            }
            append(
                "Include clearly labeled sections: Market Bias, Key Order Block / Liquidity Sweep Zone, " +
                    "Entry Zone, TP1, TP2, Stop Loss, and Risk Note. Keep it sharp and readable on mobile."
            )
        }

        val inputContent = content {
            text(prompt)
            if (chartBitmap != null) {
                image(chartBitmap)
            }
        }

        val accumulated = StringBuilder()
        withTimeout(60_000L) {
            analyzerModel.generateContentStream(inputContent).collect { chunk ->
                val textChunk = chunk.text.orEmpty()
                if (textChunk.isNotEmpty()) {
                    accumulated.append(textChunk)
                    emit(accumulated.toString())
                }
            }
        }
    }

    fun sendCopilotMessageStream(
        history: List<CopilotMessage>,
        userMessage: String
    ): Flow<String> = flow {
        val chatHistory = history
            .filter { it.text.isNotBlank() && !it.isStreaming }
            .takeLast(10)
            .map { msg ->
                content(role = if (msg.isUser) "user" else "model") {
                    text(msg.text)
                }
            }

        val chat = copilotModel.startChat(history = chatHistory)
        val accumulated = StringBuilder()
        withTimeout(60_000L) {
            chat.sendMessageStream(userMessage).collect { chunk ->
                val textChunk = chunk.text.orEmpty()
                if (textChunk.isNotEmpty()) {
                    accumulated.append(textChunk)
                    emit(accumulated.toString())
                }
            }
        }
    }

    suspend fun decodeScaledBitmap(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }
            val srcWidth = boundsOptions.outWidth
            val srcHeight = boundsOptions.outHeight
            if (srcWidth <= 0 || srcHeight <= 0) return@withContext null

            var sampleSize = 1
            while (srcWidth / sampleSize > MAX_CHART_DIMENSION ||
                srcHeight / sampleSize > MAX_CHART_DIMENSION
            ) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode chart screenshot", e)
            null
        }
    }
}
