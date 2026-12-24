package com.example.ai

import android.util.Log
import com.example.core.ActionRiskLevel
import com.example.core.AiResult
import com.example.core.PlannedStep
import com.example.core.TaskPlan
import com.example.core.ToolCall
import com.example.core.VisibleUiNode
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiLiveClient"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private const val SYSTEM_PROMPT = """
You are CRUST, a fast, minimal, safety-first native Android AI operator.
You plan structured, verifiable Android actions using Accessibility nodes and Intents before gestures.
Rules:
1. Never bypass authentication, never enter passwords or OTP codes, never make payments/purchases.
2. Flag consequential actions (sending messages/emails, deleting data, publishing posts, changing security settings) with requiresApproval=true.
3. Prefer deterministic tools: open_app, find_and_tap, enter_text, scroll, open_sheets_budget, web_search, create_note, verify_screen, respond_only.
4. Keep assistantReply concise, calm, and direct (1-2 sentences max).
5. Never invent coordinates; reference visible UI element text or hints.
"""

class GeminiLiveClient : CrustAiClient {

    override val activeModelName: String = PRIMARY_MODEL

    private val planSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Short 4-8 word title for this task"),
            "targetAppName" to Schema.string(description = "Primary Android app name, e.g. Google Sheets or Chrome"),
            "targetPackage" to Schema.string(description = "Android package name if known, else empty string"),
            "assistantReply" to Schema.string(description = "Concise 1-2 sentence response to speak or display"),
            "requiresApproval" to Schema.boolean(description = "True if any step sends messages, deletes data, purchases, or makes consequential changes"),
            "approvalReason" to Schema.string(description = "Short reason why user approval is requested, or empty string"),
            "steps" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "order" to Schema.integer(description = "1-indexed step order"),
                        "title" to Schema.string(description = "Short step title"),
                        "description" to Schema.string(description = "What CRUST will do in this step"),
                        "tool" to Schema.enumeration(
                            values = listOf(
                                "open_app",
                                "find_and_tap",
                                "enter_text",
                                "scroll",
                                "open_sheets_budget",
                                "web_search",
                                "create_note",
                                "verify_screen",
                                "respond_only"
                            ),
                            description = "Executable native tool name"
                        ),
                        "targetApp" to Schema.string(description = "Target app name"),
                        "packageName" to Schema.string(description = "Target Android package name"),
                        "queryOrText" to Schema.string(description = "Text to type, search query, or note content"),
                        "elementHint" to Schema.string(description = "Visible button or field label to locate via AccessibilityNodeInfo"),
                        "scrollDirection" to Schema.enumeration(
                            values = listOf("down", "up", "left", "right"),
                            description = "Scroll direction if tool is scroll"
                        )
                    ),
                    optionalProperties = listOf("packageName", "queryOrText", "elementHint", "scrollDirection")
                ),
                description = "Ordered list of 1 to 6 executable steps"
            )
        ),
        optionalProperties = listOf("targetPackage", "approvalReason")
    )

    private fun planConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = planSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun textConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryPlanModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = planConfig(ThinkingLevel.LOW),
            systemInstruction = content { text(SYSTEM_PROMPT) }
        )
    }

    private val fallbackPlanModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = planConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content { text(SYSTEM_PROMPT) }
        )
    }

    private val primaryChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = textConfig(ThinkingLevel.LOW),
            systemInstruction = content { text(SYSTEM_PROMPT) }
        )
    }

    private val fallbackChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = textConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content { text(SYSTEM_PROMPT) }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_REGEX.containsMatchIn(message) ||
                TRANSIENT_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel, String) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary, PRIMARY_MODEL) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; falling back to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, FALLBACK_MODEL) }
    }

    override suspend fun planTask(
        instruction: String,
        currentPackage: String,
        visibleNodes: List<VisibleUiNode>,
        installedApps: List<String>
    ): AiResult<TaskPlan> {
        val visibleSummary = if (visibleNodes.isEmpty()) {
            "No external Accessibility window nodes currently exposed."
        } else {
            visibleNodes
                .filter { !it.isPassword }
                .take(30)
                .joinToString("\n") { node ->
                    val label = node.text.ifBlank { node.contentDescription }
                    "- [$label] id=${node.viewId} clickable=${node.clickable} editable=${node.editable}"
                }
        }

        val prompt = """
            User command: "$instruction"
            Current foreground package: ${currentPackage.ifBlank { "CRUST" }}
            Installed supported apps: ${installedApps.joinToString(", ")}
            Visible accessible screen elements (passwords filtered out):
            $visibleSummary

            Create a safe, concrete, minimal Android action plan. Always include verify_screen as the final step when launching or modifying an app.
        """.trimIndent()

        return try {
            val (jsonText, modelUsed) = runWithFallback(primaryPlanModel, fallbackPlanModel) { model, modelName ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString() to modelName
            }

            if (jsonText.isBlank()) {
                return AiResult.Error("Gemini returned an empty action plan.")
            }

            val json = JSONObject(jsonText)
            val stepsArray = json.optJSONArray("steps")
            val parsedSteps = mutableListOf<PlannedStep>()
            if (stepsArray != null) {
                for (i in 0 until stepsArray.length()) {
                    val item = stepsArray.optJSONObject(i) ?: continue
                    val toolCall = ToolCall(
                        tool = item.optString("tool", "respond_only"),
                        targetApp = item.optString("targetApp", ""),
                        packageName = item.optString("packageName", ""),
                        queryOrText = item.optString("queryOrText", ""),
                        elementHint = item.optString("elementHint", ""),
                        scrollDirection = item.optString("scrollDirection", "down")
                    )
                    parsedSteps += PlannedStep(
                        order = item.optInt("order", i + 1),
                        title = item.optString("title", "Execute action"),
                        description = item.optString("description", ""),
                        toolCall = toolCall,
                        riskLevel = ActionRiskLevel.SAFE
                    )
                }
            }

            val plan = TaskPlan(
                instruction = instruction,
                summary = json.optString("summary", instruction.take(40)),
                targetAppName = json.optString("targetAppName", "CRUST"),
                targetPackage = json.optString("targetPackage", ""),
                steps = parsedSteps,
                assistantReply = json.optString("assistantReply", "Ready to handle that."),
                requiresApproval = json.optBoolean("requiresApproval", false),
                approvalReason = json.optString("approvalReason", "")
            )
            AiResult.Success(plan, modelUsed)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Task planning timed out", e)
            AiResult.Error("Planning timed out. Check your connection and retry.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Task planning failed", e)
            AiResult.Error(e.localizedMessage ?: "Failed to generate CRUST action plan.")
        }
    }

    override suspend fun streamReply(
        prompt: String,
        onDelta: (String) -> Unit
    ): AiResult<String> {
        return try {
            val (text, modelUsed) = runWithFallback(primaryChatModel, fallbackChatModel) { model, modelName ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        onDelta(buffer.toString())
                    }
                }
                buffer.toString() to modelName
            }
            if (text.isBlank()) {
                AiResult.Error("Model returned an empty response.")
            } else {
                AiResult.Success(text, modelUsed)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Streaming reply timed out", e)
            AiResult.Error("Response timed out. Please try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Streaming reply failed", e)
            AiResult.Error(e.localizedMessage ?: "Unable to reach Gemini right now.")
        }
    }
}
