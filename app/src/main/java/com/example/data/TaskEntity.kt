package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "task_history")
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val instruction: String,
    val targetApp: String,
    val status: String,
    val stepCount: Int,
    val stepsSummaryJson: String,
    val assistantReply: String,
    val modelUsed: String,
    val durationMs: Long,
    val createdAtMs: Long = System.currentTimeMillis()
)
