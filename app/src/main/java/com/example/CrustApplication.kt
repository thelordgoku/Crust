package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.example.ai.ActionClassifier
import com.example.ai.CrustIntentRecognizer
import com.example.ai.CrustTaskPlanner
import com.example.ai.CrustVoiceManager
import com.example.ai.GeminiLiveClient
import com.example.automation.AndroidToolRegistry
import com.example.automation.CrustActionExecutor
import com.example.automation.CrustActionVerifier
import com.example.core.CrustLiveOperatorController
import com.example.core.CrustPermissionManager
import com.example.data.CrustDatabase
import com.example.data.CrustPreferences
import com.example.data.TaskRepository

class CrustApplication : Application() {

    lateinit var database: CrustDatabase
        private set
    lateinit var taskRepository: TaskRepository
        private set
    lateinit var preferences: CrustPreferences
        private set
    lateinit var permissionManager: CrustPermissionManager
        private set
    lateinit var toolRegistry: AndroidToolRegistry
        private set
    lateinit var aiClient: GeminiLiveClient
        private set
    lateinit var intentRecognizer: CrustIntentRecognizer
        private set
    lateinit var taskPlanner: CrustTaskPlanner
        private set
    lateinit var actionVerifier: CrustActionVerifier
        private set
    lateinit var actionExecutor: CrustActionExecutor
        private set
    lateinit var voiceManager: CrustVoiceManager
        private set
    lateinit var liveOperator: CrustLiveOperatorController
        private set

    override fun onCreate() {
        super.onCreate()
        // Firebase App Check is intentionally configured in MainActivity.onCreate(intent).
        createNotificationChannels()

        database = CrustDatabase.getInstance(this)
        taskRepository = TaskRepository(database.taskDao())
        preferences = CrustPreferences(this)
        permissionManager = CrustPermissionManager(this)
        toolRegistry = AndroidToolRegistry(this)
        aiClient = GeminiLiveClient()
        intentRecognizer = CrustIntentRecognizer(toolRegistry)
        taskPlanner = CrustTaskPlanner(aiClient, ActionClassifier(), toolRegistry)
        actionVerifier = CrustActionVerifier()
        actionExecutor = CrustActionExecutor(this, toolRegistry, actionVerifier)
        voiceManager = CrustVoiceManager(this)

        liveOperator = CrustLiveOperatorController(
            appContext = this,
            permissionManager = permissionManager,
            toolRegistry = toolRegistry,
            intentRecognizer = intentRecognizer,
            taskPlanner = taskPlanner,
            actionExecutor = actionExecutor,
            voiceManager = voiceManager,
            preferences = preferences,
            taskRepository = taskRepository,
            activeModelNameProvider = { aiClient.activeModelName }
        )
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_OPERATOR,
                getString(R.string.notification_channel_operator),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_operator_desc)
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_OPERATOR = "crust_operator_channel"
    }
}
