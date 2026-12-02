package com.example.ui.screens

import android.net.Uri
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ANALYZER_PAIRS
import com.example.data.ANALYZER_TIMEFRAMES
import com.example.data.AiScanUiState
import com.example.ui.components.LuminousGradientButton
import com.example.ui.components.ScalperCard
import com.example.ui.components.ScalperDropdownSelector
import com.example.ui.components.ScalperInsetBox
import com.example.ui.theme.EmeraldProfit
import com.example.ui.theme.LocalLuminousPalette
import com.example.ui.theme.LocalScalperSurfaces
import com.example.ui.theme.RoseBg
import com.example.ui.theme.RoseLoss

@Composable
fun AiScanScreen(
    selectedPair: String,
    selectedTimeframe: String,
    pickedChartUri: Uri?,
    pickedChartName: String?,
    aiScanState: AiScanUiState,
    onSelectPair: (String) -> Unit,
    onSelectTimeframe: (String) -> Unit,
    onPickChartClick: () -> Unit,
    onClearChart: () -> Unit,
    onRunAnalysis: () -> Unit,
    modifier: Modifier = Modifier
) {
    val surfaces = LocalScalperSurfaces.current
    val palette = LocalLuminousPalette.current

    ScalperCard(
        modifier = modifier,
        activeHighlight = true,
        contentPadding = PaddingValues(18.dp)
    ) {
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
                        .background(EmeraldProfit)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "AXUUSD AI ENGINE ACTIVE",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.accent
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Brush.horizontalGradient(palette.orbGradient))
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "GEMINI 3.8",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = stringResource(R.string.ai_engine_title),
            style = MaterialTheme.typography.headlineSmall,
            color = surfaces.textPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.ai_engine_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = surfaces.textSecondary
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ScalperDropdownSelector(
                label = "Instrument",
                selectedText = selectedPair,
                options = ANALYZER_PAIRS,
                optionLabel = { it },
                onSelect = onSelectPair,
                modifier = Modifier.weight(1f),
                testTag = "ai_pair_dropdown"
            )
            ScalperDropdownSelector(
                label = "TF",
                selectedText = selectedTimeframe,
                options = ANALYZER_TIMEFRAMES,
                optionLabel = { it },
                onSelect = onSelectTimeframe,
                modifier = Modifier.width(96.dp),
                testTag = "ai_timeframe_dropdown"
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Zero-permission Android Photo Picker attachment area
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onPickChartClick)
                .testTag("ai_attach_chart_button"),
            shape = RoundedCornerShape(14.dp),
            color = surfaces.bgInput,
            border = BorderStroke(1.dp, surfaces.borderSubtle)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.AddPhotoAlternate,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = pickedChartName ?: stringResource(R.string.ai_attach_chart),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (pickedChartName != null) surfaces.textPrimary else surfaces.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (pickedChartUri != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = surfaces.textSecondary,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable(onClick = onClearChart)
                    )
                }
            }
        }

        if (pickedChartUri != null) {
            Spacer(modifier = Modifier.height(10.dp))
            AsyncImage(
                model = pickedChartUri,
                contentDescription = "Attached chart screenshot preview",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        val isBusy = aiScanState is AiScanUiState.Loading || aiScanState is AiScanUiState.Streaming
        LuminousGradientButton(
            text = if (isBusy) "Analyzing Liquidity & Order Blocks..." else stringResource(R.string.ai_generate_setup),
            icon = Icons.Filled.AutoAwesome,
            enabled = !isBusy,
            onClick = onRunAnalysis,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_generate_setup_button")
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Output panel
        ScalperInsetBox(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 148.dp),
            contentPadding = PaddingValues(14.dp)
        ) {
            when (aiScanState) {
                AiScanUiState.Idle -> {
                    Text(
                        text = "Select XAUUSD or attach a chart screenshot above to generate institutional multi-timeframe liquidity & order block setups.",
                        style = MaterialTheme.typography.bodySmall,
                        color = surfaces.textMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp)
                    )
                }

                AiScanUiState.Loading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(26.dp),
                            strokeWidth = 2.5.dp,
                            color = palette.accent
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Scanning $selectedPair ($selectedTimeframe) institutional structure...",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.accent,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                is AiScanUiState.Streaming -> {
                    Text(
                        text = aiScanState.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = surfaces.textPrimary
                    )
                }

                is AiScanUiState.Success -> {
                    Text(
                        text = aiScanState.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = surfaces.textPrimary
                    )
                }

                is AiScanUiState.Error -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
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
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = aiScanState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = surfaces.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}
