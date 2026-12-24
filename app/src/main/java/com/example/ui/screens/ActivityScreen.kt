package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.TaskEntity
import com.example.ui.theme.CrustBorder
import com.example.ui.theme.CrustBorderSubtle
import com.example.ui.theme.CrustReadyGreen
import com.example.ui.theme.CrustStopRed
import com.example.ui.theme.CrustSurface
import com.example.ui.theme.CrustTextSecondary
import com.example.ui.theme.CrustWhite
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ActivityScreen(
    tasks: List<TaskEntity>,
    contentPadding: PaddingValues,
    onRerun: (String) -> Unit,
    onDelete: (String) -> Unit,
    onClearAll: () -> Unit
) {
    val timeFormatter = remember { SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()) }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Activity", style = MaterialTheme.typography.headlineMedium, color = CrustWhite)
                    Text(
                        "On-device execution logs & verification",
                        style = MaterialTheme.typography.bodySmall,
                        color = CrustTextSecondary
                    )
                }
                if (tasks.isNotEmpty()) {
                    TextButton(
                        onClick = onClearAll,
                        modifier = Modifier.testTag("clear_history_button")
                    ) {
                        Text("Clear All", color = CrustStopRed)
                    }
                }
            }
        }

        if (tasks.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 64.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(CrustSurface)
                            .border(1.dp, CrustBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = CrustTextSecondary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("No activity logged yet", style = MaterialTheme.typography.titleMedium, color = CrustWhite)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Every command CRUST plans, verifies, or pauses will appear here privately.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CrustTextSecondary
                    )
                }
            }
        } else {
            items(tasks, key = { it.id }) { task ->
                var expanded by remember { mutableStateOf(false) }
                val stepItems = remember(task.stepsSummaryJson) { parseStepLogs(task.stepsSummaryJson) }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(CrustSurface)
                        .border(1.dp, CrustBorder, RoundedCornerShape(22.dp))
                        .clickable { expanded = !expanded }
                        .padding(14.dp)
                        .testTag("activity_item_${task.id}")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF19191F)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when (task.status) {
                                    "COMPLETED" -> Icons.Rounded.CheckCircle
                                    "FAILED", "CANCELLED" -> Icons.Rounded.ErrorOutline
                                    else -> Icons.Rounded.AutoAwesome
                                },
                                contentDescription = task.status,
                                tint = when (task.status) {
                                    "COMPLETED" -> CrustReadyGreen
                                    "FAILED" -> CrustStopRed
                                    else -> CrustWhite
                                },
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(task.title, style = MaterialTheme.typography.titleSmall, color = CrustWhite)
                            Text(
                                "${task.targetApp} · ${timeFormatter.format(Date(task.createdAtMs))} · ${task.stepCount} steps",
                                style = MaterialTheme.typography.bodySmall,
                                color = CrustTextSecondary
                            )
                        }
                        IconButton(onClick = { onRerun(task.instruction) }) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Run again",
                                tint = CrustWhite
                            )
                        }
                        IconButton(onClick = { onDelete(task.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete log",
                                tint = CrustTextSecondary
                            )
                        }
                    }

                    AnimatedVisibility(visible = expanded) {
                        Column(modifier = Modifier.padding(top = 10.dp)) {
                            Text(
                                "\"${task.instruction}\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = CrustTextSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                task.assistantReply,
                                style = MaterialTheme.typography.bodyMedium,
                                color = CrustWhite
                            )
                            if (stepItems.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                stepItems.forEach { (title, status, note) ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 3.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFF141419))
                                            .border(0.75.dp, CrustBorderSubtle, RoundedCornerShape(10.dp))
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            status.take(1),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (status == "VERIFIED") CrustReadyGreen else CrustTextSecondary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(title, style = MaterialTheme.typography.labelLarge, color = CrustWhite)
                                            if (note.isNotBlank()) {
                                                Text(note, style = MaterialTheme.typography.bodySmall, color = CrustTextSecondary)
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "Model: ${task.modelUsed} · ${task.durationMs}ms",
                                style = MaterialTheme.typography.labelMedium,
                                color = CrustTextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun parseStepLogs(jsonStr: String): List<Triple<String, String, String>> {
    return runCatching {
        val arr = JSONArray(jsonStr)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                add(
                    Triple(
                        obj.optString("title", "Step"),
                        obj.optString("status", "DONE"),
                        obj.optString("note", "")
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
}
