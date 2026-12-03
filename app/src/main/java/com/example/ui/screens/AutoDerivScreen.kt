package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AccountProfileType
import com.example.data.DERIV_SYMBOLS
import com.example.data.DerivContractMode
import com.example.data.DerivOAuthAccount
import com.example.data.DerivSymbolOption
import com.example.data.DerivWebSocketClient
import com.example.data.LogTone
import com.example.data.OpenContract
import com.example.data.SavedDerivMt5Profile
import com.example.data.TradeSide
import com.example.ui.components.LuminousGradientButton
import com.example.ui.components.LuminousOrbIcon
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
fun AutoDerivScreen(
    state: ScalperUiState,
    onSwitchProfile: (AccountProfileType) -> Unit,
    onSelectOAuthAccount: (DerivOAuthAccount) -> Unit,
    onApiTokenChange: (String) -> Unit,
    onToggleTokenVisibility: () -> Unit,
    onAutoScalpChange: (Boolean) -> Unit,
    onToggleDerivConnection: () -> Unit,
    // Deriv MT5 Account Form & Profiles
    onSetMt5FormMode: (AccountProfileType) -> Unit,
    onMt5FormLoginIdChange: (String) -> Unit,
    onMt5FormPasswordChange: (String) -> Unit,
    onToggleMt5FormPasswordVisibility: () -> Unit,
    onSelectMt5FormServer: (String) -> Unit,
    onMt5FormCustomServerChange: (String) -> Unit,
    onSaveDerivMt5Profile: () -> Unit,
    onSelectSavedMt5Profile: (SavedDerivMt5Profile) -> Unit,
    onDeleteSavedMt5Profile: (String) -> Unit,
    onRefreshLinkedMt5: () -> Unit,
    // Deriv Scalper Engine
    onSelectDerivContractMode: (DerivContractMode) -> Unit,
    onSelectSymbol: (DerivSymbolOption) -> Unit,
    onStakeChange: (String) -> Unit,
    onMultiplierChange: (String) -> Unit,
    onDurationTicksChange: (String) -> Unit,
    onToggleEa: () -> Unit,
    onManualTrade: (TradeSide) -> Unit,
    onSellContract: (Long) -> Unit,
    onCloseAllContracts: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        DerivOAuthConnectionCard(
            state = state,
            onSwitchProfile = onSwitchProfile,
            onSelectOAuthAccount = onSelectOAuthAccount,
            onApiTokenChange = onApiTokenChange,
            onToggleTokenVisibility = onToggleTokenVisibility,
            onAutoScalpChange = onAutoScalpChange,
            onToggleDerivConnection = onToggleDerivConnection,
            onNotify = onNotify
        )

        DerivMt5AccountsCard(
            state = state,
            onSetMt5FormMode = onSetMt5FormMode,
            onLoginIdChange = onMt5FormLoginIdChange,
            onPasswordChange = onMt5FormPasswordChange,
            onTogglePasswordVisibility = onToggleMt5FormPasswordVisibility,
            onSelectServer = onSelectMt5FormServer,
            onCustomServerChange = onMt5FormCustomServerChange,
            onSaveMt5Profile = onSaveDerivMt5Profile,
            onSelectSavedProfile = onSelectSavedMt5Profile,
            onDeleteSavedProfile = onDeleteSavedMt5Profile,
            onRefreshLinkedMt5 = onRefreshLinkedMt5
        )

        DerivScalpingEngineCard(
            state = state,
            onToggleEa = onToggleEa,
            onSelectDerivContractMode = onSelectDerivContractMode,
            onSelectSymbol = onSelectSymbol,
            onStakeChange = onStakeChange,
            onMultiplierChange = onMultiplierChange,
            onDurationTicksChange = onDurationTicksChange,
            onManualTrade = onManualTrade,
            onSellContract = onSellContract,
            onCloseAllContracts = onCloseAllContracts
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DerivOAuthConnectionCard(
    state: ScalperUiState,
    onSwitchProfile: (AccountProfileType) -> Unit,
    onSelectOAuthAccount: (DerivOAuthAccount) -> Unit,
    onApiTokenChange: (String) -> Unit,
    onToggleTokenVisibility: () -> Unit,
    onAutoScalpChange: (Boolean) -> Unit,
    onToggleDerivConnection: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val surfaces = LocalScalperSurfaces.current
    val palette = LocalLuminousPalette.current

    ScalperCard(activeHighlight = state.isDerivConnected) {
        // Deriv-only Header (App ID strictly hidden from UI)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                LuminousOrbIcon(
                    icon = Icons.Filled.Bolt,
                    contentDescription = null,
                    size = 32.dp,
                    iconSize = 18.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.deriv_connection_title).uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = surfaces.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.deriv_connection_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = surfaces.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (state.isDerivConnected && state.pingMs > 0) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = EmeraldBg,
                        border = BorderStroke(1.dp, EmeraldProfit.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "${state.pingMs}ms",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldProfit,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
                val auth = state.authorizedAccount
                val badgeBg = if (state.isDerivConnected) EmeraldBg else AmberBg
                val badgeColor = if (state.isDerivConnected) EmeraldProfit else AmberWarn
                val badgeText = when {
                    state.isConnecting -> "CONNECTING..."
                    state.isDerivConnected && auth != null -> {
                        val mode = if (auth.isVirtual) "DEMO" else "LIVE"
                        "$mode • ${auth.loginId}"
                    }
                    else -> "OFFLINE"
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeBg,
                    border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = badgeText,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Clean Primary "Sign in with Deriv" OAuth Button
        LuminousGradientButton(
            text = stringResource(R.string.deriv_sign_in_oauth),
            icon = Icons.AutoMirrored.Filled.Login,
            onClick = {
                val launched = DerivWebSocketClient.launchDerivOAuth(context)
                if (!launched) {
                    onNotify("Could not open browser for Deriv OAuth.")
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("deriv_sign_in_oauth_button")
        )

        // Saved OAuth accounts switcher chips (if returned via OAuth callback)
        if (state.oauthAccounts.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "DERIV OAUTH ACCOUNTS",
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                color = surfaces.textSecondary
            )
            Spacer(modifier = Modifier.height(5.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                state.oauthAccounts.forEach { acc ->
                    val isSelected = state.authorizedAccount?.loginId == acc.acct
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectOAuthAccount(acc) }
                            .testTag("oauth_account_${acc.acct}"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) palette.glowPrimary else surfaces.bgInput,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) palette.accent else surfaces.borderSubtle
                        )
                    ) {
                        Text(
                            text = "${if (acc.isDemo) "DEMO" else "LIVE"} • ${acc.acct} (${acc.currency})",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) palette.accent else surfaces.textPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Demo vs. Live Switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(surfaces.bgInput)
                .border(1.dp, surfaces.borderSubtle, RoundedCornerShape(14.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AccountModeTab(
                type = AccountProfileType.DEMO,
                selected = state.activeProfileType == AccountProfileType.DEMO,
                onClick = { onSwitchProfile(AccountProfileType.DEMO) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("profile_tab_demo")
            )
            AccountModeTab(
                type = AccountProfileType.REAL,
                selected = state.activeProfileType == AccountProfileType.REAL,
                onClick = { onSwitchProfile(AccountProfileType.REAL) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("profile_tab_real")
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Optional Deriv API Token input (for direct token auth alongside OAuth)
        ScalperInsetBox(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 54.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                text = "${state.activeProfileType.label} • ${stringResource(R.string.deriv_token_label).uppercase()}",
                fontSize = 8.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = surfaces.textSecondary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Key,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (state.activeDerivToken.isEmpty()) {
                        Text(
                            text = stringResource(R.string.deriv_token_placeholder),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            color = surfaces.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = state.activeDerivToken,
                        onValueChange = onApiTokenChange,
                        singleLine = true,
                        visualTransformation = if (state.showApiToken) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        textStyle = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = surfaces.textPrimary
                        ),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("deriv_api_token_input")
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = if (state.showApiToken) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = stringResource(R.string.cd_toggle_token),
                    tint = surfaces.textSecondary,
                    modifier = Modifier
                        .size(20.dp)
                        .clickable(onClick = onToggleTokenVisibility)
                        .testTag("toggle_token_visibility_button")
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Auto-Scalp checkbox + Connect / Disconnect button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(surfaces.bgInput)
                    .border(1.dp, surfaces.borderSubtle, RoundedCornerShape(14.dp))
                    .clickable { onAutoScalpChange(!state.autoScalpOnConnect) }
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = state.autoScalpOnConnect,
                    onCheckedChange = onAutoScalpChange,
                    colors = CheckboxDefaults.colors(checkedColor = palette.accent),
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    text = stringResource(R.string.deriv_auto_scalp),
                    style = MaterialTheme.typography.labelMedium,
                    color = surfaces.textSecondary,
                    maxLines = 2
                )
            }

            if (state.isDerivConnected) {
                Surface(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onToggleDerivConnection)
                        .testTag("deriv_disconnect_button"),
                    shape = RoundedCornerShape(14.dp),
                    color = RoseDeep
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LinkOff,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.deriv_disconnect),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }
            } else {
                Surface(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = !state.isConnecting, onClick = onToggleDerivConnection)
                        .testTag("deriv_connect_button"),
                    shape = RoundedCornerShape(14.dp),
                    color = surfaces.bgInput,
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Power,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (state.isConnecting) "Connecting..." else stringResource(R.string.deriv_connect),
                            style = MaterialTheme.typography.labelLarge,
                            color = surfaces.textPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountModeTab(
    type: AccountProfileType,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLuminousPalette.current
    val surfaces = LocalScalperSurfaces.current
    val shape = RoundedCornerShape(10.dp)

    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 44.dp)
            .clip(shape)
            .then(
                if (selected) {
                    Modifier
                        .background(surfaces.bgCard)
                        .border(1.dp, palette.accent.copy(alpha = 0.7f), shape)
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (type == AccountProfileType.REAL) Icons.Filled.Shield else Icons.Filled.Science,
            contentDescription = null,
            tint = if (selected) palette.accent else surfaces.textSecondary,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = if (type == AccountProfileType.DEMO) "DEMO (VRTC)" else "LIVE (CR)",
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
            color = if (selected) surfaces.textPrimary else surfaces.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DerivScalpingEngineCard(
    state: ScalperUiState,
    onToggleEa: () -> Unit,
    onSelectDerivContractMode: (DerivContractMode) -> Unit,
    onSelectSymbol: (DerivSymbolOption) -> Unit,
    onStakeChange: (String) -> Unit,
    onMultiplierChange: (String) -> Unit,
    onDurationTicksChange: (String) -> Unit,
    onManualTrade: (TradeSide) -> Unit,
    onSellContract: (Long) -> Unit,
    onCloseAllContracts: () -> Unit
) {
    val surfaces = LocalScalperSurfaces.current
    val palette = LocalLuminousPalette.current
    val account = state.authorizedAccount
    val currency = account?.currency ?: "USD"

    ScalperCard {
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
                        "DERIV SCALPING (${state.activeProfileType.shortLabel.uppercase()})"
                    } else {
                        "DERIV SCALPER STANDBY"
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
                    text = if (state.derivContractMode == DerivContractMode.MULTIPLIER) "MULTIPLIER" else "RISE/FALL",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Live Deriv Balance & Run EA
        ScalperInsetBox(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Deriv Balance",
                            style = MaterialTheme.typography.labelSmall,
                            color = surfaces.textSecondary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (account != null) "(${account.loginId})" else "(Not Signed In)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.accent
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        val balanceText = if (account != null) {
                            String.format(Locale.US, "%s %,.2f", account.currency, account.balance)
                        } else {
                            "--"
                        }
                        Text(
                            text = balanceText,
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 20.sp,
                            color = surfaces.textPrimary
                        )
                        if (state.sessionPnl != 0.0) {
                            Spacer(modifier = Modifier.width(8.dp))
                            val sign = if (state.sessionPnl >= 0) "+" else ""
                            Text(
                                text = String.format(Locale.US, "%s%.2f", sign, state.sessionPnl),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (state.sessionPnl >= 0) EmeraldProfit else RoseLoss
                            )
                        }
                    }
                }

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
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Contract Mode Toggle: Multiplier vs Rise/Fall
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(surfaces.bgInput)
                .border(1.dp, surfaces.borderSubtle, RoundedCornerShape(12.dp))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            DerivContractMode.entries.forEach { mode ->
                val selected = state.derivContractMode == mode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 36.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (selected) surfaces.bgCard else Color.Transparent)
                        .then(
                            if (selected) Modifier.border(1.dp, palette.accent.copy(alpha = 0.6f), RoundedCornerShape(9.dp))
                            else Modifier
                        )
                        .clickable { onSelectDerivContractMode(mode) }
                        .testTag("deriv_contract_mode_${mode.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode.label.uppercase(),
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                        color = if (selected) palette.accent else surfaces.textSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Symbol + Live Tick Price
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ScalperDropdownSelector(
                label = "Deriv Market",
                selectedText = state.selectedSymbol.displayName,
                options = DERIV_SYMBOLS,
                optionLabel = { it.displayName },
                onSelect = onSelectSymbol,
                modifier = Modifier.weight(1.35f),
                testTag = "deriv_symbol_dropdown"
            )
            ScalperInsetBox(
                modifier = Modifier
                    .weight(0.95f)
                    .defaultMinSize(minHeight = 52.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "LIVE TICK",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = surfaces.textSecondary
                )
                Spacer(modifier = Modifier.height(3.dp))
                val quoteText = state.latestQuote?.let { q ->
                    String.format(Locale.US, "%.${state.selectedSymbol.decimals}f", q)
                } ?: "--"
                Text(
                    text = quoteText,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldProfit,
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Stake + Multiplier (or Duration Ticks) row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CompactNumberInput(
                label = "Stake ($currency)",
                value = state.stakeInput,
                onValueChange = onStakeChange,
                placeholder = "5.00",
                keyboardType = KeyboardType.Decimal,
                modifier = Modifier.weight(1f),
                testTag = "deriv_stake_input"
            )
            if (state.derivContractMode == DerivContractMode.MULTIPLIER) {
                CompactNumberInput(
                    label = "Multiplier (x)",
                    value = state.multiplierInput,
                    onValueChange = onMultiplierChange,
                    placeholder = "100",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f),
                    testTag = "deriv_multiplier_input"
                )
            } else {
                CompactNumberInput(
                    label = "Duration (Ticks)",
                    value = state.durationTicksInput,
                    onValueChange = onDurationTicksChange,
                    placeholder = "5",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f),
                    testTag = "deriv_duration_input"
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Instant manual BUY / SELL / Close All
        val buyLabel = if (state.derivContractMode == DerivContractMode.MULTIPLIER) {
            stringResource(R.string.ea_buy_mult)
        } else {
            stringResource(R.string.ea_buy_rf)
        }
        val sellLabel = if (state.derivContractMode == DerivContractMode.MULTIPLIER) {
            stringResource(R.string.ea_sell_mult)
        } else {
            stringResource(R.string.ea_sell_rf)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ManualOrderButton(
                label = buyLabel,
                bgColor = EmeraldBg,
                borderColor = EmeraldProfit.copy(alpha = 0.4f),
                textColor = EmeraldProfit,
                onClick = { onManualTrade(TradeSide.BUY) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("manual_buy_button")
            )
            ManualOrderButton(
                label = sellLabel,
                bgColor = RoseBg,
                borderColor = RoseLoss.copy(alpha = 0.4f),
                textColor = RoseLoss,
                onClick = { onManualTrade(TradeSide.SELL) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("manual_sell_button")
            )
            ManualOrderButton(
                label = stringResource(R.string.ea_close_all),
                bgColor = surfaces.bgInput,
                borderColor = surfaces.borderSubtle,
                textColor = surfaces.textPrimary,
                onClick = onCloseAllContracts,
                modifier = Modifier
                    .weight(0.8f)
                    .testTag("close_all_button")
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Open Contracts
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "OPEN DERIV CONTRACTS (${state.openContracts.size})",
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = surfaces.textSecondary
            )
            Text(
                text = "${state.accountReport.totalTrades} Closed Loaded",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = palette.accent
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        if (state.openContracts.isEmpty()) {
            ScalperInsetBox(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (state.isDerivConnected) {
                        "Authorized on Deriv. Tap BUY / SELL or Run EA to open live contracts."
                    } else {
                        "Sign in with Deriv or connect your Demo / Live API token above to trade."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = surfaces.textMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                state.openContracts.forEach { contract ->
                    OpenContractRow(
                        contract = contract,
                        onSell = { onSellContract(contract.contractId) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Execution Log
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "DERIV EXECUTION LOG",
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = surfaces.textSecondary
            )
            if (state.accountReport.totalTrades > 0) {
                Text(
                    text = String.format(Locale.US, "%.0f%% Win Rate", state.accountReport.winRatePercent),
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

@Composable
internal fun CompactNumberInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType,
    modifier: Modifier = Modifier,
    testTag: String = ""
) {
    val surfaces = LocalScalperSurfaces.current
    val palette = LocalLuminousPalette.current

    ScalperInsetBox(
        modifier = modifier.defaultMinSize(minHeight = 52.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = label.uppercase(),
            fontSize = 8.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = surfaces.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Box(modifier = Modifier.fillMaxWidth()) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    color = surfaces.textMuted
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                textStyle = TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = surfaces.textPrimary
                ),
                cursorBrush = SolidColor(palette.accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
            )
        }
    }
}

@Composable
internal fun ManualOrderButton(
    label: String,
    bgColor: Color,
    borderColor: Color,
    textColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 46.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)) {
            Text(
                text = label,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = textColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun OpenContractRow(
    contract: OpenContract,
    onSell: () -> Unit
) {
    val surfaces = LocalScalperSurfaces.current
    val isBuy = contract.side == TradeSide.BUY
    val pnlSign = if (contract.profit >= 0) "+" else ""
    val pnlText = String.format(Locale.US, "%s%.2f", pnlSign, contract.profit)

    ScalperInsetBox(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = contract.symbolName,
                        style = MaterialTheme.typography.labelLarge,
                        color = surfaces.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isBuy) EmeraldBg else RoseBg
                    ) {
                        Text(
                            text = "${contract.side.displayLabel} ${String.format(Locale.US, "%.2f", contract.stake)}",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isBuy) EmeraldProfit else RoseLoss,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "#${contract.contractId} • Entry ${String.format(Locale.US, "%.2f", contract.entrySpot)}",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = surfaces.textSecondary
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = pnlText,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (contract.profit >= 0) EmeraldProfit else RoseLoss
                )
                if (contract.isValidToSell) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onSell),
                        shape = RoundedCornerShape(8.dp),
                        color = surfaces.bgCard,
                        border = BorderStroke(1.dp, surfaces.borderCard)
                    ) {
                        Text(
                            text = "Sell",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = surfaces.textPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}
