package com.example.data

import android.app.DownloadManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.webkit.URLUtil
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

object AppDownloadManager {

    private const val TAG = "AppDownloadManager"

    // Live Shared App URL provided by the AI Studio environment
    const val DEFAULT_SHARED_APP_URL =
        "https://ais-pre-536sdux7hwa3qhkjvh4ufs-256890206207.europe-west2.run.app"

    private const val BUNDLED_HTML_ASSET = "axuusd_scalper_mobile_app.html"
    private const val STANDALONE_HTML_FILENAME = "AXUUSD_SCALPER_Android_App.html"
    private const val EXPORTED_APK_FILENAME = "AxuUsd_Scalper.apk"

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    /**
     * Converts common cloud share links (Google Drive, Dropbox) into direct-download URLs
     * so Android can download the file directly instead of returning a preview wrapper page.
     */
    fun normalizeDownloadUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return DEFAULT_SHARED_APP_URL

        val withScheme = if (!trimmed.startsWith("http://", ignoreCase = true) &&
            !trimmed.startsWith("https://", ignoreCase = true)
        ) {
            "https://$trimmed"
        } else {
            trimmed
        }

        // Google Drive share link: https://drive.google.com/file/d/<FILE_ID>/view?...
        val driveRegex = Regex("""https?://drive\.google\.com/file/d/([a-zA-Z0-9_-]+)""")
        val driveMatch = driveRegex.find(withScheme)
        if (driveMatch != null) {
            val fileId = driveMatch.groupValues[1]
            return "https://drive.google.com/uc?export=download&id=$fileId"
        }

        // Dropbox share link: change dl=0 to dl=1
        if (withScheme.contains("dropbox.com", ignoreCase = true)) {
            return when {
                withScheme.contains("dl=0") -> withScheme.replace("dl=0", "dl=1")
                withScheme.contains("dl=1") -> withScheme
                withScheme.contains("?") -> "$withScheme&dl=1"
                else -> "$withScheme?dl=1"
            }
        }

