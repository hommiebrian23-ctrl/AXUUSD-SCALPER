package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.PhoneAndroid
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
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.data.DerivSymbolOption
import com.example.data.DerivWebSocketClient
import com.example.data.EngineMode
import com.example.data.LogTone
import com.example.data.OpenContract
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
    onSelectEngineMode: (EngineMode) -> Unit,
    onSwitchProfile: (AccountProfileType) -> Unit,
    onAutoScalpChange: (Boolean) -> Unit,
    // Mode 1: Deriv Direct
    onDerivAppIdChange: (String) -> Unit,
    onApiTokenChange: (String) -> Unit,
    onToggleTokenVisibility: () -> Unit,
    onToggleDerivConnection: () -> Unit,
    onSelectDerivContractMode: (DerivContractMode) -> Unit,
    onSelectSymbol: (DerivSymbolOption) -> Unit,
    onStakeChange: (String) -> Unit,
    onMultiplierChange: (String) -> Unit,
    onDurationTicksChange: (String) -> Unit,
    onSellContract: (Long) -> Unit,
    onCloseAllContracts: () -> Unit,
    // Mode 2: PC MT5 Bridge
    onMt5BridgeUrlChange: (String) -> Unit,
    onMt5ServerChange: (String) -> Unit,
    onMt5LoginIdChange: (String) -> Unit,
    onMt5PasswordChange: (String) -> Unit,
    onToggleMt5PasswordVisibility: () -> Unit,
    onToggleMt5Connection: () -> Unit,
    onSelectMt5Symbol: (String) -> Unit,
    onMt5VolumeChange: (String) -> Unit,
    // Shared EA & Toast
    onToggleEa: () -> Unit,
    onManualTrade: (TradeSide) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        DualEngineConnectionCard(
            state = state,
            onSelectEngineMode = onSelectEngineMode,
            onSwitchProfile = onSwitchProfile,
            onAutoScalpChange = onAutoScalpChange,
            onDerivAppIdChange = onDerivAppIdChange,
            onApiTokenChange = onApiTokenChange,
            onToggleTokenVisibility = onToggleTokenVisibility,
            onToggleDerivConnection = onToggleDerivConnection,
            onMt5BridgeUrlChange = onMt5BridgeUrlChange,
            onMt5ServerChange = onMt5ServerChange,
            onMt5LoginIdChange = onMt5LoginIdChange,
            onMt5PasswordChange = onMt5PasswordChange,
            onToggleMt5PasswordVisibility = onToggleMt5PasswordVisibility,
            onToggleMt5Connection = onToggleMt5Connection,
            onNotify = onNotify
        )

        when (state.engineMode) {
            EngineMode.DERIV_DIRECT -> DerivScalpingEngineCard(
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

            EngineMode.PC_MT5_BRIDGE -> PcMt5ScalpingEngineCard(
                state = state,
                onToggleEa = onToggleEa,
                onSelectMt5Symbol = onSelectMt5Symbol,
                onVolumeChange = onMt5VolumeChange,
                onManualTrade = onManualTrade
            )
        }
    }
}

