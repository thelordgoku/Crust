package com.example.core

import android.content.Context
import android.util.Log
import com.example.ai.CrustIntentRecognizer
import com.example.ai.CrustTaskPlanner
import com.example.ai.CrustVoiceManager
import com.example.automation.AndroidToolRegistry
import com.example.automation.CrustActionExecutor
import com.example.data.CrustPreferences
import com.example.data.CrustSettingsData
import com.example.data.TaskEntity
import com.example.data.TaskRepository
import com.example.service.CrustAccessibilityService
import com.example.service.CrustForegroundService
import com.example.service.CrustOverlayService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "CrustLiveOperator"

/**
 * Persistent application-scoped operator brain.
 * Keeps real-time voice listening, partial intent pre-launch, Gemini task planning,
 * cursor execution, and Room history working even when MainActivity is closed
 * (e.g., when summoned via long-press Home button over another app).
 */
class CrustLiveOperatorController(
    private val appContext: Context,
    private val permissionManager: CrustPermissionManager,
    private val toolRegistry: AndroidToolRegistry,
    private val intentRecognizer: CrustIntentRecognizer,
    private val taskPlanner: CrustTaskPlanner,
    private val actionExecutor: CrustActionExecutor,
    private val voiceManager: CrustVoiceManager,
    private val preferences: CrustPreferences,
    private val taskRepository: TaskRepository,
    private val activeModelNameProvider: () -> String
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _messages = MutableStateFlow<List<ConversationMessage>>(emptyList())
    val messages: StateFlow<List<ConversationMessage>> = _messages.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _openConversationEvent = MutableStateFlow(0L)
    val openConversationEvent: StateFlow<Long> = _openConversationEvent.asStateFlow()

    private var cachedSettings = CrustSettingsData()
    private var activeTaskJob: Job? = null
    private var prelaunchedPackage: String? = null

    init {
        scope.launch {
            preferences.settingsFlow.collectLatest { s ->
                cachedSettings = s
            }
        }
        scope.launch {
            voiceManager.amplitude.collectLatest { amp ->
                CrustSessionManager.update { it.copy(audioAmplitude = amp) }
            }
        }
        scope.launch {
            voiceManager.isListening.collectLatest { listening ->
                CrustSessionManager.update { it.copy(isMicActive = listening) }
            }
        }
        scope.launch {
            CrustSessionManager.commands.collectLatest { cmd ->
                handleCommand(cmd)
            }
        }
    }

    private fun handleCommand(cmd: SessionCommand) {
        when (cmd) {
            SessionCommand.ToggleVoice -> toggleVoiceListening()
            SessionCommand.Pause -> voiceManager.stopListening()
            SessionCommand.Resume -> {}
            SessionCommand.StopAll -> {
                activeTaskJob?.cancel()
                voiceManager.stopListening()
                voiceManager.stopSpeaking()
                prelaunchedPackage = null
            }
            SessionCommand.ExpandConversation, SessionCommand.OpenMainApp -> {
                _openConversationEvent.value = System.currentTimeMillis()
            }
            SessionCommand.SwitchInputMode -> {
                val cur = CrustSessionManager.session.value.inputMode
                val next = if (cur == InputMode.VOICE) InputMode.TEXT else InputMode.VOICE
                CrustSessionManager.update { it.copy(inputMode = next) }
                if (next == InputMode.TEXT) voiceManager.stopListening()
            }
            is SessionCommand.ApprovePlan -> approvePendingPlan(cmd.planId)
            is SessionCommand.RejectPlan -> rejectPendingPlan(cmd.planId)
            is SessionCommand.SubmitTextCommand -> submitCommand(cmd.text)
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun postBanner(msg: String) {
        _statusBanner.value = msg
    }

    /**
     * Summoned directly by long-pressing the Home button (ACTION_ASSIST) or the Live Assist test button.
     * Activates CRUST cloud shape + cursor overlay right on top of the current screen and starts listening.
     */
    fun summonFromHomeLongPress() {
        CrustSessionManager.clearStopFlag()
        CrustSessionManager.setActivated(true)
        CrustSessionManager.setPanelExpanded(false)
        CrustSessionManager.setState(OperatorState.LISTENING, "Listening... You can speak now")

        runCatching {
            CrustForegroundService.start(appContext, "Listening on screen")
        }
        if (permissionManager.hasOverlayPermission()) {
            runCatching {
                CrustOverlayService.start(appContext)
            }.onFailure {
                Log.w(TAG, "Overlay start failed on assist summon", it)
            }
        } else {
            _statusBanner.value = "Grant Display over other apps to summon CRUST over other apps."
        }

        // Gently swoop the white cloud cursor into view when summoned
        CrustSessionManager.moveCursor(
            normalizedX = 0.50f,
            normalizedY = 0.56f,
            active = true,
            label = "Listening...",
            tap = false,
            lockedOn = false,
            targetWidthNorm = 0.18f,
            targetHeightNorm = 0.08f
        )

        if (permissionManager.hasMicrophonePermission() && voiceManager.isSpeechRecognitionAvailable()) {
            startVoiceListeningInternal()
        } else {
            CrustSessionManager.setState(OperatorState.READY, "Mic permission required")
            _statusBanner.value = "Grant Microphone permission to speak directly to the CRUST cloud."
        }
    }

    fun activateOverlay() {
        CrustSessionManager.setActivated(true)
        CrustSessionManager.setState(OperatorState.READY, "CRUST operator active")
        runCatching {
            CrustForegroundService.start(appContext, "Ready for voice or text commands")
        }
        if (permissionManager.hasOverlayPermission()) {
            runCatching {
                CrustOverlayService.start(appContext)
            }.onFailure {
                _statusBanner.value = "Could not start floating overlay: ${it.localizedMessage}"
            }
        } else {
            _statusBanner.value = "CRUST active in-app. Grant Display over other apps for the floating cloud & cursor."
        }
    }

    fun deactivateOverlay() {
        activeTaskJob?.cancel()
        voiceManager.stopListening()
        voiceManager.stopSpeaking()
        CrustSessionManager.requestStop()
        CrustSessionManager.setActivated(false)
        CrustOverlayService.stop(appContext)
        CrustForegroundService.stop(appContext)
        _statusBanner.value = "CRUST deactivated and floating cloud hidden."
    }

    fun toggleVoiceListening() {
        if (CrustSessionManager.session.value.isMicActive) {
            voiceManager.stopListening()
            CrustSessionManager.setState(OperatorState.READY, "Microphone stopped")
            return
        }
        if (!permissionManager.hasMicrophonePermission()) {
            _statusBanner.value = "Microphone permission is required for voice commands."
            CrustSessionManager.setState(OperatorState.READY, "Mic permission needed")
            return
        }
        if (!voiceManager.isSpeechRecognitionAvailable()) {
            _statusBanner.value = "Speech recognition unavailable on this device. Switch to text input."
            CrustSessionManager.update { it.copy(inputMode = InputMode.TEXT) }
            return
        }
        startVoiceListeningInternal()
    }

    private fun startVoiceListeningInternal() {
        CrustSessionManager.clearStopFlag()
        prelaunchedPackage = null
        CrustSessionManager.update {
            it.copy(
                inputMode = InputMode.VOICE,
                state = OperatorState.LISTENING,
                liveTranscript = "",
                partialIntentHint = "",
                currentActionLabel = "You can speak now",
                lastError = null
            )
        }

        voiceManager.startListening(
            languageTag = cachedSettings.preferredSpeechLanguage,
            onPartial = { partial ->
                CrustSessionManager.update { it.copy(liveTranscript = partial) }
                handlePartialIntent(partial)
            },
            onFinal = { finalText ->
                CrustSessionManager.update { it.copy(liveTranscript = finalText) }
                submitCommand(finalText, autoSwitchToDesktop = true)
            },
            onError = { err ->
                CrustSessionManager.update {
                    it.copy(
                        state = OperatorState.READY,
                        isMicActive = false,
                        currentActionLabel = err,
                        lastError = err
                    )
                }
            }
        )
    }

    private fun handlePartialIntent(partial: String) {
        if (!cachedSettings.partialIntentPrelaunchEnabled) return
        val match = intentRecognizer.detectPartialIntent(partial) ?: return
        CrustSessionManager.update {
            it.copy(
                partialIntentHint = match.actionHint,
                activeTargetApp = match.app.name,
                activeTargetPackage = match.app.packageName
            )
        }
        if (match.isSafePrelaunch && prelaunchedPackage != match.app.packageName && match.app.isInstalled) {
            prelaunchedPackage = match.app.packageName
            CrustSessionManager.setState(OperatorState.PREPARING, "Pre-opening ${match.app.name}...")
            val launchIntent = toolRegistry.createLaunchIntent(match.app.packageName)
            if (launchIntent != null) {
                runCatching { appContext.startActivity(launchIntent) }
            }
        }
    }

    fun submitCommand(rawText: String, autoSwitchToDesktop: Boolean = true) {
        val text = rawText.trim()
        if (text.isEmpty()) return

        voiceManager.stopListening()
        CrustSessionManager.clearStopFlag()

        _messages.update {
            it + ConversationMessage(isUser = true, text = text)
        }

        activeTaskJob?.cancel()
        activeTaskJob = scope.launch {
            val startedAt = System.currentTimeMillis()
            CrustSessionManager.update {
                it.copy(
                    state = OperatorState.UNDERSTANDING,
                    currentTaskTitle = text.take(46),
                    currentActionLabel = "Thinking...",
                    liveTranscript = text,
                    isAiStreaming = true,
                    lastError = null
                )
            }

            try {
                val visibleNodes = CrustAccessibilityService.instance?.snapshotVisibleNodes(40).orEmpty()
                val currentPkg = CrustAccessibilityService.currentPackage.value

                val planResult = taskPlanner.buildPlan(
                    instruction = text,
                    currentPackage = currentPkg,
                    visibleNodes = visibleNodes,
                    alwaysConfirmSensitive = cachedSettings.requireConfirmationForSensitive
                )

                CrustSessionManager.update { it.copy(isAiStreaming = false) }

                when (planResult) {
                    is AiResult.Error -> {
                        CrustSessionManager.update {
                            it.copy(
                                state = OperatorState.FAILED,
                                currentActionLabel = planResult.message,
                                lastError = planResult.message
                            )
                        }
                        _messages.update {
                            it + ConversationMessage(isUser = false, text = planResult.message, isError = true)
                        }
                        recordTaskHistory(
                            instruction = text,
                            title = text.take(40),
                            targetApp = "CRUST",
                            status = "FAILED",
                            steps = emptyList(),
                            reply = planResult.message,
                            modelUsed = activeModelNameProvider(),
                            durationMs = System.currentTimeMillis() - startedAt
                        )
                    }

                    is AiResult.Success -> {
                        val plan = planResult.data
                        CrustSessionManager.update {
                            it.copy(
                                currentTaskTitle = plan.summary,
                                activeTargetApp = plan.targetAppName,
                                activeTargetPackage = plan.targetPackage,
                                activePlan = plan,
                                modelLabel = planResult.modelUsed
                            )
                        }
                        _messages.update {
                            it + ConversationMessage(
                                isUser = false,
                                text = plan.assistantReply,
                                plan = plan
                            )
                        }
                        if (cachedSettings.voiceReplyEnabled) {
                            voiceManager.speak(plan.assistantReply)
                        }

                        if (plan.requiresApproval) {
                            CrustSessionManager.update {
                                it.copy(
                                    state = OperatorState.NEEDS_APPROVAL,
                                    pendingApprovalPlan = plan,
                                    currentActionLabel = plan.approvalReason.ifBlank { "Approval required" }
                                )
                            }
                            CrustSessionManager.setPanelExpanded(true)
                        } else {
                            executePlan(plan, planResult.modelUsed, startedAt, autoSwitchToDesktop)
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Command failed", e)
                val msg = e.localizedMessage ?: "Unexpected error executing command."
                CrustSessionManager.update {
                    it.copy(
                        isAiStreaming = false,
                        state = OperatorState.FAILED,
                        currentActionLabel = msg,
                        lastError = msg
                    )
                }
                _messages.update {
                    it + ConversationMessage(isUser = false, text = msg, isError = true)
                }
            }
        }
    }

    fun approvePendingPlan(planId: String) {
        val pending = CrustSessionManager.session.value.pendingApprovalPlan ?: return
        if (pending.id != planId) return
        CrustSessionManager.update { it.copy(pendingApprovalPlan = null) }
        CrustSessionManager.setPanelExpanded(false)
        activeTaskJob = scope.launch {
            executePlan(pending, CrustSessionManager.session.value.modelLabel, System.currentTimeMillis(), true)
        }
    }

    fun rejectPendingPlan(planId: String) {
        val pending = CrustSessionManager.session.value.pendingApprovalPlan ?: return
        if (pending.id != planId) return
        CrustSessionManager.update {
            it.copy(
                pendingApprovalPlan = null,
                state = OperatorState.READY,
                currentActionLabel = "Action cancelled by user"
            )
        }
        CrustSessionManager.setPanelExpanded(false)
        _messages.update {
            it + ConversationMessage(isUser = false, text = "Cancelled — no sensitive action was executed.")
        }
        scope.launch {
            recordTaskHistory(
                instruction = pending.instruction,
                title = pending.summary,
                targetApp = pending.targetAppName,
                status = "CANCELLED",
                steps = pending.steps,
                reply = "Cancelled by user before execution.",
                modelUsed = CrustSessionManager.session.value.modelLabel,
                durationMs = 0L
            )
        }
    }

    private suspend fun executePlan(
        plan: TaskPlan,
        modelUsed: String,
        startedAt: Long,
        autoSwitchToDesktop: Boolean
    ) {
        val updatedSteps = plan.steps.toMutableList()
        var overallSuccess = true

        val hasExternalAction = updatedSteps.any {
            it.toolCall.tool in setOf("open_app", "open_sheets_budget", "web_search", "find_and_tap", "enter_text", "scroll", "create_note")
        }
        if (autoSwitchToDesktop && hasExternalAction && cachedSettings.autoRunOnDesktopEnabled && permissionManager.hasOverlayPermission()) {
            if (!CrustSessionManager.session.value.isActivated) {
                activateOverlay()
            }
            CrustSessionManager.setPanelExpanded(false)
            CrustSessionManager.moveCursor(
                normalizedX = 0.50f,
                normalizedY = 0.22f,
                active = true,
                label = "Running live...",
                tap = false,
                lockedOn = false
            )
            delay(200L)
        }

        CrustSessionManager.setStepProgress(0, updatedSteps.size)

        for (index in updatedSteps.indices) {
            if (CrustSessionManager.isStopRequested) {
                overallSuccess = false
                break
            }
            val step = updatedSteps[index]
            CrustSessionManager.setStepProgress(index + 1, updatedSteps.size)
            CrustSessionManager.setState(
                if (step.toolCall.tool == "verify_screen") OperatorState.VERIFYING else OperatorState.EXECUTING,
                step.title
            )
            val result = actionExecutor.executeStep(
                step = step,
                cursorFeedbackEnabled = cachedSettings.cursorFeedbackEnabled
            )
            updatedSteps[index] = result.step
            if (!result.succeeded) overallSuccess = false
            val updatedPlan = plan.copy(steps = updatedSteps.toList())
            CrustSessionManager.update { it.copy(activePlan = updatedPlan) }
            updatePlanInMessages(updatedPlan)
        }

        val finalState = when {
            CrustSessionManager.isStopRequested -> OperatorState.PAUSED
            overallSuccess -> OperatorState.COMPLETED
            else -> OperatorState.FAILED
        }
        CrustSessionManager.setState(
            finalState,
            if (finalState == OperatorState.COMPLETED) "Done & verified" else "Finished with notes"
        )
        recordTaskHistory(
            instruction = plan.instruction,
            title = plan.summary,
            targetApp = plan.targetAppName,
            status = finalState.name,
            steps = updatedSteps,
            reply = plan.assistantReply,
            modelUsed = modelUsed,
            durationMs = System.currentTimeMillis() - startedAt
        )
        delay(2000L)
        if (!CrustSessionManager.isStopRequested && CrustSessionManager.session.value.state == OperatorState.COMPLETED) {
            CrustSessionManager.hideCursor()
            CrustSessionManager.setStepProgress(0, 0)
            CrustSessionManager.setState(OperatorState.READY, "Standing by")
        }
    }

    fun runDesktopDemo() {
        if (!permissionManager.hasOverlayPermission()) {
            _statusBanner.value = "Grant Display over other apps to watch CRUST swoop live on desktop."
            return
        }
        if (!CrustSessionManager.session.value.isActivated) {
            activateOverlay()
        }
        scope.launch {
            CrustSessionManager.clearStopFlag()
            CrustSessionManager.setPanelExpanded(false)
            actionExecutor.sendToDesktopHome()
            CrustSessionManager.setStepProgress(1, 3)
            CrustSessionManager.setState(OperatorState.EXECUTING, "Scanning desktop")
            delay(450L)
            CrustSessionManager.moveCursor(0.24f, 0.30f, active = true, label = "Scanning...", tap = false, lockedOn = false, targetWidthNorm = 0.22f, targetHeightNorm = 0.10f)
            delay(650L)
            CrustSessionManager.setStepProgress(2, 3)
            CrustSessionManager.setState(OperatorState.EXECUTING, "Focusing element")
            CrustSessionManager.moveCursor(0.76f, 0.48f, active = true, label = "Target locked", tap = true, lockedOn = true, targetWidthNorm = 0.20f, targetHeightNorm = 0.09f)
            delay(800L)
            CrustSessionManager.setStepProgress(3, 3)
            CrustSessionManager.setState(OperatorState.VERIFYING, "Verifying layout")
            CrustSessionManager.moveCursor(0.50f, 0.72f, active = true, label = "Verified ✓", tap = true, lockedOn = true, targetWidthNorm = 0.56f, targetHeightNorm = 0.07f)
            delay(950L)
            CrustSessionManager.hideCursor()
            CrustSessionManager.setStepProgress(0, 0)
            CrustSessionManager.setState(OperatorState.READY, "Standing by")
        }
    }

    private fun updatePlanInMessages(updated: TaskPlan) {
        _messages.update { list ->
            list.map { msg -> if (msg.plan?.id == updated.id) msg.copy(plan = updated) else msg }
        }
    }

    private suspend fun recordTaskHistory(
        instruction: String,
        title: String,
        targetApp: String,
        status: String,
        steps: List<PlannedStep>,
        reply: String,
        modelUsed: String,
        durationMs: Long
    ) {
        val arr = JSONArray()
        steps.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("title", s.title)
                    put("status", s.status.name)
                    put("note", s.verificationNote)
                }
            )
        }
        taskRepository.recordTask(
            TaskEntity(
                id = "${System.currentTimeMillis()}_${title.hashCode()}",
                title = title,
                instruction = instruction,
                targetApp = targetApp,
                status = status,
                stepCount = steps.size,
                stepsSummaryJson = arr.toString(),
                assistantReply = reply,
                modelUsed = modelUsed,
                durationMs = durationMs
            )
        )
    }
}
