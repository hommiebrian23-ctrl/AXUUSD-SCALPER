package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.AppDownloadManager
import com.example.data.DownloadUiState
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldBg
import com.example.ui.theme.EmeraldProfit
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLuminousPalette
import com.example.ui.theme.LocalScalperSurfaces
import com.example.ui.theme.RoseBg
import com.example.ui.theme.RoseLoss

@Composable
fun DownloadShareHubCard(
    sharedLink: String,
    downloadState: DownloadUiState,
    onSharedLinkChange: (String) -> Unit,
    onResetDefaultLink: () -> Unit,
    onVerifyLink: () -> Unit,
    onDownloadFromLink: () -> Unit,
    onSaveStandaloneApp: () -> Unit,
    onExportNativeApk: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val surfaces = LocalScalperSurfaces.current
    val palette = LocalLuminousPalette.current

    ScalperCard(
        modifier = modifier,
        activeHighlight = downloadState is DownloadUiState.Completed
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                LuminousOrbIcon(
                    icon = Icons.Filled.Download,
                    contentDescription = null,
                    size = 34.dp,
                    iconSize = 18.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(R.string.download_hub_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = surfaces.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.download_hub_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = surfaces.textSecondary
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = EmeraldBg,
                border = BorderStroke(1.dp, EmeraldProfit.copy(alpha = 0.45f))
            ) {
                Text(
                    text = "ANDROID",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = EmeraldProfit,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Shared Link Input & Direct Link Normalizer
        ScalperInsetBox(
            modifier = Modifier.fillMaxWidth(),
            activeBorder = downloadState is DownloadUiState.LinkVerified
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.download_link_label).uppercase(),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = surfaces.textSecondary
                )
                Text(
                    text = stringResource(R.string.action_reset_link),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.accent,
                    modifier = Modifier
                        .clickable(onClick = onResetDefaultLink)
                        .testTag("reset_shared_link_button")
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Filled.Link,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                BasicTextField(
                    value = sharedLink,
                    onValueChange = onSharedLinkChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.5.sp,
                        color = surfaces.textPrimary
                    ),
                    cursorBrush = SolidColor(palette.accent),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("shared_link_input")
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.download_link_helper),
            style = MaterialTheme.typography.labelSmall,
            color = surfaces.textMuted
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Quick Share / Copy / Test / Open Browser row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CompactActionChip(
                text = stringResource(R.string.action_share_link),
                icon = Icons.Filled.Share,
                accentColor = palette.accent,
                onClick = {
                    AppDownloadManager.shareAccessLink(context, sharedLink)
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("share_access_link_button")
            )
            CompactActionChip(
                text = stringResource(R.string.action_copy_link),
                icon = Icons.Filled.ContentCopy,
                accentColor = surfaces.textPrimary,
                onClick = {
                    AppDownloadManager.copyLinkToClipboard(
                        context,
                        AppDownloadManager.normalizeDownloadUrl(sharedLink)
                    )
                    onNotify("Shared download link copied!")
                },
                modifier = Modifier
                    .weight(0.85f)
                    .testTag("copy_shared_link_button")
            )
            CompactActionChip(
                text = stringResource(R.string.action_verify_link),
                icon = Icons.Filled.Verified,
                accentColor = EmeraldProfit,
                onClick = onVerifyLink,
                modifier = Modifier
                    .weight(0.95f)
                    .testTag("verify_shared_link_button")
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // PRIMARY WORKING DOWNLOAD BUTTON VIA SHARED LINK
        LuminousGradientButton(
            text = if (downloadState is DownloadUiState.Downloading) {
                "Downloading..."
            } else {
                stringResource(R.string.action_download_via_link)
            },
            icon = Icons.Filled.Download,
            enabled = downloadState !is DownloadUiState.Downloading &&
                downloadState !is DownloadUiState.CheckingLink,
            onClick = onDownloadFromLink,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("download_shared_link_button")
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Secondary direct Android installation & export buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SecondaryDownloadButton(
                title = stringResource(R.string.action_export_apk),
                icon = Icons.Filled.Android,
                tint = EmeraldProfit,
                onClick = onExportNativeApk,
                modifier = Modifier
                    .weight(1f)
                    .testTag("export_native_apk_button")
            )
            SecondaryDownloadButton(
                title = stringResource(R.string.action_open_browser),
                icon = Icons.AutoMirrored.Filled.OpenInNew,
                tint = palette.accent,
                onClick = {
                    val opened = AppDownloadManager.openUrlInBrowser(context, sharedLink)
                    if (!opened) onNotify("No browser found to open link")
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("open_shared_link_browser_button")
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        SecondaryDownloadButton(
            title = stringResource(R.string.action_save_standalone),
            icon = Icons.Filled.Smartphone,
            tint = AmberWarn,
            onClick = onSaveStandaloneApp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("save_standalone_html_button")
        )

        // Live Download / Link Status Panel
        if (downloadState !is DownloadUiState.Idle) {
            Spacer(modifier = Modifier.height(12.dp))
            DownloadStatusBanner(
                state = downloadState,
                onOpenFile = { uri, mime ->
                    if (uri != null) {
                        val opened = AppDownloadManager.openFileUri(context, uri, mime)
                        if (!opened) {
                            AppDownloadManager.openSystemDownloadsFolder(context)
                        }
                    } else {
                        AppDownloadManager.openSystemDownloadsFolder(context)
                    }
                },
                onShareFile = { uri, mime, name ->
                    if (uri != null) {
                        AppDownloadManager.shareFileUri(context, uri, mime, name)
                    } else {
                        onNotify("Saved in Android Downloads folder")
                    }
                },
                onOpenDownloads = {
                    val opened = AppDownloadManager.openSystemDownloadsFolder(context)
                    if (!opened) onNotify("Check your phone's Files → Downloads folder")
                }
            )
        }
    }
}

@Composable
private fun CompactActionChip(
    text: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val surfaces = LocalScalperSurfaces.current
    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 44.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = surfaces.bgInput,
        border = BorderStroke(1.dp, surfaces.borderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = text,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = surfaces.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SecondaryDownloadButton(
    title: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val surfaces = LocalScalperSurfaces.current
    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = surfaces.bgInput,
        border = BorderStroke(1.dp, surfaces.borderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                text = title,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = surfaces.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DownloadStatusBanner(
    state: DownloadUiState,
    onOpenFile: (android.net.Uri?, String) -> Unit,
    onShareFile: (android.net.Uri?, String, String) -> Unit,
    onOpenDownloads: () -> Unit
) {
    val surfaces = LocalScalperSurfaces.current
    val palette = LocalLuminousPalette.current

    when (state) {
        DownloadUiState.Idle -> Unit

        is DownloadUiState.CheckingLink -> {
            ScalperInsetBox(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = palette.accent
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Verifying shared link reachability...",
                        style = MaterialTheme.typography.bodySmall,
                        color = surfaces.textPrimary
                    )
                }
            }
        }

        is DownloadUiState.LinkVerified -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = EmeraldBg,
                border = BorderStroke(1.dp, EmeraldProfit.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldProfit,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Shared Link Active & Ready",
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldProfit
                        )
                        val sizePart = if (state.contentLengthBytes > 0) {
                            " • ${AppDownloadManager.formatBytes(state.contentLengthBytes)}"
                        } else {
                            ""
                        }
                        Text(
                            text = "Type: ${state.contentType}$sizePart",
                            style = MaterialTheme.typography.labelSmall,
                            color = surfaces.textPrimary
                        )
                    }
                }
            }
        }

        is DownloadUiState.Downloading -> {
            ScalperInsetBox(modifier = Modifier.fillMaxWidth(), activeBorder = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = state.fileName,
                        style = MaterialTheme.typography.labelMedium,
                        color = surfaces.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    val progressLabel = if (state.totalBytes > 0) {
                        "${AppDownloadManager.formatBytes(state.bytesDownloaded)} / ${AppDownloadManager.formatBytes(state.totalBytes)}"
                    } else {
                        AppDownloadManager.formatBytes(state.bytesDownloaded)
                    }
                    Text(
                        text = progressLabel,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = palette.accent
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                val progress = state.progress
                if (progress != null) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = palette.accent,
                        trackColor = surfaces.borderSubtle
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = palette.accent,
                        trackColor = surfaces.borderSubtle
                    )
                }
            }
        }

        is DownloadUiState.Completed -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = EmeraldBg,
                border = BorderStroke(1.dp, EmeraldProfit.copy(alpha = 0.55f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = EmeraldProfit,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Download Ready (${AppDownloadManager.formatBytes(state.sizeBytes)})",
                                style = MaterialTheme.typography.labelLarge,
                                color = EmeraldProfit
                            )
                            Text(
                                text = state.savedLocationLabel,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.5.sp,
                                color = surfaces.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CompactActionChip(
                            text = stringResource(R.string.action_open_file),
                            icon = Icons.AutoMirrored.Filled.OpenInNew,
                            accentColor = EmeraldProfit,
                            onClick = { onOpenFile(state.shareUri ?: state.fileUri, state.mimeType) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("open_downloaded_file_button")
                        )
                        CompactActionChip(
                            text = stringResource(R.string.action_share_file),
                            icon = Icons.Filled.Share,
                            accentColor = palette.accent,
                            onClick = { onShareFile(state.shareUri ?: state.fileUri, state.mimeType, state.fileName) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("share_downloaded_file_button")
                        )
                        CompactActionChip(
                            text = "Folder",
                            icon = Icons.Filled.FolderOpen,
                            accentColor = surfaces.textPrimary,
                            onClick = onOpenDownloads,
                            modifier = Modifier
                                .weight(0.85f)
                                .testTag("open_downloads_folder_button")
                        )
                    }
                }
            }
        }

        is DownloadUiState.Error -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = RoseBg,
                border = BorderStroke(1.dp, RoseLoss.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.ErrorOutline,
                        contentDescription = null,
                        tint = RoseLoss,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = surfaces.textPrimary
                    )
                }
            }
        }
    }
}

@Composable
fun DownloadShareModalDialog(
    sharedLink: String,
    downloadState: DownloadUiState,
    onSharedLinkChange: (String) -> Unit,
    onResetDefaultLink: () -> Unit,
    onVerifyLink: () -> Unit,
    onDownloadFromLink: () -> Unit,
    onSaveStandaloneApp: () -> Unit,
    onExportNativeApk: () -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val surfaces = LocalScalperSurfaces.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    Surface(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDismiss)
                            .testTag("close_download_modal_button"),
                        shape = CircleShape,
                        color = surfaces.bgCard,
                        border = BorderStroke(1.dp, surfaces.borderCard)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.cd_close),
                                tint = surfaces.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                DownloadShareHubCard(
                    sharedLink = sharedLink,
                    downloadState = downloadState,
                    onSharedLinkChange = onSharedLinkChange,
                    onResetDefaultLink = onResetDefaultLink,
                    onVerifyLink = onVerifyLink,
                    onDownloadFromLink = onDownloadFromLink,
                    onSaveStandaloneApp = onSaveStandaloneApp,
                    onExportNativeApk = onExportNativeApk,
                    onNotify = onNotify
                )
            }
        }
    }
}
