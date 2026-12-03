package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppTab
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldProfit
import com.example.ui.theme.LocalLuminousPalette
import com.example.ui.theme.LocalScalperSurfaces
import com.example.ui.theme.SpaceGroteskFontFamily

@Composable
fun AmbientLuminousBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val palette = LocalLuminousPalette.current
    val surfaces = LocalScalperSurfaces.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(surfaces.bgMain)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.glowPrimary, Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.16f),
                        radius = size.maxDimension * 0.52f
                    ),
                    radius = size.maxDimension * 0.52f,
                    center = Offset(size.width * 0.85f, size.height * 0.16f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.glowSecondary, Color.Transparent),
                        center = Offset(size.width * 0.15f, size.height * 0.58f),
                        radius = size.maxDimension * 0.48f
                    ),
                    radius = size.maxDimension * 0.48f,
                    center = Offset(size.width * 0.15f, size.height * 0.58f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.glowPrimary, Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.94f),
                        radius = size.maxDimension * 0.45f
                    ),
                    radius = size.maxDimension * 0.45f,
                    center = Offset(size.width * 0.5f, size.height * 0.94f)
                )
            }
    ) {
        content()
    }
}

@Composable
fun ScalperCard(
    modifier: Modifier = Modifier,
    activeHighlight: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val surfaces = LocalScalperSurfaces.current
    val palette = LocalLuminousPalette.current
    val borderColor = if (activeHighlight) palette.accent else surfaces.borderCard

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = surfaces.bgCard,
        border = BorderStroke(if (activeHighlight) 1.5.dp else 1.dp, borderColor),
        shadowElevation = if (surfaces.isDark) 8.dp else 3.dp
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun ScalperInsetBox(
    modifier: Modifier = Modifier,
    activeBorder: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val surfaces = LocalScalperSurfaces.current
    val palette = LocalLuminousPalette.current
    val borderColor = if (activeBorder) palette.accent else surfaces.borderSubtle

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(surfaces.bgInput)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun LuminousOrbIcon(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    iconSize: Dp = 18.dp,
    cornerRadius: Dp = 10.dp
) {
    val palette = LocalLuminousPalette.current
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(Brush.linearGradient(palette.orbGradient)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun LuminousGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val palette = LocalLuminousPalette.current
    val shape = RoundedCornerShape(14.dp)
    val brush = if (enabled) {
        Brush.horizontalGradient(palette.ctaGradient)
    } else {
        Brush.horizontalGradient(palette.ctaGradient.map { it.copy(alpha = 0.45f) })
    }

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .background(brush)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.accentOnCta,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = palette.accentOnCta,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun TopBrandHeader(
    isDarkMode: Boolean,
    isConnected: Boolean,
    statusLabel: String,
    isCheckingApkRelease: Boolean,
    onDownloadApkClick: () -> Unit,
    onToggleColorMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val surfaces = LocalScalperSurfaces.current
    val palette = LocalLuminousPalette.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LuminousOrbIcon(
                    icon = Icons.Filled.Bolt,
                    contentDescription = null,
                    size = 36.dp,
                    iconSize = 20.dp,
                    cornerRadius = 11.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.brand_title),
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.5.sp,
                            color = surfaces.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Brush.horizontalGradient(palette.orbGradient))
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.brand_pro_badge),
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.brand_subtitle),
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
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Sleek "Download Android APK" button in top navigation bar
                Box(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.horizontalGradient(palette.ctaGradient))
                        .clickable(enabled = !isCheckingApkRelease, onClick = onDownloadApkClick)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("header_download_apk_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isCheckingApkRelease) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                strokeWidth = 2.dp,
                                color = palette.accentOnCta
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Android,
                                contentDescription = stringResource(R.string.cd_download_android_apk),
                                tint = palette.accentOnCta,
                                modifier = Modifier.size(16.dp)
                            )
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = null,
                                tint = palette.accentOnCta,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.header_download_apk),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.accentOnCta,
                            maxLines = 1
                        )
                    }
                }

                // Dark / Light quick toggle
                Surface(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onToggleColorMode)
                        .testTag("header_mode_toggle_button"),
                    shape = RoundedCornerShape(12.dp),
                    color = surfaces.bgCard,
                    border = BorderStroke(1.dp, surfaces.borderCard)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isDarkMode) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                            contentDescription = stringResource(R.string.cd_toggle_theme_mode),
                            tint = if (isDarkMode) AmberWarn else palette.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Deriv account status pill
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = surfaces.bgCard,
                    border = BorderStroke(1.dp, surfaces.borderCard)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (isConnected) EmeraldProfit else AmberWarn)
                        )
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isConnected) EmeraldProfit else surfaces.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FloatingBottomNavBar(
    activeTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    onQuickUploadClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val surfaces = LocalScalperSurfaces.current
    val palette = LocalLuminousPalette.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(32.dp),
            color = surfaces.bgPill,
            border = BorderStroke(1.dp, surfaces.borderCard),
            shadowElevation = 12.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                NavPillItem(
                    label = AppTab.HOME.label,
                    icon = Icons.Filled.Home,
                    selected = activeTab == AppTab.HOME,
                    onClick = { onSelectTab(AppTab.HOME) },
                    modifier = Modifier.testTag("nav_home_tab")
                )
                NavPillItem(
                    label = AppTab.AUTO_TRADER.label,
                    icon = Icons.Filled.Bolt,
                    selected = activeTab == AppTab.AUTO_TRADER,
                    onClick = { onSelectTab(AppTab.AUTO_TRADER) },
                    modifier = Modifier.testTag("nav_auto_trader_tab")
                )

                // Spacer slot for elevated luminous upload orb
                Spacer(modifier = Modifier.width(54.dp))

                NavPillItem(
                    label = AppTab.AI_SCAN.label,
                    icon = Icons.Filled.BarChart,
                    selected = activeTab == AppTab.AI_SCAN,
                    onClick = { onSelectTab(AppTab.AI_SCAN) },
                    modifier = Modifier.testTag("nav_ai_scan_tab")
                )
                NavPillItem(
                    label = AppTab.SETTINGS.label,
                    icon = Icons.Filled.Settings,
                    selected = activeTab == AppTab.SETTINGS,
                    onClick = { onSelectTab(AppTab.SETTINGS) },
                    modifier = Modifier.testTag("nav_settings_tab")
                )
            }
        }

        // Elevated center luminous chart-upload button
        Box(
            modifier = Modifier
                .offset(y = (-14).dp)
                .size(54.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(palette.orbGradient))
                .border(2.dp, surfaces.bgMain, CircleShape)
                .clickable(onClick = onQuickUploadClick)
                .testTag("nav_quick_upload_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Upload,
                contentDescription = stringResource(R.string.cd_upload_chart),
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun NavPillItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val surfaces = LocalScalperSurfaces.current
    val palette = LocalLuminousPalette.current
    val shape = RoundedCornerShape(20.dp)

    Column(
        modifier = modifier
            .defaultMinSize(minWidth = 58.dp, minHeight = 48.dp)
            .clip(shape)
            .then(
                if (selected) {
                    Modifier
                        .background(palette.glowPrimary)
                        .border(1.dp, palette.accent, shape)
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) palette.accent else surfaces.textSecondary,
            modifier = Modifier.size(19.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) surfaces.textPrimary else surfaces.textSecondary,
            maxLines = 1
        )
    }
}

@Composable
fun AdaptiveSideNavRail(
    activeTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    onQuickUploadClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val surfaces = LocalScalperSurfaces.current
    val palette = LocalLuminousPalette.current

    NavigationRail(
        modifier = modifier,
        containerColor = surfaces.bgCard,
        header = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(palette.orbGradient))
                    .clickable(onClick = onQuickUploadClick)
                    .testTag("rail_quick_upload_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Upload,
                    contentDescription = stringResource(R.string.cd_upload_chart),
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    ) {
        val items = listOf(
            Triple(AppTab.HOME, Icons.Filled.Home, AppTab.HOME.label),
            Triple(AppTab.AUTO_TRADER, Icons.Filled.Bolt, AppTab.AUTO_TRADER.label),
            Triple(AppTab.AI_SCAN, Icons.Filled.BarChart, AppTab.AI_SCAN.label),
            Triple(AppTab.SETTINGS, Icons.Filled.Settings, AppTab.SETTINGS.label)
        )
        items.forEach { (tab, icon, label) ->
            NavigationRailItem(
                selected = activeTab == tab,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (activeTab == tab) palette.accent else surfaces.textSecondary
                    )
                },
                label = {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (activeTab == tab) surfaces.textPrimary else surfaces.textSecondary
                    )
                }
            )
        }
    }
}

@Composable
fun <T> ScalperDropdownSelector(
    label: String,
    selectedText: String,
    options: List<T>,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = ""
) {
    val surfaces = LocalScalperSurfaces.current
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        ScalperInsetBox(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .clickable { expanded = true }
                .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                text = label.uppercase(),
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                color = surfaces.textSecondary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = selectedText,
                    style = MaterialTheme.typography.labelLarge,
                    fontSize = 12.sp,
                    color = surfaces.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = surfaces.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = surfaces.bgInput
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = optionLabel(option),
                            style = MaterialTheme.typography.bodyMedium,
                            color = surfaces.textPrimary
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(option)
                    }
                )
            }
        }
    }
}
