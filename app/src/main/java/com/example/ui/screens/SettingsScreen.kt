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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.OperatorSessionSnapshot
import com.example.core.PermissionSnapshot
import com.example.data.CrustSettingsData
import com.example.ui.theme.CrustBlack
import com.example.ui.theme.CrustBorder
import com.example.ui.theme.CrustBorderSubtle
import com.example.ui.theme.CrustReadyGreen
import com.example.ui.theme.CrustStopRed
import com.example.ui.theme.CrustSurface
import com.example.ui.theme.CrustTextSecondary
import com.example.ui.theme.CrustWhite

@Composable
fun SettingsScreen(
    session: OperatorSessionSnapshot,
    permissions: PermissionSnapshot,
    settings: CrustSettingsData,
    contentPadding: PaddingValues,
    onToggleActivation: () -> Unit,
    onStopImmediately: () -> Unit,
    onRequestOverlay: () -> Unit,
    onRequestAccessibility: () -> Unit,
    onRequestMicrophone: () -> Unit,
    onRequestNotifications: () -> Unit,
    onRequestDefaultAssistant: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onSetRequireConfirmation: (Boolean) -> Unit,
    onSetVoiceReply: (Boolean) -> Unit,
    onSetPartialPrelaunch: (Boolean) -> Unit,
    onSetLowPowerMode: (Boolean) -> Unit,
    onSetCursorFeedback: (Boolean) -> Unit,
    onSetAutoRunOnDesktop: (Boolean) -> Unit,
    onClearHistory: () -> Unit,
    onReopenOnboarding: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 96.dp,
            start = 18.dp,
            end = 18.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Settings", style = MaterialTheme.typography.headlineMedium, color = CrustWhite)
            Text(
                "Privacy dashboard & Realme 12x 5G optimization",
                style = MaterialTheme.typography.bodySmall,
                color = CrustTextSecondary
            )
        }

        // Live Operator Control Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(CrustSurface)
                    .border(1.dp, CrustBorder, RoundedCornerShape(24.dp))
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (session.isActivated) CrustReadyGreen else CrustTextSecondary)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (session.isActivated) "CRUST Active (${session.state.label})" else "CRUST Deactivated",
                        style = MaterialTheme.typography.titleMedium,
                        color = CrustWhite
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Mic active: ${if (session.isMicActive) "YES" else "No"} · Overlay: ${if (session.isOverlayVisible) "Visible" else "Hidden"} · Screen capture: ${if (session.isScreenCaptureActive) "Active" else "Off"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = CrustTextSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    session.streamingModeNotice,
                    style = MaterialTheme.typography.labelMedium,
                    color = CrustTextSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onToggleActivation,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("settings_toggle_activation"),
                        shape = RoundedCornerShape(99.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (session.isActivated) Color(0xFF1F1F26) else CrustWhite,
                            contentColor = if (session.isActivated) CrustWhite else CrustBlack
                        )
                    ) {
                        Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (session.isActivated) "Deactivate" else "Activate")
                    }
                    OutlinedButton(
                        onClick = onStopImmediately,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("settings_stop_now"),
                        shape = RoundedCornerShape(99.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, CrustStopRed.copy(alpha = 0.6f))
                    ) {
                        Icon(Icons.Rounded.StopCircle, contentDescription = null, tint = CrustStopRed, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Stop Now", color = CrustStopRed)
                    }
                }
            }
        }

        // Transparent Permissions Section
        item {
            Text("Permissions", style = MaterialTheme.typography.titleMedium, color = CrustWhite)
        }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(CrustSurface)
                    .border(1.dp, CrustBorder, RoundedCornerShape(22.dp))
                    .padding(6.dp)
            ) {
                PermissionRow(Icons.Rounded.Layers, "Display over other apps", permissions.overlayGranted, onRequestOverlay)
                PermissionRow(Icons.Rounded.AccessibilityNew, "Accessibility automation", permissions.accessibilityEnabled, onRequestAccessibility)
                PermissionRow(Icons.Rounded.Mic, "Microphone", permissions.microphoneGranted, onRequestMicrophone)
                PermissionRow(Icons.Rounded.Notifications, "Notifications", permissions.notificationsGranted, onRequestNotifications)
                PermissionRow(Icons.Rounded.Mic, "Default assistant (Home hold)", permissions.isDefaultAssistant, onRequestDefaultAssistant)
            }
        }

        // Automation & Speed Preferences
        item {
            Text("Safety & Performance", style = MaterialTheme.typography.titleMedium, color = CrustWhite)
        }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(CrustSurface)
                    .border(1.dp, CrustBorder, RoundedCornerShape(22.dp))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                SettingsSwitchRow(
                    title = "Approve sensitive actions",
                    subtitle = "Require confirmation before sending, deleting, or editing",
                    checked = settings.requireConfirmationForSensitive,
                    onCheckedChange = onSetRequireConfirmation
                )
                SettingsSwitchRow(
                    title = "Voice replies (TTS)",
                    subtitle = "Speak concise responses aloud after planning",
                    checked = settings.voiceReplyEnabled,
                    onCheckedChange = onSetVoiceReply
                )
                SettingsSwitchRow(
                    title = "Early intent pre-launch",
                    subtitle = "Safely launch recognized apps while you finish speaking",
                    checked = settings.partialIntentPrelaunchEnabled,
                    onCheckedChange = onSetPartialPrelaunch
                )
                SettingsSwitchRow(
                    title = "Run live on desktop",
                    subtitle = "Auto-minimize CRUST so you watch the Dart cursor work over apps",
                    checked = settings.autoRunOnDesktopEnabled,
                    onCheckedChange = onSetAutoRunOnDesktop
                )
                SettingsSwitchRow(
                    title = "Visual cursor overlay",
                    subtitle = "Render CRUST Dart cursor, flight trail & target-lock brackets",
                    checked = settings.cursorFeedbackEnabled,
                    onCheckedChange = onSetCursorFeedback
                )
                SettingsSwitchRow(
                    title = "Realme 12x 5G efficiency mode",
                    subtitle = "Lower ambient orb frame load to preserve 6 GB RAM & battery",
                    checked = settings.lowPowerModeEnabled,
                    onCheckedChange = onSetLowPowerMode
                )
            }
        }

        // Maintenance & Revoke Controls
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(CrustSurface)
                    .border(1.dp, CrustBorder, RoundedCornerShape(22.dp))
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ActionLinkRow(Icons.Rounded.Refresh, "Review Permission Onboarding", onReopenOnboarding)
                ActionLinkRow(Icons.Rounded.AccessibilityNew, "Manage / Revoke System Permissions", onOpenAppSettings)
                ActionLinkRow(Icons.Rounded.DeleteSweep, "Clear Task History", onClearHistory, tint = CrustStopRed)
            }
        }

        // Honest Private APK Build Note
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(CrustSurface)
                    .border(1.dp, CrustBorderSubtle, RoundedCornerShape(22.dp))
                    .padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Build, contentDescription = null, tint = CrustWhite, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Private APK Installation", style = MaterialTheme.typography.titleSmall, color = CrustWhite)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Build privately via AI Studio Export (APK/ZIP) or run './gradlew assembleDebug' locally. On Realme 12x 5G (ColorOS / Realme UI), allow Background Activity and enable Accessibility under Downloaded Apps.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CrustTextSecondary
                )
            }
        }
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    label: String,
    granted: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = if (granted) CrustReadyGreen else CrustWhite, modifier = Modifier.size(19.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = CrustWhite, modifier = Modifier.weight(1f))
        Text(
            text = if (granted) "Active" else "Enable",
            style = MaterialTheme.typography.labelLarge,
            color = if (granted) CrustReadyGreen else CrustTextSecondary
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = CrustWhite)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = CrustTextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = CrustBlack,
                checkedTrackColor = CrustWhite,
                uncheckedThumbColor = CrustTextSecondary,
                uncheckedTrackColor = Color(0xFF1D1D23),
                uncheckedBorderColor = CrustBorder
            )
        )
    }
}

@Composable
private fun ActionLinkRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    tint: Color = CrustWhite
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(title, style = MaterialTheme.typography.bodyMedium, color = tint)
    }
}
