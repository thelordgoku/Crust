package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.configureAppCheck
import com.example.service.CrustOverlayService
import com.example.ui.CrustViewModel
import com.example.ui.components.CrustBottomNavBar
import com.example.ui.components.CrustTab
import com.example.ui.screens.ActivityScreen
import com.example.ui.screens.AgentsScreen
import com.example.ui.screens.ConversationSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CrustTheme

class MainActivity : ComponentActivity() {

    private var viewModelRef: CrustViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI or ViewModels.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            val vm: CrustViewModel = viewModel()
            viewModelRef = vm

            LaunchedEffect(intent) {
                if (intent?.getBooleanExtra(CrustOverlayService.EXTRA_OPEN_CONVERSATION, false) == true) {
                    vm.setConversationSheetVisible(true)
                }
            }

            CrustTheme {
                CrustAppRoot(
                    viewModel = vm,
                    onOpenOverlaySettings = {
                        startActivity((application as CrustApplication).permissionManager.createOverlaySettingsIntent())
                    },
                    onOpenAccessibilitySettings = {
                        startActivity((application as CrustApplication).permissionManager.createAccessibilitySettingsIntent())
                    },
                    onOpenAppSettings = {
                        startActivity((application as CrustApplication).permissionManager.createAppDetailsSettingsIntent())
                    },
                    onOpenDefaultAssistantSettings = {
                        startActivity((application as CrustApplication).permissionManager.createDefaultAssistantSettingsIntent())
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(CrustOverlayService.EXTRA_OPEN_CONVERSATION, false)) {
            viewModelRef?.setConversationSheetVisible(true)
        }
    }

    override fun onResume() {
        super.onResume()
        viewModelRef?.refreshEnvironment()
    }
}

@Composable
private fun CrustAppRoot(
    viewModel: CrustViewModel,
    onOpenOverlaySettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenDefaultAssistantSettings: () -> Unit
) {
    val session by viewModel.session.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val recentTasks by viewModel.recentTasks.collectAsStateWithLifecycle()
    val allTasks by viewModel.allTasks.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val supportedApps by viewModel.supportedApps.collectAsStateWithLifecycle()
    val inspectedNodes by viewModel.inspectedNodes.collectAsStateWithLifecycle()
    val showConversation by viewModel.showConversationSheet.collectAsStateWithLifecycle()
    val banner by viewModel.statusBanner.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(CrustTab.HOME) }
    val snackbarHostState = remember { SnackbarHostState() }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.refreshPermissions()
        if (granted) {
            viewModel.toggleVoiceListening()
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissions()
    }

    val requestMic: () -> Unit = {
        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }
    val requestNotif: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(banner) {
        banner?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    if (!settings.onboardingCompleted) {
        OnboardingScreen(
            permissions = permissions,
            onRequestOverlay = onOpenOverlaySettings,
            onRequestAccessibility = onOpenAccessibilitySettings,
            onRequestMicrophone = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
            onRequestNotifications = requestNotif,
            onRequestDefaultAssistant = onOpenDefaultAssistantSettings,
            onActivateCrust = { viewModel.activateCrust() },
            onSkipToHome = { viewModel.completeOnboarding() }
        )
        return
    }

    Scaffold(
        containerColor = Color.Black,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = 86.dp)
            )
        }
    ) { contentPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            when (currentTab) {
                CrustTab.HOME -> HomeScreen(
                    session = session,
                    permissions = permissions,
                    recentTasks = recentTasks,
                    lowPowerMode = settings.lowPowerModeEnabled,
                    contentPadding = contentPadding,
                    onToggleActivation = {
                        if (session.isActivated) viewModel.deactivateCrust() else viewModel.activateCrust()
                    },
                    onToggleVoice = {
                        if (!permissions.microphoneGranted) {
                            requestMic()
                        } else {
                            viewModel.toggleVoiceListening()
                        }
                    },
                    onSubmitText = { cmd -> viewModel.submitCommand(cmd) },
                    onQuickAction = { prompt -> viewModel.submitCommand(prompt) },
                    onOpenActivity = { currentTab = CrustTab.ACTIVITY },
                    onOpenAgents = { currentTab = CrustTab.AGENTS },
                    onOpenSettings = { currentTab = CrustTab.SETTINGS },
                    onOpenConversation = { viewModel.setConversationSheetVisible(true) },
                    onStopImmediately = { viewModel.stopImmediately() }
                )

                CrustTab.ACTIVITY -> ActivityScreen(
                    tasks = allTasks,
                    contentPadding = contentPadding,
                    onRerun = { prompt -> viewModel.submitCommand(prompt) },
                    onDelete = { id -> viewModel.deleteTask(id) },
                    onClearAll = { viewModel.clearTaskHistory() }
                )

                CrustTab.AGENTS -> AgentsScreen(
                    presets = viewModel.agentPresets,
                    supportedApps = supportedApps,
                    inspectedNodes = inspectedNodes,
                    modelLabel = session.modelLabel,
                    contentPadding = contentPadding,
                    onRunPreset = { prompt -> viewModel.submitCommand(prompt) },
                    onTestCursor = { viewModel.testCursorOverlay() },
                    onInspectScreen = { viewModel.inspectCurrentScreenNodes() }
                )

                CrustTab.SETTINGS -> SettingsScreen(
                    session = session,
                    permissions = permissions,
                    settings = settings,
                    contentPadding = contentPadding,
                    onToggleActivation = {
                        if (session.isActivated) viewModel.deactivateCrust() else viewModel.activateCrust()
                    },
                    onStopImmediately = { viewModel.stopImmediately() },
                    onRequestOverlay = onOpenOverlaySettings,
                    onRequestAccessibility = onOpenAccessibilitySettings,
                    onRequestMicrophone = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                    onRequestNotifications = requestNotif,
                    onRequestDefaultAssistant = onOpenDefaultAssistantSettings,
                    onOpenAppSettings = onOpenAppSettings,
                    onSetRequireConfirmation = { viewModel.setRequireConfirmation(it) },
                    onSetVoiceReply = { viewModel.setVoiceReplyEnabled(it) },
                    onSetPartialPrelaunch = { viewModel.setPartialIntentPrelaunch(it) },
                    onSetLowPowerMode = { viewModel.setLowPowerMode(it) },
                    onSetCursorFeedback = { viewModel.setCursorFeedback(it) },
                    onSetAutoRunOnDesktop = { viewModel.setAutoRunOnDesktop(it) },
                    onClearHistory = { viewModel.clearTaskHistory() },
                    onReopenOnboarding = { viewModel.reopenOnboarding() }
                )
            }

            CrustBottomNavBar(
                currentTab = currentTab,
                onSelectTab = { currentTab = it },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    if (showConversation) {
        ConversationSheet(
            session = session,
            messages = messages,
            onDismiss = { viewModel.setConversationSheetVisible(false) },
            onSendCommand = { cmd -> viewModel.submitCommand(cmd, openSheet = true) },
            onToggleVoice = {
                if (!permissions.microphoneGranted) {
                    requestMic()
                } else {
                    viewModel.toggleVoiceListening()
                }
            },
            onTogglePause = { viewModel.togglePause() },
            onStopImmediately = { viewModel.stopImmediately() },
            onApprovePlan = { id -> viewModel.approvePendingPlan(id) },
            onRejectPlan = { id -> viewModel.rejectPendingPlan(id) }
        )
    }
}
