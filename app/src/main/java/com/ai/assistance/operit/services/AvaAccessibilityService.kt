package com.ai.assistance.operit.services

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent

/**
 * Встроенный сервис специальных возможностей AVA.
 * Позволяет приложению напрямую отображаться в системном разделе
 * «Специальные возможности → Скачанные приложения» без внешнего helper-APK.
 */
class AvaAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // События обрабатываются по запросу движком автопилота/макросов.
    }

    override fun onInterrupt() {
        // Прерывание озвучки/жестов системой.
    }

    override fun onDestroy() {
        if (instance === this) {
            instance = null
        }
        super.onDestroy()
    }

    fun performTap(x: Float, y: Float, durationMs: Long = 80L): Boolean {
        val path = Path().apply { moveTo(x, y) }
        val gesture =
            GestureDescription.Builder()
                .addStroke(GestureDescription.StrokeDescription(path, 0L, durationMs))
                .build()
        return dispatchGesture(gesture, null, null)
    }

    fun performSwipe(
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        durationMs: Long = 350L
    ): Boolean {
        val path = Path().apply {
            moveTo(startX, startY)
            lineTo(endX, endY)
        }
        val gesture =
            GestureDescription.Builder()
                .addStroke(GestureDescription.StrokeDescription(path, 0L, durationMs))
                .build()
        return dispatchGesture(gesture, null, null)
    }

    companion object {
        @Volatile
        var instance: AvaAccessibilityService? = null
            private set

        fun isEnabled(): Boolean = instance != null
    }
}
