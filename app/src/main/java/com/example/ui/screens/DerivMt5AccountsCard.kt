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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.example.data.AccountProfileType
import com.example.data.CUSTOM_MT5_SERVER_OPTION
import com.example.data.DERIV_MT5_SERVERS
import com.example.data.LinkedDerivMt5Account
import com.example.data.SavedDerivMt5Profile
import com.example.ui.components.LuminousGradientButton
import com.example.ui.components.LuminousOrbIcon
import com.example.ui.components.ScalperCard
import com.example.ui.components.ScalperDropdownSelector
import com.example.ui.components.ScalperInsetBox
import com.example.ui.theme.EmeraldBg
import com.example.ui.theme.EmeraldProfit
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLuminousPalette
import com.example.ui.theme.LocalScalperSurfaces
import com.example.ui.theme.RoseLoss
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.viewmodel.ScalperUiState

@Composable
internal fun DerivMt5AccountsCard(
    state: ScalperUiState,
    onSetMt5FormMode: (AccountProfileType) -> Unit,
    onLoginIdChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onSelectServer: (String) -> Unit,
    onCustomServerChange: (String) -> Unit,
    onSaveMt5Profile: () -> Unit,
    onSelectSavedProfile: (SavedDerivMt5Profile) -> Unit,
    onDeleteSavedProfile: (String) -> Unit,
    onRefreshLinkedMt5: () -> Unit
) {
    val surfaces = LocalScalperSurfaces.current
    val palette = LocalLuminousPalette.current

    ScalperCard(activeHighlight = state.activeMt5Profile != null) {
        // Card Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                LuminousOrbIcon(
                    icon = Icons.Filled.AccountBalanceWallet,
                    contentDescription = null,
                    size = 32.dp,
                    iconSize = 18.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.deriv_mt5_card_title).uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = surfaces.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.deriv_mt5_card_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = surfaces.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (state.isDerivConnected) {
                Surface(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 40.dp, minHeight = 40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = !state.isLoadingLinkedMt5, onClick = onRefreshLinkedMt5)
                        .testTag("refresh_linked_mt5_button"),
                    shape = RoundedCornerShape(12.dp),
                    color = surfaces.bgInput,
                    border = BorderStroke(1.dp, surfaces.borderSubtle)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                        if (state.isLoadingLinkedMt5) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = palette.accent
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = stringResource(R.string.cd_refresh_mt5_list),
                                tint = palette.accent,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Demo vs. Live Mode Switcher for Deriv MT5 Account Form
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(surfaces.bgInput)
                .border(1.dp, surfaces.borderSubtle, RoundedCornerShape(14.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Mt5ModeTogglePill(
                type = AccountProfileType.DEMO,
                selected = state.mt5FormMode == AccountProfileType.DEMO,
                onClick = { onSetMt5FormMode(AccountProfileType.DEMO) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("mt5_form_mode_demo")
            )
            Mt5ModeTogglePill(
                type = AccountProfileType.REAL,
                selected = state.mt5FormMode == AccountProfileType.REAL,
                onClick = { onSetMt5FormMode(AccountProfileType.REAL) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("mt5_form_mode_live")
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Deriv MT5 Login ID & Password inputs
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DerivMt5InputBox(
                label = stringResource(R.string.deriv_mt5_login_label),
                value = state.mt5FormLoginId,
                onValueChange = onLoginIdChange,
                placeholder = stringResource(R.string.deriv_mt5_login_placeholder),
                icon = Icons.Filled.Person,
                keyboardType = KeyboardType.Number,
                modifier = Modifier.weight(1f),
                testTag = "deriv_mt5_login_input"
            )
            DerivMt5InputBox(
                label = stringResource(R.string.deriv_mt5_password_label),
                value = state.mt5FormPassword,
                onValueChange = onPasswordChange,
                placeholder = stringResource(R.string.deriv_mt5_password_placeholder),
                icon = Icons.Filled.Lock,
                keyboardType = KeyboardType.Password,
                isPassword = true,
                passwordVisible = state.mt5FormShowPassword,
                onTogglePasswordVisibility = onTogglePasswordVisibility,
                modifier = Modifier.weight(1f),
                testTag = "deriv_mt5_password_input"
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Deriv MT5 Server dropdown (Deriv-Demo, Deriv-Server, Deriv-Server-02, Custom Server)
        ScalperDropdownSelector(
            label = stringResource(R.string.deriv_mt5_server_label),
            selectedText = state.mt5FormSelectedServer,
            options = DERIV_MT5_SERVERS,
            optionLabel = { it },
            onSelect = onSelectServer,
            modifier = Modifier.fillMaxWidth(),
            testTag = "deriv_mt5_server_dropdown"
        )

        if (state.mt5FormSelectedServer == CUSTOM_MT5_SERVER_OPTION) {
            Spacer(modifier = Modifier.height(8.dp))
            DerivMt5InputBox(
                label = stringResource(R.string.deriv_mt5_custom_server_label),
                value = state.mt5FormCustomServer,
                onValueChange = onCustomServerChange,
                placeholder = stringResource(R.string.deriv_mt5_custom_server_placeholder),
                icon = Icons.Filled.Dns,
                keyboardType = KeyboardType.Text,
                modifier = Modifier.fillMaxWidth(),
                testTag = "deriv_mt5_custom_server_input"
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        LuminousGradientButton(
            text = stringResource(R.string.deriv_mt5_save_action),
            icon = Icons.Filled.Save,
            onClick = onSaveMt5Profile,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("save_deriv_mt5_profile_button")
        )

        // Saved Deriv MT5 Profiles (password always masked in UI)
        if (state.savedMt5Profiles.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "SAVED DERIV MT5 PROFILES (${state.savedMt5Profiles.size})",
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = surfaces.textSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                state.savedMt5Profiles.forEach { profile ->
                    SavedMt5ProfileRow(
                        profile = profile,
                        selected = profile.id == state.selectedMt5ProfileId,
                        onSelect = { onSelectSavedProfile(profile) },
                        onDelete = { onDeleteSavedProfile(profile.id) }
                    )
                }
            }
        }

        // Auto-detected Linked Deriv MT5 Accounts from {"mt5_login_list": 1}
        if (state.linkedMt5Accounts.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "LINKED DERIV MT5 ACCOUNTS (${state.linkedMt5Accounts.size})",
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = EmeraldProfit
            )
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                state.linkedMt5Accounts.forEach { account ->
                    LinkedDerivMt5Row(account = account)
                }
            }
        }
    }
}

@Composable
private fun Mt5ModeTogglePill(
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
                if (selected) Modifier.background(Brush.horizontalGradient(palette.ctaGradient))
                else Modifier
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (type == AccountProfileType.REAL) Icons.Filled.Shield else Icons.Filled.Science,
            contentDescription = null,
            tint = if (selected) palette.accentOnCta else surfaces.textSecondary,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "${type.label} MT5",
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
            color = if (selected) palette.accentOnCta else surfaces.textSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun DerivMt5InputBox(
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
                        .testTag("toggle_deriv_mt5_password_button")
                )
            }
        }
    }
}

@Composable
private fun SavedMt5ProfileRow(
    profile: SavedDerivMt5Profile,
    selected: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {
    val surfaces = LocalScalperSurfaces.current
    val palette = LocalLuminousPalette.current

    ScalperInsetBox(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .testTag("saved_mt5_profile_${profile.loginId}"),
        activeBorder = selected,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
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
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (profile.isDemo) palette.glowPrimary else EmeraldBg
                    ) {
                        Text(
                            text = if (profile.isDemo) "DEMO" else "LIVE",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (profile.isDemo) palette.accent else EmeraldProfit,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = "MT5 #${profile.loginId}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = surfaces.textPrimary
                    )
                    if (selected) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = EmeraldProfit,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${profile.server} • Password: ••••••••",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = surfaces.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = Icons.Filled.DeleteOutline,
                contentDescription = stringResource(R.string.cd_delete_mt5_profile),
                tint = RoseLoss.copy(alpha = 0.85f),
                modifier = Modifier
                    .size(22.dp)
                    .clickable(onClick = onDelete)
                    .testTag("delete_mt5_profile_${profile.loginId}")
            )
        }
    }
}

@Composable
private fun LinkedDerivMt5Row(account: LinkedDerivMt5Account) {
    val surfaces = LocalScalperSurfaces.current
    val palette = LocalLuminousPalette.current

    ScalperInsetBox(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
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
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (account.isDemo) palette.glowPrimary else EmeraldBg
                    ) {
                        Text(
                            text = if (account.isDemo) "DEMO" else "LIVE",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (account.isDemo) palette.accent else EmeraldProfit,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = account.login,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = surfaces.textPrimary
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${account.server} • ${account.marketType} • 1:${account.leverage}",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = surfaces.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = account.displayBalance,
                fontFamily = SpaceGroteskFontFamily,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = EmeraldProfit
            )
        }
    }
}
