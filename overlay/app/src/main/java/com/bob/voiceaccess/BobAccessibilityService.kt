package com.bob.voiceaccess

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class BobAccessibilityService : AccessibilityService() {

    companion object {
        private var instance: BobAccessibilityService? = null

        fun goBack(): Boolean =
            instance?.performGlobalAction(GLOBAL_ACTION_BACK) ?: false

        fun goHome(): Boolean =
            instance?.performGlobalAction(GLOBAL_ACTION_HOME) ?: false

        fun scrollDown(): Boolean {
            val root = instance?.rootInActiveWindow ?: return false
            return scroll(root, AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
        }

        fun scrollUp(): Boolean {
            val root = instance?.rootInActiveWindow ?: return false
            return scroll(root, AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)
        }

        private fun scroll(node: AccessibilityNodeInfo, action: Int): Boolean {
            if (node.isScrollable && node.performAction(action)) return true
            for (i in 0 until node.childCount) {
                val child = node.getChild(i) ?: continue
                if (scroll(child, action)) return true
            }
            return false
        }

        fun clickText(target: String): Boolean {
            val root = instance?.rootInActiveWindow ?: return false
            val nodes = root.findAccessibilityNodeInfosByText(target)
            for (node in nodes) {
                var current: AccessibilityNodeInfo? = node
                while (current != null) {
                    if (current.isClickable &&
                        current.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                    ) return true
                    current = current.parent
                }
            }
            return false
        }

        fun typeText(text: String): Boolean {
            val root = instance?.rootInActiveWindow ?: return false
            val focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
                ?: findEditable(root) ?: return false
            val args = Bundle().apply {
                putCharSequence(
                    AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                    text
                )
            }
            return focused.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
        }

        private fun findEditable(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
            if (node.isEditable) return node
            for (i in 0 until node.childCount) {
                val child = node.getChild(i) ?: continue
                findEditable(child)?.let { return it }
            }
            return null
        }

        fun sendMessage(): Boolean = clickText("Send") || clickText("send")
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        val on = getSharedPreferences("bob", Context.MODE_PRIVATE)
            .getBoolean("voice_on", false)
        if (on) {
            try { VoiceForegroundService.start(this) } catch (e: Exception) {}
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    override fun onDestroy() {
        if (instance == this) instance = null
        super.onDestroy()
    }
}
