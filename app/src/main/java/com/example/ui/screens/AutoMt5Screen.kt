package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dns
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
import com.example.data.BridgeArchitecture
import com.example.data.LogTone
import com.example.data.MT5_BROKERS
import com.example.data.OpenPosition
import com.example.data.SCALPER_SYMBOLS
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
fun AutoMt5Screen(
    state: ScalperUiState,
    onSwitchProfile: (AccountProfileType) -> Unit,
    onToggleBridgeGuide: () -> Unit,
    onSelectBridge: (BridgeArchitecture) -> Unit,
    onSelectBroker: (String) -> Unit,
    onServerChange: (String) -> Unit,
    onLoginChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onBridgeIdChange: (String) -> Unit,
    onBridgeTokenChange: (String) -> Unit,
    onAutoScalpChange: (Boolean) -> Unit,
    onToggleMt5Connection: () -> Unit,
    onToggleEa: () -> Unit,
    onSelectSymbol: (String) -> Unit,
    onLotSizeChange: (String) -> Unit,
    onManualTrade: (TradeSide) -> Unit,
    onClosePosition: (String) -> Unit,
    onCloseAllPositions: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Mt5BridgeCard(
            state = state,
            onSwitchProfile = onSwitchProfile,
            onToggleBridgeGuide = onToggleBridgeGuide,
            onSelectBridge = onSelectBridge,
            onSelectBroker = onSelectBroker,
            onServerChange = onServerChange,
            onLoginChange = onLoginChange,
            onPasswordChange = onPasswordChange,
            onTogglePasswordVisibility = onTogglePasswordVisibility,
            onBridgeIdChange = onBridgeIdChange,
            onBridgeTokenChange = onBridgeTokenChange,
            onAutoScalpChange = onAutoScalpChange,
            onToggleMt5Connection = onToggleMt5Connection
        )

        ScalpingEaEngineCard(
            state = state,
            onToggleEa = onToggleEa,
            onSelectSymbol = onSelectSymbol,
            onLotSizeChange = onLotSizeChange,
            onManualTrade = onManualTrade,
            onClosePosition = onClosePosition,
            onCloseAllPositions = onCloseAllPositions
        )
    }
}

