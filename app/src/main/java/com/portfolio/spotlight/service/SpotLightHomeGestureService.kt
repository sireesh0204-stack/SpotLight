package com.portfolio.spotlight.service

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import com.portfolio.spotlight.SpotlightActivity
import com.portfolio.spotlight.data.AppRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Lightweight AccessibilityService that attaches a transparent bottom-center swipe-up strip
 * ONLY while the user's home launcher is in the foreground. Inside every other app (and while
 * SpotLight itself is visible) the strip is detached so normal system swipe-home stays untouched.
 */
class SpotLightHomeGestureService : AccessibilityService() {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var windowManager: WindowManager? = null
    private var stripView: View? = null
    private var isStripAttached = false
    private var launcherPackages: Set<String> = emptySet()
    private var lastKnownForegroundPackage: String? = null
    private var lastLaunchMs: Long = 0L

    private val syncRunnable = Runnable {
        syncStripToForegroundWindow()
    }

    private val ignoredPackages = setOf(
        "com.android.systemui",
        "com.google.android.inputmethod.latin",
        "com.xiaomi.inputmethod",
        "com.samsung.android.honeyboard",
        "android",
    )

    override fun onServiceConnected() {
        super.onServiceConnected()
        activeInstance = this
        windowManager = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        launcherPackages = resolveLauncherPackages()
        Log.d(TAG, "onServiceConnected; launchers=$launcherPackages")
        serviceScope.launch {
            AppRepository.getInstance(applicationContext).loadApps()
        }
        syncStripToForegroundWindow()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                val pkg = event.packageName?.toString()
                if (!pkg.isNullOrBlank()) {
                    if (pkg == packageName) {
                        detachStrip()
                        return
                    }
                    if (pkg !in ignoredPackages) {
                        lastKnownForegroundPackage = pkg
                    }
                }
                syncStripToForegroundWindow()
            }
            AccessibilityEvent.TYPE_WINDOWS_CHANGED -> {
                syncStripToForegroundWindow()
            }
        }
    }

    override fun onInterrupt() {
        mainHandler.removeCallbacks(syncRunnable)
        detachStrip()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        if (activeInstance === this) {
            activeInstance = null
        }
        mainHandler.removeCallbacks(syncRunnable)
        detachStrip()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (activeInstance === this) {
            activeInstance = null
        }
        serviceScope.cancel()
        mainHandler.removeCallbacks(syncRunnable)
        detachStrip()
        super.onDestroy()
    }

    private fun scheduleSync(delayMs: Long) {
        mainHandler.removeCallbacks(syncRunnable)
        mainHandler.postDelayed(syncRunnable, delayMs)
    }

    private fun syncStripToForegroundWindow() {
        if (isSpotLightForeground) {
            detachStrip()
            return
        }
        if (launcherPackages.isEmpty()) {
            launcherPackages = resolveLauncherPackages()
        }
        val fgPkg = resolveForegroundAppPackage() ?: lastKnownForegroundPackage
        when {
            fgPkg == null -> Unit
            fgPkg == packageName -> detachStrip()
            fgPkg in launcherPackages -> attachStrip()
            fgPkg !in ignoredPackages -> detachStrip()
        }
    }

    private fun resolveForegroundAppPackage(): String? {
        try {
            val allWindows = windows
            if (!allWindows.isNullOrEmpty()) {
                val appWindows = allWindows.filter { it.type == AccessibilityWindowInfo.TYPE_APPLICATION }
                val activeWindow = appWindows.firstOrNull { it.isActive }
                    ?: appWindows.firstOrNull { it.isFocused }
                    ?: appWindows.maxByOrNull { it.layer }
                val pkg = activeWindow?.root?.packageName?.toString()
                if (!pkg.isNullOrBlank() && pkg !in ignoredPackages) {
                    return pkg
                }
            }
        } catch (_: RuntimeException) {
        }

        return try {
            val rootPkg = rootInActiveWindow?.packageName?.toString()
            if (!rootPkg.isNullOrBlank() && rootPkg !in ignoredPackages) rootPkg else null
        } catch (_: RuntimeException) {
            null
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachStrip() {
        if (isStripAttached) return
        val wm = windowManager ?: return
        val density = resources.displayMetrics.density
        val widthPx = (220f * density).toInt()
        val heightPx = (46f * density).toInt()
        val moveThresholdPx = 12f * density
        val cancelThresholdPx = 6f * density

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
                        if (!triggered && dy > moveThresholdPx && dx < dy * 1.4f) {
                            triggered = true
                            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            launchSpotLight("move_up dy=${dy.toInt()} dx=${dx.toInt()}")
                        }
                        true
                    }
                    MotionEvent.ACTION_CANCEL -> {
                        val dy = downY - event.rawY
                        val dx = abs(event.rawX - downX)
                        if (!triggered && dy >= cancelThresholdPx && dx < dy * 1.4f) {
                            triggered = true
                            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            launchSpotLight("cancel_up dy=${dy.toInt()} dx=${dx.toInt()}")
                        }
                        false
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
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = 0
            fitInsetsTypes = 0
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }

        try {
            wm.addView(view, params)
            stripView = view
            isStripAttached = true
            Log.d(TAG, "attachStrip ${widthPx}x${heightPx} y=0 fitInsetsTypes=0")
        } catch (t: RuntimeException) {
            stripView = null
            isStripAttached = false
            Log.w(TAG, "attachStrip failed", t)
        }
    }

    private fun detachStrip() {
        if (!isStripAttached) return
        val view = stripView ?: return
        try {
            windowManager?.removeView(view)
            Log.d(TAG, "detachStrip")
        } catch (t: RuntimeException) {
            Log.w(TAG, "detachStrip failed", t)
        } finally {
            stripView = null
            isStripAttached = false
        }
    }

    private fun launchSpotLight(reason: String) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastLaunchMs < LAUNCH_DEBOUNCE_MS) return
        lastLaunchMs = now
        val intent = Intent(this, SpotlightActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION
            )
        }
        try {
            val options = ActivityOptions.makeCustomAnimation(this, 0, 0).toBundle()
            Log.d(TAG, "launchSpotLight reason=$reason")
            startActivity(intent, options)
        } catch (t: RuntimeException) {
            Log.w(TAG, "launchSpotLight failed reason=$reason", t)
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
        private const val TAG = "SpotLightHomeGesture"
        private const val LAUNCH_DEBOUNCE_MS = 400L

        @Volatile
        private var activeInstance: SpotLightHomeGestureService? = null

        @Volatile
        private var isSpotLightForeground: Boolean = false

        fun setSpotLightForeground(foreground: Boolean) {
            isSpotLightForeground = foreground
            val service = activeInstance ?: return
            if (foreground) {
                service.mainHandler.post { service.detachStrip() }
            } else {
                service.scheduleSync(120L)
            }
        }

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
