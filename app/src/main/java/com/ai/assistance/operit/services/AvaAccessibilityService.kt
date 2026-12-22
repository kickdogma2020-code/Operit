package com.ai.assistance.operit.services

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.ai.assistance.operit.macroexplorer.MacroScreenSnapshot
import com.ai.assistance.operit.macroexplorer.MacroUiNodeSnapshot
import com.ai.assistance.operit.macroexplorer.MacroUiTreeParser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

/**
 * Встроенный сервис специальных возможностей AVA (с движком Macro Explorer).
 */
class AvaAccessibilityService : AccessibilityService() {

    @Volatile private var lastPackageName: String = ""
    @Volatile private var lastEventClassName: String? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        _isConnectedFlow.value = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        event.packageName?.toString()?.takeIf { it.isNotBlank() }?.let { lastPackageName = it }
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            event.className?.toString()?.takeIf { it.isNotBlank() }?.let { lastEventClassName = it }
        }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        if (instance === this) instance = null
        _isConnectedFlow.value = false
        super.onDestroy()
    }

    fun performTap(x: Float, y: Float, durationMs: Long = 80L): Boolean {
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, durationMs))
            .build()
        return dispatchGesture(gesture, null, null)
    }

    fun performSwipe(
        startX: Float, startY: Float, endX: Float, endY: Float, durationMs: Long = 350L
    ): Boolean {
        val path = Path().apply { moveTo(startX, startY); lineTo(endX, endY) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, durationMs))
            .build()
        return dispatchGesture(gesture, null, null)
    }

    private fun captureSnapshot(): MacroScreenSnapshot {
        val root = runCatching { rootInActiveWindow }.getOrNull()
        return try {
            MacroUiTreeParser.parse(root, lastPackageName, lastEventClassName)
        } finally {
            recycleIfLegacy(root)
        }
    }

    private fun performClickSnapshot(target: MacroUiNodeSnapshot): Boolean {
        val root = runCatching { rootInActiveWindow }.getOrNull() ?: return false
        return try {
            val match = findNodeByPredicate(root) { node ->
                val shortId = node.viewIdResourceName?.substringAfter(":id/", "")?.trim().orEmpty()
                val text = node.text?.toString()?.trim().orEmpty()
                val desc = node.contentDescription?.toString()?.trim().orEmpty()
                var score = 0
                if (target.viewId != null && shortId == target.viewId) score += 120
                if (target.text != null && text == target.text) score += 100
                if (target.contentDescription != null && desc == target.contentDescription) score += 100
                val rect = Rect()
                node.getBoundsInScreen(rect)
                val dist = abs(rect.centerX() - target.bounds.centerX()) + abs(rect.centerY() - target.bounds.centerY())
                if (score > 0 && dist <= 80) score += 40
                score
            } ?: return false
            try { clickSelfOrParent(match) } finally { recycleIfLegacy(match) }
        } finally {
            recycleIfLegacy(root)
        }
    }

    private fun performClickText(query: String): Boolean {
        val needle = query.trim()
        if (needle.isEmpty()) return false
        val root = runCatching { rootInActiveWindow }.getOrNull() ?: return false
        return try {
            val match = findNodeByPredicate(root) { node ->
                val t = node.text?.toString()?.trim().orEmpty()
                val d = node.contentDescription?.toString()?.trim().orEmpty()
                when {
                    t.equals(needle, true) || d.equals(needle, true) -> 200
                    t.contains(needle, true) || d.contains(needle, true) -> 100
                    else -> 0
                }
            } ?: return false
            try { clickSelfOrParent(match) } finally { recycleIfLegacy(match) }
        } finally {
            recycleIfLegacy(root)
        }
    }

    private fun performClickViewId(viewIdQuery: String): Boolean {
        val needle = viewIdQuery.trim().substringAfter(":id/", viewIdQuery.trim())
        if (needle.isEmpty()) return false
        val root = runCatching { rootInActiveWindow }.getOrNull() ?: return false
        return try {
            val match = findNodeByPredicate(root) { node ->
                val full = node.viewIdResourceName?.trim().orEmpty()
                val short = full.substringAfter(":id/", full)
                when {
                    full.equals(viewIdQuery.trim(), true) -> 220
                    short.equals(needle, true) -> 200
                    else -> 0
                }
            } ?: return false
            try { clickSelfOrParent(match) } finally { recycleIfLegacy(match) }
        } finally {
            recycleIfLegacy(root)
        }
    }

    private fun performInputText(viewIdOrHint: String, value: String): Boolean {
        val needle = viewIdOrHint.trim()
        val shortNeedle = needle.substringAfter(":id/", needle)
        val root = runCatching { rootInActiveWindow }.getOrNull() ?: return false
        return try {
            val match = findNodeByPredicate(root) { node ->
                if (!node.isEditable) return@findNodeByPredicate 0
                val full = node.viewIdResourceName?.trim().orEmpty()
                val short = full.substringAfter(":id/", full)
                val hint = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) node.hintText?.toString()?.trim().orEmpty() else ""
                val text = node.text?.toString()?.trim().orEmpty()
                val desc = node.contentDescription?.toString()?.trim().orEmpty()
                when {
                    needle.isEmpty() -> 50
                    full.equals(needle, true) || short.equals(shortNeedle, true) -> 220
                    hint.equals(needle, true) || desc.equals(needle, true) -> 200
                    hint.contains(needle, true) || desc.contains(needle, true) -> 120
                    text.contains(needle, true) -> 90
                    else -> 0
                }
            } ?: return false
            try {
                match.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
                val args = Bundle().apply {
                    putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, value)
                }
                runCatching { match.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args) }.getOrDefault(false)
            } finally {
                recycleIfLegacy(match)
            }
        } finally {
            recycleIfLegacy(root)
        }
    }

    private fun performScrollAction(direction: String): Boolean {
        val root = runCatching { rootInActiveWindow }.getOrNull() ?: return false
        val action = when (direction.trim().lowercase()) {
            "up", "left", "backward", "prev" -> AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
            else -> AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
        }
        return try {
            val match = findNodeByPredicate(root) { node ->
                if (!node.isScrollable) 0 else {
                    val r = Rect(); node.getBoundsInScreen(r)
                    (r.width() * r.height()).coerceIn(1, 1_000_000)
                }
            } ?: return false
            try { runCatching { match.performAction(action) }.getOrDefault(false) }
            finally { recycleIfLegacy(match) }
        } finally {
            recycleIfLegacy(root)
        }
    }

    private fun findNodeByPredicate(
        root: AccessibilityNodeInfo,
        scorer: (AccessibilityNodeInfo) -> Int
    ): AccessibilityNodeInfo? {
        var best: AccessibilityNodeInfo? = null
        var bestScore = 0
        var visited = 0
        val active = HashSet<Int>()

        fun dfs(node: AccessibilityNodeInfo, depth: Int) {
            if (depth > 48 || visited >= 1500) return
            if (!active.add(node.hashCode())) return
            try {
                visited++
                val s = scorer(node)
                if (s > 0) {
                    val total = s + if (node.isClickable) 10 else 0
                    if (total > bestScore) {
                        @Suppress("DEPRECATION")
                        val copy = AccessibilityNodeInfo.obtain(node)
                        recycleIfLegacy(best)
                        best = copy
                        bestScore = total
                    }
                }
                for (i in 0 until node.childCount) {
                    if (visited >= 1500) break
                    val child = runCatching { node.getChild(i) }.getOrNull() ?: continue
                    try { dfs(child, depth + 1) } finally { recycleIfLegacy(child) }
                }
            } finally {
                active.remove(node.hashCode())
            }
        }
        dfs(root, 0)
        return best
    }

    private fun clickSelfOrParent(node: AccessibilityNodeInfo): Boolean {
        if (node.isClickable && node.isEnabled) {
            return runCatching { node.performAction(AccessibilityNodeInfo.ACTION_CLICK) }.getOrDefault(false)
        }
        var current = node.parent
        var hops = 0
        while (current != null && hops < 5) {
            val next = current.parent
            try {
                if (current.isClickable && current.isEnabled) {
                    val ok = runCatching { current.performAction(AccessibilityNodeInfo.ACTION_CLICK) }.getOrDefault(false)
                    recycleIfLegacy(next)
                    return ok
                }
            } finally {
                recycleIfLegacy(current)
            }
            current = next
            hops++
        }
        recycleIfLegacy(current)
        return false
    }

    private fun recycleIfLegacy(node: AccessibilityNodeInfo?) {
        if (node != null && Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            @Suppress("DEPRECATION")
            runCatching { node.recycle() }
        }
    }

    companion object {
        @Volatile
        var instance: AvaAccessibilityService? = null
            private set

        private val _isConnectedFlow = MutableStateFlow(false)
        val isConnectedFlow: StateFlow<Boolean> = _isConnectedFlow.asStateFlow()

        fun isEnabled(): Boolean = instance != null
        fun captureScreenSnapshot(): MacroScreenSnapshot? = instance?.captureSnapshot()
        fun clickBySnapshot(target: MacroUiNodeSnapshot): Boolean = instance?.performClickSnapshot(target) ?: false
        fun clickByText(text: String): Boolean = instance?.performClickText(text) ?: false
        fun clickByViewId(viewId: String): Boolean = instance?.performClickViewId(viewId) ?: false
        fun inputText(viewIdOrHint: String, value: String): Boolean = instance?.performInputText(viewIdOrHint, value) ?: false
        fun scroll(direction: String): Boolean = instance?.performScrollAction(direction) ?: false
        fun performBackAction(): Boolean =
            instance?.runCatching { performGlobalAction(GLOBAL_ACTION_BACK) }?.getOrDefault(false) ?: false
    }
}
