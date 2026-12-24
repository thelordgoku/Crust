package com.example.ai

import com.example.automation.AndroidToolRegistry
import com.example.core.SupportedAppInfo

data class PartialIntentMatch(
    val app: SupportedAppInfo,
    val confidence: Float,
    val actionHint: String,
    val isSafePrelaunch: Boolean = true
)

class CrustIntentRecognizer(private val toolRegistry: AndroidToolRegistry) {

    private val launchTriggers = listOf("open", "launch", "start", "go to", "switch to", "create in")
    private val unsafeTriggers = listOf("delete", "send", "pay", "buy", "transfer", "erase", "remove")

    fun detectPartialIntent(partialTranscript: String): PartialIntentMatch? {
        val normalized = partialTranscript.trim().lowercase()
        if (normalized.length < 8) return null
        if (unsafeTriggers.any { it in normalized }) return null

        val hasLaunchVerb = launchTriggers.any { normalized.contains(it) }
        if (!hasLaunchVerb) return null

        val matchedApp = toolRegistry.findAppByText(normalized) ?: return null
        return PartialIntentMatch(
            app = matchedApp,
            confidence = if (normalized.split(" ").size >= 3) 0.88f else 0.72f,
            actionHint = "Preparing ${matchedApp.name}...",
            isSafePrelaunch = true
        )
    }
}
