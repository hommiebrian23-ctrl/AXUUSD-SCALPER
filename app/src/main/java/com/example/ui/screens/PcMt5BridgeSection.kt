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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.LogTone
import com.example.data.MT5_SYMBOLS
import com.example.data.TradeSide
import com.example.ui.components.ScalperCard
import com.example.ui.components.ScalperDropdownSelector
import com.example.ui.components.ScalperInsetBox
import com.example.ui.theme.AmberBg
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldBg
import com.example.ui.theme.EmeraldProfit
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLuminousPalette
import com.example.ui.theme.LocalScalperSurfaces
import com.example.ui.theme.RoseBg
import com.example.ui.theme.RoseDeep
import com.example.ui.theme.RoseLoss
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.viewmodel.ScalperUiState
import java.util.Locale

@Composable
internal fun PcMt5BridgeConnectionInputs(
    state: ScalperUiState,
    onBridgeUrlChange: (String) -> Unit,
    onServerChange: (String) -> Unit,
    onLoginIdChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit
) {
    val profile = state.activeMt5Profile

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Mt5LabeledField(
            label = "${state.activeProfileType.label} • ${stringResource(R.string.mt5_bridge_url_label)}",
            value = profile.bridgeUrl,
            onValueChange = onBridgeUrlChange,
            placeholder = stringResource(R.string.mt5_bridge_url_placeholder),
            icon = Icons.Filled.Link,
            keyboardType = KeyboardType.Uri,
            testTag = "mt5_bridge_url_input"
        )

        Mt5LabeledField(
            label = stringResource(R.string.mt5_server_label),
            value = profile.server,
            onValueChange = onServerChange,
            placeholder = stringResource(R.string.mt5_server_placeholder),
            icon = Icons.Filled.Dns,
            keyboardType = KeyboardType.Text,
            testTag = "mt5_server_input"
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Mt5LabeledField(
                label = stringResource(R.string.mt5_login_label),
                value = profile.loginId,
                onValueChange = onLoginIdChange,
                placeholder = stringResource(R.string.mt5_login_placeholder),
                icon = Icons.Filled.Person,
                keyboardType = KeyboardType.Number,
                modifier = Modifier.weight(1f),
                testTag = "mt5_login_input"
            )
            Mt5LabeledField(
                label = stringResource(R.string.mt5_password_label),
                value = profile.password,
                onValueChange = onPasswordChange,
                placeholder = stringResource(R.string.mt5_password_placeholder),
                icon = Icons.Filled.Lock,
                keyboardType = KeyboardType.Password,
                isPassword = true,
                passwordVisible = state.showMt5Password,
                onTogglePasswordVisibility = onTogglePasswordVisibility,
                modifier = Modifier.weight(1f),
                testTag = "mt5_password_input"
            )
        }
    }
}

@Composable
private fun Mt5LabeledField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    icon: ImageVector,
    keyboardType: KeyboardType,
    modifier: Modifier = Modifier,
    isPassword: Boolean = false,
    passwordVisible: Boolean = true,
    onTogglePasswordVisibility: (() -> Unit)? = null,
    testTag: String = ""
) {
    val surfaces = LocalScalperSurfaces.current
    val palette = LocalLuminousPalette.current

    ScalperInsetBox(
        modifier = modifier.defaultMinSize(minHeight = 54.dp),
        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 8.dp)
    ) {
        Text(
            text = label.uppercase(),
            fontSize = 8.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = surfaces.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(7.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = surfaces.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    visualTransformation = if (isPassword && !passwordVisible) {
                        PasswordVisualTransformation()
                    } else {
                        VisualTransformation.None
                    },
                    textStyle = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = surfaces.textPrimary
                    ),
                    cursorBrush = SolidColor(palette.accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
                )
            }
            if (isPassword && onTogglePasswordVisibility != null) {
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = stringResource(R.string.cd_toggle_mt5_password),
                    tint = surfaces.textSecondary,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable(onClick = onTogglePasswordVisibility)
                        .testTag("toggle_mt5_password_button")
                )
            }
        }
    }
}

