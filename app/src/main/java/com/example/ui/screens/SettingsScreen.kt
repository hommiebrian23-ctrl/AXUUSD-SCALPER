package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AccountReportSummary
import com.example.data.ClosedTradeReportItem
import com.example.data.EngineMode
import com.example.data.LuminousThemeId
import com.example.data.ShareLinkHelper
import com.example.ui.components.LuminousGradientButton
import com.example.ui.components.LuminousOrbIcon
import com.example.ui.components.ScalperCard
import com.example.ui.components.ScalperInsetBox
import com.example.ui.theme.AmberBg
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldBg
import com.example.ui.theme.EmeraldProfit
import com.example.ui.theme.IndigoIcon
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLuminousPalette
import com.example.ui.theme.LocalScalperSurfaces
import com.example.ui.theme.RoseBg
import com.example.ui.theme.RoseLoss
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.luminousPaletteFor
import java.util.Locale

@Composable
fun SettingsScreen(
    isDarkMode: Boolean,
    activeTheme: LuminousThemeId,
    engineMode: EngineMode,
    isEngineConnected: Boolean,
    isDemoAccount: Boolean,
    reportBadgeText: String,
    accountCurrency: String,
    reportSummary: AccountReportSummary,
    onSetDarkMode: (Boolean) -> Unit,
    onSelectTheme: (LuminousThemeId) -> Unit,
    onRefreshReports: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val surfaces = LocalScalperSurfaces.current
    val palette = LocalLuminousPalette.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // CARD 1: Appearance Mode (OLED Dark & Daylight Mode)
        ScalperCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LuminousOrbIcon(
                    icon = Icons.Filled.Contrast,
                    contentDescription = null,
                    size = 32.dp,
                    iconSize = 17.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(R.string.settings_appearance_title).uppercase(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = surfaces.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.settings_appearance_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = surfaces.textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ModeOptionTile(
                    label = "OLED Dark",
                    icon = Icons.Filled.DarkMode,
                    iconTint = IndigoIcon,
                    selected = isDarkMode,
                    onClick = { onSetDarkMode(true) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_dark_mode_button")
                )
                ModeOptionTile(
                    label = "Light Mode",
                    icon = Icons.Filled.LightMode,
                    iconTint = AmberWarn,
                    selected = !isDarkMode,
                    onClick = { onSetDarkMode(false) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_light_mode_button")
                )
            }
        }

        // CARD 2: 5 Luminous IG Themes
        ScalperCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    LuminousOrbIcon(
                        icon = Icons.Filled.Palette,
                        contentDescription = null,
                        size = 32.dp,
                        iconSize = 17.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.settings_themes_title).uppercase(),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = surfaces.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.settings_themes_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = surfaces.textSecondary
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Brush.horizontalGradient(palette.orbGradient))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = activeTheme.displayName,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LuminousThemeId.entries.forEach { themeId ->
                    ThemeRingPickerItem(
                        themeId = themeId,
                        selected = activeTheme == themeId,
                        onClick = { onSelectTheme(themeId) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("theme_ring_${themeId.key}")
                    )
                }
            }
        }

        // CARD 3: Share AXUUSD_SCALPER
        ScalperCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LuminousOrbIcon(
                    icon = Icons.Filled.Share,
                    contentDescription = null,
                    size = 32.dp,
                    iconSize = 17.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(R.string.share_card_title).uppercase(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = surfaces.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.share_card_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = surfaces.textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            ScalperInsetBox(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = ShareLinkHelper.LIVE_APP_URL,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    color = surfaces.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LuminousGradientButton(
                    text = stringResource(R.string.action_share_app_link),
                    icon = Icons.Filled.Share,
                    onClick = {
                        val shared = ShareLinkHelper.shareAppLink(context)
                        if (!shared) {
                            onNotify("Share unavailable — link copied to clipboard!")
                        }
                    },
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("share_app_link_button")
                )

                Surface(
                    modifier = Modifier
                        .weight(0.85f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            ShareLinkHelper.copyAppLink(context)
                            onNotify("App link copied to clipboard!")
                        }
                        .testTag("copy_app_link_button"),
                    shape = RoundedCornerShape(14.dp),
                    color = surfaces.bgInput,
                    border = BorderStroke(1.dp, surfaces.borderSubtle)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_copy_link),
                            style = MaterialTheme.typography.labelLarge,
                            fontSize = 12.sp,
                            color = surfaces.textPrimary
                        )
                    }
                }
            }
        }

        // CARD 4: Trading Account Reports (Dual-Engine: Deriv profit_table & PC MT5 Bridge /history)
        TradingAccountReportsCard(
            engineMode = engineMode,
            isEngineConnected = isEngineConnected,
            isDemoAccount = isDemoAccount,
            reportBadgeText = reportBadgeText,
            currency = accountCurrency,
            report = reportSummary,
            onRefresh = onRefreshReports
        )
    }
}