        return withScheme
    }

    suspend fun verifySharedLink(rawUrl: String): DownloadUiState = withContext(Dispatchers.IO) {
        val normalized = normalizeDownloadUrl(rawUrl)
        try {
            val headRequest = Request.Builder()
                .url(normalized)
                .head()
                .header("User-Agent", "AxuUsdScalper-Android/3.7")
                .build()

            httpClient.newCall(headRequest).execute().use { resp ->
                if (resp.isSuccessful) {
                    val contentType = resp.header("Content-Type") ?: "application/octet-stream"
                    val contentLength = resp.header("Content-Length")?.toLongOrNull() ?: -1L
                    val isDirect = !contentType.contains("text/html", ignoreCase = true) ||
                        normalized.endsWith(".html", ignoreCase = true)
                    return@withContext DownloadUiState.LinkVerified(
                        resolvedUrl = resp.request.url.toString(),
                        contentType = contentType.substringBefore(";").trim(),
                        contentLengthBytes = contentLength,
                        isDirectDownloadable = isDirect
                    )
                }
            }

            // Some servers reject HEAD; fall back to a ranged GET check
            val getRequest = Request.Builder()
                .url(normalized)
                .get()
                .header("Range", "bytes=0-1023")
                .header("User-Agent", "AxuUsdScalper-Android/3.7")
                .build()

            httpClient.newCall(getRequest).execute().use { resp ->
                if (resp.isSuccessful || resp.code == 206) {
                    val contentType = resp.header("Content-Type") ?: "application/octet-stream"
                    val contentLength = resp.header("Content-Length")?.toLongOrNull() ?: -1L
                    DownloadUiState.LinkVerified(
                        resolvedUrl = resp.request.url.toString(),
                        contentType = contentType.substringBefore(";").trim(),
                        contentLengthBytes = contentLength,
                        isDirectDownloadable = true
                    )
                } else {
                    DownloadUiState.Error("Shared link returned HTTP ${resp.code}. Check sharing permissions.")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Link check failed", e)
            DownloadUiState.Error("Could not reach link: ${e.localizedMessage ?: "Network unavailable"}")
        }
    }

    /**
     * Downloads the resource at [rawUrl] using OkHttp with live byte progress and writes it
     * directly to Android's Downloads folder (MediaStore on API 29+, zero permissions needed)
     * plus a FileProvider shareable copy for instant Open / Share actions.
     */
    suspend fun downloadFromSharedLink(
        context: Context,
        rawUrl: String,
        onProgress: (fileName: String, bytesRead: Long, totalBytes: Long) -> Unit
    ): DownloadUiState = withContext(Dispatchers.IO) {
        val normalizedUrl = normalizeDownloadUrl(rawUrl)
        try {
            val request = Request.Builder()
                .url(normalizedUrl)
                .get()
                .header("User-Agent", "AxuUsdScalper-Android/3.7")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext DownloadUiState.Error(
                        "Download failed (HTTP ${response.code}). Verify the shared link is public."
                    )
                }

                val body = response.body
                    ?: return@withContext DownloadUiState.Error("Empty response body from shared link.")

                val contentDisposition = response.header("Content-Disposition")
                val rawMime = response.header("Content-Type")?.substringBefore(";")?.trim()
                    ?: "application/octet-stream"
                val finalUrl = response.request.url.toString()

                var guessedName = URLUtil.guessFileName(finalUrl, contentDisposition, rawMime)
                    .ifBlank { "AxuUsd_Scalper_Download" }

                val mimeType = when {
                    guessedName.endsWith(".apk", ignoreCase = true) ->
                        "application/vnd.android.package-archive"
                    rawMime.contains("html", ignoreCase = true) -> {
                        if (!guessedName.endsWith(".html", ignoreCase = true)) {
                            guessedName = STANDALONE_HTML_FILENAME
                        }
                        "text/html"
                    }
                    else -> rawMime
                }

                val totalBytes = body.contentLength()
                val cacheDir = File(context.cacheDir, "downloads").apply { mkdirs() }
                val cacheFile = File(cacheDir, guessedName)

                var downloadedBytes = 0L
                body.byteStream().use { input ->
                    FileOutputStream(cacheFile).use { output ->
                        val buffer = ByteArray(8192)
                        var read = input.read(buffer)
                        var lastEmit = 0L
                        while (read != -1) {
                            output.write(buffer, 0, read)
                            downloadedBytes += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmit > 80L) {
                                onProgress(guessedName, downloadedBytes, totalBytes)
                                lastEmit = now
                            }
                            read = input.read(buffer)
                        }
                        output.flush()
                    }
                }
                onProgress(guessedName, downloadedBytes, totalBytes.coerceAtLeast(downloadedBytes))

                val shareUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    cacheFile
                )

                val savedDownloadUri = saveFileToSystemDownloads(
                    context = context,
                    sourceFile = cacheFile,
                    displayName = guessedName,
                    mimeType = mimeType
                )

                val locationLabel = if (savedDownloadUri != null) {
                    "Downloads/$guessedName"
                } else {
                    "App Cache/$guessedName (Tap Share to save)"
                }

                DownloadUiState.Completed(
                    fileName = guessedName,
                    savedLocationLabel = locationLabel,
                    fileUri = savedDownloadUri ?: shareUri,
                    shareUri = shareUri,
                    mimeType = mimeType,
                    sizeBytes = downloadedBytes
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Download failed", e)
            DownloadUiState.Error("Download failed: ${e.localizedMessage ?: "Check connection & link"}")
        }
    }

    /**
     * Saves the bundled standalone AXUUSD_SCALPER HTML mobile app directly into Android's
     * Downloads folder (zero permissions required via MediaStore.Downloads on API 29+).
     */
    suspend fun saveBundledStandaloneApp(context: Context): DownloadUiState =
        withContext(Dispatchers.IO) {
            try {
                val exportDir = File(context.filesDir, "exports").apply { mkdirs() }
                val exportFile = File(exportDir, STANDALONE_HTML_FILENAME)

                context.assets.open(BUNDLED_HTML_ASSET).use { input ->
                    FileOutputStream(exportFile).use { output ->
                        input.copyTo(output)
                    }
                }

                val shareUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    exportFile
                )

                val downloadUri = saveFileToSystemDownloads(
                    context = context,
                    sourceFile = exportFile,
                    displayName = STANDALONE_HTML_FILENAME,
                    mimeType = "text/html"
                )

                DownloadUiState.Completed(
                    fileName = STANDALONE_HTML_FILENAME,
                    savedLocationLabel = if (downloadUri != null) {
                        "Downloads/$STANDALONE_HTML_FILENAME"
                    } else {
                        "App Exports/$STANDALONE_HTML_FILENAME"
                    },
                    fileUri = downloadUri ?: shareUri,
                    shareUri = shareUri,
                    mimeType = "text/html",
                    sizeBytes = exportFile.length()
                )
            } catch (e: Exception) {
                Log.e(TAG, "Failed to save standalone app file", e)
                DownloadUiState.Error("Export failed: ${e.localizedMessage ?: "Unknown error"}")
            }
        }

    /**
     * Exports a copy of this installed Android app's APK directly to Android Downloads and
     * prepares a FileProvider URI so the user can share or back up the real Android .apk file.
     */
    suspend fun exportInstalledApk(context: Context): DownloadUiState =
        withContext(Dispatchers.IO) {
            try {
                val apkSource = File(context.applicationInfo.sourceDir)
                if (!apkSource.exists()) {
                    return@withContext DownloadUiState.Error("Installed APK source not accessible.")
                }

                val exportDir = File(context.filesDir, "exports").apply { mkdirs() }
                val exportFile = File(exportDir, EXPORTED_APK_FILENAME)

                FileInputStream(apkSource).use { input ->
                    FileOutputStream(exportFile).use { output ->
                        input.copyTo(output)
                    }
                }

                val apkMime = "application/vnd.android.package-archive"
                val shareUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    exportFile
                )

                val downloadUri = saveFileToSystemDownloads(
                    context = context,
                    sourceFile = exportFile,
                    displayName = EXPORTED_APK_FILENAME,
                    mimeType = apkMime
                )

                DownloadUiState.Completed(
                    fileName = EXPORTED_APK_FILENAME,
                    savedLocationLabel = if (downloadUri != null) {
                        "Downloads/$EXPORTED_APK_FILENAME"
                    } else {
                        "App Exports/$EXPORTED_APK_FILENAME"
                    },
                    fileUri = downloadUri ?: shareUri,
                    shareUri = shareUri,
                    mimeType = apkMime,
                    sizeBytes = exportFile.length()
                )
            } catch (e: Exception) {
                Log.e(TAG, "Failed to export APK", e)
                DownloadUiState.Error("APK export failed: ${e.localizedMessage ?: "Unknown error"}")
            }
        }

    private fun saveFileToSystemDownloads(
        context: Context,
        sourceFile: File,
        displayName: String,
        mimeType: String
    ): Uri? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, displayName)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType)
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return null

                resolver.openOutputStream(itemUri)?.use { out ->
                    FileInputStream(sourceFile).use { input ->
                        input.copyTo(out)
                    }
                }

                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(itemUri, values, null, null)
                itemUri
            } catch (e: Exception) {
                Log.w(TAG, "MediaStore download save fallback", e)
                null
            }
        } else {
            null
        }
    }

    fun copyLinkToClipboard(context: Context, url: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("AxuUsd Scalper Link", url))
    }

    fun shareAccessLink(context: Context, url: String) {
        val normalized = normalizeDownloadUrl(url)
        val shareText = buildString {
            appendLine("Access & Download AxuUsd Scalper (MT5 Auto Scalper):")
            appendLine(normalized)
            appendLine()
            append("Open on Android to run or download the app directly.")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "AxuUsd Scalper — Android App Download Link")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(intent, "Share AxuUsd Scalper Link"))
    }

    fun openUrlInBrowser(context: Context, url: String): Boolean {
        return try {
            val normalized = normalizeDownloadUrl(url)
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Could not open URL", e)
            false
        }
    }

    fun shareFileUri(context: Context, uri: Uri, mimeType: String, title: String): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share $title"))
            true
        } catch (e: Exception) {
            Log.e(TAG, "Could not share file URI", e)
            false
        }
    }

    fun openFileUri(context: Context, uri: Uri, mimeType: String): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Open Downloaded File"))
            true
        } catch (e: Exception) {
            Log.e(TAG, "Could not open file URI", e)
            false
        }
    }

    fun openSystemDownloadsFolder(context: Context): Boolean {
        return try {
            val intent = Intent(DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Could not open Downloads app", e)
            false
        }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return when {
            mb >= 1.0 -> String.format("%.2f MB", mb)
            kb >= 1.0 -> String.format("%.1f KB", kb)
            else -> "$bytes B"
        }
    }
}
