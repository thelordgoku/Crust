package com.example.core

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

sealed interface SessionCommand {
    data object ToggleVoice : SessionCommand
    data object Pause : SessionCommand
    data object Resume : SessionCommand
    data object StopAll : SessionCommand
    data object OpenMainApp : SessionCommand
    data object ExpandConversation : SessionCommand
    data object SwitchInputMode : SessionCommand
    data class ApprovePlan(val planId: String) : SessionCommand
    data class RejectPlan(val planId: String) : SessionCommand
    data class SubmitTextCommand(val text: String) : SessionCommand
}

object CrustSessionManager {
    private val _session = MutableStateFlow(OperatorSessionSnapshot())
    val session: StateFlow<OperatorSessionSnapshot> = _session.asStateFlow()

    private val _commands = MutableSharedFlow<SessionCommand>(extraBufferCapacity = 32)
    val commands: SharedFlow<SessionCommand> = _commands.asSharedFlow()

    @Volatile
    var isStopRequested: Boolean = false
        private set

    @Volatile
    var isPaused: Boolean = false
        private set

    fun update(transform: (OperatorSessionSnapshot) -> OperatorSessionSnapshot) {
        _session.update(transform)
    }

    fun setState(state: OperatorState, actionLabel: String = state.detail) {
        _session.update {
            it.copy(
                state = state,
                currentActionLabel = actionLabel
            )
        }
    }

    fun setOverlayVisible(visible: Boolean) {
        _session.update { it.copy(isOverlayVisible = visible) }
    }

    fun setPanelExpanded(expanded: Boolean) {
        _session.update { it.copy(isPanelExpanded = expanded) }
    }

    fun setActivated(activated: Boolean) {
        if (!activated) {
            isStopRequested = true
            isPaused = false
        } else {
            isStopRequested = false
            isPaused = false
        }
        _session.update {
            it.copy(
                isActivated = activated,
                isOverlayVisible = if (activated) it.isOverlayVisible else false,
                isPanelExpanded = if (activated) it.isPanelExpanded else false,
                isMicActive = if (activated) it.isMicActive else false,
                state = if (activated) OperatorState.READY else OperatorState.READY,
                currentActionLabel = if (activated) "CRUST active" else "Deactivated",
                cursor = if (activated) it.cursor else it.cursor.copy(visible = false, active = false)
            )
        }
    }

    fun requestStop() {
        isStopRequested = true
        isPaused = false
        _session.update {
            it.copy(
                state = OperatorState.READY,
                isMicActive = false,
                isAiStreaming = false,
                pendingApprovalPlan = null,
                currentActionLabel = "Stopped immediately",
                partialIntentHint = "",
                cursor = it.cursor.copy(active = false)
            )
        }
        _commands.tryEmit(SessionCommand.StopAll)
    }

    fun clearStopFlag() {
        isStopRequested = false
    }

    fun togglePause() {
        isPaused = !isPaused
        _session.update {
            it.copy(
                state = if (isPaused) OperatorState.PAUSED else OperatorState.EXECUTING,
                currentActionLabel = if (isPaused) "Paused by user" else "Resuming execution"
            )
        }
        _commands.tryEmit(if (isPaused) SessionCommand.Pause else SessionCommand.Resume)
    }

    fun emitCommand(command: SessionCommand) {
        _commands.tryEmit(command)
    }

    fun moveCursor(
        normalizedX: Float,
        normalizedY: Float,
        active: Boolean,
        label: String = "",
        tap: Boolean = false,
        lockedOn: Boolean = tap,
        targetWidthNorm: Float = 0.12f,
        targetHeightNorm: Float = 0.05f
    ) {
        _session.update {
            it.copy(
                cursor = it.cursor.copy(
                    visible = true,
                    normalizedX = normalizedX.coerceIn(0.06f, 0.94f),
                    normalizedY = normalizedY.coerceIn(0.09f, 0.90f),
                    targetWidthNorm = targetWidthNorm.coerceIn(0.09f, 0.85f),
                    targetHeightNorm = targetHeightNorm.coerceIn(0.04f, 0.25f),
                    active = active,
                    lockedOn = lockedOn,
                    label = label,
                    tapPulseId = if (tap) System.currentTimeMillis() else it.cursor.tapPulseId
                )
            )
        }
    }

    fun setStepProgress(currentIndex: Int, total: Int) {
        _session.update {
            it.copy(currentStepIndex = currentIndex, totalSteps = total)
        }
    }

    fun hideCursor() {
        _session.update {
            it.copy(cursor = it.cursor.copy(visible = false, active = false, lockedOn = false, label = ""))
        }
    }
}
