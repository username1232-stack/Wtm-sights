package com.example.overlay

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.MainActivity
import com.example.R
import com.example.data.SightRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Native foreground Service managing two independent TYPE_APPLICATION_OVERLAY windows:
 * 1) Full-screen transparent pass-through reticle canvas (never blocks touches)
 * 2) Small movable SIGHT ON / SIGHT OFF toggle button positioned independently from game controls
 */
class SightOverlayService : Service() {

    companion object {
        const val ACTION_START = "com.example.overlay.ACTION_START"
        const val ACTION_STOP = "com.example.overlay.ACTION_STOP"
        const val ACTION_TOGGLE = "com.example.overlay.ACTION_TOGGLE"
        const val ACTION_SET_VISIBLE = "com.example.overlay.ACTION_SET_VISIBLE"
        const val ACTION_RESET_BUTTON_POS = "com.example.overlay.ACTION_RESET_BUTTON_POS"
        const val EXTRA_VISIBLE = "extra_visible"

        private const val CHANNEL_ID = "wtm_sight_overlay_channel"
        private const val NOTIFICATION_ID = 4107
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager
    private lateinit var repository: SightRepository

    private var reticleView: ReticleOverlayView? = null
    private var toggleContainer: LinearLayout? = null
    private var toggleDotView: View? = null
    private var toggleLabelView: TextView? = null
    private var toggleParams: WindowManager.LayoutParams? = null
    private var isWindowsAttached = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WindowManager::class.java)
        repository = SightRepository.getInstance(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopOverlayAndSelf()
                return START_NOT_STICKY
            }
            ACTION_TOGGLE -> {
                val next = !SightOverlayController.isSightVisible.value
                applySightVisibility(next)
                return START_STICKY
            }
            ACTION_SET_VISIBLE -> {
                val visible = intent.getBooleanExtra(EXTRA_VISIBLE, true)
                applySightVisibility(visible)
                return START_STICKY
            }
            ACTION_RESET_BUTTON_POS -> {
                resetFloatingButtonPosition()
                return START_STICKY
            }
        }

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        startForegroundSafely()

        if (!isWindowsAttached) {
            serviceScope.launch {
                val snapshot = repository.preferences.getSnapshot()
                val lastPreset = repository.getLastUsedPreset()
                SightOverlayController.pushPreset(lastPreset)
                SightOverlayController.pushButtonScale(snapshot.buttonScale)
                SightOverlayController.setSightVisible(snapshot.sightVisibleOnStart)

                attachOverlayWindows(
                    buttonX = snapshot.buttonOffsetX,
                    buttonY = snapshot.buttonOffsetY,
                    buttonScale = snapshot.buttonScale
                )
                SightOverlayController.setServiceRunning(true)
                observeLiveState()
            }
        } else {
            updateNotification()
        }

        return START_STICKY
    }

    private fun startForegroundSafely() {
        val notification = buildNotification()
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
    }

    private fun observeLiveState() {
        serviceScope.launch {
            SightOverlayController.activePreset.collectLatest { preset ->
                reticleView?.updatePreset(preset)
                updateNotification()
            }
        }
        serviceScope.launch {
            SightOverlayController.isSightVisible.collectLatest { visible ->
                reticleView?.setSightVisible(visible)
                styleToggleButton(visible, SightOverlayController.buttonScale.value)
                updateNotification()
            }
        }
        serviceScope.launch {
            SightOverlayController.buttonScale.collectLatest { scale ->
                styleToggleButton(SightOverlayController.isSightVisible.value, scale)
                clampButtonInsideScreen()
            }
        }
    }

    private fun attachOverlayWindows(buttonX: Int, buttonY: Int, buttonScale: Float) {
        if (isWindowsAttached || !Settings.canDrawOverlays(this)) return

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        // 1) Transparent, full-screen, strictly non-touchable reticle window
        val rView = ReticleOverlayView(this).apply {
            updatePreset(SightOverlayController.activePreset.value)
            setSightVisible(SightOverlayController.isSightVisible.value)
        }
        val reticleParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        // 2) Separate movable floating toggle pill (SIGHT ON / SIGHT OFF)
        val bView = createFloatingToggleView()
        val bParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = buttonX
            y = buttonY
        }

        reticleView = rView
        toggleContainer = bView
        toggleParams = bParams
        styleToggleButton(SightOverlayController.isSightVisible.value, buttonScale)
        attachDragAndClickHandler(bView, bParams)

        runCatching {
            windowManager.addView(rView, reticleParams)
            windowManager.addView(bView, bParams)
            isWindowsAttached = true
            clampButtonInsideScreen()
        }.onFailure {
            detachOverlayWindows()
            stopSelf()
        }
    }

    private fun createFloatingToggleView(): LinearLayout {
        val density = resources.displayMetrics.density
        val padH = (14 * density).toInt()
        val padV = (10 * density).toInt()

        val dotSize = (9 * density).toInt()
        val dot = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(dotSize, dotSize).apply {
                marginEnd = (8 * density).toInt()
            }
        }

        val label = TextView(this).apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            letterSpacing = 0.08f
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(Color.WHITE)
        }

        toggleDotView = dot
        toggleLabelView = label

        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(padH, padV, padH, padV)
            elevation = 10 * density
            addView(dot)
            addView(label)
        }
    }

    private fun styleToggleButton(isOn: Boolean, scale: Float) {
        val container = toggleContainer ?: return
        val dot = toggleDotView ?: return
        val label = toggleLabelView ?: return
        val density = resources.displayMetrics.density

        val padH = (14 * density * scale).toInt()
        val padV = (10 * density * scale).toInt()
        container.setPadding(padH, padV, padH, padV)

        val dotSize = (9 * density * scale).toInt()
        dot.layoutParams = LinearLayout.LayoutParams(dotSize, dotSize).apply {
            marginEnd = (8 * density * scale).toInt()
        }

        val bg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 999f
            if (isOn) {
                setColor(0xE6142318.toInt())
                setStroke((1.8f * density).toInt(), 0xFF52E07A.toInt())
            } else {
                setColor(0xE61D201E.toInt())
                setStroke((1.6f * density).toInt(), 0xFF707F75.toInt())
            }
        }
        container.background = bg

        val dotBg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(if (isOn) 0xFF52E07A.toInt() else 0xFFFF5A4E.toInt())
        }
        dot.background = dotBg

        label.text = if (isOn) getString(R.string.sight_on) else getString(R.string.sight_off)
        label.setTextColor(if (isOn) 0xFFAEF6C0.toInt() else 0xFFD4DDD6.toInt())
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f * scale)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachDragAndClickHandler(view: View, params: WindowManager.LayoutParams) {
        val touchSlop = ViewConfiguration.get(this).scaledTouchSlop
        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        var isDragging = false

        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    isDragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (!isDragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                        isDragging = true
                    }
                    if (isDragging) {
                        val metrics = resources.displayMetrics
                        val maxW = (metrics.widthPixels - view.width).coerceAtLeast(0)
                        val maxH = (metrics.heightPixels - view.height).coerceAtLeast(0)
                        params.x = (initialX + dx).coerceIn(0, maxW)
                        params.y = (initialY + dy).coerceIn(0, maxH)
                        runCatching { windowManager.updateViewLayout(view, params) }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (isDragging) {
                        serviceScope.launch {
                            repository.preferences.setButtonPosition(params.x, params.y)
                        }
                    } else {
                        val next = !SightOverlayController.isSightVisible.value
                        applySightVisibility(next)
                    }
                    true
                }
                else -> false
            }
        }
    }

    private fun applySightVisibility(visible: Boolean) {
        SightOverlayController.setSightVisible(visible)
        reticleView?.setSightVisible(visible)
        styleToggleButton(visible, SightOverlayController.buttonScale.value)
        updateNotification()
        serviceScope.launch {
            repository.preferences.setSightVisible(visible)
        }
    }

    private fun resetFloatingButtonPosition() {
        val params = toggleParams ?: return
        val view = toggleContainer ?: return
        val density = resources.displayMetrics.density
        params.x = (24 * density).toInt()
        params.y = (160 * density).toInt()
        clampButtonInsideScreen()
        runCatching { windowManager.updateViewLayout(view, params) }
        serviceScope.launch {
            repository.preferences.setButtonPosition(params.x, params.y)
        }
    }

    private fun clampButtonInsideScreen() {
        val view = toggleContainer ?: return
        val params = toggleParams ?: return
        val metrics = resources.displayMetrics
        val approxW = if (view.width > 0) view.width else (128 * metrics.density).toInt()
        val approxH = if (view.height > 0) view.height else (44 * metrics.density).toInt()
        params.x = params.x.coerceIn(0, (metrics.widthPixels - approxW).coerceAtLeast(0))
        params.y = params.y.coerceIn(0, (metrics.heightPixels - approxH).coerceAtLeast(0))
        runCatching { windowManager.updateViewLayout(view, params) }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        reticleView?.invalidate()
        toggleContainer?.post { clampButtonInsideScreen() }
    }

    private fun detachOverlayWindows() {
        if (isWindowsAttached) {
            reticleView?.let { runCatching { windowManager.removeView(it) } }
            toggleContainer?.let { runCatching { windowManager.removeView(it) } }
        }
        reticleView = null
        toggleContainer = null
        toggleParams = null
        toggleDotView = null
        toggleLabelView = null
        isWindowsAttached = false
        SightOverlayController.setServiceRunning(false)
    }

    private fun stopOverlayAndSelf() {
        detachOverlayWindows()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_desc)
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val isOn = SightOverlayController.isSightVisible.value
        val presetName = SightOverlayController.activePreset.value.name

        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val toggleIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, SightOverlayService::class.java).apply { action = ACTION_TOGGLE },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, SightOverlayService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val contentText = if (isOn) {
            getString(R.string.notification_text_on, presetName)
        } else {
            getString(R.string.notification_text_off, presetName)
        }
        val toggleLabel = if (isOn) {
            getString(R.string.notification_action_toggle_off)
        } else {
            getString(R.string.notification_action_toggle_on)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(contentText)
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, toggleLabel, toggleIntent)
            .addAction(0, getString(R.string.notification_action_stop), stopIntent)
            .build()
    }

    private fun updateNotification() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIFICATION_ID, buildNotification())
    }

    override fun onDestroy() {
        detachOverlayWindows()
        serviceScope.cancel()
        super.onDestroy()
    }
}
