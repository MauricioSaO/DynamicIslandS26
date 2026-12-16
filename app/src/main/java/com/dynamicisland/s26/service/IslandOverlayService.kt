package com.dynamicisland.s26.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.view.WindowInsets
import android.view.WindowManager
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.dynamicisland.s26.MainActivity
import com.dynamicisland.s26.blend.OneUiBlend
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.dynamicisland.s26.model.CutoutGeometry
import android.service.notification.NotificationListenerService
import android.content.ComponentName
import com.dynamicisland.s26.monitor.CalendarMonitor
import com.dynamicisland.s26.monitor.ScreenStateMonitor
import com.dynamicisland.s26.monitor.ScreenshotMonitor
import com.dynamicisland.s26.monitor.TimerManager
import com.dynamicisland.s26.monitor.SystemEventsMonitor
import com.dynamicisland.s26.monitor.SystemStatsMonitor
import com.dynamicisland.s26.state.IslandStateManager
import com.dynamicisland.s26.storage.CalibrationStore
import com.dynamicisland.s26.ui.DynamicIslandOverlay

class IslandOverlayService :
    LifecycleService(),
    SavedStateRegistryOwner,
    ViewModelStoreOwner {

    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    private val internalViewModelStore = ViewModelStore()
    override val viewModelStore: ViewModelStore
        get() = internalViewModelStore

    private lateinit var windowManager: WindowManager
    private lateinit var calendarMonitor: CalendarMonitor
    private lateinit var systemMonitor: SystemEventsMonitor
    private lateinit var screenshotMonitor: ScreenshotMonitor
    private lateinit var statsMonitor: SystemStatsMonitor
    private lateinit var screenStateMonitor: ScreenStateMonitor
    private lateinit var oneUiBlend: OneUiBlend
    private var overlayView: View? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var attachedWindowManager: WindowManager? = null

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        startAsForeground()

        IslandStateManager.updateCalibration(CalibrationStore.load(this))
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        calendarMonitor = CalendarMonitor(this).apply { start() }
        systemMonitor = SystemEventsMonitor(this, calendarMonitor).apply { start() }
        screenshotMonitor = ScreenshotMonitor(this).apply { start() }
        statsMonitor = SystemStatsMonitor(this) { systemMonitor.lastBatteryTempC }.apply { start() }
        screenStateMonitor = ScreenStateMonitor(this).apply { start() }
        oneUiBlend = OneUiBlend(this).apply { recoverIfNeeded() }
        lifecycleScope.launch {
            IslandStateManager.uiState.collect { oneUiBlend.onStateChanged(it) }
        }
        TimerManager.init(this)

        runCatching {
            NotificationListenerService.requestRebind(
                ComponentName(this, IslandNotificationListener::class.java)
            )
        }

        updateCutoutGeometry()
        attachOverlayView()
        // Quando o modo acessibilidade liga ou desliga, move a ilha para a janela certa.
        lifecycleScope.launch {
            IslandAccessibilityService.instance.collect { a11y -> moveOverlayTo(a11y) }
        }
        IslandStateManager.setServiceRunning(true)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val isLandscape = newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE
        IslandStateManager.setFullscreen(isLandscape)
        updateCutoutGeometry()
    }

    override fun onDestroy() {
        super.onDestroy()
        IslandStateManager.setServiceRunning(false)
        systemMonitor.stop()
        calendarMonitor.stop()
        screenshotMonitor.stop()
        statsMonitor.stop()
        screenStateMonitor.stop()
        oneUiBlend.restoreAll()
        overlayView?.let { view -> runCatching { (attachedWindowManager ?: windowManager).removeView(view) } }
        overlayView = null
        attachedWindowManager = null
        IslandStateManager.setAboveStatusBar(false)
        internalViewModelStore.clear()
    }

    private fun attachOverlayView() {
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = 0
            layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        layoutParams = params

        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@IslandOverlayService)
            setViewTreeViewModelStoreOwner(this@IslandOverlayService)
            setViewTreeSavedStateRegistryOwner(this@IslandOverlayService)
            setContent {
                val uiState by IslandStateManager.uiState.collectAsState()
                DynamicIslandOverlay(
                    state = uiState,
                    onRequestKeyboardFocus = { needsFocus ->
                        setOverlayFocusable(needsFocus)
                    }
                )
            }
        }

        // Toque fora da ilha (ACTION_OUTSIDE) recolhe um card aberto, como na Dynamic Island.
        val root = object : FrameLayout(this) {
            override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
                if (IslandStateManager.uiState.value.calibration.touchDebug &&
                    ev.actionMasked != MotionEvent.ACTION_MOVE
                ) {
                    IslandStateManager.recordTouch(
                        action = MotionEvent.actionToString(ev.actionMasked),
                        x = ev.rawX.toInt(),
                        y = ev.rawY.toInt(),
                        windowWidth = width,
                        windowHeight = height,
                        outside = ev.actionMasked == MotionEvent.ACTION_OUTSIDE
                    )
                }
                if (ev.actionMasked == MotionEvent.ACTION_OUTSIDE) {
                    IslandStateManager.collapseFromOutsideTouch()
                    return false
                }
                return super.dispatchTouchEvent(ev)
            }
        }
        // O Compose procura os owners a partir da view raiz da janela, então eles precisam
        // estar também no FrameLayout que vai para o WindowManager.
        root.setViewTreeLifecycleOwner(this@IslandOverlayService)
        root.setViewTreeViewModelStoreOwner(this@IslandOverlayService)
        root.setViewTreeSavedStateRegistryOwner(this@IslandOverlayService)
        root.addView(composeView)

        overlayView = root
        moveOverlayTo(IslandAccessibilityService.instance.value)
    }

    /**
     * Anexa a ilha ao WindowManager do serviço de acessibilidade (janela acima da barra de status,
     * toque direto na pílula) quando ele está ativo; senão, a uma janela de overlay comum.
     */
    private fun moveOverlayTo(a11y: IslandAccessibilityService?) {
        val view = overlayView ?: return
        val params = layoutParams ?: return
        val targetWm = if (a11y != null) {
            a11y.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        } else {
            windowManager
        }
        val targetType = if (a11y != null) {
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        }
        if (attachedWindowManager === targetWm && params.type == targetType) return

        attachedWindowManager?.let { old -> runCatching { old.removeViewImmediate(view) } }
        attachedWindowManager = null
        params.type = targetType
        val added = runCatching { targetWm.addView(view, params) }.isSuccess
        if (added) {
            attachedWindowManager = targetWm
            IslandStateManager.setAboveStatusBar(a11y != null)
        } else if (a11y != null) {
            // Se a janela de acessibilidade falhar, volta para o overlay comum.
            params.type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            if (runCatching { windowManager.addView(view, params) }.isSuccess) {
                attachedWindowManager = windowManager
            }
            IslandStateManager.setAboveStatusBar(false)
        }
    }

    private fun setOverlayFocusable(focusable: Boolean) {
        val view = overlayView ?: return
        val params = layoutParams ?: return
        val hasNotFocusable = (params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE) != 0
        if (focusable && hasNotFocusable) {
            params.flags = params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
            (attachedWindowManager ?: windowManager).updateViewLayout(view, params)
        } else if (!focusable && !hasNotFocusable) {
            params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            (attachedWindowManager ?: windowManager).updateViewLayout(view, params)
        }
    }

    private fun updateCutoutGeometry() {
        val metrics = windowManager.currentWindowMetrics
        val cutout = metrics.windowInsets
            .getInsetsIgnoringVisibility(WindowInsets.Type.displayCutout())
        val displayCutout = metrics.windowInsets.displayCutout
        val rect = displayCutout?.boundingRects?.firstOrNull() ?: displayCutout?.boundingRectTop

        val topY = rect?.top?.takeIf { it > 4 } ?: 20
        val heightPx = rect?.height()?.takeIf { it > 0 } ?: cutout.top.coerceAtLeast(68)
        val widthPx = rect?.width()?.takeIf { it > 0 } ?: 72
        val centerX = rect?.centerX() ?: (metrics.bounds.width() / 2)
        val statusBarPx = metrics.windowInsets
            .getInsetsIgnoringVisibility(WindowInsets.Type.statusBars()).top

        IslandStateManager.updateCutout(
            CutoutGeometry(
                centerX = centerX,
                topY = topY,
                widthPx = widthPx,
                heightPx = heightPx,
                statusBarPx = statusBarPx
            )
        )
    }

    private fun startAsForeground() {
        val channelId = "dynamic_island_channel"
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Dynamic Island Ativa",
                NotificationManager.IMPORTANCE_MIN
            ).apply {
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }

        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Dynamic Island S26")
            .setContentText("Ilha ativa ao redor da câmera")
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openAppIntent)
            .build()

        startForeground(1001, notification)
    }

    companion object {
        const val ACTION_STOP = "com.dynamicisland.s26.ACTION_STOP"
    }
}
