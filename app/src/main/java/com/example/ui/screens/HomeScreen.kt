package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DownloadUiState
import com.example.ui.components.DownloadShareHubCard
import com.example.ui.components.LuminousGradientButton
import com.example.ui.components.LuminousOrbIcon
import com.example.ui.components.ScalperCard
import com.example.ui.theme.LocalLuminousPalette
import com.example.ui.theme.LocalScalperSurfaces

@Composable
fun HomeScreen(
    sharedLink: String,
    downloadState: DownloadUiState,
    onOpenScalper: () -> Unit,
    onOpenAiScan: () -> Unit,
    onSharedLinkChange: (String) -> Unit,
    onResetDefaultLink: () -> Unit,
    onVerifyLink: () -> Unit,
    onDownloadFromLink: () -> Unit,
    onSaveStandaloneApp: () -> Unit,
    onExportNativeApk: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val surfaces = LocalScalperSurfaces.current
    val palette = LocalLuminousPalette.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Working Download & Shared Link Card featured right at the top of Home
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

        // XAUUSD Market Pulse Card
        ScalperCard(contentPadding = PaddingValues(20.dp)) {
            LuminousOrbIcon(
                icon = Icons.Filled.Home,
                contentDescription = null,
                size = 52.dp,
                iconSize = 26.dp,
                cornerRadius = 16.dp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.home_pulse_title),
                style = MaterialTheme.typography.headlineSmall,
                color = surfaces.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.home_pulse_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = surfaces.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))
            LuminousGradientButton(
                text = stringResource(R.string.home_open_scalper),
                icon = Icons.AutoMirrored.Filled.ArrowForward,
                onClick = onOpenScalper,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_open_scalper_button")
            )
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenAiScan)
                    .testTag("home_open_ai_scan_button"),
                shape = RoundedCornerShape(14.dp),
                color = surfaces.bgInput,
                border = BorderStroke(1.dp, surfaces.borderSubtle)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Launch Gemini AI Chart Scan",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = surfaces.textPrimary
                    )
                }
            }
        }
    }
}
