package com.mhmdwaelanwr.keyviora

import android.Manifest
import android.animation.ValueAnimator
import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.content.ComponentName
import android.content.res.Configuration
import android.content.pm.PackageManager
import android.graphics.Color
import android.content.res.ColorStateList
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.KeyEvent
import android.provider.Settings
import android.view.GestureDetector
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.SeekBar
import android.widget.ScrollView
import android.widget.Toast
import kotlin.math.roundToInt

class TouchAccessibilityService : AccessibilityService() {
    companion object {
        @Volatile var instance: TouchAccessibilityService? = null
            private set
    }

    private val handler = Handler(Looper.getMainLooper())
    private val screenshot = ScreenshotSession()
    private lateinit var windowManager: WindowManager
    private var bubbleView: View? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var menuView: View? = null
    private var menuVolume: SeekBar? = null
    private var menuVolumeLabel: TextView? = null
    private var pendingCapture: Runnable? = null
    private val idleDim = Runnable {
        if (prefs().getBoolean(TouchPrefs.AUTO_DIM, false) && isBubbleVisible() && menuView == null) {
            bubbleView?.alpha = minOf(configuredAlpha(), 0.35f)
        }
    }

    private fun configuredAlpha() = prefs().getInt(TouchPrefs.OPACITY, 85).coerceIn(35, 100) / 100f

