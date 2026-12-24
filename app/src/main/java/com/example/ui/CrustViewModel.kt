package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.CrustApplication
import com.example.core.ConversationMessage
import com.example.core.CrustSessionManager
import com.example.core.OperatorSessionSnapshot
import com.example.core.PermissionSnapshot
import com.example.core.SessionCommand
import com.example.core.SupportedAppInfo
import com.example.core.VisibleUiNode
import com.example.data.CrustSettingsData
import com.example.data.TaskEntity
import com.example.service.CrustAccessibilityService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Thin MVVM ViewModel bridging Jetpack Compose UI to the persistent
 * app-scoped CrustLiveOperatorController (so voice & actions survive Activity close).
 */
class CrustViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as CrustApplication
    private val permissionManager = app.permissionManager
    private val toolRegistry = app.toolRegistry
    private val preferences = app.preferences
    private val taskRepository = app.taskRepository
    private val liveOperator = app.liveOperator

    val session: StateFlow<OperatorSessionSnapshot> = CrustSessionManager.session

    val settings: StateFlow<CrustSettingsData> = preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, CrustSettingsData())

    val allTasks: StateFlow<List<TaskEntity>> = taskRepository.allTasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentTasks: StateFlow<List<TaskEntity>> = taskRepository.recentTasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val messages: StateFlow<List<ConversationMessage>> = liveOperator.messages
    val statusBanner: StateFlow<String?> = liveOperator.statusBanner

    private val _permissions = MutableStateFlow(permissionManager.snapshot())
    val permissions: StateFlow<PermissionSnapshot> = _permissions.asStateFlow()

    private val _supportedApps = MutableStateFlow<List<SupportedAppInfo>>(emptyList())
    val supportedApps: StateFlow<List<SupportedAppInfo>> = _supportedApps.asStateFlow()

    private val _inspectedNodes = MutableStateFlow<List<VisibleUiNode>>(emptyList())
    val inspectedNodes: StateFlow<List<VisibleUiNode>> = _inspectedNodes.asStateFlow()

    private val _showConversationSheet = MutableStateFlow(false)
    val showConversationSheet: StateFlow<Boolean> = _showConversationSheet.asStateFlow()

    val agentPresets = toolRegistry.getAgentPresets()

    init {
        refreshEnvironment()
        viewModelScope.launch {
            CrustAccessibilityService.isConnected.collectLatest {
                refreshPermissions()
            }
        }
        viewModelScope.launch {
            liveOperator.openConversationEvent.collectLatest { ts ->
                if (ts > 0L) _showConversationSheet.value = true
            }
        }
    }

    fun refreshEnvironment() {
        refreshPermissions()
        _supportedApps.value = toolRegistry.getSupportedApps()
    }

    fun refreshPermissions() {
        _permissions.value = permissionManager.snapshot(
            screenCaptureAuthorized = session.value.isScreenCaptureActive
        )
    }

    fun setConversationSheetVisible(visible: Boolean) {
        _showConversationSheet.value = visible
    }

    fun clearBanner() {
        liveOperator.clearBanner()
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            preferences.setOnboardingCompleted(true)
        }
    }

    fun reopenOnboarding() {
        viewModelScope.launch {
            preferences.setOnboardingCompleted(false)
        }
    }

    fun activateCrust() {
        refreshPermissions()
        liveOperator.activateOverlay()
        completeOnboarding()
    }

    fun deactivateCrust() {
        liveOperator.deactivateOverlay()
    }

    fun togglePause() {
        CrustSessionManager.togglePause()
    }

    fun stopImmediately() {
        CrustSessionManager.requestStop()
        liveOperator.postBanner("Stopped immediately.")
    }

    fun toggleInputMode() {
        CrustSessionManager.emitCommand(SessionCommand.SwitchInputMode)
    }

    fun toggleVoiceListening() {
        refreshPermissions()
        liveOperator.toggleVoiceListening()
    }

    fun submitCommand(rawText: String, openSheet: Boolean = true) {
        if (openSheet) _showConversationSheet.value = true
        liveOperator.submitCommand(rawText, autoSwitchToDesktop = true)
        if (settings.value.autoRunOnDesktopEnabled && permissionManager.hasOverlayPermission()) {
            _showConversationSheet.value = false
        }
    }

    fun approvePendingPlan(planId: String) {
        liveOperator.approvePendingPlan(planId)
    }

    fun rejectPendingPlan(planId: String) {
        liveOperator.rejectPendingPlan(planId)
    }

    fun inspectCurrentScreenNodes() {
        val service = CrustAccessibilityService.instance
        if (service == null) {
            liveOperator.postBanner("Enable CRUST Accessibility automation to inspect live screen controls.")
            _inspectedNodes.value = emptyList()
            return
        }
        val nodes = service.snapshotVisibleNodes(30)
        _inspectedNodes.value = nodes
        liveOperator.postBanner("Inspected ${nodes.size} accessible elements (passwords excluded).")
    }

    fun testCursorOverlay() {
        liveOperator.runDesktopDemo()
    }

    fun clearTaskHistory() {
        viewModelScope.launch {
            taskRepository.clearHistory()
            liveOperator.postBanner("Task history cleared.")
        }
    }

    fun deleteTask(id: String) {
        viewModelScope.launch {
            taskRepository.deleteTask(id)
        }
    }

    fun setRequireConfirmation(enabled: Boolean) {
        viewModelScope.launch { preferences.setRequireConfirmation(enabled) }
    }

    fun setVoiceReplyEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setVoiceReplyEnabled(enabled) }
    }

    fun setPartialIntentPrelaunch(enabled: Boolean) {
        viewModelScope.launch { preferences.setPartialIntentPrelaunch(enabled) }
    }

    fun setLowPowerMode(enabled: Boolean) {
        viewModelScope.launch { preferences.setLowPowerMode(enabled) }
    }

    fun setCursorFeedback(enabled: Boolean) {
        viewModelScope.launch { preferences.setCursorFeedback(enabled) }
    }

    fun setAutoRunOnDesktop(enabled: Boolean) {
        viewModelScope.launch { preferences.setAutoRunOnDesktop(enabled) }
    }
}
