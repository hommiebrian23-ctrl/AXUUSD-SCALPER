package com.example.ui.components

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.CopilotMessage
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldProfit
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LocalLuminousPalette
import com.example.ui.theme.LocalScalperSurfaces

@Composable
fun AiCopilotDialog(
    messages: List<CopilotMessage>,
    isReplying: Boolean,
    onSendMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val surfaces = LocalScalperSurfaces.current
    val palette = LocalLuminousPalette.current
    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp)
                .imePadding(),
            shape = RoundedCornerShape(28.dp),
            color = surfaces.bgCard,
            border = BorderStroke(1.5.dp, palette.accent)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LuminousOrbIcon(
                            icon = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            size = 34.dp,
                            iconSize = 18.dp,
                            cornerRadius = 17.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "AxuUsd Scalper Copilot",
                                style = MaterialTheme.typography.titleSmall,
                                color = surfaces.textPrimary
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldProfit)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Gemini 3.8 Flash • Deriv WebSocket Synced",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldProfit
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(surfaces.bgInput)
                            .clickable(onClick = onDismiss)
                            .testTag("close_copilot_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = surfaces.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Messages list
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 220.dp, max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                        ) {
                            val bubbleShape = if (msg.isUser) {
                                RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp)
                            } else {
                                RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp)
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.86f)
                                    .clip(bubbleShape)
                                    .then(
                                        if (msg.isUser) {
                                            Modifier.background(Brush.horizontalGradient(palette.ctaGradient))
                                        } else {
                                            Modifier
                                                .background(surfaces.bgInput)
                                                .border(1.dp, surfaces.borderSubtle, bubbleShape)
                                        }
                                    )
                                    .padding(horizontal = 13.dp, vertical = 10.dp)
                            ) {
                                val displayText = if (msg.isStreaming && msg.text.isBlank()) {
                                    "Analyzing..."
                                } else {
                                    msg.text
                                }
                                Text(
                                    text = displayText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (msg.isUser) palette.accentOnCta else surfaces.textPrimary
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Input row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(surfaces.bgInput)
                            .border(1.dp, surfaces.borderSubtle, RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (draft.isEmpty()) {
                            Text(
                                text = "Ask about XAUUSD scalping or Deriv API...",
                                style = MaterialTheme.typography.bodySmall,
                                color = surfaces.textMuted
                            )
                        }
                        BasicTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            textStyle = TextStyle(
                                fontFamily = InterFontFamily,
                                fontSize = 13.sp,
                                color = surfaces.textPrimary
                            ),
                            cursorBrush = SolidColor(palette.accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("copilot_input_field")
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(palette.orbGradient))
                            .clickable(enabled = !isReplying && draft.isNotBlank()) {
                                val messageToSend = draft
                                draft = ""
                                onSendMessage(messageToSend)
                            }
                            .testTag("copilot_send_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = stringResource(R.string.cd_send_message),
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SupportDeskDialog(
    onDismiss: () -> Unit
) {
    val surfaces = LocalScalperSurfaces.current

    Dialog(onDismissRequest = onDismiss) {
        ScalperCard(contentPadding = PaddingValues(22.dp)) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .align(Alignment.CenterHorizontally)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(EmeraldProfit, EmeraldDeep))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.HeadsetMic,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.support_title),
                style = MaterialTheme.typography.titleMedium,
                color = surfaces.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.support_desc),
                style = MaterialTheme.typography.bodySmall,
                color = surfaces.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(14.dp))

            ScalperInsetBox(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("WhatsApp Desk:", style = MaterialTheme.typography.bodySmall, color = surfaces.textSecondary)
                    Text("+254 700 123 456", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = EmeraldProfit)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Deriv Endpoint:", style = MaterialTheme.typography.bodySmall, color = surfaces.textSecondary)
                    Text("ws.derivws.com (v3)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = EmeraldProfit)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onDismiss)
                    .testTag("close_support_dialog_button"),
                shape = RoundedCornerShape(14.dp),
                color = surfaces.bgInput,
                border = BorderStroke(1.dp, surfaces.borderSubtle)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.cd_close),
                        style = MaterialTheme.typography.labelLarge,
                        color = surfaces.textPrimary
                    )
                }
            }
        }
    }
}
