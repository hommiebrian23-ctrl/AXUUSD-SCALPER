package com.example.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent

object ShareLinkHelper {

    const val LIVE_APP_URL =
        "https://ais-pre-536sdux7hwa3qhkjvh4ufs-256890206207.europe-west2.run.app"

    fun shareAppLink(context: Context): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "AXUUSD_SCALPER — Deriv Auto Scalper")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Open AXUUSD_SCALPER (Deriv WebSocket Auto Scalper & AI Analyzer):\n$LIVE_APP_URL"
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
        clipboard.setPrimaryClip(ClipData.newPlainText("AXUUSD_SCALPER Link", LIVE_APP_URL))
    }
}
