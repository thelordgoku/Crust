package com.example.ai

import com.example.core.AiResult
import com.example.core.TaskPlan
import com.example.core.VisibleUiNode

interface CrustAiClient {
    val activeModelName: String

    suspend fun planTask(
        instruction: String,
        currentPackage: String,
        visibleNodes: List<VisibleUiNode>,
        installedApps: List<String>
    ): AiResult<TaskPlan>

    suspend fun streamReply(
        prompt: String,
        onDelta: (String) -> Unit
    ): AiResult<String>
}
