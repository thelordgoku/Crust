package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.PermissionSnapshot
import com.example.ui.components.CrustLogoReticle
import com.example.ui.theme.CrustBlack
import com.example.ui.theme.CrustBorder
import com.example.ui.theme.CrustReadyGreen
import com.example.ui.theme.CrustSurface
import com.example.ui.theme.CrustTextSecondary
import com.example.ui.theme.CrustWhite

@Composable
fun OnboardingScreen(
    permissions: PermissionSnapshot,
    onRequestOverlay: () -> Unit,
    onRequestAccessibility: () -> Unit,
    onRequestMicrophone: () -> Unit,
    onRequestNotifications: () -> Unit,
    onRequestDefaultAssistant: () -> Unit,
    onActivateCrust: () -> Unit,
    onSkipToHome: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0D0D10), Color(0xFF000000))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CrustLogoReticle(size = 46.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("CRUST", style = MaterialTheme.typography.titleLarge, color = CrustWhite)
                Text(
                    "Your phone. Your commands. Your AI agent.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CrustTextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = "Transparent control.\nBefore every action.",
            style = MaterialTheme.typography.displaySmall,
            color = CrustWhite
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Enable only what CRUST needs. You can pause, revoke, or turn off the floating capsule and visual cursor anytime.",
            style = MaterialTheme.typography.bodyMedium,
            color = CrustTextSecondary
        )

        Spacer(modifier = Modifier.height(24.dp))

        PermissionOnboardingRow(
            icon = Icons.Rounded.Layers,
            title = "Display over other apps",
            description = "Renders the floating black capsule and visual pointer cursor over supported apps.",
            granted = permissions.overlayGranted,
            onClick = onRequestOverlay,
            testTag = "onboard_perm_overlay"
        )
        Spacer(modifier = Modifier.height(10.dp))

        PermissionOnboardingRow(
            icon = Icons.Rounded.AccessibilityNew,
            title = "Accessibility automation",
            description = "Reads visible buttons and enters text you request. Never reads passwords or OTPs.",
            granted = permissions.accessibilityEnabled,
            onClick = onRequestAccessibility,
            testTag = "onboard_perm_accessibility"
        )
        Spacer(modifier = Modifier.height(10.dp))

        PermissionOnboardingRow(
            icon = Icons.Rounded.Mic,
            title = "Microphone",
            description = "Used only when you tap Speak for live partial transcription and commands.",
            granted = permissions.microphoneGranted,
            onClick = onRequestMicrophone,
            testTag = "onboard_perm_mic"
        )
        Spacer(modifier = Modifier.height(10.dp))

        PermissionOnboardingRow(
            icon = Icons.Rounded.Notifications,
            title = "Notifications",
            description = "Keeps an always-visible Pause and Stop button while CRUST is active.",
            granted = permissions.notificationsGranted,
            onClick = onRequestNotifications,
            testTag = "onboard_perm_notif"
        )
        Spacer(modifier = Modifier.height(10.dp))

        PermissionOnboardingRow(
            icon = Icons.Rounded.Mic,
            title = "Home button long-press",
            description = "Set CRUST as your Default Digital Assistant so holding Home pops up the white cloud mic & cursor anywhere.",
            granted = permissions.isDefaultAssistant,
            onClick = onRequestDefaultAssistant,
            testTag = "onboard_perm_assistant"
        )
        Spacer(modifier = Modifier.height(10.dp))

        PermissionOnboardingRow(
            icon = Icons.Rounded.Screenshot,
            title = "Screen capture (on demand)",
            description = "Not enabled automatically. Requested only if you explicitly authorize visual capture.",
            granted = permissions.screenCaptureAuthorized,
            optionalLabel = "On demand",
            onClick = {},
            testTag = "onboard_perm_capture"
        )

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = "${permissions.coreGrantedCount} of 4 core permissions enabled",
            style = MaterialTheme.typography.labelMedium,
            color = CrustTextSecondary
        )
        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = onActivateCrust,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("activate_crust_button"),
            shape = RoundedCornerShape(99.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = CrustWhite,
                contentColor = CrustBlack
            )
        ) {
            Text(
                text = "ACTIVATE CRUST",
                style = MaterialTheme.typography.labelLarge
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        TextButton(
            onClick = onSkipToHome,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .testTag("skip_onboarding_button")
        ) {
            Text(
                text = "Continue inside app for now",
                color = CrustTextSecondary
            )
        }
    }
}

@Composable
private fun PermissionOnboardingRow(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    optionalLabel: String? = null,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(CrustSurface)
            .border(1.dp, if (granted) CrustReadyGreen.copy(alpha = 0.45f) else CrustBorder, RoundedCornerShape(20.dp))
            .clickable(enabled = optionalLabel == null, onClick = onClick)
            .padding(14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color(0xFF18181D)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (granted) CrustReadyGreen else CrustWhite,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = CrustWhite)
            Text(description, style = MaterialTheme.typography.bodySmall, color = CrustTextSecondary)
        }
        Spacer(modifier = Modifier.width(10.dp))
        if (granted) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(CrustReadyGreen.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Enabled",
                    tint = CrustReadyGreen,
                    modifier = Modifier.size(16.dp)
                )
            }
        } else {
            Text(
                text = optionalLabel ?: "Enable",
                style = MaterialTheme.typography.labelLarge,
                color = if (optionalLabel != null) CrustTextSecondary else CrustWhite
            )
        }
    }
}
