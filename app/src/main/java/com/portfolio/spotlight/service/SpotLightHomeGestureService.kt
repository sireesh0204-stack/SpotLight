package com.portfolio.spotlight.service

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.provider.Settings
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import com.portfolio.spotlight.SpotlightActivity
import kotlin.math.abs

/**
 * Lightweight zero-content AccessibilityService that attaches a small transparent
 * bottom-center swipe-up strip ONLY while the user's home launcher is in the foreground.
 * Inside every other app the strip is detached so normal system swipe-home stays untouched.
 */
class SpotLightHomeGestureService : AccessibilityService() {

    private var windowManager: WindowManager? = null
    private var stripView: View? = null
    private var isStripAttached = false
    private var launcherPackages: Set<String> = emptySet()

    private val ignoredPackages = setOf(
        "com.android.systemui",
        "com.google.android.inputmethod.latin",
        "com.xiaomi.inputmethod",
        "com.samsung.android.honeyboard",
        "android",
    )

    override fun onServiceConnected() {
        super.onServiceConnected()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        launcherPackages = resolveLauncherPackages()
        attachStrip()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) {
            detachStrip()
            return
        }
        if (pkg in ignoredPackages) return

        if (launcherPackages.isEmpty()) {
            launcherPackages = resolveLauncherPackages()
        }
        if (pkg in launcherPackages) {
            attachStrip()
        } else {
            detachStrip()
        }
    }

    override fun onInterrupt() {
        detachStrip()
    }

    override fun onDestroy() {
        detachStrip()
        super.onDestroy()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachStrip() {
        if (isStripAttached) return
        val wm = windowManager ?: return
        val density = resources.displayMetrics.density
        val widthPx = (156f * density).toInt()
        val heightPx = (34f * density).toInt()
        val thresholdPx = 36f * density

        val view = View(this).apply {
            var downX = 0f
            var downY = 0f
            var triggered = false
            setOnTouchListener { v, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        downX = event.rawX
                        downY = event.rawY
                        triggered = false
                        true
                    }
                    MotionEvent.ACTION_MOVE, MotionEvent.ACTION_UP -> {
                        val dy = downY - event.rawY
                        val dx = abs(event.rawX - downX)
                        if (!triggered && dy > thresholdPx && dx < dy * 1.25f) {
                            triggered = true
                            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            launchSpotLight()
                        }
                        true
                    }
                    else -> false
                }
            }
        }

        val params = WindowManager.LayoutParams(
            widthPx,
            heightPx,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = 0
        }

        try {
            wm.addView(view, params)
            stripView = view
            isStripAttached = true
        } catch (_: RuntimeException) {
            stripView = null
            isStripAttached = false
        }
    }

    private fun detachStrip() {
        if (!isStripAttached) return
        val view = stripView ?: return
        try {
            windowManager?.removeView(view)
        } catch (_: RuntimeException) {
        } finally {
            stripView = null
            isStripAttached = false
        }
    }

    private fun launchSpotLight() {
        val intent = Intent(this, SpotlightActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            )
        }
        try {
            startActivity(intent)
        } catch (_: RuntimeException) {
        }
    }

    private fun resolveLauncherPackages(): Set<String> {
        val found = mutableSetOf(
            "com.miui.home",
            "com.mi.android.globallauncher",
            "com.google.android.apps.nexuslauncher",
        )
        try {
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolved = packageManager.queryIntentActivities(homeIntent, 0)
            for (info in resolved) {
                val pkg = info.activityInfo?.packageName
                if (!pkg.isNullOrBlank() && pkg != packageName) {
                    found += pkg
                }
            }
        } catch (_: RuntimeException) {
        }
        return found
    }

    companion object {
        fun isEnabled(context: Context): Boolean {
            return try {
                val enabled = Settings.Secure.getString(
                    context.contentResolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                ) ?: return false
                val target = ComponentName(context, SpotLightHomeGestureService::class.java)
                val flat = target.flattenToString()
                val shortFlat = target.flattenToShortString()
                enabled.split(':').any { it.equals(flat, ignoreCase = true) || it.equals(shortFlat, ignoreCase = true) }
            } catch (_: RuntimeException) {
                false
            }
        }
    }
}