    private fun wakeBubble(schedule: Boolean = true) {
        handler.removeCallbacks(idleDim)
        bubbleView?.alpha = configuredAlpha()
        if (schedule && prefs().getBoolean(TouchPrefs.AUTO_DIM, false) && menuView == null && !screenshot.active) {
            handler.postDelayed(idleDim, 6000L)
        }
    }
    private var flashlightOn = false
    private var torchCameraId: String? = null
    private var torchCallbackRegistered = false
    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchCameraId) flashlightOn = enabled
        }

        override fun onTorchModeUnavailable(cameraId: String) {
            if (cameraId == torchCameraId) flashlightOn = false
        }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density + 0.5f).toInt()
    private fun prefs() = TouchPrefs.prefs(this)

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        createBubble()
        setBubbleVisible(prefs().getBoolean(TouchPrefs.BUBBLE_VISIBLE, true))
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() { if (pendingCapture != null) cancelCountdown() }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // The usable display dimensions can change after rotation and multi-window changes.
        bubbleParams?.let { params ->
            clampBubblePosition(params)
            bubbleView?.let { view ->
                try { windowManager.updateViewLayout(view, params) } catch (_: Exception) { }
            }
            persistBubblePosition(params)
        }
        if (pendingCapture != null) cancelCountdown()
        closeMenu()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        cleanup()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        cleanup()
        super.onDestroy()
    }

    private fun cleanup() {
        handler.removeCallbacksAndMessages(null)
        screenshot.finish()
        pendingCapture = null
        if (torchCallbackRegistered) {
            try {
                (getSystemService(CAMERA_SERVICE) as CameraManager).unregisterTorchCallback(torchCallback)
            } catch (_: Exception) { }
            torchCallbackRegistered = false
        }
        closeMenu()
        handler.removeCallbacksAndMessages(null)
        bubbleView?.let { view ->
            try { windowManager.removeView(view) } catch (_: Exception) { }
        }
        bubbleView = null
        bubbleParams = null
        if (instance === this) instance = null
    }

    private fun background(color: Int, radiusDp: Int = 18, borderColor: Int? = null): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radiusDp).toFloat()
            if (borderColor != null) setStroke(dp(2), borderColor)
        }

    private fun clampBubblePosition(params: WindowManager.LayoutParams) {
        val metrics = resources.displayMetrics
        params.x = BubbleBounds.clamp(params.x, metrics.widthPixels, params.width)
        params.y = BubbleBounds.clampWithinInsets(
            params.y, metrics.heightPixels, params.height, dp(28), dp(44)
        )
    }

    private fun persistBubblePosition(params: WindowManager.LayoutParams) {
        prefs().edit().putInt(TouchPrefs.X, params.x).putInt(TouchPrefs.Y, params.y).apply()
    }

    @android.annotation.SuppressLint("RtlHardcoded")
    private fun createBubble() {
        if (bubbleView != null) return
        val diameter = dp(prefs().getInt(TouchPrefs.SIZE, 60).coerceIn(48, 88))
        val button = FrameLayout(this).apply {
            background = TouchStyle.oval(this@TouchAccessibilityService, 0xFF1B3355.toInt(), 0xFF345783.toInt())
            elevation = dp(8).toFloat()
            contentDescription = "KEYVIORA floating button. Double tap to activate the configured single-tap action."
            isClickable = true
            isFocusable = true
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
            // TalkBack invokes accessibility ACTION_CLICK rather than the raw touch gestures.
            setOnClickListener { runConfigured(TouchPrefs.SINGLE, "MENU") }
        }
        val center = FrameLayout(this).apply {
            background = TouchStyle.oval(this@TouchAccessibilityService, 0xFF2F5591.toInt())
        }
        val dot = View(this).apply {
            background = TouchStyle.oval(this@TouchAccessibilityService,
                prefs().getInt(TouchPrefs.ACCENT, TouchStyle.BLUE))
        }
        center.addView(dot, FrameLayout.LayoutParams(diameter * 2 / 5, diameter * 2 / 5, Gravity.CENTER))
        button.addView(center, FrameLayout.LayoutParams(
            diameter * 4 / 5, diameter * 4 / 5, Gravity.CENTER
        ))

        val metrics = resources.displayMetrics
        val defaultX = (metrics.widthPixels - diameter - dp(12)).coerceAtLeast(0)
        val defaultY = (metrics.heightPixels / 4).coerceAtLeast(dp(80))
        val layout = WindowManager.LayoutParams(
            diameter, diameter,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.LEFT
            setTitle("KEYVIORA bubble")
            x = BubbleBounds.clamp(prefs().getInt(TouchPrefs.X, defaultX), metrics.widthPixels, diameter)
            y = BubbleBounds.clampWithinInsets(
                prefs().getInt(TouchPrefs.Y, defaultY),
                metrics.heightPixels, diameter, dp(28), dp(44)
            )
        }
        bubbleParams = layout
        bubbleView = button
        var touchStartRawX = 0f
        var touchStartRawY = 0f
        var bubbleStartX = layout.x
        var bubbleStartY = layout.y
        var wasDragged = false
        val gestureListener = object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent): Boolean = true
            override fun onSingleTapUp(e: MotionEvent): Boolean {
                if (ControlPresets.instantSingle(prefs().getString(TouchPrefs.DOUBLE, "SCREENSHOT"))) {
                    runConfigured(TouchPrefs.SINGLE, "MENU")
                    return true
                }
                return false
            }
            override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                runConfigured(TouchPrefs.SINGLE, "MENU")
                return true
            }
            override fun onDoubleTap(e: MotionEvent): Boolean {
                runConfigured(TouchPrefs.DOUBLE, "SCREENSHOT")
                return true
            }
            override fun onLongPress(e: MotionEvent) {
                runConfigured(TouchPrefs.LONG, "LOCK")
            }
            override fun onScroll(e1: MotionEvent?, e2: MotionEvent, distanceX: Float, distanceY: Float): Boolean {
                wasDragged = true
                val p = bubbleParams ?: return false
                // Absolute displacement avoids losing sub-pixel drags to per-frame rounding.
                p.x = (bubbleStartX + e2.rawX - touchStartRawX).roundToInt()
                p.y = (bubbleStartY + e2.rawY - touchStartRawY).roundToInt()
                clampBubblePosition(p)
                try { windowManager.updateViewLayout(button, p) } catch (_: Exception) { }
                return true
            }
        }
        val detector = GestureDetector(this, gestureListener)
        button.setOnTouchListener { _, event ->
            if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                wakeBubble(schedule = false)
                if (ValueAnimator.areAnimatorsEnabled()) {
                    button.animate().cancel()
                    button.animate().scaleX(0.94f).scaleY(0.94f).setDuration(85L).start()
                }
                detector.setOnDoubleTapListener(if (ControlPresets.instantSingle(prefs().getString(TouchPrefs.DOUBLE, "SCREENSHOT"))) null else gestureListener)
                bubbleStartX = bubbleParams?.x ?: 0
                bubbleStartY = bubbleParams?.y ?: 0
                touchStartRawX = event.rawX
                touchStartRawY = event.rawY
                wasDragged = false
            }
            detector.onTouchEvent(event)
            if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) {
                bubbleParams?.let { params ->
                    if (wasDragged && prefs().getBoolean(TouchPrefs.SNAP_TO_EDGE, true)) {
                        params.x = BubbleBounds.snapToEdge(
                            params.x, resources.displayMetrics.widthPixels, params.width, dp(10)
                        )
                        try { windowManager.updateViewLayout(button, params) } catch (_: Exception) { }
                    }
                    persistBubblePosition(params)
                }
                wasDragged = false
                button.animate().cancel()
                if (ValueAnimator.areAnimatorsEnabled()) button.animate().scaleX(1f).scaleY(1f).setDuration(100L).start()
                else { button.scaleX = 1f; button.scaleY = 1f }
                wakeBubble()
            }
            true
        }
        try {
            button.visibility = if (screenshot.shouldShowBubble(prefs().getBoolean(TouchPrefs.BUBBLE_VISIBLE, true))) View.VISIBLE else View.GONE
            windowManager.addView(button, layout)
            refreshAppearance()
        } catch (ex: Exception) {
            bubbleView = null
            bubbleParams = null
            toast("تعذر عرض الزر: ${ex.message}")
        }
    }

    fun refreshAppearance() {
        val view = bubbleView ?: return
        val params = bubbleParams ?: return
        val size = dp(prefs().getInt(TouchPrefs.SIZE, 60).coerceIn(48, 88))
        params.width = size
        params.height = size
        clampBubblePosition(params)
        persistBubblePosition(params)
        val center = (view as? FrameLayout)?.getChildAt(0)
        center?.layoutParams = FrameLayout.LayoutParams(size * 4 / 5, size * 4 / 5, Gravity.CENTER)
        (center as? FrameLayout)?.getChildAt(0)?.let { dot ->
            dot.layoutParams = FrameLayout.LayoutParams(size * 2 / 5, size * 2 / 5, Gravity.CENTER)
            dot.background = TouchStyle.oval(this, prefs().getInt(TouchPrefs.ACCENT, TouchStyle.BLUE))
        }
        wakeBubble()
        try { windowManager.updateViewLayout(view, params) } catch (_: Exception) { }
    }

    /** Recovery action from Settings when the bubble was dragged to an inconvenient edge. */
    fun resetBubblePosition() {
        if (bubbleParams == null) createBubble()
        val params = bubbleParams ?: return
        val metrics = resources.displayMetrics
        params.x = metrics.widthPixels - params.width - dp(12)
        params.y = metrics.heightPixels / 4
        clampBubblePosition(params)
        persistBubblePosition(params)
        bubbleView?.let { view ->
            try { windowManager.updateViewLayout(view, params) } catch (_: Exception) { }
        }
        setBubbleVisible(true)
    }

    /** Actual overlay state, not merely the last value saved in preferences. */
    fun isBubbleVisible(): Boolean = bubbleView?.isAttachedToWindow == true && bubbleView?.visibility == View.VISIBLE

    fun isTakingScreenshot(): Boolean = screenshot.active

    fun isBubbleEnabled(): Boolean = prefs().getBoolean(TouchPrefs.BUBBLE_VISIBLE, true)

    private fun applyBubbleVisibility() {
        bubbleView?.visibility = if (screenshot.shouldShowBubble(prefs().getBoolean(TouchPrefs.BUBBLE_VISIBLE, true))) View.VISIBLE else View.GONE
    }

    fun setBubbleVisible(visible: Boolean) {
        if (!visible && pendingCapture != null) cancelCountdown()
        prefs().edit().putBoolean(TouchPrefs.BUBBLE_VISIBLE, visible).apply()
        if (visible && bubbleView == null) createBubble()
        applyBubbleVisibility()
        if (!visible) closeMenu()
        if (visible) wakeBubble() else handler.removeCallbacks(idleDim)
    }

    private fun hapticFeedback(view: View?) {
        if (prefs().getBoolean(TouchPrefs.HAPTIC_ENABLED, true)) {
            view?.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        }
    }

    private fun runConfigured(key: String, defaultAction: String) {
        val saved = prefs().getString(key, defaultAction)
        val action = TouchActionCatalog.resolve(saved, defaultAction).key
        wakeBubble()
        if (action != "NONE") hapticFeedback(bubbleView)
        execute(action)
    }

    /** Allow app dashboard cards to execute the same actions as the overlay. */
    fun performNamedAction(action: String) { execute(action) }

    private fun execute(action: String) {
        // An explicitly disabled gesture must not close an already-open panel.
        if (action == "NONE" || screenshot.active) return
        // Close first so system screenshots do not capture the expanded menu.
        if (action != "MENU" && !(menuVolume != null && action in listOf("VOLUME_UP", "VOLUME_DOWN", "MUTE"))) closeMenu()
        when (action) {
            "MENU" -> if (menuView == null) showMenu() else closeMenu()
            "LOCK" -> global(GLOBAL_ACTION_LOCK_SCREEN)
            "POWER" -> showPowerConfirmation()
            "SCREENSHOT" -> captureCleanScreenshot()
            "SCREENSHOT_DELAYED" -> captureCleanScreenshot(delayed = true)
            "HOME" -> global(GLOBAL_ACTION_HOME)
            "BACK" -> global(GLOBAL_ACTION_BACK)
            "RECENTS" -> global(GLOBAL_ACTION_RECENTS)
            "NOTIFICATIONS" -> global(GLOBAL_ACTION_NOTIFICATIONS)
            "QUICK_SETTINGS" -> global(GLOBAL_ACTION_QUICK_SETTINGS)
            "VOLUME_UP" -> volume(AudioManager.ADJUST_RAISE)
            "VOLUME_DOWN" -> volume(AudioManager.ADJUST_LOWER)
            "MUTE" -> volume(AudioManager.ADJUST_TOGGLE_MUTE)
            "MEDIA_PLAY_PAUSE" -> mediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            "MEDIA_NEXT" -> mediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
            "MEDIA_PREVIOUS" -> mediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            "SPLIT_SCREEN" -> global(GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN)
            "FAVORITE_APP" -> launchFavoriteApp()
            "FLASHLIGHT" -> toggleFlashlight()
            "WIFI" -> openSystemSettings(Settings.ACTION_WIFI_SETTINGS)
            "BLUETOOTH" -> openSystemSettings(Settings.ACTION_BLUETOOTH_SETTINGS)
            "DISPLAY" -> openSystemSettings(Settings.ACTION_DISPLAY_SETTINGS)
            "SOUND" -> openSystemSettings(Settings.ACTION_SOUND_SETTINGS)
            "APP" -> openApp()
            "HIDE" -> setBubbleVisible(false)
        }
    }

    /**
     * Suppress both windows before asking Android to capture the screen.
     * GLOBAL_ACTION_TAKE_SCREENSHOT reports dispatch, not completion, so wait for
     * the compositor before dispatch and give the OEM screenshot UI time to finish.
     */
    private fun captureCleanScreenshot(delayed: Boolean = false) {
        if (!screenshot.begin()) return
        closeMenu()
        handler.removeCallbacks(idleDim)
        applyBubbleVisibility()
        if (delayed) {
            val countdown = Runnable {
                pendingCapture = null
                closeMenu()
                dispatchScreenshot()
            }
            pendingCapture = countdown
            if (showCountdown()) handler.postDelayed(countdown, 3000L)
            else cancelCountdown()
        } else dispatchScreenshot()
    }

    private fun showCountdown(): Boolean {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(8), dp(8), dp(8))
            background = background(TouchStyle.SURFACE, 20, TouchStyle.BORDER)
        }
        val copy = menuText("Screenshot in 3 seconds", 15f, TouchStyle.WHITE, true)
        card.addView(copy, LinearLayout.LayoutParams(0, -2, 1f))
        val cancel = menuText("Cancel", 14f, TouchStyle.BLUE, true).apply {
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            setOnClickListener { cancelCountdown() }
        }
        card.addView(cancel, LinearLayout.LayoutParams(dp(80), dp(48)))
        val layout = WindowManager.LayoutParams(
            minOf((resources.displayMetrics.widthPixels - dp(24)).coerceAtLeast(dp(160)), dp(380)),
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(40)
        }
        return try {
            windowManager.addView(card, layout)
            menuView = card
            for (seconds in 2 downTo 1) {
                handler.postDelayed({
                    if (menuView === card && pendingCapture != null) copy.text = "Screenshot in $seconds seconds"
                }, (3 - seconds) * 1000L)
            }
            true
        }
        catch (_: Exception) { toast("Could not show screenshot timer"); false }
    }

    private fun cancelCountdown() {
        val pending = pendingCapture ?: return
        handler.removeCallbacks(pending)
        pendingCapture = null
        closeMenu()
        screenshot.finish()
        applyBubbleVisibility()
        wakeBubble()
    }

    private fun dispatchScreenshot() {
        handler.postDelayed({
            val accepted = try {
                val power = getSystemService(POWER_SERVICE) as PowerManager
                power.isInteractive && performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)
            } catch (_: Exception) { false }
            val delay = when {
                !accepted -> 0L
                prefs().getBoolean(TouchPrefs.SLOW_SCREENSHOT, false) -> ScreenshotSession.SLOW_RESTORE_MS
                else -> ScreenshotSession.RESTORE_MS
            }
            handler.postDelayed({
                screenshot.finish()
                applyBubbleVisibility()
                wakeBubble()
                if (!accepted) toast("Screenshot is unavailable on this screen or Android version")
            }, delay)
        }, ScreenshotSession.SETTLE_MS)
    }

    /** Two-step confirmation: never casually power off a phone with a broken power key. */
    private fun showPowerConfirmation() {
        if (menuView != null) closeMenu()
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(20))
            background = background(TouchStyle.WARN_BG, 24, 0xFF725063.toInt())
        }
        val heading = menuText("POWER BUTTON WARNING", 16f, TouchStyle.AMBER, true)
        box.addView(heading)
        val warning = menuText("If your physical power button is broken, fully switching off this phone may leave you unable to turn it back on. KEYVIORA cannot start a powered-off phone.", 14f, TouchStyle.WHITE).apply {
            setPadding(0, dp(12), 0, dp(12))
        }
        box.addView(warning)
        val options = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val cancel = menuText("Cancel", 14f, TouchStyle.WHITE, true).apply {
            gravity = Gravity.CENTER
            background = background(TouchStyle.TILE, 14)
            setOnClickListener { closeMenu() }
        }
        options.addView(cancel, LinearLayout.LayoutParams(0, dp(48), 1f))
        val proceed = menuText("Open power menu", 14f, TouchStyle.WHITE, true).apply {
            gravity = Gravity.CENTER
            background = background(0xFF60444D.toInt(), 14)
            setOnClickListener { closeMenu(); global(GLOBAL_ACTION_POWER_DIALOG) }
        }
        options.addView(proceed, LinearLayout.LayoutParams(0, dp(48), 1.4f).apply { leftMargin = dp(10) })
        box.addView(options)
        val width = minOf(resources.displayMetrics.widthPixels - dp(24), dp(380))
        val layout = WindowManager.LayoutParams(
            width, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.CENTER }
        try { windowManager.addView(box, layout); menuView = box }
        catch (_: Exception) { toast("تعذر عرض تحذير الباور") }
    }

    private fun global(action: Int) {
        if (!performGlobalAction(action)) toast("الأمر غير متاح على إصدار النظام الحالي")
    }

    private fun volume(direction: Int) {
        try {
            val audio = getSystemService(AUDIO_SERVICE) as AudioManager
            audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, if (menuVolume == null) AudioManager.FLAG_SHOW_UI else 0)
            menuVolume?.progress = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
            menuVolume?.let { menuVolumeLabel?.text = if (audio.isStreamMute(AudioManager.STREAM_MUSIC)) "Muted" else "${(100f * it.progress / it.max).toInt()}%" }
        } catch (_: Exception) {
            toast("تعذر التحكم في الصوت")
        }
    }

    private fun mediaKey(keyCode: Int) {
        try {
            val audio = getSystemService(AUDIO_SERVICE) as AudioManager
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        } catch (_: Exception) { toast("Media control is unavailable") }
    }

    private fun launchFavoriteApp() {
        val component = prefs().getString(TouchPrefs.FAVORITE_APP, null)?.let(ComponentName::unflattenFromString)
        if (component == null) {
            toast("Choose a favorite app in Gestures first")
            openApp()
            return
        }
        try {
            startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) { toast("Favorite app is unavailable. Choose another in Gestures.") }
    }

    private fun toggleFlashlight() {
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            toast("اسمح بصلاحية الكاميرا، ثم اضغط على الكشاف مرة أخرى")
            openApp(requestCameraPermission = true)
            return
        }
        try {
            val manager = getSystemService(CAMERA_SERVICE) as CameraManager
            // Prefer a rear camera with a torch, not a front/auxiliary camera.
            val available = manager.cameraIdList.filter {
                manager.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            val cameraId = torchCameraId?.takeIf { it in available }
                ?: available.firstOrNull {
                    manager.getCameraCharacteristics(it).get(CameraCharacteristics.LENS_FACING) ==
                        CameraCharacteristics.LENS_FACING_BACK
                } ?: available.firstOrNull()
            if (cameraId == null) {
                toast("لم يتم العثور على كشاف متاح")
                return
            }
            torchCameraId = cameraId
            if (!torchCallbackRegistered) {
                manager.registerTorchCallback(torchCallback, handler)
                torchCallbackRegistered = true
            }
            manager.setTorchMode(cameraId, !flashlightOn)
            flashlightOn = !flashlightOn // Callback keeps state synced with external toggles.
        } catch (_: Exception) {
            toast("الكشاف مشغول أو غير متاح")
        }
    }

    private fun openSystemSettings(action: String) {
        try { startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        catch (_: Exception) { toast("تعذر فتح الإعدادات") }
    }

    private fun openApp(requestCameraPermission: Boolean = false) {
        try {
            val intent = Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(MainActivity.EXTRA_REQUEST_CAMERA_PERMISSION, requestCameraPermission)
            startActivity(intent)
        } catch (_: Exception) { toast("تعذر فتح التطبيق") }
    }

    private fun menuText(content: String, size: Float = 14f, color: Int = TouchStyle.WHITE, strong: Boolean = false): TextView =
        TextView(this).apply {
            text = content
            textSize = size
            setTextColor(color)
            gravity = Gravity.CENTER_VERTICAL
            if (strong) typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
        }

    private fun showMenu() = showMenuPage(0)

    private fun showMenuPage(page: Int) {
        if (menuView != null || screenshot.active) return
        wakeBubble(schedule = false)
        val accent = prefs().getInt(TouchPrefs.ACCENT, TouchStyle.BLUE)
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(15), dp(16), dp(15))
            background = background(TouchStyle.SURFACE, 28, TouchStyle.BORDER)
            elevation = dp(16).toFloat()
        }
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val title = menuText(if (page == 0) "Quick controls" else "More tools", 20f, TouchStyle.WHITE, true)
        header.addView(title, LinearLayout.LayoutParams(0, -2, 1f))
        val dismiss = menuText("×", 29f).apply {
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            contentDescription = "Close quick controls"
            setOnClickListener { closeMenu() }
        }
        header.addView(dismiss, LinearLayout.LayoutParams(dp(48), dp(48)))
        panel.addView(header)

        val favorites = TouchPrefs.favoriteKeys.mapIndexed { index, preference ->
            val fallback = TouchPrefs.favoriteDefaults[index]
            val action = TouchActionCatalog.resolve(prefs().getString(preference, fallback), fallback)
            Triple(action.glyph, action.shortLabel, action.key)
        }
        val quickShortcuts = TouchPrefs.quickKeys.mapIndexed { index, preference ->
            val fallback = TouchPrefs.quickDefaults[index]
            val action = TouchActionCatalog.resolve(prefs().getString(preference, fallback), fallback)
            Triple(action.glyph, action.shortLabel, action.key)
        }
        val shortcuts = if (page == 0) quickShortcuts else favorites + listOf(
            Triple("ᛒ", "Bluetooth", "BLUETOOTH"), Triple("☷", "Quick panel", "QUICK_SETTINGS"),
            Triple("◐", "Display", "DISPLAY"), Triple("♫", "Sound", "SOUND"),
            Triple("☼", "Torch", "FLASHLIGHT"), Triple("✕", "Hide", "HIDE"),
            Triple("◷", "Screenshot 3s", "SCREENSHOT_DELAYED"), Triple("★", "Favorite app", "FAVORITE_APP"),
            Triple("▥", "Split screen", "SPLIT_SCREEN")
        )
        if (page == 1) {
            panel.addView(menuText("PINNED SHORTCUTS", 11f, TouchStyle.MUTED, true))
        }
        for ((rowIndex, r) in shortcuts.chunked(3).withIndex()) {
            if (page == 1 && rowIndex == 1) {
                panel.addView(menuText("MORE ACTIONS", 11f, TouchStyle.MUTED, true))
            }
            val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            for ((_, label, action) in r) {
                val cell = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    background = TouchStyle.pressable(this@TouchAccessibilityService, TouchStyle.TILE, 18, TouchStyle.BORDER)
                    minimumHeight = dp(90)
                    setPadding(dp(4), dp(10), dp(4), dp(10))
                    isClickable = true
                    isFocusable = true
                    contentDescription = label
                    setOnClickListener {
                        hapticFeedback(it)
                        execute(action)
                    }
                }
                val glyph = ActionIcon(this, action, accent).apply {
                    background = background(TouchStyle.BG, 40)
                }
                cell.addView(glyph, LinearLayout.LayoutParams(dp(43), dp(43)))
                val caption = menuText(label, 12f, TouchStyle.WHITE, true).apply { gravity = Gravity.CENTER }
                cell.addView(caption, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
                line.addView(cell, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(3), dp(4), dp(3), dp(4)) })
            }
            panel.addView(line)
        }
        if (page == 0) {
            val audio = getSystemService(AUDIO_SERVICE) as AudioManager
            val audioCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = background(0xFF19283E.toInt(), 17)
                setPadding(dp(14), dp(9), dp(14), dp(3))
            }
            val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            head.addView(menuText("Media volume", 14f, TouchStyle.WHITE, true), LinearLayout.LayoutParams(0, dp(27), 1f))
            val valLabel = menuText("", 12f, TouchStyle.MUTED, true)
            head.addView(valLabel, LinearLayout.LayoutParams(dp(45), dp(27)))
            audioCard.addView(head)
            val seek = SeekBar(this).apply {
                max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                progress = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
                progressTintList = ColorStateList.valueOf(accent)
                thumbTintList = ColorStateList.valueOf(TouchStyle.WHITE)
                progressBackgroundTintList = ColorStateList.valueOf(0xFF354A68.toInt())
            }
            menuVolume = seek
            menuVolumeLabel = valLabel
            valLabel.text = if (audio.isStreamMute(AudioManager.STREAM_MUSIC)) "Muted" else "${(100f * seek.progress / seek.max).toInt()}%"
            seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar?, v: Int, fromUser: Boolean) {
                    if (fromUser) {
                        try { audio.setStreamVolume(AudioManager.STREAM_MUSIC, v, 0) }
                        catch (_: Exception) { }
                        valLabel.text = if (audio.isStreamMute(AudioManager.STREAM_MUSIC)) "Muted" else "${(100f * audio.getStreamVolume(AudioManager.STREAM_MUSIC) / seek.max).toInt()}%"
                    }
                }
                override fun onStartTrackingTouch(bar: SeekBar?) = Unit
                override fun onStopTrackingTouch(bar: SeekBar?) = Unit
            })
            audioCard.addView(seek, LinearLayout.LayoutParams(-1, dp(48)))
            val mute = menuText("Mute / unmute", 13f, accent, true).apply {
                gravity = Gravity.CENTER
                minimumHeight = dp(48)
                isFocusable = true
                isClickable = true
                setOnClickListener { hapticFeedback(it); volume(AudioManager.ADJUST_TOGGLE_MUTE) }
            }
            audioCard.addView(mute)
            panel.addView(audioCard, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })

            val nav = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            val navigate = listOf(Triple("↶", "Back", "BACK"),Triple("⌂", "Home", "HOME"),Triple("▤", "Recent", "RECENTS"))
            for ((_,label,action) in navigate) {
                val cell = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    background = background(TouchStyle.SURFACE, 16)
                    isClickable = true
                    isFocusable = true
                    contentDescription = label
                    setOnClickListener { hapticFeedback(it); execute(action) }
                }
                val iconText = ActionIcon(this, action, TouchStyle.MINT)
                cell.addView(iconText, LinearLayout.LayoutParams(dp(36), dp(36)))
                val textLabel = menuText(label, 11f).apply { gravity = Gravity.CENTER }
                cell.addView(textLabel, LinearLayout.LayoutParams(-1, dp(21)))
                nav.addView(cell, LinearLayout.LayoutParams(0, dp(68), 1f).apply { setMargins(dp(3), dp(3), dp(3), dp(3)) })
            }
            panel.addView(nav, LinearLayout.LayoutParams(-1, dp(75)).apply { topMargin = dp(7) })
        }
        val more = menuText(if (page == 0) "More tools   ›" else "‹   Back to quick controls", 14f, accent, true).apply {
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            contentDescription = if (page == 0) "Show more tools" else "Back to quick controls"
            setOnClickListener { closeMenu(); showMenuPage(if (page == 0) 1 else 0) }
        }
        panel.addView(more, LinearLayout.LayoutParams(-1, dp(48)).apply { topMargin = dp(7) })

        // Keep the full menu reachable with larger fonts or limited landscape height.
        val metrics = resources.displayMetrics
        val oneHand = prefs().getBoolean(TouchPrefs.ONE_HAND_PANEL, true) && metrics.heightPixels > metrics.widthPixels
        val maxHeight = (metrics.heightPixels - dp(if (oneHand) 110 else 72)).coerceAtLeast(dp(160))
        val scroll = object : ScrollView(this) {
            override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
                super.onMeasure(
                    widthMeasureSpec,
                    View.MeasureSpec.makeMeasureSpec(maxHeight, View.MeasureSpec.AT_MOST)
                )
            }
        }.apply {
            isVerticalScrollBarEnabled = false
            isFillViewport = false
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
            addView(panel)
        }
        val screen = resources.displayMetrics.widthPixels
        val width = minOf((screen - dp(24)).coerceAtLeast(dp(160)), dp(380))
        val params = WindowManager.LayoutParams(
            width, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = if (oneHand) Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL else Gravity.CENTER
            if (oneHand) y = dp(52)
        }
        try {
            windowManager.addView(scroll, params)
            menuView = scroll
            if (ValueAnimator.areAnimatorsEnabled()) {
                scroll.alpha = 0f
                scroll.translationY = dp(10).toFloat()
                scroll.animate().alpha(1f).translationY(0f).setDuration(140L).start()
            }
        }
        catch (_: Exception) { menuVolume = null; menuVolumeLabel = null; wakeBubble(); toast("تعذر فتح القائمة") }
    }

    private fun closeMenu() {
        val view = menuView ?: return
        view.animate().cancel()
        try { windowManager.removeView(view) } catch (_: Exception) { }
        menuView = null
        menuVolume = null
        menuVolumeLabel = null
        wakeBubble()
    }

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
}