@Composable
private fun Mt5BridgeCard(
    state: ScalperUiState,
    onSwitchProfile: (AccountProfileType) -> Unit,
    onToggleBridgeGuide: () -> Unit,
    onSelectBridge: (BridgeArchitecture) -> Unit,
    onSelectBroker: (String) -> Unit,
    onServerChange: (String) -> Unit,
    onLoginChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onBridgeIdChange: (String) -> Unit,
    onBridgeTokenChange: (String) -> Unit,
    onAutoScalpChange: (Boolean) -> Unit,
    onToggleMt5Connection: () -> Unit
) {
    val surfaces = LocalScalperSurfaces.current
    val palette = LocalLuminousPalette.current
    val profile = state.activeProfile

    ScalperCard {
        // Card header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                LuminousOrbIcon(
                    icon = Icons.Filled.Dns,
                    contentDescription = null,
                    size = 30.dp,
                    iconSize = 16.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = stringResource(R.string.mt5_bridge_title).uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = surfaces.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.mt5_bridge_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = surfaces.textSecondary
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (state.isMt5Connected) {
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
                val badgeBg = if (state.isMt5Connected) EmeraldBg else AmberBg
                val badgeColor = if (state.isMt5Connected) EmeraldProfit else AmberWarn
                val badgeText = if (state.isMt5Connected) {
                    "${state.activeProfileType.shortLabel.uppercase()} • ${profile.bridgeArchitecture.key.uppercase()}"
                } else {
                    "DISCONNECTED"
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

        // LIVE vs DEMO profile switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(surfaces.bgInput)
                .border(1.dp, surfaces.borderSubtle, RoundedCornerShape(16.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ProfileTabButton(
                type = AccountProfileType.REAL,
                selected = state.activeProfileType == AccountProfileType.REAL,
                onClick = { onSwitchProfile(AccountProfileType.REAL) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("profile_tab_real")
            )
            ProfileTabButton(
                type = AccountProfileType.DEMO,
                selected = state.activeProfileType == AccountProfileType.DEMO,
                onClick = { onSwitchProfile(AccountProfileType.DEMO) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("profile_tab_demo")
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Bridge architecture selector + guide toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "MOBILE BRIDGE ARCHITECTURE",
                fontSize = 9.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = surfaces.textSecondary
            )
            Text(
                text = stringResource(R.string.mt5_guide_toggle),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = palette.accent,
                modifier = Modifier
                    .clickable(onClick = onToggleBridgeGuide)
                    .testTag("bridge_guide_toggle")
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        ScalperDropdownSelector(
            label = "Routing Mode",
            selectedText = profile.bridgeArchitecture.label,
            options = BridgeArchitecture.entries,
            optionLabel = { it.label },
            onSelect = onSelectBridge,
            testTag = "bridge_architecture_dropdown"
        )

        if (state.isSandboxActive) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = AmberBg,
                border = BorderStroke(1.dp, AmberWarn.copy(alpha = 0.5f))
            ) {
                Text(
                    text = "Sandbox Simulation Mode active — orders are simulated locally on-device with no broker risk.",
                    style = MaterialTheme.typography.labelSmall,
                    color = surfaces.textPrimary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }
        }

        AnimatedVisibility(visible = state.showBridgeGuide) {
            Column {
                Spacer(modifier = Modifier.height(8.dp))
                ScalperInsetBox(activeBorder = true, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Mobile MT5 Bridge Guide",
                            style = MaterialTheme.typography.labelLarge,
                            color = surfaces.textPrimary
                        )
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = surfaces.textSecondary,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable(onClick = onToggleBridgeGuide)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Instant Test: Pick Sandbox Simulator and tap Connect MT5 to test scalping logic immediately.",
                        style = MaterialTheme.typography.bodySmall,
                        color = surfaces.textSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Real Mobile Execution: Pick MetaApi Cloud, link your MT5 broker on metaapi.cloud, and paste your Account ID & Auth Token below for direct phone routing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = surfaces.textSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Broker & Server row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val selectedBrokerName = MT5_BROKERS.firstOrNull { it.id == profile.broker }?.displayName
                ?: profile.broker
            ScalperDropdownSelector(
                label = "MT5 Broker",
                selectedText = selectedBrokerName,
                options = MT5_BROKERS,
                optionLabel = { it.displayName },
                onSelect = { onSelectBroker(it.id) },
                modifier = Modifier.weight(1f),
                testTag = "mt5_broker_dropdown"
            )
            CompactLabeledInput(
                label = "Server Name",
                value = profile.server,
                onValueChange = onServerChange,
                placeholder = "Broker-MT5Server",
                isMono = true,
                modifier = Modifier.weight(1f),
                testTag = "mt5_server_input"
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Login ID & Password row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CompactLabeledInput(
                label = "MT5 Login ID",
                value = profile.loginId,
                onValueChange = onLoginChange,
                placeholder = "Account Number",
                isMono = true,
                keyboardType = KeyboardType.Number,
                modifier = Modifier.weight(1f),
                testTag = "mt5_login_input"
            )
            CompactLabeledInput(
                label = "MT5 Password",
                value = profile.password,
                onValueChange = onPasswordChange,
                placeholder = "Trader Password",
                isMono = true,
                isPassword = !state.showPassword,
                trailingIcon = {
                    Icon(
                        imageVector = if (state.showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = stringResource(R.string.cd_toggle_password),
                        tint = surfaces.textSecondary,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable(onClick = onTogglePasswordVisibility)
                    )
                },
                modifier = Modifier.weight(1f),
                testTag = "mt5_password_input"
            )
        }

        // Dynamic bridge credentials row (hidden in Sandbox mode)
        if (profile.bridgeArchitecture != BridgeArchitecture.SANDBOX) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompactLabeledInput(
                    label = profile.bridgeArchitecture.field1Label,
                    value = profile.bridgeAccountOrUrl,
                    onValueChange = onBridgeIdChange,
                    placeholder = profile.bridgeArchitecture.field1Placeholder,
                    isMono = true,
                    modifier = Modifier.weight(1f),
                    testTag = "mt5_bridge_id_input"
                )
                CompactLabeledInput(
                    label = profile.bridgeArchitecture.field2Label,
                    value = profile.bridgeToken,
                    onValueChange = onBridgeTokenChange,
                    placeholder = profile.bridgeArchitecture.field2Placeholder,
                    isMono = true,
                    isPassword = true,
                    modifier = Modifier.weight(1f),
                    testTag = "mt5_bridge_token_input"
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Auto-Scalp toggle + Connect button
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
                    text = stringResource(R.string.mt5_auto_scalp),
                    style = MaterialTheme.typography.labelMedium,
                    color = surfaces.textSecondary,
                    maxLines = 2
                )
            }

            if (state.isMt5Connected) {
                Surface(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onToggleMt5Connection)
                        .testTag("mt5_disconnect_button"),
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
                            text = stringResource(R.string.mt5_disconnect),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }
            } else {
                LuminousGradientButton(
                    text = if (state.isConnecting) "Bridging..." else stringResource(R.string.mt5_connect),
                    icon = Icons.Filled.Power,
                    enabled = !state.isConnecting,
                    onClick = onToggleMt5Connection,
                    modifier = Modifier.testTag("mt5_connect_button")
                )
            }
        }
    }
}

@Composable
private fun ProfileTabButton(
    type: AccountProfileType,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLuminousPalette.current
    val surfaces = LocalScalperSurfaces.current
    val shape = RoundedCornerShape(12.dp)

    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 42.dp)
            .clip(shape)
            .then(
                if (selected) Modifier.background(Brush.horizontalGradient(palette.ctaGradient))
                else Modifier
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (type == AccountProfileType.REAL) Icons.Filled.Shield else Icons.Filled.Science,
            contentDescription = null,
            tint = if (selected) palette.accentOnCta else surfaces.textSecondary,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = type.label,
            fontSize = 10.5.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
            color = if (selected) palette.accentOnCta else surfaces.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CompactLabeledInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    isMono: Boolean = false,
    isPassword: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    trailingIcon: (@Composable () -> Unit)? = null,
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
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            color = surfaces.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        fontFamily = if (isMono) JetBrainsMonoFontFamily else MaterialTheme.typography.bodySmall.fontFamily,
                        fontSize = 11.5.sp,
                        color = surfaces.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    textStyle = TextStyle(
                        fontFamily = if (isMono) JetBrainsMonoFontFamily else MaterialTheme.typography.bodySmall.fontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = surfaces.textPrimary
                    ),
                    cursorBrush = SolidColor(palette.accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
                )
            }
            if (trailingIcon != null) {
                Spacer(modifier = Modifier.width(6.dp))
                trailingIcon()
            }
        }
    }
}

@Composable
private fun ScalpingEaEngineCard(
    state: ScalperUiState,
    onToggleEa: () -> Unit,
    onSelectSymbol: (String) -> Unit,
    onLotSizeChange: (String) -> Unit,
    onManualTrade: (TradeSide) -> Unit,
    onClosePosition: (String) -> Unit,
    onCloseAllPositions: () -> Unit
) {
    val surfaces = LocalScalperSurfaces.current
    val palette = LocalLuminousPalette.current

    ScalperCard {
        // EA status header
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
                        "AXUUSD SCALPING (${state.activeProfileType.shortLabel.uppercase()})"
                    } else {
                        "AXUUSD EA STANDBY"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (state.isEaRunning) EmeraldProfit else surfaces.textSecondary
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Magic: #77910",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = surfaces.textMuted
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Brush.horizontalGradient(palette.orbGradient))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "M1 / M5",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Equity & Run EA panel
        ScalperInsetBox(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "MT5 Equity",
                            style = MaterialTheme.typography.labelSmall,
                            color = surfaces.textSecondary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (state.isMt5Connected) {
                                "(${state.activeProfileType.shortLabel} • ${state.connectedBrokerLabel})"
                            } else {
                                "(Ready to Sync)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.accent
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = String.format(Locale.US, "$%,.2f", state.accountBalance),
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 20.sp,
                            color = surfaces.textPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        val pnlPrefix = if (state.sessionPnl >= 0) "+" else ""
                        Text(
                            text = String.format(Locale.US, "%s$%.2f", pnlPrefix, state.sessionPnl),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (state.sessionPnl >= 0) EmeraldProfit else RoseLoss
                        )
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

        // Symbol / Auto Lot / TP-SL row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ScalperDropdownSelector(
                label = "Symbol",
                selectedText = state.selectedSymbol,
                options = SCALPER_SYMBOLS,
                optionLabel = { it },
                onSelect = onSelectSymbol,
                modifier = Modifier.weight(1f),
                testTag = "ea_symbol_dropdown"
            )
            CompactLabeledInput(
                label = "Auto Lot",
                value = state.lotSizeInput,
                onValueChange = onLotSizeChange,
                placeholder = "0.50",
                isMono = true,
                keyboardType = KeyboardType.Decimal,
                modifier = Modifier.weight(1f),
                testTag = "ea_lot_input"
            )
            ScalperInsetBox(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 52.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "TP / SL PIPS",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = surfaces.textSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "12 / 6 ECN",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldProfit
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Instant manual BUY / SELL / Close All
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ManualOrderButton(
                label = stringResource(R.string.ea_buy),
                bgColor = EmeraldBg,
                borderColor = EmeraldProfit.copy(alpha = 0.4f),
                textColor = EmeraldProfit,
                onClick = { onManualTrade(TradeSide.BUY) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("manual_buy_button")
            )
            ManualOrderButton(
                label = stringResource(R.string.ea_sell),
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
                onClick = onCloseAllPositions,
                modifier = Modifier
                    .weight(1f)
                    .testTag("close_all_button")
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Live MT5 Tickets section
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "LIVE MT5 TICKETS (${state.openPositions.size})",
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = surfaces.textSecondary
            )
            Text(
                text = "Trailing SL Active",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = EmeraldProfit
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        if (state.openPositions.isEmpty()) {
            ScalperInsetBox(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (state.isMt5Connected) {
                        "Scanning M1/M5 ${state.selectedSymbol} order flow for next scalp..."
                    } else {
                        "Tap Connect MT5 above to start automated scalping."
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
                state.openPositions.forEach { pos ->
                    OpenPositionRow(pos = pos, onClose = { onClosePosition(pos.id) })
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Execution Log section
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "AXUUSD_SCALPER EXECUTION LOG",
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = surfaces.textSecondary
            )
            Text(
                text = if (state.totalClosedTrades > 0) {
                    "${state.totalClosedTrades} Trades (${state.winRatePercent}% Win)"
                } else {
                    "0 Trades"
                },
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = surfaces.textSecondary
            )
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
private fun ManualOrderButton(
    label: String,
    bgColor: Color,
    borderColor: Color,
    textColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 44.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)) {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = textColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun OpenPositionRow(
    pos: OpenPosition,
    onClose: () -> Unit
) {
    val surfaces = LocalScalperSurfaces.current
    val isBuy = pos.side == TradeSide.BUY
    val isFx = pos.symbol == "EURUSD" || pos.symbol == "GBPUSD"
    val entryFormatted = String.format(Locale.US, if (isFx) "%.5f" else "%.2f", pos.entryPrice)
    val pnlSign = if (pos.pnl >= 0) "+" else ""
    val pnlText = String.format(Locale.US, "%s$%.2f", pnlSign, pos.pnl)

    ScalperInsetBox(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = pos.symbol,
                        style = MaterialTheme.typography.labelLarge,
                        color = surfaces.textPrimary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isBuy) EmeraldBg else RoseBg
                    ) {
                        Text(
                            text = "${pos.side.name} ${pos.lot}",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isBuy) EmeraldProfit else RoseLoss,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "#${pos.ticket} @ $entryFormatted",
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
                    color = if (pos.pnl >= 0) EmeraldProfit else RoseLoss
                )
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onClose),
                    shape = RoundedCornerShape(8.dp),
                    color = surfaces.bgCard,
                    border = BorderStroke(1.dp, surfaces.borderCard)
                ) {
                    Text(
                        text = "Close",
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
