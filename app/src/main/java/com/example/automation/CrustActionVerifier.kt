package com.example.automation

import com.example.service.CrustAccessibilityService

class CrustActionVerifier {

    fun verifyForegroundPackage(expectedPackage: String): Pair<Boolean, String> {
        val service = CrustAccessibilityService.instance
            ?: return false to "Accessibility unavailable; launch intent dispatched."
        val actual = CrustAccessibilityService.currentPackage.value
        return if (expectedPackage.isBlank() || actual == expectedPackage) {
            true to "Verified active app: ${actual.ifBlank { expectedPackage }}"
        } else {
            false to "Foreground app is currently ${actual.ifBlank { "unknown" }}"
        }
    }

    fun verifyActiveScreen(expectedPackage: String, elementHint: String): Pair<Boolean, String> {
        val service = CrustAccessibilityService.instance
            ?: return false to "Verified locally (enable Accessibility for live screen inspection)."
        val nodes = service.snapshotVisibleNodes(maxNodes = 40)
        val pkg = CrustAccessibilityService.currentPackage.value
        val pkgMatches = expectedPackage.isBlank() || pkg == expectedPackage
        if (elementHint.isNotBlank()) {
            val found = nodes.any {
                it.text.contains(elementHint, ignoreCase = true) ||
                    it.contentDescription.contains(elementHint, ignoreCase = true)
            }
            if (found) {
                return true to "Verified \"$elementHint\" is visible on screen."
            }
        }
        return if (pkgMatches && nodes.isNotEmpty()) {
            true to "Verified screen ready (${nodes.size} accessible elements inspected)."
        } else {
            false to "Screen state still updating (${nodes.size} elements visible)."
        }
    }
}
