package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.core.ConversationMessage
import com.example.core.OperatorSessionSnapshot
import com.example.core.OperatorState
import com.example.core.StepStatus
import com.example.ui.theme.CrustBlack
import com.example.ui.theme.CrustBorder
import com.example.ui.theme.CrustBorderSubtle
import com.example.ui.theme.CrustReadyGreen
import com.example.ui.theme.CrustStopRed
import com.example.ui.theme.CrustSurface
import com.example.ui.theme.CrustTextSecondary
import com.example.ui.theme.CrustTextTertiary
import com.example.ui.theme.CrustWarningAmber
import com.example.ui.theme.CrustWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationSheet(
    session: OperatorSessionSnapshot,
    messages: List<ConversationMessage>,
    onDismiss: () -> Unit,
    onSendCommand: (String) -> Unit,
    onToggleVoice: () -> Unit,
    onTogglePause: () -> Unit,
    onStopImmediately: () -> Unit,
    onApprovePlan: (String) -> Unit,
    onRejectPlan: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var text by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0B0B0E),
        contentColor = CrustWhite,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            // Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("CRUST Operator", style = MaterialTheme.typography.titleLarge, color = CrustWhite)
                    Text(
                        "${session.state.label.uppercase()} · ${session.currentActionLabel.ifBlank { session.state.detail }}",
                        style = MaterialTheme.typography.labelMedium,
                        color = when (session.state) {
                            OperatorState.NEEDS_APPROVAL -> CrustWarningAmber
                            OperatorState.FAILED -> CrustStopRed
                            OperatorState.COMPLETED, OperatorState.READY -> CrustReadyGreen
                            else -> CrustTextSecondary
                        },
                        maxLines = 1
                    )
                }
                IconButton(onClick = onTogglePause) {
                    Icon(
                        imageVector = if (session.state == OperatorState.PAUSED) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = "Pause or resume",
                        tint = CrustWhite
                    )
                }
                IconButton(onClick = onStopImmediately) {
                    Icon(
                        imageVector = Icons.Rounded.StopCircle,
                        contentDescription = "Stop immediately",
                        tint = CrustStopRed
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = CrustTextSecondary)
                }
            }

            if (session.liveTranscript.isNotBlank() && session.isMicActive) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "\"${session.liveTranscript}\"",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CrustWhite,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF15151B))
                        .border(1.dp, CrustBorder, RoundedCornerShape(14.dp))
                        .padding(10.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Pending Approval Banner
            session.pendingApprovalPlan?.let { pending ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF1A180D))
                        .border(1.dp, CrustWarningAmber.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                        .padding(12.dp)
                ) {
                    Text("Approval Required", style = MaterialTheme.typography.titleSmall, color = CrustWarningAmber)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        pending.approvalReason.ifBlank { pending.summary },
                        style = MaterialTheme.typography.bodySmall,
                        color = CrustWhite
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onApprovePlan(pending.id) },
                            modifier = Modifier.weight(1f).testTag("approve_plan_button"),
                            shape = RoundedCornerShape(99.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CrustWhite, contentColor = CrustBlack)
                        ) {
                            Text("Approve")
                        }
                        OutlinedButton(
                            onClick = { onRejectPlan(pending.id) },
                            modifier = Modifier.weight(1f).testTag("reject_plan_button"),
                            shape = RoundedCornerShape(99.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, CrustBorder)
                        ) {
                            Text("Deny", color = CrustWhite)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Messages + Structured Plans
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 80.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Ask CRUST to open an app, create a budget sheet, research, or organize your day.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CrustTextSecondary
                            )
                        }
                    }
                } else {
                    items(messages, key = { it.id }) { msg ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = if (msg.isUser) Alignment.End else Alignment.Start
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(
                                        when {
                                            msg.isUser -> CrustWhite
                                            msg.isError -> Color(0xFF281214)
                                            else -> CrustSurface
                                        }
                                    )
                                    .border(
                                        1.dp,
                                        if (msg.isError) CrustStopRed.copy(alpha = 0.5f) else CrustBorderSubtle,
                                        RoundedCornerShape(18.dp)
                                    )
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (msg.isUser) CrustBlack else CrustWhite
                                )
                            }

                            msg.plan?.let { plan ->
                                Spacer(modifier = Modifier.height(6.dp))
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color(0xFF121216))
                                        .border(1.dp, CrustBorder, RoundedCornerShape(16.dp))
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        "PLAN · ${plan.targetAppName}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CrustTextSecondary
                                    )
                                    plan.steps.forEach { step ->
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = when (step.status) {
                                                    StepStatus.VERIFIED -> Icons.Rounded.CheckCircle
                                                    StepStatus.FAILED -> Icons.Rounded.ErrorOutline
                                                    else -> Icons.Rounded.PlayArrow
                                                },
                                                contentDescription = step.status.name,
                                                tint = when (step.status) {
                                                    StepStatus.VERIFIED -> CrustReadyGreen
                                                    StepStatus.FAILED -> CrustStopRed
                                                    else -> CrustTextSecondary
                                                },
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(step.title, style = MaterialTheme.typography.labelLarge, color = CrustWhite)
                                                if (step.verificationNote.isNotBlank()) {
                                                    Text(step.verificationNote, style = MaterialTheme.typography.bodySmall, color = CrustTextSecondary)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (session.isAiStreaming) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(4.dp)
                        ) {
                            CircularProgressIndicator(
                                color = CrustWhite,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Planning with Gemini...", style = MaterialTheme.typography.bodySmall, color = CrustTextSecondary)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Composer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(99.dp))
                    .background(CrustSurface)
                    .border(1.dp, CrustBorder, RoundedCornerShape(99.dp))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = CrustWhite),
                    cursorBrush = SolidColor(CrustWhite),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (text.isNotBlank()) {
                                onSendCommand(text)
                                text = ""
                            }
                        }
                    ),
                    decorationBox = { inner ->
                        if (text.isEmpty()) {
                            Text("Type a command...", style = MaterialTheme.typography.bodyMedium, color = CrustTextTertiary)
                        }
                        inner()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 10.dp)
                        .testTag("sheet_command_input")
                )
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(CrustWhite)
                        .clickable(onClick = onToggleVoice)
                        .testTag("sheet_mic_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (session.isMicActive) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                        contentDescription = "Voice toggle",
                        tint = CrustBlack,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = {
                        if (text.isNotBlank()) {
                            onSendCommand(text)
                            text = ""
                        }
                    }
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = CrustWhite)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
