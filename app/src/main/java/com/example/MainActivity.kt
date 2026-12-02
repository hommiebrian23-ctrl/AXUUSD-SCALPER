package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppTab
import com.example.ui.components.AdaptiveSideNavRail
import com.example.ui.components.AiCopilotDialog
import com.example.ui.components.AmbientLuminousBackground
import com.example.ui.components.DownloadShareModalDialog
import com.example.ui.components.FloatingBottomNavBar
import com.example.ui.components.SupportDeskDialog
import com.example.ui.components.TopBrandHeader
import com.example.ui.screens.AiScanScreen
import com.example.ui.screens.AutoMt5Screen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AxuUsdScalperTheme
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldProfit
import com.example.ui.theme.LocalLuminousPalette
import com.example.ui.theme.LocalScalperSurfaces
import com.example.viewmodel.ScalperViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or Firebase calls
        configureAppCheck(this, intent)

        // STEP 2: Enable edge-to-edge layout
        enableEdgeToEdge()

        setContent {
            val viewModel: ScalperViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            AxuUsdScalperTheme(
                darkTheme = state.isDarkMode,
                luminousThemeId = state.themeId
            ) {
                AxuUsdScalperRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun AxuUsdScalperRoot(viewModel: ScalperViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalLuminousPalette.current
    val surfaces = LocalScalperSurfaces.current

    // Handle system Back navigation cleanly across custom tabs
    BackHandler(enabled = state.activeTab != AppTab.AUTO_MT5) {
        viewModel.selectTab(AppTab.AUTO_MT5)
    }

    // Zero-permission Android Photo Picker for chart screenshots
    val chartPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.onChartPicked(uri, uri.lastPathSegment?.substringAfterLast("/"))
        }
    }

    val launchChartPicker = {
        viewModel.selectTab(AppTab.AI_SCAN)
        chartPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    AmbientLuminousBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpandedLayout = maxWidth >= 640.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (isExpandedLayout) {
                    AdaptiveSideNavRail(
                        activeTab = state.activeTab,
                        onSelectTab = viewModel::selectTab,
                        onQuickUploadClick = launchChartPicker,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    val scrollState = rememberScrollState()

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .verticalScroll(scrollState)
                            .padding(
                                start = 14.dp,
                                end = 14.dp,
                                top = 8.dp,
                                bottom = if (isExpandedLayout) 28.dp else 118.dp
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth()) {
                            TopBrandHeader(
                                isDarkMode = state.isDarkMode,
                                isConnected = state.isMt5Connected,
                                statusLabel = if (state.isMt5Connected) {
                                    "${state.activeProfileType.shortLabel}: ${state.connectedLoginLabel}"
                                } else {
                                    "Offline"
                                },
                                onOpenDownloadClick = { viewModel.setDownloadModalVisible(true) },
                                onToggleColorMode = viewModel::toggleDarkMode
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            when (state.activeTab) {
                                AppTab.HOME -> HomeScreen(
                                    sharedLink = state.sharedLinkInput,
                                    downloadState = state.downloadState,
                                    onOpenScalper = { viewModel.selectTab(AppTab.AUTO_MT5) },
                                    onOpenAiScan = { viewModel.selectTab(AppTab.AI_SCAN) },
                                    onSharedLinkChange = viewModel::updateSharedLinkInput,
                                    onResetDefaultLink = viewModel::resetToDefaultSharedLink,
                                    onVerifyLink = viewModel::verifySharedLink,
                                    onDownloadFromLink = viewModel::startDownloadFromSharedLink,
                                    onSaveStandaloneApp = viewModel::downloadBundledStandaloneApp,
                                    onExportNativeApk = viewModel::exportNativeAndroidApk,
                                    onNotify = viewModel::showToast
                                )

                                AppTab.AUTO_MT5 -> AutoMt5Screen(
                                    state = state,
                                    onSwitchProfile = viewModel::switchProfile,
                                    onToggleBridgeGuide = viewModel::toggleBridgeGuide,
                                    onSelectBridge = { arch ->
                                        viewModel.updateActiveProfile { it.copy(bridgeArchitecture = arch) }
                                    },
                                    onSelectBroker = viewModel::selectBroker,
                                    onServerChange = { server ->
                                        viewModel.updateActiveProfile { it.copy(server = server) }
                                    },
                                    onLoginChange = { login ->
                                        viewModel.updateActiveProfile { it.copy(loginId = login) }
                                    },
                                    onPasswordChange = { pwd ->
                                        viewModel.updateActiveProfile { it.copy(password = pwd) }
                                    },
                                    onTogglePasswordVisibility = viewModel::togglePasswordVisibility,
                                    onBridgeIdChange = { id ->
                                        viewModel.updateActiveProfile { it.copy(bridgeAccountOrUrl = id) }
                                    },
                                    onBridgeTokenChange = { token ->
                                        viewModel.updateActiveProfile { it.copy(bridgeToken = token) }
                                    },
                                    onAutoScalpChange = viewModel::setAutoScalpOnConnect,
                                    onToggleMt5Connection = viewModel::toggleMt5Connection,
                                    onToggleEa = viewModel::toggleScalpingEa,
                                    onSelectSymbol = viewModel::selectSymbol,
                                    onLotSizeChange = viewModel::updateLotSize,
                                    onManualTrade = viewModel::openScalpPosition,
                                    onClosePosition = { id -> viewModel.closePosition(id) },
                                    onCloseAllPositions = viewModel::closeAllPositions
                                )

                                AppTab.AI_SCAN -> AiScanScreen(
                                    selectedPair = state.analyzerPair,
                                    selectedTimeframe = state.analyzerTimeframe,
                                    pickedChartUri = state.pickedChartUri,
                                    pickedChartName = state.pickedChartName,
                                    aiScanState = state.aiScanState,
                                    onSelectPair = viewModel::selectAnalyzerPair,
                                    onSelectTimeframe = viewModel::selectAnalyzerTimeframe,
                                    onPickChartClick = launchChartPicker,
                                    onClearChart = viewModel::clearPickedChart,
                                    onRunAnalysis = viewModel::runAiChartAnalysis
                                )

                                AppTab.SETTINGS -> SettingsScreen(
                                    isDarkMode = state.isDarkMode,
                                    activeTheme = state.themeId,
                                    sharedLink = state.sharedLinkInput,
                                    downloadState = state.downloadState,
                                    onSetDarkMode = viewModel::setDarkMode,
                                    onSelectTheme = viewModel::selectTheme,
                                    onSharedLinkChange = viewModel::updateSharedLinkInput,
                                    onResetDefaultLink = viewModel::resetToDefaultSharedLink,
                                    onVerifyLink = viewModel::verifySharedLink,
                                    onDownloadFromLink = viewModel::startDownloadFromSharedLink,
                                    onSaveStandaloneApp = viewModel::downloadBundledStandaloneApp,
                                    onExportNativeApk = viewModel::exportNativeAndroidApk,
                                    onNotify = viewModel::showToast
                                )
                            }
                        }
                    }

                    // Right-side Floating Action Buttons (AI Copilot + Support)
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .navigationBarsPadding()
                            .padding(
                                end = 12.dp,
                                bottom = if (isExpandedLayout) 20.dp else 94.dp
                            ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(palette.orbGradient))
                                .clickable { viewModel.setCopilotSheetVisible(true) }
                                .testTag("fab_ai_copilot"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = stringResource(R.string.cd_ai_copilot),
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldProfit)
                                    .border(1.5.dp, surfaces.bgMain, CircleShape)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(EmeraldProfit, EmeraldDeep)))
                                .clickable { viewModel.setSupportDialogVisible(true) }
                                .testTag("fab_support_desk"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.HeadsetMic,
                                contentDescription = stringResource(R.string.cd_support_desk),
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    // Bottom floating glass navigation bar on compact screens
                    if (!isExpandedLayout) {
                        FloatingBottomNavBar(
                            activeTab = state.activeTab,
                            onSelectTab = viewModel::selectTab,
                            onQuickUploadClick = launchChartPicker,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .widthIn(max = 520.dp)
                        )
                    }

                    // Top floating toast notification
                    androidx.compose.animation.AnimatedVisibility(
                        visible = state.toastMessage != null,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(top = 12.dp, start = 16.dp, end = 16.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = surfaces.bgCard,
                            border = BorderStroke(1.dp, palette.accent),
                            shadowElevation = 10.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = EmeraldProfit,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = state.toastMessage.orEmpty(),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = surfaces.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Working Android Download & Shared Link Modal
    if (state.showDownloadModal) {
        DownloadShareModalDialog(
            sharedLink = state.sharedLinkInput,
            downloadState = state.downloadState,
            onSharedLinkChange = viewModel::updateSharedLinkInput,
            onResetDefaultLink = viewModel::resetToDefaultSharedLink,
            onVerifyLink = viewModel::verifySharedLink,
            onDownloadFromLink = viewModel::startDownloadFromSharedLink,
            onSaveStandaloneApp = viewModel::downloadBundledStandaloneApp,
            onExportNativeApk = viewModel::exportNativeAndroidApk,
            onNotify = viewModel::showToast,
            onDismiss = { viewModel.setDownloadModalVisible(false) }
        )
    }

    // Gemini AI Copilot Modal
    if (state.showCopilotSheet) {
        AiCopilotDialog(
            messages = state.copilotMessages,
            isReplying = state.isCopilotReplying,
            onSendMessage = viewModel::sendCopilotMessage,
            onDismiss = { viewModel.setCopilotSheetVisible(false) }
        )
    }

    // Support Desk Dialog
    if (state.showSupportDialog) {
        SupportDeskDialog(
            onDismiss = { viewModel.setSupportDialogVisible(false) }
        )
    }
}
