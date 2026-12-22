package com.ai.assistance.operit.macroexplorer

import android.graphics.Rect
import android.os.Build
import android.view.accessibility.AccessibilityNodeInfo
import org.json.JSONArray
import org.json.JSONObject

data class MacroUiNodeSnapshot(
    val id: Int,
    val className: String,
    val text: String?,
    val contentDescription: String?,
    val viewId: String?,
    val isClickable: Boolean,
    val isEditable: Boolean,
    val isScrollable: Boolean,
    val isPassword: Boolean,
    val bounds: Rect
)

data class MacroScreenSnapshot(
    val packageName: String,
    val lastEventClass: String?,
    val timestampMs: Long,
    val isSensitive: Boolean,
    val sensitiveReason: String?,
    val totalVisitedNodes: Int,
    val nodes: List<MacroUiNodeSnapshot>
) {
    fun toCompactJson(indentSpaces: Int = 2): String {
        val root = JSONObject()
        root.put("packageName", packageName)
        if (!lastEventClass.isNullOrBlank()) root.put("eventClass", lastEventClass)
        root.put("isSensitive", isSensitive)
        if (!sensitiveReason.isNullOrBlank()) root.put("sensitiveReason", sensitiveReason)
        val arr = JSONArray()
        for (n in nodes) {
            val o = JSONObject()
            o.put("id", n.id)
            o.put("className", n.className)
            if (!n.text.isNullOrBlank()) o.put("text", n.text)
            if (!n.contentDescription.isNullOrBlank()) o.put("contentDescription", n.contentDescription)
            if (!n.viewId.isNullOrBlank()) o.put("viewId", n.viewId)
            if (n.isClickable) o.put("isClickable", true)
            if (n.isEditable) o.put("isEditable", true)
            if (n.isScrollable) o.put("isScrollable", true)
            if (n.isPassword) o.put("isPassword", true)
            o.put("bounds", "${n.bounds.left},${n.bounds.top},${n.bounds.right},${n.bounds.bottom}")
            arr.put(o)
        }
        root.put("nodes", arr)
        return if (indentSpaces > 0) root.toString(indentSpaces) else root.toString()
    }
}

object MacroUiTreeParser {
    private const val MAX_DEPTH = 48
    private const val MAX_VISITED_NODES = 1500
    private const val PASSWORD_MASK = "[скрыто]"

    fun parse(
        rootNode: AccessibilityNodeInfo?,
        fallbackPackageName: String = "",
        lastEventClass: String? = null
    ): MacroScreenSnapshot {
        val timestamp = System.currentTimeMillis()
        if (rootNode == null) {
            return MacroScreenSnapshot(
                packageName = fallbackPackageName.ifBlank { "unknown" },
                lastEventClass = lastEventClass,
                timestampMs = timestamp,
                isSensitive = true,
                sensitiveReason = "Пустое дерево экрана (FLAG_SECURE или окно недоступно)",
                totalVisitedNodes = 0,
                nodes = emptyList()
            )
        }

        val resolvedPackage = rootNode.packageName?.toString()?.takeIf { it.isNotBlank() }
            ?: fallbackPackageName.ifBlank { "unknown" }

        val collected = mutableListOf<MacroUiNodeSnapshot>()
        var visitedCount = 0
        var hasPasswordField = false
        val activePathKeys = HashSet<Int>()

        fun traverse(node: AccessibilityNodeInfo, depth: Int) {
            if (depth > MAX_DEPTH || visitedCount >= MAX_VISITED_NODES) return
            val key = node.hashCode()
            if (!activePathKeys.add(key)) return
            try {
                visitedCount++
                val isPassword = node.isPassword
                if (isPassword) hasPasswordField = true

                val rawText = node.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }
                val text = if (isPassword && rawText != null) PASSWORD_MASK else rawText
                val contentDesc = node.contentDescription?.toString()?.trim()?.takeIf { it.isNotEmpty() }
                val isClickable = node.isClickable
                val isEditable = node.isEditable
                val isScrollable = node.isScrollable

                val isMeaningful = isClickable || isEditable || isScrollable ||
                    isPassword || text != null || contentDesc != null

                if (isMeaningful) {
                    val rect = Rect()
                    node.getBoundsInScreen(rect)
                    val shortClass = node.className?.toString()
                        ?.substringAfterLast('.')
                        ?.takeIf { it.isNotBlank() } ?: "View"
                    val shortViewId = node.viewIdResourceName
                        ?.substringAfter(":id/", missingDelimiterValue = "")
                        ?.trim()
                        ?.takeIf { it.isNotEmpty() }

                    collected.add(
                        MacroUiNodeSnapshot(
                            id = collected.size,
                            className = shortClass,
                            text = text,
                            contentDescription = contentDesc,
                            viewId = shortViewId,
                            isClickable = isClickable,
                            isEditable = isEditable,
                            isScrollable = isScrollable,
                            isPassword = isPassword,
                            bounds = rect
                        )
                    )
                }

                for (i in 0 until node.childCount) {
                    if (visitedCount >= MAX_VISITED_NODES) break
                    val child = runCatching { node.getChild(i) }.getOrNull() ?: continue
                    try {
                        traverse(child, depth + 1)
                    } finally {
                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                            @Suppress("DEPRECATION")
                            runCatching { child.recycle() }
                        }
                    }
                }
            } finally {
                activePathKeys.remove(key)
            }
        }

        traverse(rootNode, 0)

        val isEmptyTree = collected.isEmpty()
        val isSensitive = hasPasswordField || isEmptyTree
        val reason = when {
            hasPasswordField -> "Обнаружено поле пароля (isPassword = true)"
            isEmptyTree -> "Пустое дерево экрана (возможно, FLAG_SECURE)"
            else -> null
        }

        return MacroScreenSnapshot(
            packageName = resolvedPackage,
            lastEventClass = lastEventClass,
            timestampMs = timestamp,
            isSensitive = isSensitive,
            sensitiveReason = reason,
            totalVisitedNodes = visitedCount,
            nodes = collected
        )
    }
}
