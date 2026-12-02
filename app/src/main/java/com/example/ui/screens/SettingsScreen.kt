package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DownloadUiState
import com.example.data.LuminousThemeId
import com.example.ui.components.DownloadShareHubCard
import com.example.ui.components.LuminousOrbIcon
import com.example.ui.components.ScalperCard
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.IndigoIcon
import com.example.ui.theme.LocalLuminousPalette
import com.example.ui.theme.LocalScalperSurfaces
import com.example.ui.theme.luminousPaletteFor

@Composable
fun SettingsScreen(
    isDarkMode: Boolean,
    activeTheme: LuminousThemeId,
    sharedLink: String,
    downloadState: DownloadUiState,
    onSetDarkMode: (Boolean) -> Unit,
    onSelectTheme: (LuminousThemeId) -> Unit,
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
        // Card 1: Appearance Mode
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

        // Card 2: 5 Luminous IG Themes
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

        // Card 3: Working Android App Download & Shared Link Center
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

@Composable
private fun ModeOptionTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