@Composable
private fun TradingAccountReportsCard(
    engineMode: EngineMode,
    isEngineConnected: Boolean,
    isDemoAccount: Boolean,
    reportBadgeText: String,
    currency: String,
    report: AccountReportSummary,
    onRefresh: () -> Unit
) {
    val surfaces = LocalScalperSurfaces.current
    val palette = LocalLuminousPalette.current
    val isMt5 = engineMode == EngineMode.PC_MT5_BRIDGE

    ScalperCard(activeHighlight = isEngineConnected) {
        // Header + Refresh button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                LuminousOrbIcon(
                    icon = Icons.Filled.Assessment,
                    contentDescription = null,
                    size = 34.dp,
                    iconSize = 18.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(R.string.reports_title).uppercase(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = surfaces.textPrimary
                    )
                    Text(
                        text = stringResource(
                            if (isMt5) R.string.reports_subtitle_mt5 else R.string.reports_subtitle_deriv
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = surfaces.textSecondary
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .defaultMinSize(minWidth = 42.dp, minHeight = 40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = !report.isLoading, onClick = onRefresh)
                    .testTag("reports_refresh_button"),
                shape = RoundedCornerShape(12.dp),
                color = surfaces.bgInput,
                border = BorderStroke(1.dp, surfaces.borderSubtle)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                    if (report.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = palette.accent
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.cd_refresh_reports),
                            tint = palette.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Clear Active Account Badge (DEMO/LIVE for Deriv or MT5 Bridge)
        val badgeColor = when {
            !isEngineConnected -> AmberWarn
            isDemoAccount -> palette.accent
            else -> EmeraldProfit
        }
        val badgeBg = when {
            !isEngineConnected -> AmberBg
            isDemoAccount -> palette.glowPrimary
            else -> EmeraldBg
        }
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("reports_account_badge"),
            shape = RoundedCornerShape(12.dp),
            color = badgeBg,
            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.55f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(badgeColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = reportBadgeText,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isEngineConnected && !isDemoAccount) EmeraldProfit else surfaces.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 2x2 Summary KPI Cards: Net P&L, Win Rate %, Total Trades, Total Stake / Payout
        val netPnl = report.netProfitLoss
        val netSign = if (netPnl >= 0) "+" else ""
        val netColor = if (netPnl >= 0) EmeraldProfit else RoseLoss

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ReportMetricTile(
                label = "NET PROFIT / LOSS",
                value = String.format(Locale.US, "%s%.2f %s", netSign, netPnl, currency),
                valueColor = netColor,
                modifier = Modifier.weight(1f)
            )
            ReportMetricTile(
                label = "WIN RATE",
                value = String.format(Locale.US, "%.1f%%", report.winRatePercent),
                valueColor = if (report.winRatePercent >= 50.0) EmeraldProfit else surfaces.textPrimary,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ReportMetricTile(
                label = "TOTAL TRADES",
                value = "${report.totalTrades}",
                valueColor = surfaces.textPrimary,
                modifier = Modifier.weight(1f)
            )
            ReportMetricTile(
                label = "STAKE / PAYOUT",
                value = String.format(Locale.US, "%.2f / %.2f", report.totalStake, report.totalPayout),
                valueColor = palette.accent,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Closed Contracts / MT5 Deals Historical Table
        Text(
            text = if (isMt5) "MT5 CLOSED DEALS HISTORY" else "CLOSED CONTRACTS HISTORY (LAST 25)",
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            color = surfaces.textSecondary
        )

        Spacer(modifier = Modifier.height(8.dp))

        when {
            report.errorMessage != null -> {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = RoseBg,
                    border = BorderStroke(1.dp, RoseLoss.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = RoseLoss,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = report.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = surfaces.textPrimary
                        )
                    }
                }
            }

            report.isLoading && report.trades.isEmpty() -> {
                ScalperInsetBox(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = palette.accent
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (isMt5) "Fetching MT5 /history deals..." else "Fetching Deriv profit table...",
                            style = MaterialTheme.typography.bodySmall,
                            color = surfaces.textSecondary
                        )
                    }
                }
            }

            !isEngineConnected -> {
                ScalperInsetBox(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (isMt5) {
                            "Connect your PC MT5 Bridge in the Auto EA tab to load closed deals from GET /history."
                        } else {
                            "Authorize your Demo (VRTC) or Real Live (CR) Deriv API token in the Auto EA tab to load live Trading Account Reports."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = surfaces.textMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    )
                }
            }

            report.trades.isEmpty() -> {
                ScalperInsetBox(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (isMt5) {
                            "No closed deals returned yet from MT5 /history. Execute a trade or tap Refresh."
                        } else {
                            "No closed contracts returned yet for this Deriv account. Execute a trade or tap Refresh."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = surfaces.textMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    )
                }
            }

            else -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    report.trades.forEach { trade ->
                        ClosedTradeReportRow(trade = trade)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportMetricTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val surfaces = LocalScalperSurfaces.current

    ScalperInsetBox(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = surfaces.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            fontFamily = SpaceGroteskFontFamily,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ClosedTradeReportRow(trade: ClosedTradeReportItem) {
    val surfaces = LocalScalperSurfaces.current
    val pnlPositive = trade.netPnl >= 0.0
    val pnlSign = if (pnlPositive) "+" else ""

    ScalperInsetBox(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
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
                Text(
                    text = trade.symbol,
                    style = MaterialTheme.typography.labelLarge,
                    fontSize = 12.5.sp,
                    color = surfaces.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (trade.isBuySide) EmeraldBg else RoseBg
                ) {
                    Text(
                        text = trade.sideLabel,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (trade.isBuySide) EmeraldProfit else RoseLoss,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Text(
                text = String.format(Locale.US, "%s%.2f %s", pnlSign, trade.netPnl, trade.currency),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (pnlPositive) EmeraldProfit else RoseLoss
            )
        }

        Spacer(modifier = Modifier.height(5.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = String.format(
                    Locale.US,
                    "Buy: %.2f  •  Sell: %.2f",
                    trade.buyPrice,
                    trade.sellPrice
                ),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.5.sp,
                color = surfaces.textSecondary
            )
            Text(
                text = trade.formattedTime,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                color = surfaces.textMuted
            )
        }
    }
}

@Composable
private fun ModeOptionTile(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val surfaces = LocalScalperSurfaces.current
    val palette = LocalLuminousPalette.current

    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 52.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = surfaces.bgInput,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) palette.accent else surfaces.borderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = surfaces.textPrimary
            )
        }
    }
}

@Composable
private fun ThemeRingPickerItem(
    themeId: LuminousThemeId,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val surfaces = LocalScalperSurfaces.current
    val preview = luminousPaletteFor(themeId)

    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .scale(if (selected) 1.08f else 1f)
                .clip(CircleShape)
                .background(Brush.linearGradient(preview.orbGradient))
                .padding(3.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(surfaces.bgMain),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(preview.ringPreviewColors))
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = themeId.displayName.replace(" ", "\n"),
            fontSize = 9.5.sp,
            lineHeight = 12.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = if (selected) preview.accent else surfaces.textPrimary,
            textAlign = TextAlign.Center
        )
    }
}
