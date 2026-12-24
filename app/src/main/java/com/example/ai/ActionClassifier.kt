package com.example.ai

import com.example.core.ActionRiskLevel
import com.example.core.PlannedStep

class ActionClassifier {
    private val blockedKeywords = listOf(
        "password", "passcode", "otp", "verification code", "2fa", "two-factor",
        "credit card", "cvv", "bank pin", "bypass lock", "unlock screen",
        "transfer money", "pay now", "checkout", "buy now", "purchase"
    )

    private val confirmKeywords = listOf(
        "send", "reply", "email", "delete", "remove", "erase", "uninstall",
        "post", "publish", "submit", "reset", "clear", "call", "dial", "share"
    )

    fun classifyInstruction(instruction: String): Pair<ActionRiskLevel, String> {
        val lower = instruction.lowercase()
        val blockedMatch = blockedKeywords.firstOrNull { it in lower }
        if (blockedMatch != null) {
            return ActionRiskLevel.BLOCKED to
                "Blocked for your safety: CRUST never handles '$blockedMatch' or payments."
        }
        val confirmMatch = confirmKeywords.firstOrNull { it in lower }
        if (confirmMatch != null) {
            return ActionRiskLevel.CONFIRM_REQUIRED to
                "Requires your approval before executing '$confirmMatch' actions."
        }
        return ActionRiskLevel.SAFE to ""
    }

    fun classifyStep(step: PlannedStep): ActionRiskLevel {
        val combined = "${step.title} ${step.description} ${step.toolCall.elementHint} ${step.toolCall.queryOrText}".lowercase()
        if (blockedKeywords.any { it in combined }) {
            return ActionRiskLevel.BLOCKED
        }
        if (confirmKeywords.any { it in combined }) {
            return ActionRiskLevel.CONFIRM_REQUIRED
        }
        return ActionRiskLevel.SAFE
    }
}
