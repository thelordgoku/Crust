package com.example.core

import java.util.UUID

enum class OperatorState(val label: String, val detail: String) {
    READY("Ready", "Standing by for commands"),
    LISTENING("Listening...", "You can speak now"),
    UNDERSTANDING("Understanding", "Analyzing your request"),
    PREPARING("Preparing", "Preparing safe actions"),
    EXECUTING("Executing", "Operating target app"),
    VERIFYING("Verifying", "Checking screen state"),
    COMPLETED("Completed", "Action verified"),
    NEEDS_APPROVAL("Needs Approval", "Waiting for your confirmation"),
    PAUSED("Paused", "User paused execution"),
    FAILED("Failed", "Action could not be verified")
}

enum class ActionRiskLevel {
    SAFE,
    CONFIRM_REQUIRED,
    BLOCKED
}

enum class InputMode {
    VOICE,
    TEXT
}

data class ToolCall(
    val tool: String,
    val targetApp: String = "",
    val packageName: String = "",
    val queryOrText: String = "",
    val elementHint: String = "",
    val scrollDirection: String = "down"
)

data class PlannedStep(
    val id: String = UUID.randomUUID().toString(),
    val order: Int,
    val title: String,
    val description: String,
    val toolCall: ToolCall,
    val riskLevel: ActionRiskLevel = ActionRiskLevel.SAFE,
    val status: StepStatus = StepStatus.PENDING,
    val verificationNote: String = ""
)

enum class StepStatus {
    PENDING,
    RUNNING,
    VERIFIED,
    AWAITING_APPROVAL,
    SKIPPED,
    FAILED
}

data class TaskPlan(
    val id: String = UUID.randomUUID().toString(),
    val instruction: String,
    val summary: String,
    val targetAppName: String,
    val targetPackage: String,
    val steps: List<PlannedStep>,
    val assistantReply: String,
    val requiresApproval: Boolean,
    val approvalReason: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)

data class ConversationMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val plan: TaskPlan? = null,
    val isError: Boolean = false
)

data class PermissionSnapshot(
    val overlayGranted: Boolean = false,
    val accessibilityEnabled: Boolean = false,
    val microphoneGranted: Boolean = false,
    val notificationsGranted: Boolean = false,
    val isDefaultAssistant: Boolean = false,
    val screenCaptureAuthorized: Boolean = false
) {
    val coreGrantedCount: Int
        get() = listOf(overlayGranted, accessibilityEnabled, microphoneGranted, notificationsGranted)
            .count { it }

    val allCoreGranted: Boolean
        get() = overlayGranted && accessibilityEnabled && microphoneGranted && notificationsGranted
}

data class CursorVisualState(
    val visible: Boolean = false,
    val normalizedX: Float = 0.72f,
    val normalizedY: Float = 0.36f,
    val targetWidthNorm: Float = 0.12f,
    val targetHeightNorm: Float = 0.05f,
    val active: Boolean = false,
    val lockedOn: Boolean = false,
    val tapPulseId: Long = 0L,
    val label: String = ""
)

data class OperatorSessionSnapshot(
    val isActivated: Boolean = false,
    val isOverlayVisible: Boolean = false,
    val isPanelExpanded: Boolean = false,
    val isMicActive: Boolean = false,
    val isScreenCaptureActive: Boolean = false,
    val isAiStreaming: Boolean = false,
    val state: OperatorState = OperatorState.READY,
    val inputMode: InputMode = InputMode.VOICE,
    val liveTranscript: String = "",
    val partialIntentHint: String = "",
    val currentTaskTitle: String = "",
    val currentActionLabel: String = "",
    val currentStepIndex: Int = 0,
    val totalSteps: Int = 0,
    val activeTargetApp: String = "",
    val activeTargetPackage: String = "",
    val audioAmplitude: Float = 0f,
    val pendingApprovalPlan: TaskPlan? = null,
    val activePlan: TaskPlan? = null,
    val lastError: String? = null,
    val cursor: CursorVisualState = CursorVisualState(),
    val modelLabel: String = "gemini-4-hydrogen",
    val streamingModeNotice: String = "Firebase AI Logic · Streaming text + SpeechRecognizer voice"
)

data class SupportedAppInfo(
    val name: String,
    val packageName: String,
    val category: String,
    val aliases: List<String>,
    val isInstalled: Boolean = false
)

data class AgentPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val description: String,
    val samplePrompt: String,
    val targetApp: String
)

sealed interface AiResult<out T> {
    data class Success<T>(val data: T, val modelUsed: String) : AiResult<T>
    data class Error(val message: String, val recoverable: Boolean = true) : AiResult<Nothing>
}

data class VisibleUiNode(
    val text: String,
    val contentDescription: String,
    val viewId: String,
    val className: String,
    val clickable: Boolean,
    val editable: Boolean,
    val isPassword: Boolean,
    val centerX: Int,
    val centerY: Int
)
