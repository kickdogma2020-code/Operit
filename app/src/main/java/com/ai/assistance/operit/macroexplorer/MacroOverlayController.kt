package com.ai.assistance.operit.macroexplorer

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.roundToInt

class MacroOverlayController(context: Context) {
    private val appContext = context.applicationContext
    private val wm = appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile private var rootView: View? = null
    @Volatile private var statusView: TextView? = null
    @Volatile private var onStopCallback: (() -> Unit)? = null

    fun canDrawOverlays(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
            runCatching { Settings.canDrawOverlays(appContext) }.getOrDefault(false)

    fun show(initialText: String, onStopClick: () -> Unit): Boolean {
        if (!canDrawOverlays()) return false
        onStopCallback = onStopClick
        mainHandler.post {
            if (!canDrawOverlays()) return@post
            val existing = statusView
            if (rootView != null && existing != null) {
                existing.text = initialText
                return@post
            }
            attach(initialText)
        }
        return true
    }

    fun updateText(text: String) {
        mainHandler.post { statusView?.text = text }
    }

    fun hide() {
        onStopCallback = null
        mainHandler.post {
            val view = rootView ?: return@post
            runCatching { wm.removeView(view) }
            rootView = null
            statusView = null
        }
    }

    private fun attach(initialText: String) {
        val density = appContext.resources.displayMetrics.density
        val dp = { v: Int -> (v * density).roundToInt() }

        val container = LinearLayout(appContext).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            elevation = dp(8).toFloat()
            setPadding(dp(14), dp(8), dp(8), dp(8))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(24).toFloat()
                setColor(Color.parseColor("#E60B1222"))
                setStroke(dp(1), Color.parseColor("#804EE2EC"))
            }
        }

        val dot = View(appContext).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#4EE2EC"))
            }
        }
        container.addView(dot, LinearLayout.LayoutParams(dp(8), dp(8)).apply { marginEnd = dp(10) })

        val label = TextView(appContext).apply {
            text = initialText
            setTextColor(Color.parseColor("#F5F7FA"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            maxWidth = (appContext.resources.displayMetrics.widthPixels * 0.56f).roundToInt()
        }
        container.addView(
            label,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = dp(12) }
        )

        val stopBtn = TextView(appContext).apply {
            text = "Стоп"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            gravity = Gravity.CENTER
            minHeight = dp(32)
            minWidth = dp(58)
            setPadding(dp(12), dp(6), dp(12), dp(6))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(16).toFloat()
                setColor(Color.parseColor("#EF4444"))
            }
            isClickable = true
            isFocusable = false
            setOnClickListener { onStopCallback?.invoke() }
        }
        container.addView(stopBtn)

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            val resId = appContext.resources.getIdentifier("status_bar_height", "dimen", "android")
            y = (if (resId > 0) appContext.resources.getDimensionPixelSize(resId) else dp(24)) + dp(10)
        }

        if (runCatching { wm.addView(container, params) }.isSuccess) {
            rootView = container
            statusView = label
        }
    }
}
