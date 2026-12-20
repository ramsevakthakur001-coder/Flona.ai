package com.flona.ai.automation

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Performs navigation, scrolling and taps on screen. Active only when the user enables it in
 * Android Settings > Accessibility. It never reads or sends data off-device.
 */
class FlonaAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile var instance: FlonaAccessibilityService? = null
            private set
    }

    override fun onServiceConnected() { instance = this }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        instance = null
        return super.onUnbind(intent)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    fun perform(action: ScreenAction): Boolean {
        if (EmergencyStop.active.value) return false
        return when (action) {
            ScreenAction.Back -> performGlobalAction(GLOBAL_ACTION_BACK)
            ScreenAction.Home -> performGlobalAction(GLOBAL_ACTION_HOME)
            ScreenAction.Recents -> performGlobalAction(GLOBAL_ACTION_RECENTS)
            ScreenAction.ScrollDown -> scroll(forward = true)
            ScreenAction.ScrollUp -> scroll(forward = false)
            is ScreenAction.Tap -> tapText(action.text)
        }
    }

    private fun scroll(forward: Boolean): Boolean {
        val root = rootInActiveWindow ?: return false
        val node = findFirst(root) { it.isScrollable } ?: return false
        val act = if (forward) AccessibilityNodeInfo.ACTION_SCROLL_FORWARD else AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
        return node.performAction(act)
    }

    private fun tapText(text: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val match = root.findAccessibilityNodeInfosByText(text).firstOrNull() ?: return false
        var node: AccessibilityNodeInfo? = match
        while (node != null && !node.isClickable) node = node.parent
        return node?.performAction(AccessibilityNodeInfo.ACTION_CLICK) ?: false
    }

    private fun findFirst(node: AccessibilityNodeInfo?, pred: (AccessibilityNodeInfo) -> Boolean): AccessibilityNodeInfo? {
        if (node == null) return null
        if (pred(node)) return node
        for (i in 0 until node.childCount) {
            findFirst(node.getChild(i), pred)?.let { return it }
        }
        return null
    }
}
