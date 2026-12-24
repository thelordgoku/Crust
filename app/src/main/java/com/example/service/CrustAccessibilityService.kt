package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.Bundle
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.core.VisibleUiNode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "CrustAccessibility"

class CrustAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        _isConnected.value = true
        Log.d(TAG, "CRUST AccessibilityService connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString().orEmpty()
        if (pkg.isNotBlank() && pkg != packageName) {
            _currentPackage.value = pkg
        }
    }

    override fun onInterrupt() {
        Log.w(TAG, "CRUST AccessibilityService interrupted")
    }

    override fun onDestroy() {
        if (instance === this) {
            instance = null
        }
        _isConnected.value = false
        super.onDestroy()
    }

    fun snapshotVisibleNodes(maxNodes: Int = 60): List<VisibleUiNode> {
        val root = rootInActiveWindow ?: return emptyList()
        val results = mutableListOf<VisibleUiNode>()
        collectNodes(root, results, maxNodes)
        return results
    }

    private fun collectNodes(
        node: AccessibilityNodeInfo?,
        out: MutableList<VisibleUiNode>,
        maxNodes: Int
    ) {
        if (node == null || out.size >= maxNodes) return
        // Never capture password fields or sensitive auth values
        if (!node.isPassword) {
            val text = node.text?.toString()?.trim().orEmpty()
            val desc = node.contentDescription?.toString()?.trim().orEmpty()
            val viewId = node.viewIdResourceName.orEmpty()
            if (text.isNotBlank() || desc.isNotBlank() || node.isEditable) {
                val bounds = Rect()
                node.getBoundsInScreen(bounds)
                if (!bounds.isEmpty) {
                    out += VisibleUiNode(
                        text = text.take(80),
                        contentDescription = desc.take(80),
                        viewId = viewId.substringAfterLast('/'),
                        className = node.className?.toString()?.substringAfterLast('.').orEmpty(),
                        clickable = node.isClickable,
                        editable = node.isEditable,
                        isPassword = false,
                        centerX = bounds.centerX(),
                        centerY = bounds.centerY()
                    )
                }
            }
        }
        for (i in 0 until node.childCount) {
            if (out.size >= maxNodes) break
            collectNodes(node.getChild(i), out, maxNodes)
        }
    }

    fun findAndClick(labelHint: String): Pair<Boolean, Rect?> {
        if (labelHint.isBlank()) return false to null
        val root = rootInActiveWindow ?: return false to null
        val target = findMatchingNode(root, labelHint.lowercase(), editableOnly = false) ?: return false to null
        if (target.isPassword) return false to null
        val bounds = Rect()
        target.getBoundsInScreen(bounds)

        var current: AccessibilityNodeInfo? = target
        var clicked = false
        var depth = 0
        while (current != null && depth < 4) {
            if (current.isClickable) {
                clicked = current.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                if (clicked) break
            }
            current = current.parent
            depth++
        }
        if (!clicked && !bounds.isEmpty) {
            clicked = tapAt(bounds.centerX().toFloat(), bounds.centerY().toFloat())
        }
        return clicked to bounds
    }

    fun enterText(hint: String, textToType: String): Pair<Boolean, Rect?> {
        val root = rootInActiveWindow ?: return false to null
        val target = if (hint.isNotBlank()) {
            findMatchingNode(root, hint.lowercase(), editableOnly = true)
                ?: findMatchingNode(root, hint.lowercase(), editableOnly = false)
        } else {
            findFirstEditableNode(root)
        } ?: findFirstEditableNode(root) ?: return false to null

        if (target.isPassword) return false to null
        val bounds = Rect()
        target.getBoundsInScreen(bounds)
        target.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, textToType)
        }
        val ok = target.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
        return ok to bounds
    }

    fun performScroll(direction: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val scrollable = findScrollableNode(root) ?: root
        val action = when (direction.lowercase()) {
            "up", "left" -> AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
            else -> AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
        }
        return scrollable.performAction(action)
    }

    fun tapAt(x: Float, y: Float): Boolean {
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, 65L))
            .build()
        return dispatchGesture(gesture, null, null)
    }

    private fun findMatchingNode(
        node: AccessibilityNodeInfo?,
        hintLower: String,
        editableOnly: Boolean
    ): AccessibilityNodeInfo? {
        if (node == null || node.isPassword) return null
        val text = node.text?.toString()?.lowercase().orEmpty()
        val desc = node.contentDescription?.toString()?.lowercase().orEmpty()
        val viewId = node.viewIdResourceName?.lowercase().orEmpty()
        val matches = text.contains(hintLower) || desc.contains(hintLower) || viewId.contains(hintLower)
        if (matches && (!editableOnly || node.isEditable)) {
            return node
        }
        for (i in 0 until node.childCount) {
            val childMatch = findMatchingNode(node.getChild(i), hintLower, editableOnly)
            if (childMatch != null) return childMatch
        }
        return null
    }

    private fun findFirstEditableNode(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        if (node == null || node.isPassword) return null
        if (node.isEditable) return node
        for (i in 0 until node.childCount) {
            val found = findFirstEditableNode(node.getChild(i))
            if (found != null) return found
        }
        return null
    }

    private fun findScrollableNode(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        if (node == null) return null
        if (node.isScrollable) return node
        for (i in 0 until node.childCount) {
            val found = findScrollableNode(node.getChild(i))
            if (found != null) return found
        }
        return null
    }

    companion object {
        @Volatile
        var instance: CrustAccessibilityService? = null
            private set

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val _currentPackage = MutableStateFlow("")
        val currentPackage: StateFlow<String> = _currentPackage.asStateFlow()
    }
}
