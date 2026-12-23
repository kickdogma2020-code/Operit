package com.ai.assistance.operit.services.floating

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.ai.assistance.operit.R
import com.ai.assistance.operit.core.tools.agent.AvaAutopilotStateHolder
import com.ai.assistance.operit.core.tools.agent.AvaMacroRecorder
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import com.ai.assistance.operit.data.repository.UIHierarchyManager
import com.ai.assistance.operit.services.AvaAccessibilityService
import com.ai.assistance.operit.services.ServiceLifecycleOwner
import kotlin.math.roundToInt

class AvaAutopilotOverlayService : Service() {

    private val lifecycleOwner = ServiceLifecycleOwner()
    private var windowManager: WindowManager? = null
    private var overlayView: ComposeView? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    override fun onCreate() {
        super.onCreate()
        lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        startForegroundCompat()
        attachOverlay()
        lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        overlayView?.let { view ->
            runCatching { windowManager?.removeView(view) }
        }
        overlayView = null
        super.onDestroy()
    }

    private fun startForegroundCompat() {
        val channelId = "ava_autopilot_hud"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel =
                NotificationChannel(
                    channelId,
                    "AVA Автопилот",
                    NotificationManager.IMPORTANCE_LOW
                )
            nm.createNotificationChannel(channel)
        }
        val notification: Notification =
            NotificationCompat.Builder(this, channelId)
                .setContentTitle("AVA Автопилот")
                .setContentText("Управление экраном активно")
                .setSmallIcon(R.drawable.ic_microphone)
                .setOngoing(true)
                .build()
        startForeground(4102, notification)
    }

    private fun attachOverlay() {
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val overlayType =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }

        val params =
            WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                overlayType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                x = 0
                y = 120
            }
        layoutParams = params

        val view =
            ComposeView(this).apply {
                setViewTreeLifecycleOwner(lifecycleOwner)
                setViewTreeViewModelStoreOwner(lifecycleOwner)
                setViewTreeSavedStateRegistryOwner(lifecycleOwner)
                setContent {
                    MaterialTheme {
                        AvaAutopilotHudPill(
                            onDrag = { dx, dy ->
                                params.x += dx.roundToInt()
                                params.y += dy.roundToInt()
                                runCatching { windowManager?.updateViewLayout(this, params) }
                            },
                            onStopClick = {
                                AvaAutopilotStateHolder.requestStop()
                                stopSelf()
                            },
                            onDismissClick = {
                                stopSelf()
                            }
                        )
                    }
                }
            }

        overlayView = view
        runCatching { windowManager?.addView(view, params) }
    }
}

@Composable
private fun AvaAutopilotHudPill(
    onDrag: (Float, Float) -> Unit,
    onStopClick: () -> Unit,
    onDismissClick: () -> Unit
) {
    val state by AvaAutopilotStateHolder.state.collectAsState()
    val infiniteTransition = rememberInfiniteTransition(label = "hudPulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.75f,
        targetValue = 1.25f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(700, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
        label = "hudPulseScale"
    )

    val hudContext = LocalContext.current
    val isStaleAccessibilityError =
        isFalseAccessibilityErrorInHud(state.statusText, hudContext) ||
            isFalseAccessibilityErrorInHud(state.lastError.orEmpty(), hudContext)
    val displayStatusText =
        if (isFalseAccessibilityErrorInHud(state.statusText, hudContext)) {
            "Готова"
        } else {
            state.statusText.ifBlank { "Готова" }
        }

    val dotColor =
        when {
            state.isRunning -> Color(0xFF00E5FF)
            state.lastError != null && !isStaleAccessibilityError -> Color(0xFFF59E0B)
            else -> Color(0xFF10B981)
        }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0xEA0F172A),
        border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.45f)),
        shadowElevation = 10.dp,
        modifier =
            Modifier
                .widthIn(min = 220.dp, max = 330.dp)
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        onDrag(dragAmount.x, dragAmount.y)
                    }
                }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier =
                    Modifier
                        .size(10.dp)
                        .scale(if (state.isRunning) pulse else 1f)
                        .clip(CircleShape)
                        .background(dotColor)
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (state.isRunning) "AVA • Автопилот" else "AVA",
                    color = Color(0xFF94A3B8),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Text(
                    text = displayStatusText,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (state.isRunning) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFEF4444),
                    modifier = Modifier.clickable(onClick = onStopClick)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Stop,
                            contentDescription = "Стоп",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Стоп",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                val hudScope = rememberCoroutineScope()
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (state.isRecordingMacro) Color(0xFFF59E0B) else Color(0xFF1E293B),
                    border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.6f)),
                    modifier = Modifier.clickable {
                        if (state.isRecordingMacro) {
                            hudScope.launch {
                                AvaMacroRecorder.stopAndSave(
                                    context = hudContext,
                                    name = "Сценарий AVA",
                                    voiceTrigger = ""
                                )
                            }
                        } else {
                            AvaMacroRecorder.startRecording(hudContext)
                        }
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.FiberManualRecord,
                            contentDescription = "Запомнить алгоритм",
                            tint = if (state.isRecordingMacro) Color.Black else Color(0xFFF59E0B),
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (state.isRecordingMacro) "Сохранить" else "Запись",
                            color = if (state.isRecordingMacro) Color.Black else Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Закрыть",
                    tint = Color(0xFF94A3B8),
                    modifier =
                        Modifier
                            .size(20.dp)
                            .clickable(onClick = onDismissClick)
                )
            }
        }
    }
}

private fun isFalseAccessibilityErrorInHud(text: String, context: Context): Boolean {
    if (text.isBlank()) return false
    val lower = text.lowercase()
    val mentionsAccessibility =
        lower.contains("специальных возможностей") ||
            lower.contains("accessibility")
    if (!mentionsAccessibility) return false
    val looksLikeError =
        lower.contains("ошиб") ||
            lower.contains("не включ") ||
            lower.contains("не подключ") ||
            lower.contains("выключ") ||
            lower.contains("отключ")
    if (!looksLikeError) return false
    if (runCatching { AvaAccessibilityService.isEnabled() }.getOrDefault(false)) return true
    if (runCatching { UIHierarchyManager.isAccessibilityServiceEnabled(context) }.getOrDefault(false)) return true
    return runCatching {
        val enabled = Settings.Secure.getInt(
            context.contentResolver,
            Settings.Secure.ACCESSIBILITY_ENABLED,
            0
        ) == 1
        if (!enabled) return@runCatching false
        val services = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ).orEmpty()
        services.contains(context.packageName, ignoreCase = true)
    }.getOrDefault(false)
}
