package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WavingHand
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.OperatorSessionSnapshot
import com.example.core.OperatorState
import com.example.core.PermissionSnapshot
import com.example.data.TaskEntity
import com.example.ui.components.CrustHeroOrb
import com.example.ui.components.CrustLogoReticle
import com.example.ui.components.ListeningWaveformBar
import com.example.ui.theme.CrustBorder
import com.example.ui.theme.CrustBorderSubtle
import com.example.ui.theme.CrustReadyGreen
import com.example.ui.theme.CrustStopRed
import com.example.ui.theme.CrustSurface
import com.example.ui.theme.CrustSurfaceGlass
import com.example.ui.theme.CrustTextSecondary
import com.example.ui.theme.CrustTextTertiary
import com.example.ui.theme.CrustWarningAmber
import com.example.ui.theme.CrustWhite

@Composable
fun HomeScreen(
    session: OperatorSessionSnapshot,
    permissions: PermissionSnapshot,
    recentTasks: List<TaskEntity>,
    lowPowerMode: Boolean,
    contentPadding: PaddingValues,
    onToggleActivation: () -> Unit,
    onToggleVoice: () -> Unit,
    onSubmitText: (String) -> Unit,
    onQuickAction: (String) -> Unit,
    onOpenActivity: () -> Unit,
    onOpenAgents: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenConversation: () -> Unit,
    onStopImmediately: () -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    var showStatusMenu by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A0A0C), Color(0xFF000000), Color(0xFF050506))
                )
            )
            .verticalScroll(scrollState)
            .padding(
                top = contentPadding.calculateTopPadding() + 8.dp,
                bottom = contentPadding.calculateBottomPadding() + 92.dp,
                start = 18.dp,
                end = 18.dp
            )
    ) {
        // Top Brand Header matching reference screenshot
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CrustLogoReticle(size = 42.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(30.dp)
                    .background(CrustBorder)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "CRUST",
                    style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 1.6.sp),
                    color = CrustWhite
                )
                Text(
                    text = "Your AI action agent",
                    style = MaterialTheme.typography.bodySmall,
                    color = CrustTextSecondary
                )
            }

            // Ready status dropdown pill
            Box {
                val dotColor = when {
                    session.state == OperatorState.NEEDS_APPROVAL -> CrustWarningAmber
                    session.state == OperatorState.FAILED -> CrustStopRed
                    session.isActivated -> CrustReadyGreen
                    else -> CrustTextSecondary
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(CrustSurfaceGlass)
                        .border(1.dp, CrustBorder, RoundedCornerShape(99.dp))
                        .clickable { showStatusMenu = true }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("status_ready_pill"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = if (session.isActivated) session.state.label else "Paused",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                        color = CrustWhite,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Operator status menu",
                        tint = CrustTextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                DropdownMenu(
                    expanded = showStatusMenu,
                    onDismissRequest = { showStatusMenu = false },
                    containerColor = Color(0xFF141418)
                ) {
                    DropdownMenuItem(
                        text = { Text(if (session.isActivated) "Deactivate Overlay" else "Activate CRUST", color = CrustWhite) },
                        onClick = {
                            showStatusMenu = false
                            onToggleActivation()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Open Conversation", color = CrustWhite) },
                        onClick = {
                            showStatusMenu = false
                            onOpenConversation()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Stop Immediately", color = CrustStopRed) },
                        onClick = {
                            showStatusMenu = false
                            onStopImmediately()
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Greeting block
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Hello!",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                color = CrustWhite
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Rounded.WavingHand,
                contentDescription = null,
                tint = CrustWhite,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "What should I do?",
            style = MaterialTheme.typography.displaySmall,
            color = CrustWhite
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = if (session.isActivated) {
                "Tell CRUST what to handle..."
            } else {
                "Tap Ready above or activate overlay anytime."
            },
            style = MaterialTheme.typography.bodyLarge,
            color = CrustTextSecondary
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Center hero luminous orb + tilted orbital rings + black cursor + CRUST Core pill
        CrustHeroOrb(
            state = session.state,
            lowPowerMode = lowPowerMode,
            onCoreClick = onOpenAgents,
            onOrbClick = onToggleVoice,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Live Listening Waveform Capsule
        ListeningWaveformBar(
            state = session.state,
            isMicActive = session.isMicActive,
            amplitude = session.audioAmplitude,
            liveTranscript = session.liveTranscript,
            partialHint = session.partialIntentHint,
            onClick = onToggleVoice
        )

        Spacer(modifier = Modifier.height(14.dp))

        // 3 Quick Action Pills (Research / Organize / Create)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickActionChip(
                icon = Icons.Rounded.Search,
                title = "Research",
                subtitle = "Find & Explore",
                onClick = { onQuickAction("Compare top Android productivity tools and open Chrome search") },
                modifier = Modifier.weight(1f),
                testTag = "quick_action_research"
            )
            QuickActionChip(
                icon = Icons.Rounded.GridView,
                title = "Organize",
                subtitle = "Plan & Manage",
                onClick = { onQuickAction("Open Google Sheets and create a monthly budget spreadsheet") },
                modifier = Modifier.weight(1f),
                testTag = "quick_action_organize"
            )
            QuickActionChip(
                icon = Icons.Rounded.AutoAwesome,
                title = "Create",
                subtitle = "Build & Generate",
                onClick = { onQuickAction("Draft a focused weekly plan checklist in Notes") },
                modifier = Modifier.weight(1f),
                testTag = "quick_action_create"
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Recent Activity card backed by real Room task history
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(CrustSurface)
                .border(1.dp, CrustBorder, RoundedCornerShape(24.dp))
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Description,
                    contentDescription = null,
                    tint = CrustWhite,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Recent Activity",
                    style = MaterialTheme.typography.titleMedium,
                    color = CrustWhite,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .clickable(onClick = onOpenActivity)
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                        .testTag("recent_activity_view_all"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "View All",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                        color = CrustWhite
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "View all activity",
                        tint = CrustWhite,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val latest = recentTasks.firstOrNull()
            if (latest != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF141418))
                        .border(1.dp, CrustBorderSubtle, RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenActivity)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(Color(0xFF232329)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = CrustWhite,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = latest.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = CrustWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${latest.status.lowercase().replaceFirstChar { it.uppercase() }} · ${latest.stepCount} steps",
                            style = MaterialTheme.typography.bodySmall,
                            color = CrustTextSecondary
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = latest.status,
                        tint = if (latest.status == "COMPLETED") CrustWhite else CrustTextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF131317))
                        .border(1.dp, CrustBorderSubtle, RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenConversation)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF202026)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = CrustTextSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "No tasks executed yet",
                            style = MaterialTheme.typography.titleSmall,
                            color = CrustWhite
                        )
                        Text(
                            text = "Speak or tap a quick action to start",
                            style = MaterialTheme.typography.bodySmall,
                            color = CrustTextSecondary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Safety Approval Banner Pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(99.dp))
                .background(CrustSurface)
                .border(1.dp, CrustBorder, RoundedCornerShape(99.dp))
                .clickable(onClick = onOpenSettings)
                .padding(start = 14.dp, end = 8.dp, top = 9.dp, bottom = 9.dp)
                .testTag("safety_manage_banner"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = "Safety protection",
                tint = CrustWhite,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "You approve sensitive actions",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp),
                    color = CrustWhite
                )
                Text(
                    text = "${permissions.coreGrantedCount}/4 core permissions active · Control in your hands.",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                    color = CrustTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(Color(0xFF1A1A1F))
                    .border(1.dp, CrustBorder, RoundedCornerShape(99.dp))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Manage",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.5.sp),
                    color = CrustWhite
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = CrustWhite,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Bottom Input Bar: Paperclip | Ask CRUST anything... | White Mic Circle | Send
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(99.dp))
                .background(CrustSurface)
                .border(1.dp, CrustBorder, RoundedCornerShape(99.dp))
                .padding(horizontal = 6.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenConversation)
                    .testTag("home_open_chat_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AttachFile,
                    contentDescription = "Open full command panel",
                    tint = CrustWhite,
                    modifier = Modifier.size(20.dp)
                )
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(22.dp)
                    .background(CrustBorder)
            )
            Spacer(modifier = Modifier.width(12.dp))

            BasicTextField(
                value = inputText,
                onValueChange = { inputText = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = CrustWhite),
                cursorBrush = SolidColor(CrustWhite),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (inputText.isNotBlank()) {
                            onSubmitText(inputText)
                            inputText = ""
                        }
                    }
                ),
                decorationBox = { inner ->
                    if (inputText.isEmpty()) {
                        Text(
                            text = "Ask CRUST anything...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CrustTextTertiary
                        )
                    }
                    inner()
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("home_command_input")
            )

            // Prominent circular white Microphone button
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(CrustWhite)
                    .clickable(onClick = onToggleVoice)
                    .testTag("home_mic_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (session.isMicActive) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                    contentDescription = if (session.isMicActive) "Stop listening" else "Start voice command",
                    tint = Color.Black,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(22.dp)
                    .background(CrustBorder)
            )

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable {
                        if (inputText.isNotBlank()) {
                            onSubmitText(inputText)
                            inputText = ""
                        } else {
                            onOpenConversation()
                        }
                    }
                    .testTag("home_send_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "Send command",
                    tint = CrustWhite,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun QuickActionChip(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(99.dp))
            .background(CrustSurface)
            .border(1.dp, CrustBorder, RoundedCornerShape(99.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = CrustWhite,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.5.sp),
                color = CrustWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                color = CrustTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = CrustTextSecondary,
            modifier = Modifier.size(13.dp)
        )
    }
}
