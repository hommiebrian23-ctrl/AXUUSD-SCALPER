package com.example.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent

object ShareLinkHelper {

    const val LIVE_APP_URL =
        "https://github.com/hommiebrian23-ctrl/AXUUSD-SCALPER/releases/latest/download/AxuUsd_Scalper.apk"

    fun shareAppLink(context: Context): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "AXUUSD_SCALPER — Android APK Download")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Download & install AXUUSD_SCALPER (Dual-Engine Deriv & PC MT5 Scalper) on Android:\n$LIVE_APP_URL"
                )
            }
            context.startActivity(Intent.createChooser(intent, "Share AXUUSD_SCALPER"))
            true
        } catch (_: Exception) {
            copyAppLink(context)
            false
        }
    }

    fun copyAppLink(context: Context) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("AXUUSD_SCALPER APK Link", LIVE_APP_URL))
    }
}
