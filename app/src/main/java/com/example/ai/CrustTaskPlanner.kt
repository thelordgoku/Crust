package com.example.ai

import com.example.automation.AndroidToolRegistry
import com.example.core.ActionRiskLevel
import com.example.core.AiResult
import com.example.core.TaskPlan
import com.example.core.VisibleUiNode

class CrustTaskPlanner(
    private val aiClient: CrustAiClient,
    private val classifier: ActionClassifier,
    private val toolRegistry: AndroidToolRegistry
) {
    suspend fun buildPlan(
        instruction: String,
        currentPackage: String,
        visibleNodes: List<VisibleUiNode>,
        alwaysConfirmSensitive: Boolean
    ): AiResult<TaskPlan> {
        val (instructionRisk, reason) = classifier.classifyInstruction(instruction)
        if (instructionRisk == ActionRiskLevel.BLOCKED) {
            return AiResult.Error(reason, recoverable = false)
        }

        val installedNames = toolRegistry.getSupportedApps()
            .filter { it.isInstalled }
            .map { "${it.name} (${it.packageName})" }

        val result = aiClient.planTask(
            instruction = instruction,
            currentPackage = currentPackage,
            visibleNodes = visibleNodes,
            installedApps = installedNames
        )

        return when (result) {
            is AiResult.Error -> result
            is AiResult.Success -> {
                val rawPlan = result.data
                val resolvedApp = toolRegistry.findAppByText(
                    "${rawPlan.targetAppName} ${rawPlan.targetPackage} $instruction"
                )
                val classifiedSteps = rawPlan.steps.map { step ->
                    val resolvedPkg = step.toolCall.packageName.ifBlank {
                        toolRegistry.findAppByText("${step.toolCall.targetApp} ${step.title}")?.packageName
                            ?: resolvedApp?.packageName
                            ?: ""
                    }
                    val stepRisk = classifier.classifyStep(step)
                    step.copy(
                        toolCall = step.toolCall.copy(packageName = resolvedPkg),
                        riskLevel = stepRisk
                    )
                }

                val hasConfirmStep = classifiedSteps.any { it.riskLevel == ActionRiskLevel.CONFIRM_REQUIRED }
                val hasBlockedStep = classifiedSteps.any { it.riskLevel == ActionRiskLevel.BLOCKED }
                if (hasBlockedStep) {
                    return AiResult.Error(
                        "Plan blocked by CRUST safety rules (passwords, OTP, or payments).",
                        recoverable = false
                    )
                }

                val needsApproval = alwaysConfirmSensitive &&
                    (rawPlan.requiresApproval || instructionRisk == ActionRiskLevel.CONFIRM_REQUIRED || hasConfirmStep)

                val enriched = rawPlan.copy(
                    targetAppName = rawPlan.targetAppName.ifBlank { resolvedApp?.name ?: "CRUST" },
                    targetPackage = rawPlan.targetPackage.ifBlank { resolvedApp?.packageName ?: "" },
                    steps = classifiedSteps,
                    requiresApproval = needsApproval,
                    approvalReason = if (needsApproval) {
                        rawPlan.approvalReason.ifBlank { reason.ifBlank { "Sensitive action requires your approval." } }
                    } else ""
                )
                AiResult.Success(enriched, result.modelUsed)
            }
        }
    }
}