@Composable
private fun DualEngineConnectionCard(
    state: ScalperUiState,
    onSelectEngineMode: (EngineMode) -> Unit,
    onSwitchProfile: (AccountProfileType) -> Unit,
    onAutoScalpChange: (Boolean) -> Unit,
    onDerivAppIdChange: (String) -> Unit,
    onApiTokenChange: (String) -> Unit,
    onToggleTokenVisibility: () -> Unit,
    onToggleDerivConnection: () -> Unit,
    onMt5BridgeUrlChange: (String) -> Unit,
    onMt5ServerChange: (String) -> Unit,
    onMt5LoginIdChange: (String) -> Unit,
    onMt5PasswordChange: (String) -> Unit,
    onToggleMt5PasswordVisibility: () -> Unit,
    onToggleMt5Connection: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val surfaces = LocalScalperSurfaces.current
    val palette = LocalLuminousPalette.current
    val isConnected = state.isActiveEngineConnected

    ScalperCard(activeHighlight = isConnected) {
        // Card Title + Latency + Live Status Badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                LuminousOrbIcon(
                    icon = if (state.engineMode == EngineMode.DERIV_DIRECT) {
                        Icons.Filled.Bolt
                    } else {
                        Icons.Filled.DesktopWindows
                    },
                    contentDescription = null,
                    size = 32.dp,
                    iconSize = 18.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.engine_connection_title).uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = surfaces.textPrimary
                    )
                    val endpointSubtitle = if (state.engineMode == EngineMode.DERIV_DIRECT) {
                        DerivWebSocketClient.buildWsUrl(state.derivAppId)
                    } else {
                        state.activeMt5Profile.bridgeUrl.ifBlank { "POST /connect • GET /tick • POST /trade" }
                    }
                    Text(
                        text = endpointSubtitle,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.sp,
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
                if (isConnected && state.pingMs > 0) {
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
                val badgeBg = if (isConnected) EmeraldBg else AmberBg
                val badgeColor = if (isConnected) EmeraldProfit else AmberWarn
                val badgeText = when {
                    state.isConnecting -> "CONNECTING..."
                    state.engineMode == EngineMode.DERIV_DIRECT && state.isDerivConnected && state.authorizedAccount != null -> {
                        val mode = if (state.authorizedAccount.isVirtual) "DEMO" else "REAL"
                        "$mode • ${state.authorizedAccount.loginId}"
                    }
                    state.engineMode == EngineMode.PC_MT5_BRIDGE && state.isMt5Connected && state.mt5Account != null -> {
                        val mode = if (state.mt5Account.isDemo) "DEMO" else "LIVE"
                        "$mode • #${state.mt5Account.login}"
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

        // Prominent 2-Tab Dual-Engine Switcher:
        // [1. Deriv Direct (Mobile)] vs [2. PC MT5 Bridge (All Brokers)]
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(surfaces.bgInput)
                .border(1.dp, surfaces.borderSubtle, RoundedCornerShape(16.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            EngineModeTab(
                label = stringResource(R.string.engine_tab_deriv),
                icon = Icons.Filled.PhoneAndroid,
                selected = state.engineMode == EngineMode.DERIV_DIRECT,
                onClick = { onSelectEngineMode(EngineMode.DERIV_DIRECT) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("engine_tab_deriv_direct")
            )
            EngineModeTab(
                label = stringResource(R.string.engine_tab_mt5),
                icon = Icons.Filled.DesktopWindows,
                selected = state.engineMode == EngineMode.PC_MT5_BRIDGE,
                onClick = { onSelectEngineMode(EngineMode.PC_MT5_BRIDGE) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("engine_tab_pc_mt5_bridge")
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Demo vs. Real Live profile switcher (active for BOTH modes, stored separately)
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

        // Mode-Specific Connection Inputs
        when (state.engineMode) {
            EngineMode.DERIV_DIRECT -> {
                // Configurable DERIV_APP_ID + "Login with Deriv" OAuth row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompactNumberInput(
                        label = stringResource(R.string.deriv_app_id_label),
                        value = state.derivAppId,
                        onValueChange = onDerivAppIdChange,
                        placeholder = DerivWebSocketClient.DEFAULT_APP_ID,
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(0.85f),
                        testTag = "deriv_app_id_input"
                    )

                    Surface(
                        modifier = Modifier
                            .weight(1.15f)
                            .defaultMinSize(minHeight = 52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                val launched = DerivWebSocketClient.launchDerivOAuth(
                                    context = context,
                                    appId = state.derivAppId
                                )
                                if (!launched) {
                                    onNotify("Could not open browser for Deriv OAuth.")
                                }
                            }
                            .testTag("deriv_oauth_login_button"),
                        shape = RoundedCornerShape(14.dp),
                        color = surfaces.bgInput,
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.deriv_oauth_login),
                                style = MaterialTheme.typography.labelLarge,
                                fontSize = 12.sp,
                                color = surfaces.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Deriv API Token input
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
            }

            EngineMode.PC_MT5_BRIDGE -> {
                PcMt5BridgeConnectionInputs(
                    state = state,
                    onBridgeUrlChange = onMt5BridgeUrlChange,
                    onServerChange = onMt5ServerChange,
                    onLoginIdChange = onMt5LoginIdChange,
                    onPasswordChange = onMt5PasswordChange,
                    onTogglePasswordVisibility = onToggleMt5PasswordVisibility
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Auto-Scalp checkbox + Connect / Disconnect button
        val onToggleConnect = if (state.engineMode == EngineMode.DERIV_DIRECT) {
            onToggleDerivConnection
        } else {
            onToggleMt5Connection
        }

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

            if (isConnected) {
                Surface(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onToggleConnect)
                        .testTag("engine_disconnect_button"),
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
                val connectLabel = when {
                    state.isConnecting -> "Connecting..."
                    state.engineMode == EngineMode.DERIV_DIRECT -> stringResource(R.string.deriv_connect)
                    else -> stringResource(R.string.mt5_connect)
                }
                LuminousGradientButton(
                    text = connectLabel,
                    icon = Icons.Filled.Power,
                    enabled = !state.isConnecting,
                    onClick = onToggleConnect,
                    modifier = Modifier.testTag("engine_connect_button")
                )
            }
        }
    }
}

@Composable
private fun EngineModeTab(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLuminousPalette.current
    val surfaces = LocalScalperSurfaces.current
    val shape = RoundedCornerShape(12.dp)

    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .then(
                if (selected) Modifier.background(Brush.horizontalGradient(palette.ctaGradient))
                else Modifier
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) palette.accentOnCta else surfaces.textSecondary,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            fontSize = 10.5.sp,
            lineHeight = 13.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
            color = if (selected) palette.accentOnCta else surfaces.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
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
            text = type.label,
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
                        "DERIV DIRECT STANDBY"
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
                            text = if (account != null) "(${account.loginId})" else "(Not Authorized)",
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

        // Contract Mode Toggle: Multiplier (MULTUP/MULTDOWN) vs Rise/Fall (CALL/PUT)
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
                        "Authorized on Deriv. Tap BUY / SELL or Run EA to execute live contracts."
                    } else {
                        "Connect via Deriv OAuth or your Demo / Real Live API token above."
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
                text = "DERIV WEBSOCKET LOG",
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