@Composable
internal fun PcMt5ScalpingEngineCard(
    state: ScalperUiState,
    onToggleEa: () -> Unit,
    onSelectMt5Symbol: (String) -> Unit,
    onVolumeChange: (String) -> Unit,
    onManualTrade: (TradeSide) -> Unit
) {
    val surfaces = LocalScalperSurfaces.current
    val palette = LocalLuminousPalette.current
    val account = state.mt5Account
    val tick = state.mt5Tick

    ScalperCard {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (state.isEaRunning) EmeraldProfit else surfaces.textMuted)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (state.isEaRunning) {
                        "PC MT5 SCALPING (${state.activeProfileType.shortLabel.uppercase()})"
                    } else {
                        "PC MT5 BRIDGE STANDBY"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (state.isEaRunning) EmeraldProfit else surfaces.textSecondary
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Brush.horizontalGradient(palette.orbGradient))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "1s TICK",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Returned MT5 Login, Server, Balance, Equity, and DEMO/LIVE Badge + Run EA button
        ScalperInsetBox(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("mt5_account_summary_box"),
            contentPadding = PaddingValues(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val isDemo = account?.isDemo ?: (state.activeProfileType == com.example.data.AccountProfileType.DEMO)
                        val badgeColor = if (account == null) AmberWarn else if (isDemo) palette.accent else EmeraldProfit
                        val badgeBg = if (account == null) AmberBg else if (isDemo) palette.glowPrimary else EmeraldBg
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = badgeBg,
                            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = if (account == null) "OFFLINE" else if (isDemo) "DEMO" else "LIVE",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = badgeColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = if (account != null) "#${account.login}" else "Not Connected",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = surfaces.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = account?.server ?: "Server: --",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = surfaces.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onToggleEa)
                        .testTag("ea_toggle_button"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (state.isEaRunning) RoseDeep else surfaces.bgCard,
                    border = if (state.isEaRunning) null else BorderStroke(1.dp, surfaces.borderCard)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (state.isEaRunning) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = if (state.isEaRunning) Color.White else EmeraldProfit,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(if (state.isEaRunning) R.string.ea_stop else R.string.ea_run),
                            style = MaterialTheme.typography.labelLarge,
                            fontSize = 12.sp,
                            color = if (state.isEaRunning) Color.White else surfaces.textPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "BALANCE",
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = surfaces.textSecondary
                    )
                    Text(
                        text = account?.let {
                            String.format(Locale.US, "%s %,.2f", it.currency, it.balance)
                        } ?: "--",
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = surfaces.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "EQUITY",
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = surfaces.textSecondary
                    )
                    Text(
                        text = account?.let {
                            String.format(Locale.US, "%s %,.2f", it.currency, it.equity)
                        } ?: "--",
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = EmeraldProfit,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // MT5 Symbol Dropdown + Volume (Lots)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ScalperDropdownSelector(
                label = "MT5 Symbol",
                selectedText = state.selectedMt5Symbol,
                options = MT5_SYMBOLS,
                optionLabel = { it },
                onSelect = onSelectMt5Symbol,
                modifier = Modifier.weight(1.3f),
                testTag = "mt5_symbol_dropdown"
            )
            CompactNumberInput(
                label = "Volume (Lots)",
                value = state.mt5VolumeInput,
                onValueChange = onVolumeChange,
                placeholder = "0.10",
                keyboardType = KeyboardType.Decimal,
                modifier = Modifier.weight(0.9f),
                testTag = "mt5_volume_input"
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Live Bid / Ask Stream (polled every 1 second via GET /tick/{symbol})
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ScalperInsetBox(
                modifier = Modifier
                    .weight(1f)
                    .testTag("mt5_bid_quote"),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Text(
                    text = "LIVE BID (SELL)",
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = RoseLoss
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = tick?.let { formatMt5Price(it.symbol, it.bid) } ?: "--",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = surfaces.textPrimary
                )
            }
            ScalperInsetBox(
                modifier = Modifier
                    .weight(1f)
                    .testTag("mt5_ask_quote"),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Text(
                    text = "LIVE ASK (BUY)",
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = EmeraldProfit
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = tick?.let { formatMt5Price(it.symbol, it.ask) } ?: "--",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = surfaces.textPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Instant BUY / SELL via POST /trade
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ManualOrderButton(
                label = if (state.isMt5OrderSubmitting) "SENDING..." else stringResource(R.string.ea_buy_mt5),
                bgColor = EmeraldBg,
                borderColor = EmeraldProfit.copy(alpha = 0.45f),
                textColor = EmeraldProfit,
                onClick = { if (!state.isMt5OrderSubmitting) onManualTrade(TradeSide.BUY) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("mt5_buy_button")
            )
            ManualOrderButton(
                label = if (state.isMt5OrderSubmitting) "SENDING..." else stringResource(R.string.ea_sell_mt5),
                bgColor = RoseBg,
                borderColor = RoseLoss.copy(alpha = 0.45f),
                textColor = RoseLoss,
                onClick = { if (!state.isMt5OrderSubmitting) onManualTrade(TradeSide.SELL) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("mt5_sell_button")
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Execution Log
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "PC MT5 BRIDGE LOG",
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = surfaces.textSecondary
            )
            if (state.accountReport.totalTrades > 0) {
                Text(
                    text = "${state.accountReport.totalTrades} Deals • ${String.format(Locale.US, "%.0f%%", state.accountReport.winRatePercent)} WR",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldProfit
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        ScalperInsetBox(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp),
            contentPadding = PaddingValues(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                state.executionLogs.take(8).forEach { log ->
                    val logColor = when (log.tone) {
                        LogTone.SUCCESS -> EmeraldProfit
                        LogTone.WARNING -> AmberWarn
                        LogTone.ERROR -> RoseLoss
                        LogTone.NEUTRAL -> surfaces.textSecondary
                    }
                    Text(
                        text = "[${log.timestamp}] ${log.message}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.5.sp,
                        lineHeight = 14.sp,
                        color = logColor
                    )
                }
            }
        }
    }
}

private fun formatMt5Price(symbol: String, price: Double): String {
    val decimals = when {
        symbol.contains("EUR", ignoreCase = true) || symbol.contains("GBP", ignoreCase = true) -> 5
        else -> 2
    }
    return String.format(Locale.US, "%.${decimals}f", price)
}
