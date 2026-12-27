package com.bob.voiceaccess

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class BobAccessibilityService : AccessibilityService() {

    companion object {
        private var instance: BobAccessibilityService? = null

        fun isReady(): Boolean = instance != null

        fun goBack(): Boolean =
            instance?.performGlobalAction(GLOBAL_ACTION_BACK) ?: false

        fun goHome(): Boolean =
            instance?.performGlobalAction(GLOBAL_ACTION_HOME) ?: false

        fun notifications(): Boolean =
            instance?.performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS) ?: false

        fun quickSettings(): Boolean =
            instance?.performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS) ?: false

        fun tapText(target: String): Boolean {
            val root = instance?.rootInActiveWindow ?: return false
            return clickByText(root, target.lowercase())
        }

        private fun clickByText(node: AccessibilityNodeInfo, target: String): Boolean {
            val label = (node.text?.toString() ?: node.contentDescription?.toString() ?: "")
                .lowercase()
            if (label.contains(target)) {
                var n: AccessibilityNodeInfo? = node
                while (n != null) {
                    if (n.isClickable && n.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                        return true
                    }
                    n = n.parent
                }
                val r = Rect()
                node.getBoundsInScreen(r)
                return tapXY(r.centerX(), r.centerY())
            }
            for (i in 0 until node.childCount) {
                val child = node.getChild(i) ?: continue
                if (clickByText(child, target)) return true
            }
            return false
        }

        fun typeText(text: String): Boolean {
            val root = instance?.rootInActiveWindow ?: return false
            val field = findEditable(root) ?: return false
            field.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
            val args = Bundle().apply {
                putCharSequence(
                    AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                    text
                )
            }
            return field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
        }

        private fun findEditable(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
            if (node.isEditable) return node
            for (i in 0 until node.childCount) {
                val child = node.getChild(i) ?: continue
                findEditable(child)?.let { return it }
            }
            return null
        }

        fun tapXY(x: Int, y: Int): Boolean {
            val path = Path().apply { moveTo(x.toFloat(), y.toFloat()) }
            return gesture(path, 120)
        }

        fun swipe(direction: String): Boolean {
            val dm = instance?.resources?.displayMetrics ?: return false
            val w = dm.widthPixels.toFloat()
            val h = dm.heightPixels.toFloat()
            val path = Path()
            when (direction.lowercase()) {
                "down" -> { path.moveTo(w / 2, h * 0.30f); path.lineTo(w / 2, h * 0.75f) }
                "left" -> { path.moveTo(w * 0.80f, h / 2); path.lineTo(w * 0.20f, h / 2) }
                "right" -> { path.moveTo(w * 0.20f, h / 2); path.lineTo(w * 0.80f, h / 2) }
                else -> { path.moveTo(w / 2, h * 0.75f); path.lineTo(w / 2, h * 0.30f) }
            }
            return gesture(path, 350)
        }

        fun scrollDown(): Boolean = swipe("up")
        fun scrollUp(): Boolean = swipe("down")

        private fun gesture(path: Path, duration: Long): Boolean {
            val svc = instance ?: return false
            val stroke = GestureDescription.StrokeDescription(path, 0, duration)
            val desc = GestureDescription.Builder().addStroke(stroke).build()
            return svc.dispatchGesture(desc, null, null)
        }

        fun snapshot(): String {
            val root = instance?.rootInActiveWindow
                ?: return "SCREEN: unknown, accessibility not ready"
            val out = StringBuilder()
            out.append("APP: ").append(root.packageName).append("\n")
            collect(root, out, intArrayOf(0))
            return out.toString()
        }

        private fun collect(
            node: AccessibilityNodeInfo,
            out: StringBuilder,
            count: IntArray
        ) {
            if (count[0] >= 120) return
            val label = node.text?.toString()?.trim()
                ?: node.contentDescription?.toString()?.trim()
            if (!label.isNullOrEmpty()) {
                val r = Rect()
                node.getBoundsInScreen(r)
                out.append("- \"").append(label.take(120)).append("\"")
                    .append(" center=").append(r.centerX()).append(",").append(r.centerY())
                if (node.isClickable) out.append(" clickable")
                if (node.isEditable) out.append(" editable")
                if (node.isChecked) out.append(" checked")
                out.append("\n")
                count[0]++
            }
            for (i in 0 until node.childCount) {
                val child = node.getChild(i) ?: continue
                collect(child, out, count)
            }
        }
    }

    override fun onServiceConnected() {
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    override fun onDestroy() {
        if (instance == this) instance = null
        super.onDestroy()
    }
}
