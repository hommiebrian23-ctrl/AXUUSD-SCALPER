package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object ApkReleaseHelper {

    private const val TAG = "ApkReleaseHelper"
    const val RELEASES_LATEST_PAGE_URL =
        "https://github.com/hommiebrian23-ctrl/AXUUSD-SCALPER/releases/latest"
    private const val GITHUB_API_LATEST_RELEASE =
        "https://api.github.com/repos/hommiebrian23-ctrl/AXUUSD-SCALPER/releases/latest"

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    /**
     * Queries GitHub's latest release API for the first .apk asset's browser_download_url,
     * falling back cleanly to the /releases/latest page if unavailable.
     */
    suspend fun resolveApkDownloadUrl(): String = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(GITHUB_API_LATEST_RELEASE)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "AXUUSD-SCALPER-Android")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext RELEASES_LATEST_PAGE_URL
                }
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return@withContext RELEASES_LATEST_PAGE_URL

                val json = JSONObject(body)
                val assets = json.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val name = asset.optString("name", "")
                        val downloadUrl = asset.optString("browser_download_url", "")
                        if (name.endsWith(".apk", ignoreCase = true) && downloadUrl.isNotBlank()) {
                            return@withContext downloadUrl
                        }
                    }
                }
                RELEASES_LATEST_PAGE_URL
            }
        } catch (e: Exception) {
            Log.w(TAG, "GitHub release API lookup fell back to releases page: ${e.message}")
            RELEASES_LATEST_PAGE_URL
        }
    }

    fun openDownloadUrl(context: Context, url: String): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open APK download URL", e)
            false
        }
    }
}
