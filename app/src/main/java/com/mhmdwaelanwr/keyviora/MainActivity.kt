package com.mhmdwaelanwr.keyviora

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.Button
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import kotlin.math.roundToInt

/** Native Android Views implementation of the Figma KEYVIORA screen system. */
class MainActivity : Activity() {
    companion object {
        const val EXTRA_REQUEST_CAMERA_PERMISSION = "com.mhmdwaelanwr.keyviora.REQUEST_CAMERA"
    }

    private var tab = 0
    private lateinit var page: LinearLayout
    private lateinit var bottomNav: LinearLayout
    private var currentScroller: ScrollView? = null
    private var dashboardVolumeBar: SeekBar? = null
    private var dashboardVolumeText: TextView? = null
    private val prefs get() = TouchPrefs.prefs(this)
    private fun dp(n: Int) = TouchStyle.dp(this, n)
    private val svc get() = TouchAccessibilityService.instance
    private val audio by lazy { getSystemService(AUDIO_SERVICE) as AudioManager }
    private fun color() = prefs.getInt(TouchPrefs.ACCENT, TouchStyle.BLUE)
    private fun accentTextColor() = TouchStyle.onAccent(color())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tab = savedInstanceState?.getInt("tab", 0) ?: 0
        window.statusBarColor = TouchStyle.BG
        window.navigationBarColor = TouchStyle.BG
        window.decorView.systemUiVisibility = 0
        render()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handlePermissionIntent(intent)
    }

    private fun handlePermissionIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_REQUEST_CAMERA_PERMISSION, false) == true) {
            intent.removeExtra(EXTRA_REQUEST_CAMERA_PERMISSION)
            requestCamera()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("tab", tab)
        super.onSaveInstanceState(outState)
    }

    override fun onResume() {
        super.onResume()
        if (::page.isInitialized) render()
        handlePermissionIntent(intent)
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
    private fun hapticFeedback(view: View) {
        if (prefs.getBoolean(TouchPrefs.HAPTIC_ENABLED, true)) {
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        }
    }
    private fun text(label: String, size: Float = 15f, tint: Int = TouchStyle.WHITE, bold: Boolean = false): TextView =
        TextView(this).apply {
            this.text = label
            textSize = size
            setTextColor(tint)
            typeface = if (bold) Typeface.create("sans-serif-medium", Typeface.BOLD) else Typeface.create("sans-serif", Typeface.NORMAL)
            includeFontPadding = true
            gravity = Gravity.CENTER_VERTICAL
        }

    private fun column(): LinearLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun row(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    private fun pad(view: View, left: Int, top: Int, right: Int, bottom: Int) {
        view.setPadding(dp(left), dp(top), dp(right), dp(bottom))
    }
    private fun add(parent: LinearLayout, child: View, top: Int = 0,
                    width: Int = ViewGroup.LayoutParams.MATCH_PARENT, height: Int = ViewGroup.LayoutParams.WRAP_CONTENT) {
        parent.addView(child, LinearLayout.LayoutParams(width, height).apply { topMargin = dp(top) })
    }
    private fun space(parent: LinearLayout, h: Int) = add(parent, View(this), 0, -1, dp(h))
    private fun card(radius: Int = 24, background: Int = TouchStyle.SURFACE): LinearLayout = column().apply {
        this.background = TouchStyle.bg(this@MainActivity, background, radius, TouchStyle.BORDER)
        pad(this, 18, 17, 18, 18)
    }
    private fun section(title: String) {
        add(page, text(title, 11f, TouchStyle.MUTED, true), 25)
        space(page, 9)
    }
    private fun labelRow(title: String, subtitle: String, right: String? = null): LinearLayout {
        val r = row()
        val labels = column()
        add(labels, text(title, 15f, TouchStyle.WHITE, true))
        add(labels, text(subtitle, 12f, TouchStyle.MUTED), 5)
        r.addView(labels, LinearLayout.LayoutParams(0, -2, 1f))
        if (right != null) add(r, text(right, 13f, color(), true), 0, -2)
        return r
    }
    private fun roundedButton(label: String, primary: Boolean = true, handler: () -> Unit): TextView =
        text(label, 14f, if (primary) accentTextColor() else TouchStyle.WHITE, true).apply {
            gravity = Gravity.CENTER
            background = TouchStyle.pressable(this@MainActivity, if (primary) color() else TouchStyle.TILE, 14, if (primary) null else TouchStyle.BORDER)
            minimumHeight = dp(48)
            isClickable = true
            isFocusable = true
            setOnClickListener { handler() }
        }
    private fun chip(label: String, bg: Int, fg: Int): TextView =
        text(label, 10f, fg, true).apply {
            gravity = Gravity.CENTER
            background = TouchStyle.bg(this@MainActivity, bg, 40)
            pad(this, 10, 7, 10, 7)
        }

    private fun render(resetScroll: Boolean = false) {
        val previousScrollY = if (resetScroll) 0 else currentScroller?.scrollY ?: 0
        val shell = column().apply {
            setBackgroundColor(TouchStyle.BG)
            // Android 15 enforces edge-to-edge for apps targeting API 35.
            // Keep bottom navigation and the first screen content outside system bars.
            setOnApplyWindowInsetsListener { view, insets ->
                val top = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    insets.getInsets(WindowInsets.Type.systemBars()).top
                } else insets.systemWindowInsetTop
                val bottom = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    insets.getInsets(WindowInsets.Type.systemBars()).bottom
                } else insets.systemWindowInsetBottom
                val left = if (Build.VERSION.SDK_INT >= 30) insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()).left else insets.systemWindowInsetLeft
                val right = if (Build.VERSION.SDK_INT >= 30) insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()).right else insets.systemWindowInsetRight
                view.setPadding(left, top, right, bottom)
                insets
            }
        }
        val scroller = ScrollView(this).apply {
            isFillViewport = false
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            setBackgroundColor(TouchStyle.BG)
        }
        page = column().apply { pad(this, 20, 14, 20, 25) }
        scroller.addView(page)
        currentScroller = scroller
        shell.addView(scroller, LinearLayout.LayoutParams(-1, 0, 1f))
        bottomNav = row().apply {
            setBackgroundColor(TouchStyle.SURFACE)
            pad(this, 9, 7, 9, 7)
        }
        bottomNav.minimumHeight = dp(66)
        shell.addView(bottomNav, LinearLayout.LayoutParams(-1, -2))
        setContentView(shell)
        when (tab) {
            0 -> home()
            1 -> appearance()
            2 -> gestures()
            else -> setup()
        }
        renderNav()
        scroller.post {
            if (currentScroller === scroller) scroller.scrollTo(0, previousScrollY)
        }
    }

    private fun renderNav() {
        bottomNav.removeAllViews()
        val items = arrayOf("HOME" to "Home", "DISPLAY" to "Style", "MENU" to "Gestures", "APP" to "Setup")
        for ((i, item) in items.withIndex()) {
            val selected = i == tab
            val cell = column().apply {
                gravity = Gravity.CENTER
                minimumHeight = dp(52)
                background = TouchStyle.pressable(this@MainActivity, if (selected) 0xFF233A58.toInt() else TouchStyle.SURFACE, 16)
                isClickable = true
                isFocusable = true
                isSelected = selected
                contentDescription = "${item.second} tab${if (selected) ", selected" else ""}"
                setOnClickListener {
                    if (tab != i) {
                        hapticFeedback(it)
                        tab = i
                        render(resetScroll = true)
                    }
                }
            }
            add(cell, ActionIcon(this, item.first, if (selected) color() else TouchStyle.MUTED), 0, dp(38), dp(34))
            add(cell, text(item.second, 11f, if (selected) TouchStyle.WHITE else TouchStyle.MUTED).apply { gravity = Gravity.CENTER })
            bottomNav.addView(cell, LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(3); rightMargin = dp(3) })
        }
    }

    private fun runAction(action: String) {
        // Media-volume replacement should work before the accessibility service is enabled.
        if (action == "VOLUME_UP" || action == "VOLUME_DOWN") {
            try {
                audio.adjustStreamVolume(
                    AudioManager.STREAM_MUSIC,
                    if (action == "VOLUME_UP") AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER,
                    AudioManager.FLAG_SHOW_UI
                )
                updateDashboardVolume()
            } catch (_: Exception) { toast("Could not change media volume") }
            return
        }
        val service = svc
        if (service == null) {
            AlertDialog.Builder(this)
                .setTitle("Enable KEYVIORA")
                .setMessage("Accessibility is needed for on-screen Lock, Power and navigation controls. Enable KEYVIORA Controls in system settings.")
                .setPositiveButton("Open settings") { _, _ -> openAccessibility() }
                .setNegativeButton("Cancel", null).show()
        } else service.performNamedAction(action)
    }
    private fun openSettings(action: String, data: Uri? = null) {
        try { startActivity(Intent(action).apply { if (data != null) this.data = data }) }
        catch (_: Exception) { toast("This settings screen is unavailable. Open Settings manually.") }
    }

    private fun openAccessibility() = openSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS)
    private fun openAppInfo() = openSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))

    private fun home() {
        val brand = row()
        add(brand, text("✦", 29f, color(), true), 0, dp(36))
        brand.addView(text("KEYVIORA", 16f, TouchStyle.WHITE, true),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val active = svc != null
        val capturing = svc?.isTakingScreenshot() == true
        val bubbleVisible = svc?.isBubbleVisible() == true
        add(brand, chip(if (capturing) "● CAPTURE" else if (bubbleVisible) "● ACTIVE" else if (active) "● HIDDEN" else "● SET UP", if (bubbleVisible) 0xFF123F3A.toInt() else 0xFF463628.toInt(), if (bubbleVisible) TouchStyle.MINT else TouchStyle.AMBER), 0, -2)
        add(page, brand)
        add(page, text("Your phone, your control.", 28f, TouchStyle.WHITE, true), 22)
        add(page, text("Replace physical buttons with one floating control.", 14f, TouchStyle.MUTED), 5)

        val hero = card(radius = 24)
        val heroRow = row()
        val heroText = column()
        add(heroText, text("Floating control", 19f, TouchStyle.WHITE, true))
        add(heroText, text(when {
            svc?.isTakingScreenshot() == true -> "Capturing screenshot…"
            bubbleVisible -> "Tap the bubble from any app."
            active -> "Hidden. Restore it any time."
            else -> "Enable Accessibility to activate."
        }, 14f, TouchStyle.MUTED), 6)
        heroRow.addView(heroText, LinearLayout.LayoutParams(0, -2, 1f))
        val halo = FrameLayout(this).apply { background = TouchStyle.oval(this@MainActivity, 0xFF1B3355.toInt(), 0xFF345783.toInt()) }
        val ring = FrameLayout(this).apply { background = TouchStyle.oval(this@MainActivity, 0xFF2F5591.toInt()) }
        val middle = FrameLayout(this).apply { background = TouchStyle.oval(this@MainActivity, color()) }
        ring.addView(middle, FrameLayout.LayoutParams(dp(28), dp(28), Gravity.CENTER))
        halo.addView(ring, FrameLayout.LayoutParams(dp(55), dp(55), Gravity.CENTER))
        heroRow.addView(halo, LinearLayout.LayoutParams(dp(70), dp(70)).apply { marginStart = dp(12) })
        add(hero, heroRow)
        if (capturing) {
            add(hero, text("The floating button returns automatically.", 13f, TouchStyle.MUTED), 12)
            hero.postDelayed({ if (!isFinishing && hero.isAttachedToWindow) render() }, 3200L)
        } else if (active) {
            add(hero, roundedButton(if (bubbleVisible) "Open quick controls" else "Show floating button") {
                if (!bubbleVisible) {
                    svc?.setBubbleVisible(true)
                    render()
                } else runAction("MENU")
            }, 16)
            if (bubbleVisible) add(hero, roundedButton("Hide floating button", false) { toggleBubble() }, 8)
        } else {
            add(hero, roundedButton("Enable accessibility →") { openAccessibility() }, 16)
            add(hero, text("Enable KEYVIORA Controls in system settings, then return here.", 12f, TouchStyle.MUTED), 10)
        }
        add(page, hero, 20)

        section("YOUR ESSENTIALS")
        val grid = column()
        val data = listOf(
            listOf(Triple("⏣", "Lock screen", "LOCK"), Triple("⏻", "Power menu", "POWER")),
            listOf(Triple("＋", "Volume up", "VOLUME_UP"), Triple("−", "Volume down", "VOLUME_DOWN")),
            listOf(Triple("▣", "Screenshot", "SCREENSHOT"), Triple("☼", "Flashlight", "FLASHLIGHT"))
        )
        data.forEachIndexed { ri, entries ->
            val r = row()
            entries.forEachIndexed { idx, a ->
                val selected = ri == 0 && idx == 0
                val item = column().apply {
                    pad(this, 13, 12, 12, 12)
                    minimumHeight = dp(100)
                    background = TouchStyle.pressable(this@MainActivity, if (selected) 0xFF263F62.toInt() else TouchStyle.TILE, 18, TouchStyle.BORDER)
                    isClickable = true
                    isFocusable = true
                    contentDescription = a.second
                    setOnClickListener {
                        hapticFeedback(it)
                        runAction(a.third)
                    }
                }
                val glyph = ActionIcon(this, a.third, color()).apply {
                    background = TouchStyle.oval(this@MainActivity, TouchStyle.BG)
                }
                add(item, glyph, 0, dp(40), dp(40))
                add(item, text(a.second, 13f, TouchStyle.WHITE, true), 12)

                r.addView(item, LinearLayout.LayoutParams(0, -2, 1f).apply {
                    if (idx > 0) leftMargin = dp(11)
                })
            }
            add(grid, r, if (ri > 0) 11 else 0)
        }
        add(page, grid)
        val card = card()
        val volumeHeader = labelRow("◖))   Media volume", "Drag to adjust media sound", "${volumePercent()}%")
        add(card, volumeHeader)
        val volumeLabel = volumeHeader.getChildAt(volumeHeader.childCount - 1) as TextView
        val bar = volumeSeekBar { volumeLabel.text = "${volumePercent()}%" }
        dashboardVolumeText = volumeLabel
        dashboardVolumeBar = bar
        add(card, bar, 8, -1, dp(48))
        add(page, card, 17)

        val tip = card()
        add(tip, text("Clean screenshots", 16f, TouchStyle.WHITE, true))
        add(tip, text("Use Screenshot or double tap the floating control. It disappears during capture and returns automatically.", 13f, TouchStyle.MUTED), 7)
        add(page, tip, 16)
        add(page, text("Drag the button to move it. Customize taps in Gestures.", 12f, TouchStyle.MUTED), 16)
    }

    private fun updateDashboardVolume() {
        dashboardVolumeBar?.progress = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        dashboardVolumeText?.text = "${volumePercent()}%"
    }

    private fun volumePercent(): Int {
        val maximum = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        return (100f * audio.getStreamVolume(AudioManager.STREAM_MUSIC) / maximum).roundToInt()
    }
    private fun volumeSeekBar(onVolumeChanged: (() -> Unit)? = null): SeekBar = SeekBar(this).apply {
        val maxVolume = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        max = maxVolume
        progress = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        progressTintList = ColorStateList.valueOf(color())
        thumbTintList = ColorStateList.valueOf(TouchStyle.WHITE)
        progressBackgroundTintList = ColorStateList.valueOf(0xFF354A68.toInt())
        setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, value: Int, fromUser: Boolean) {
                if (fromUser) {
                    try {
                        audio.setStreamVolume(AudioManager.STREAM_MUSIC, value, 0)
                        onVolumeChanged?.invoke()
                    } catch (_: Exception) { toast("Could not adjust media volume") }
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })
    }

    private fun appearance() {
        add(page, text("Appearance", 30f, TouchStyle.WHITE, true), 12)
        add(page, text("Make it feel like yours.", 14f, TouchStyle.MUTED), 5)
        val preview = column().apply {
            gravity = Gravity.CENTER
            background = TouchStyle.bg(this@MainActivity, TouchStyle.SURFACE, 25, TouchStyle.BORDER)
        }
        add(preview, text("LIVE PREVIEW", 11f, TouchStyle.MUTED, true).apply { gravity = Gravity.CENTER })
        val previewSize = prefs.getInt(TouchPrefs.SIZE, 60).coerceIn(48, 88)
        val outer = FrameLayout(this).apply {
            background = TouchStyle.oval(this@MainActivity, 0xFF203B66.toInt())
            alpha = prefs.getInt(TouchPrefs.OPACITY, 85).coerceIn(35, 100) / 100f
        }
        val mid = FrameLayout(this).apply { background = TouchStyle.oval(this@MainActivity, 0xFF38639E.toInt()) }
        val inner = View(this).apply { background = TouchStyle.oval(this@MainActivity, color()) }
        mid.addView(inner, FrameLayout.LayoutParams(dp(previewSize * 2 / 5), dp(previewSize * 2 / 5), Gravity.CENTER))
        outer.addView(mid, FrameLayout.LayoutParams(dp(previewSize * 4 / 5), dp(previewSize * 4 / 5), Gravity.CENTER))
        add(preview, outer, 14, dp(previewSize), dp(previewSize))
        add(preview, text("Preview of your floating control", 12f, TouchStyle.MUTED).apply { gravity = Gravity.CENTER }, 9)
        add(preview, chip("CUSTOM ACCENT", 0xFF253A5C.toInt(), TouchStyle.WHITE), 11, -2)
        pad(preview, 12, 18, 12, 18)
        add(page, preview, 25)

        val controls = card()
        add(controls, text("Floating button", 18f, TouchStyle.WHITE, true))
        add(controls, labelRow("Size", "Button diameter", "${prefs.getInt(TouchPrefs.SIZE, 60).coerceIn(48, 88)} dp"), 17)
        slider(controls, TouchPrefs.SIZE, 48, 88, 60)
        add(controls, labelRow("Opacity", "How visible the orb is", "${prefs.getInt(TouchPrefs.OPACITY,85)}%"), 12)
        slider(controls, TouchPrefs.OPACITY, 35, 100, 85)

        val snapRow = row().apply { minimumHeight = dp(60) }
        snapRow.addView(
            labelRow("Snap to edge", "Keep the button close to the screen edge"),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        val snapSwitch = Switch(this).apply {
            isChecked = prefs.getBoolean(TouchPrefs.SNAP_TO_EDGE, true)
            contentDescription = "Snap floating button to the nearest screen edge"
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean(TouchPrefs.SNAP_TO_EDGE, checked).apply()
                toast(if (checked) "Snap to edge enabled" else "Free bubble placement enabled")
            }
        }
        snapRow.addView(snapSwitch, LinearLayout.LayoutParams(dp(58), dp(52)))
        add(controls, snapRow, 10)
        val hapticRow = row().apply { minimumHeight = dp(60) }
        hapticRow.addView(
            labelRow("Touch feedback", "Vibrate lightly when tapping quick controls"),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        val hapticSwitch = Switch(this).apply {
            isChecked = prefs.getBoolean(TouchPrefs.HAPTIC_ENABLED, true)
            contentDescription = "Vibrate when using KEYVIORA controls"
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean(TouchPrefs.HAPTIC_ENABLED, checked).apply()
            }
        }
        hapticRow.addView(hapticSwitch, LinearLayout.LayoutParams(dp(58), dp(52)))
        add(controls, hapticRow, 5)
        val screenshotRow = row().apply { minimumHeight = dp(68) }
        screenshotRow.addView(
            labelRow("Slow screenshot mode", "Keep the bubble hidden longer if it appears in a capture"),
            LinearLayout.LayoutParams(0, -2, 1f)
        )
        screenshotRow.addView(Switch(this).apply {
            isChecked = prefs.getBoolean(TouchPrefs.SLOW_SCREENSHOT, false)
            contentDescription = "Slow screenshot mode"
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean(TouchPrefs.SLOW_SCREENSHOT, checked).apply()
            }
        }, LinearLayout.LayoutParams(dp(58), dp(52)))
        add(controls, screenshotRow, 5)
        add(controls, roundedButton(
            if (svc?.isBubbleVisible() ?: prefs.getBoolean(TouchPrefs.BUBBLE_VISIBLE, true)) "Hide floating control" else "Show floating control",
            false
        ) { toggleBubble() }, 14)
        add(controls, roundedButton("Reset bubble position", false) {
            if (svc == null) openAccessibility()
            else {
                svc?.resetBubblePosition()
                toast("Floating button moved to the right edge")
                render()
            }
        }, 10)
        add(page, controls, 18)
        section("ACCENT COLORS")
        val colors = row().apply { gravity = Gravity.CENTER }
        val accentNames = arrayOf("Blue", "Mint", "Violet", "Amber", "Rose", "White")
        TouchStyle.accentColors.forEachIndexed { i, c ->
            val selected = c == color()
            val v = text(if (selected) "✓" else "", 18f, TouchStyle.onAccent(c), true).apply {
                gravity = Gravity.CENTER
                isSelected = selected
                isFocusable = true
                contentDescription = "${accentNames[i]} accent${if (selected) ", selected" else ""}"
                background = TouchStyle.oval(this@MainActivity, c, if (selected) TouchStyle.WHITE else null)
                isClickable = true
                setOnClickListener {
                    prefs.edit().putInt(TouchPrefs.ACCENT, c).apply()
                    svc?.refreshAppearance()
                    render()
                }
            }
            colors.addView(v, LinearLayout.LayoutParams(dp(48), dp(48)).apply {
                leftMargin = dp(6); rightMargin = dp(6)
            })
        }
        val colorScroller = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
            addView(colors)
            contentDescription = "Swipe horizontally to choose an accent color"
        }
        add(page, colorScroller, 5)
        val helpers = card()
        add(helpers, text("Comfort & accessibility", 16f, TouchStyle.WHITE, true))
        add(helpers, text("The floating control uses no decorative animations. Keep size at 56 dp or larger for an easier touch target.", 13f, TouchStyle.MUTED), 9)
        add(helpers, text("Tip: place the bubble near your thumb's reach. Use Reset bubble position if you lose it.", 13f, TouchStyle.MUTED), 12)
        add(page, helpers, 22)
    }

    private fun slider(parent: LinearLayout, key: String, min: Int, max: Int, initial: Int) {
        val seek = SeekBar(this).apply {
            this.max = max - min
            progress = prefs.getInt(key, initial).coerceIn(min,max) - min
            progressTintList = ColorStateList.valueOf(color())
            thumbTintList = ColorStateList.valueOf(TouchStyle.WHITE)
            progressBackgroundTintList = ColorStateList.valueOf(0xFF354A68.toInt())
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) {
                        prefs.edit().putInt(key, progress + min).apply()
                        svc?.refreshAppearance()
                    }
                }
                override fun onStartTrackingTouch(bar: SeekBar?) = Unit
                override fun onStopTrackingTouch(bar: SeekBar?) { render() }
            })
        }
        add(parent, seek, 3, -1, dp(48))
    }

    private fun gestures() {
        add(page, text("Touch gestures", 30f, TouchStyle.WHITE, true), 12)
        add(page, text("Choose exactly what each tap on the floating control does.", 14f, TouchStyle.MUTED), 4)
        val hint = card()
        add(hint, text("Recommended setup", 15f, TouchStyle.WHITE, true))
        add(hint, text("Single tap → Quick menu   •   Double tap → Screenshot   •   Hold → Lock screen", 13f, TouchStyle.MUTED), 8)
        add(hint, text("Tip: A double tap waits briefly to distinguish it from a single tap.", 12f, TouchStyle.MUTED), 8)
        add(page, hint, 19)
        val actions = card()
        val taps = arrayOf(
            Triple("◎", "Single tap", TouchPrefs.SINGLE),
            Triple("◉", "Double tap", TouchPrefs.DOUBLE),
            Triple("◌", "Long press", TouchPrefs.LONG)
        )
        taps.forEachIndexed { index, item ->
            val key = item.third
            val fallback = when (index) { 0 -> "MENU"; 1 -> "SCREENSHOT"; else -> "LOCK" }
            val currentAction = prefs.getString(key, fallback) ?: fallback
            val label = TouchPrefs.actionKeys.indexOf(currentAction).takeIf { it >= 0 }?.let { TouchPrefs.actionLabels[it] } ?: currentAction
            val r = row().apply {
                minimumHeight = dp(86)
                isClickable = true
                isFocusable = true
                contentDescription = "${item.second}, current action: $label. Double tap to change"
                setOnClickListener {
                    hapticFeedback(it)
                    selectAction(key, fallback)
                }
            }
            add(r, text(item.first, 22f, color(), true).apply {
                gravity = Gravity.CENTER
                background = TouchStyle.oval(this@MainActivity, 0xFF213B5D.toInt())
            }, 0, dp(48), dp(48))
            val copy = column().apply { pad(this, 14, 0, 0, 0) }
            add(copy, text(item.second, 16f, TouchStyle.WHITE, true))
            add(copy, text(label, 13f, TouchStyle.MUTED), 6)
            r.addView(copy, LinearLayout.LayoutParams(0, -2, 1f))
            add(r, text("›", 23f, TouchStyle.MUTED), 0, dp(20))
            add(actions, r)
            if (index < 2) add(actions, View(this).apply { setBackgroundColor(TouchStyle.BORDER) }, 2, -1, dp(1))
        }
        add(page, actions, 18)
        add(page, roundedButton("Restore recommended gestures", false) {
            AlertDialog.Builder(this)
                .setTitle("Restore default gestures?")
                .setMessage("Single tap opens the menu, double tap takes a screenshot and long press locks the screen. Your appearance settings will stay unchanged.")
                .setPositiveButton("Restore") { _, _ ->
                    prefs.edit()
                        .putString(TouchPrefs.SINGLE, "MENU")
                        .putString(TouchPrefs.DOUBLE, "SCREENSHOT")
                        .putString(TouchPrefs.LONG, "LOCK")
                        .apply()
                    render()
                    toast("Recommended gestures restored")
                }
                .setNegativeButton("Cancel", null)
                .show()
        }, 12)
        section("QUICK CONTROL GRID")
        add(page, text("Customize all six actions in the floating quick-control panel. Tap any slot to choose an action.", 13f, TouchStyle.MUTED), 2)
        val quickCard = card()
        TouchPrefs.quickKeys.forEachIndexed { index, key ->
            val fallback = TouchPrefs.quickDefaults[index]
            val action = TouchActionCatalog.resolve(prefs.getString(key, fallback), fallback)
            val item = row().apply {
                minimumHeight = dp(62)
                isClickable = true
                isFocusable = true
                contentDescription = "Quick control ${index + 1}: ${action.shortLabel}. Double tap to change"
                setOnClickListener {
                    hapticFeedback(it)
                    selectAction(key, fallback)
                }
            }
            add(item, ActionIcon(this, action.key, color()), 0, dp(44), dp(44))
            val info = column()
            add(info, text("Button ${index + 1}", 14f, TouchStyle.WHITE, true))
            add(info, text(action.shortLabel, 12f, TouchStyle.MUTED), 4)
            item.addView(info, LinearLayout.LayoutParams(0, -2, 1f))
            add(item, text("›", 23f, TouchStyle.MUTED), 0, dp(24))
            add(quickCard, item)
            if (index < TouchPrefs.quickKeys.lastIndex) {
                add(quickCard, View(this).apply { setBackgroundColor(TouchStyle.BORDER) }, 0, -1, dp(1))
            }
        }
        add(page, quickCard, 12)
        add(page, roundedButton("Restore quick-control grid", false) {
            val editor = prefs.edit()
            TouchPrefs.quickKeys.forEach { editor.remove(it) }
            editor.apply()
            render()
            toast("Quick controls restored")
        }, 11)
        section("PINNED SHORTCUTS")
        add(page, text("Choose the three buttons shown first in More tools. Tap a row to change it.", 13f, TouchStyle.MUTED), 2)
        val pinnedCard = card()
        TouchPrefs.favoriteKeys.forEachIndexed { index, key ->
            val fallback = TouchPrefs.favoriteDefaults[index]
            val action = TouchActionCatalog.resolve(prefs.getString(key, fallback), fallback)
            val item = row().apply {
                minimumHeight = dp(66)
                isClickable = true
                isFocusable = true
                contentDescription = "Pinned shortcut ${index + 1}: ${action.shortLabel}. Double tap to change"
                setOnClickListener {
                    hapticFeedback(it)
                    selectAction(key, fallback)
                }
            }
            add(item, ActionIcon(this, action.key, color()), 0, dp(44), dp(44))
            val info = column()
            add(info, text("Pinned ${index + 1}", 14f, TouchStyle.WHITE, true))
            add(info, text(action.shortLabel, 12f, TouchStyle.MUTED), 4)
            item.addView(info, LinearLayout.LayoutParams(0, -2, 1f))
            add(item, text("›", 23f, TouchStyle.MUTED), 0, dp(24))
            add(pinnedCard, item)
            if (index != TouchPrefs.favoriteKeys.lastIndex) {
                add(pinnedCard, View(this).apply { setBackgroundColor(TouchStyle.BORDER) }, 0, -1, dp(1))
            }
        }
        add(page, pinnedCard, 12)
        add(page, roundedButton("Restore recommended shortcuts", false) {
            val editor = prefs.edit()
            TouchPrefs.favoriteKeys.forEach { editor.remove(it) }
            editor.apply()
            render()
            toast("Pinned shortcuts restored")
        }, 11)
        section("TRY A QUICK ACTION")
        val grid = column()
        listOf(
            Triple("⏣", "Screen lock", "LOCK"), Triple("▣", "Screenshot", "SCREENSHOT"),
            Triple("＋", "Volume up", "VOLUME_UP"), Triple("−", "Volume down", "VOLUME_DOWN"),
            Triple("☼", "Flashlight", "FLASHLIGHT"), Triple("⏻", "Power menu", "POWER")
        ).chunked(2).forEachIndexed { ri, items ->
            val r = row()
            items.forEachIndexed { ci, item ->
                val tile = row().apply {
                    pad(this, 12, 8, 12, 8)
                    background = TouchStyle.bg(this@MainActivity, TouchStyle.TILE, 17, TouchStyle.BORDER)
                    setOnClickListener {
                        hapticFeedback(it)
                        runAction(item.third)
                    }
                    isClickable = true
                    isFocusable = true
                    contentDescription = item.second
                }
                add(tile, ActionIcon(this, item.third, color()), 0, dp(36), dp(36))
                tile.addView(text(item.second, 12f, TouchStyle.WHITE, true), LinearLayout.LayoutParams(0, -2, 1f))
                r.addView(tile, LinearLayout.LayoutParams(0, dp(75), 1f).apply { if (ci > 0) leftMargin = dp(10) })
            }
            add(grid, r, if (ri > 0) 10 else 0)
        }
        add(page, grid)
    }

    private fun toggleBubble() {
        if (svc == null) { openAccessibility(); return }
        val next = svc?.isBubbleVisible() != true
        svc?.setBubbleVisible(next)
        toast(
            if (next && svc?.isBubbleVisible() != true) "Unable to display the button. Try Accessibility settings."
            else if (next) "Floating control shown"
            else "Floating control hidden — open KEYVIORA to restore it"
        )
        render()
    }

    private fun selectAction(key: String, fallback: String) {
        val current = prefs.getString(key, fallback)
        val selected = TouchPrefs.actionKeys.indexOf(TouchActionCatalog.resolve(current, fallback).key)
        AlertDialog.Builder(this)
            .setTitle("Choose an action  •  اختر الوظيفة")
            .setSingleChoiceItems(TouchActionCatalog.actions.map { "${it.shortLabel}  •  ${it.label}" }.toTypedArray(), selected) { dialog, index ->
                val chosen = TouchPrefs.actionKeys[index]
                dialog.dismiss()
                if (chosen == "HIDE") {
                    AlertDialog.Builder(this)
                        .setTitle("Hide floating button?")
                        .setMessage("Using this gesture will hide the button. Open KEYVIORA again to restore it. Choose this only if you have another way to open the app.")
                        .setPositiveButton("Use Hide") { _, _ -> saveGesture(key, chosen) }
                        .setNegativeButton("Cancel", null)
                        .show()
                } else {
                    saveGesture(key, chosen)
                }
            }
            .setNegativeButton("Cancel", null).show()
    }

    private fun saveGesture(key: String, action: String) {
        prefs.edit().putString(key, action).apply()
        toast("Shortcut updated")
        render()
    }

    private fun setup() {
        add(page, text("Safety & setup", 30f, TouchStyle.WHITE, true), 12)
        add(page, text("See what's ready, enable what's missing.", 13f, TouchStyle.MUTED), 4)
        val ready = svc != null
        val visible = svc?.isBubbleVisible() == true
        val cameraReady = checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        val status = card()
        add(status, text(if (ready && visible) "✓ KEYVIORA is ready" else "Finish setting up KEYVIORA", 18f, if (ready && visible) TouchStyle.MINT else TouchStyle.AMBER, true))
        add(status, labelRow("Accessibility service", "Required for floating controls", if (ready) "READY" else "NEEDED"), 13)
        add(status, labelRow("Floating button", "Restore it here whenever you hide it", if (!ready) "WAITING" else if (visible) "VISIBLE" else "HIDDEN"), 11)
        add(status, labelRow("Flashlight access", "Optional: only required for Torch", if (cameraReady) "ALLOWED" else "OPTIONAL"), 11)
        add(page, status, 22)
        val serviceCard = card()
        add(serviceCard, labelRow("Accessibility service", "Required for lock and gestures", if (svc != null) "ON" else "OFF"))
        add(serviceCard, roundedButton(if (svc == null) "Enable accessibility" else "Accessibility settings") { openAccessibility() }, 17)
        if (ready) add(serviceCard, roundedButton(if (visible) "Hide floating button" else "Show floating button", false) { toggleBubble() }, 10)
        add(page, serviceCard, 26)
        section("GET STARTED")
        val guide = card()
        val steps = listOf(
            Triple("1", "Enable Accessibility", "Allow KEYVIORA Controls"),
            Triple("2", "Allow camera access", "Only needed for flashlight"),
            Triple("3", "Set up screen wake", "Enable double tap or raise to wake if supported")
        )
        steps.forEachIndexed { index, entry ->
            val item = row().apply {
                minimumHeight = dp(68)
                setOnClickListener {
                    when (index) {
                        0 -> openAccessibility()
                        1 -> requestCamera()
                        else -> openSettings(Settings.ACTION_DISPLAY_SETTINGS)
                    }
                }
                isClickable = true
            }
            item.isFocusable = true
            item.contentDescription = "${entry.second}. ${entry.third}"
            add(item, text(if (index == 0 && ready || index == 1 && cameraReady) "✓" else entry.first, 16f, TouchStyle.WHITE, true).apply {
                gravity = Gravity.CENTER
                background = TouchStyle.oval(this@MainActivity, 0xFF254679.toInt())
            }, 0, dp(40), dp(40))
            val pair = column().apply { pad(this, 14, 0, 0, 0) }
            add(pair, text(entry.second, 15f, TouchStyle.WHITE, true))
            add(pair, text(entry.third, 12f, TouchStyle.MUTED), 4)
            item.addView(pair, LinearLayout.LayoutParams(0, -2, 1f))
            add(guide, item, if (index > 0) 8 else 0)
        }
        add(page, guide)
        section("DEVICE COMPATIBILITY")
        val device = card()
        val family = DeviceProfile.family(Build.MANUFACTURER, Build.BRAND)
        val power = getSystemService(POWER_SERVICE) as PowerManager
        add(device, text("${Build.MANUFACTURER} ${Build.MODEL}", 18f, TouchStyle.WHITE, true))
        add(device, labelRow("Android ${Build.VERSION.RELEASE}", "API ${Build.VERSION.SDK_INT} • Native accessibility controls"), 8)
        add(device, labelRow("Battery optimization", if (power.isIgnoringBatteryOptimizations(packageName)) "Exempt from standard Android optimization" else "Standard Android optimization enabled"), 12)
        add(device, text(DeviceProfile.batteryAdvice(family), 13f, TouchStyle.MUTED), 10)
        add(device, roundedButton("Open app info", false) { openAppInfo() }, 12)
        add(device, roundedButton("Battery optimization settings", false) {
            openSettings(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        }, 8)
        if (Build.VERSION.SDK_INT >= 33) {
            add(device, text("If Accessibility is blocked after sideloading, open App info and use Allow restricted settings if offered, only for an APK you trust.", 12f, TouchStyle.MUTED), 12)
        }
        add(page, device, 10)
        val screenshotHelp = card()
        add(screenshotHelp, text("Screenshot behavior", 16f, TouchStyle.WHITE, true))
        add(screenshotHelp, text("KEYVIORA hides its controls before requesting a screenshot from Android. Hardware buttons and OEM screenshot gestures cannot be reliably intercepted globally. Secure screens remain protected.", 13f, TouchStyle.MUTED), 8)
        add(page, screenshotHelp, 14)
        add(page, roundedButton("Restore all default settings", false) {
            AlertDialog.Builder(this)
                .setTitle("Reset KEYVIORA settings?")
                .setMessage("Reset gestures, colors, size, opacity and bubble position. The floating button will be shown again. Accessibility permission is unaffected.")
                .setPositiveButton("Reset all") { _, _ ->
                    prefs.edit().clear().apply()
                    svc?.refreshAppearance()
                    svc?.resetBubblePosition()
                    render()
                    toast("Default settings restored")
                }
                .setNegativeButton("Cancel", null)
                .show()
        }, 12)
        val warning = column().apply {
            background = TouchStyle.bg(this@MainActivity, TouchStyle.WARN_BG, 22, 0xFF725063.toInt())
            pad(this, 17, 15, 17, 17)
        }
        add(warning, text("!  IMPORTANT", 14f, TouchStyle.AMBER, true))
        add(warning, text("A fully powered-off phone can't be restarted by this app.", 15f, TouchStyle.WHITE, true), 12)
        add(warning, text("If your physical power button is damaged, repair it when possible.", 12f, TouchStyle.MUTED), 7)
        add(page, warning, 20)
        add(page, text("Offline • No ads • No content reading", 12f, TouchStyle.MINT).apply { gravity = Gravity.CENTER }, 25)
    }

    private fun requestCamera() {
        if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            toast("Camera permission already granted")
        } else {
            requestPermissions(arrayOf(Manifest.permission.CAMERA), 100)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 100) {
            render()
            toast(
                if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED)
                    "Camera enabled. Tap Torch again to turn it on."
                else "Camera permission denied. Flashlight cannot be used."
            )
        }
    }
}
