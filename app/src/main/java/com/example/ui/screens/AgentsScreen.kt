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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.AgentPreset
import com.example.core.SupportedAppInfo
import com.example.core.VisibleUiNode
import com.example.ui.theme.CrustBlack
import com.example.ui.theme.CrustBorder
import com.example.ui.theme.CrustBorderSubtle
import com.example.ui.theme.CrustReadyGreen
import com.example.ui.theme.CrustSurface
import com.example.ui.theme.CrustTextSecondary
import com.example.ui.theme.CrustWhite

@Composable
fun AgentsScreen(
    presets: List<AgentPreset>,
    supportedApps: List<SupportedAppInfo>,
    inspectedNodes: List<VisibleUiNode>,
    modelLabel: String,
    contentPadding: PaddingValues,
    onRunPreset: (String) -> Unit,
    onTestCursor: () -> Unit,
    onInspectScreen: () -> Unit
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
            Text("Agents", style = MaterialTheme.typography.headlineMedium, color = CrustWhite)
            Text(
                "CRUST Core · Powered by $modelLabel",
                style = MaterialTheme.typography.bodySmall,
                color = CrustTextSecondary
            )
        }

        // Visual Cursor & Live Accessibility Diagnostics Card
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
                    Icon(
                        imageVector = Icons.Rounded.CenterFocusStrong,
                        contentDescription = null,
                        tint = CrustWhite,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Overlay & Automation Engine", style = MaterialTheme.typography.titleMedium, color = CrustWhite)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Test the visual overlay cursor trajectory and inspect live Accessibility controls (password fields always masked).",
                    style = MaterialTheme.typography.bodySmall,
                    color = CrustTextSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onTestCursor,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("test_cursor_button"),
                        shape = RoundedCornerShape(99.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CrustWhite, contentColor = CrustBlack)
                    ) {
                        Icon(Icons.Rounded.TouchApp, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Live Desktop", style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = onInspectScreen,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("inspect_nodes_button"),
                        shape = RoundedCornerShape(99.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, CrustBorder)
                    ) {
                        Text("Inspect UI", color = CrustWhite, style = MaterialTheme.typography.labelLarge)
                    }
                }

                if (inspectedNodes.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        "Visible Nodes (${inspectedNodes.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = CrustReadyGreen
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    inspectedNodes.take(6).forEach { node ->
                        val label = node.text.ifBlank { node.contentDescription.ifBlank { node.viewId } }
                        Text(
                            "• $label (${node.className})",
                            style = MaterialTheme.typography.bodySmall,
                            color = CrustTextSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        item {
            Text(
                "Action Workflows",
                style = MaterialTheme.typography.titleMedium,
                color = CrustWhite,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(presets, key = { it.id }) { preset ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(CrustSurface)
                    .border(1.dp, CrustBorder, RoundedCornerShape(22.dp))
                    .clickable { onRunPreset(preset.samplePrompt) }
                    .padding(14.dp)
                    .testTag("agent_preset_${preset.id}"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF19191F))
                        .border(0.75.dp, CrustBorderSubtle, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = CrustWhite,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(preset.title, style = MaterialTheme.typography.titleSmall, color = CrustWhite)
                    Text(preset.description, style = MaterialTheme.typography.bodySmall, color = CrustTextSecondary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Target: ${preset.targetApp}",
                        style = MaterialTheme.typography.labelMedium,
                        color = CrustTextSecondary
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1E1E24)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Launch workflow",
                        tint = CrustWhite,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        item {
            Text(
                "Supported Device Apps",
                style = MaterialTheme.typography.titleMedium,
                color = CrustWhite,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        items(supportedApps, key = { it.packageName }) { app ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CrustSurface)
                    .border(1.dp, CrustBorderSubtle, RoundedCornerShape(16.dp))
                    .clickable(enabled = app.isInstalled) {
                        onRunPreset("Open ${app.name}")
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (app.isInstalled) CrustReadyGreen else Color(0xFF3A3A42))
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(app.name, style = MaterialTheme.typography.titleSmall, color = CrustWhite)
                    Text(
                        "${app.category} · ${if (app.isInstalled) "Installed" else "Not installed"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = CrustTextSecondary
                    )
                }
                if (app.isInstalled) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Open ${app.name}",
                        tint = CrustTextSecondary
                    )
                }
            }
        }
    }
}
