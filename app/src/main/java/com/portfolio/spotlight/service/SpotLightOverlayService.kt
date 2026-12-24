package com.portfolio.spotlight.service

import android.app.ActivityOptions
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.IBinder
import android.provider.CalendarContract
import android.view.Display
import android.view.Gravity
import android.view.KeyEvent
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.portfolio.spotlight.SpotlightActivity
import com.portfolio.spotlight.data.ShortcutLauncher
import com.portfolio.spotlight.domain.SmartAnswerEngine
import com.portfolio.spotlight.model.ClipboardKind
import com.portfolio.spotlight.model.HardwareActionType
import com.portfolio.spotlight.model.SmartAnswer
import com.portfolio.spotlight.ui.SpotLightScreen
import com.portfolio.spotlight.ui.SpotLightViewModel
import com.portfolio.spotlight.ui.motion.SpotLightMotion
import java.util.function.Consumer

/**
 * True WindowManager overlay service (TYPE_APPLICATION_OVERLAY) that renders
 * SpotLight directly over the home screen with zero Activity launch animation.
 */
class SpotLightOverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var rootView: OverlayRootFrameLayout? = null
    private var owner: OverlayLifecycleOwner? = null
    private var viewModel: SpotLightViewModel? = null
    private var isShowing = false
    private var blurApplyFailed = false
    private var crossWindowBlurEnabled by mutableStateOf(true)
    private var launchGeneration by mutableIntStateOf(1)
    private var isOverlayVisible by mutableStateOf(true)

    private val blurListener = Consumer<Boolean> { enabled ->
        crossWindowBlurEnabled = enabled && !blurApplyFailed
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_SHOW
        if (action == ACTION_HIDE) {
            if (isShowing) dismissOverlayAnimated() else stopSelf()
            return START_NOT_STICKY
        }

        if (!ShortcutLauncher.canDrawOverlays(this)) {
            val fallback = SpotlightActivity.createLaunchIntent(
                context = this,
                toastMessage = "Enable Instant overlay in ⋮ Settings",
            )
            val opts = ActivityOptions.makeCustomAnimation(this, 0, 0).toBundle()
            try {
                startActivity(fallback, opts)
            } catch (_: Throwable) {
            }
            stopSelf()
            return START_NOT_STICKY
        }

        if (isShowing) {
            if (action == ACTION_TOGGLE) {
                dismissOverlayAnimated()
            } else {
                viewModel?.resetForNewLaunch()
                viewModel?.refreshAppsAndPermissions(forceReloadApps = false)
                isOverlayVisible = true
                launchGeneration++
                showIme()
            }
            return START_NOT_STICKY
        }

        showOverlay()
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        tearDownOverlay()
        super.onDestroy()
    }

    private fun showOverlay() {
        val wm = getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: run {
            stopSelf()
            return
        }
        windowManager = wm

        val lifecycleOwner = OverlayLifecycleOwner()
        lifecycleOwner.onCreate()
        owner = lifecycleOwner

        val vm = ViewModelProvider(
            lifecycleOwner,
            ViewModelProvider.AndroidViewModelFactory.getInstance(application),
        )[SpotLightViewModel::class.java]
        viewModel = vm
        vm.refreshAppsAndPermissions(forceReloadApps = false)

        crossWindowBlurEnabled = try {
            wm.isCrossWindowBlurEnabled
        } catch (_: RuntimeException) {
            false
        }
        try {
            wm.addCrossWindowBlurEnabledListener(mainExecutor, blurListener)
        } catch (_: RuntimeException) {
        }

        isOverlayVisible = true
        launchGeneration++

        val container = OverlayRootFrameLayout(this) {
            val current = vm.uiState.value
            if (current.showSettings) {
                vm.setShowSettings(false)
            } else {
                dismissOverlayAnimated()
            }
        }
        container.isFocusableInTouchMode = true
        container.setViewTreeLifecycleOwner(lifecycleOwner)
        container.setViewTreeViewModelStoreOwner(lifecycleOwner)
        container.setViewTreeSavedStateRegistryOwner(lifecycleOwner)

        val composeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                val state by vm.uiState.collectAsState()

                LaunchedEffect(Unit) {
                    vm.autoLaunchEvents.collect { app ->
                        if (isOverlayVisible) {
                            ShortcutLauncher.launchApp(this@SpotLightOverlayService, app)
                            tearDownAndStop()
                        }
                    }
                }

                SpotLightScreen(
                    state = state,
                    fileMediaRepo = vm.fileMediaRepo,
                    isCrossWindowBlurEnabled = crossWindowBlurEnabled,
                    launchGeneration = launchGeneration,
                    isOverlayVisible = isOverlayVisible,
                    onExitAnimationFinished = { tearDownAndStop() },
                    onDismiss = { dismissOverlayAnimated() },
                    onQueryChange = vm::onQueryChange,
                    onSubmitQuery = {
                        val smart = state.smartAnswer
                        val firstApp = state.matchedApps.firstOrNull()
                        when {
                            smart is SmartAnswer.TimerAlarmAnswer -> {
                                if (smart.isTimer) {
                                    ShortcutLauncher.startTimer(this@SpotLightOverlayService, smart.durationSeconds, smart.label)
                                } else {
                                    ShortcutLauncher.setAlarm(this@SpotLightOverlayService, smart.hour24, smart.minute, smart.label)
                                }
                                tearDownAndStop()
                            }
                            smart is SmartAnswer.QuickNoteAnswer -> {
                                if (smart.noteText.isNotBlank()) {
                                    vm.saveLocalQuickNote(smart.noteText)
                                } else {
                                    ShortcutLauncher.openNotesApp(this@SpotLightOverlayService)
                                    tearDownAndStop()
                                }
                            }
                            smart is SmartAnswer.HardwareActionAnswer -> {
                                if (smart.actionType == HardwareActionType.FLASHLIGHT) {
                                    val next = ShortcutLauncher.toggleFlashlight(this@SpotLightOverlayService, state.torchEnabled)
                                    vm.setTorchEnabled(next)
                                } else {
                                    ShortcutLauncher.openHardwareSetting(this@SpotLightOverlayService, smart.actionType)
                                    tearDownAndStop()
                                }
                            }
                            smart != null -> {
                                ShortcutLauncher.copyToClipboard(this@SpotLightOverlayService, "SpotLight", smart.copyValue)
                                vm.notifyCopied(smart.copyValue)
                            }
                            firstApp != null -> {
                                ShortcutLauncher.launchApp(this@SpotLightOverlayService, firstApp)
                                tearDownAndStop()
                            }
                            state.query.isNotBlank() -> {
                                ShortcutLauncher.launchWebSearch(this@SpotLightOverlayService, state.settings.searchProvider, state.query)
                                tearDownAndStop()
                            }
                        }
                    },
                    onSelectScope = vm::selectScope,
                    onToggleIslandExpanded = vm::toggleIslandExpanded,
                    onSetShowSettings = vm::setShowSettings,
                    onAppClick = { app ->
                        ShortcutLauncher.launchApp(this@SpotLightOverlayService, app)
                        tearDownAndStop()
                    },
                    onAiClick = {
                        ShortcutLauncher.launchAi(this@SpotLightOverlayService, state.settings.aiProvider, state.query)
                        tearDownAndStop()
                    },
                    onSearchClick = {
                        ShortcutLauncher.launchWebSearch(this@SpotLightOverlayService, state.settings.searchProvider, state.query)
                        tearDownAndStop()
                    },
                    onLensClick = {
                        ShortcutLauncher.launchGoogleLens(this@SpotLightOverlayService)
                        tearDownAndStop()
                    },
                    onSongClick = {
                        ShortcutLauncher.launchSongSearch(this@SpotLightOverlayService)
                        tearDownAndStop()
                    },
                    onOpenFile = { file ->
                        ShortcutLauncher.openFile(this@SpotLightOverlayService, file.uri, file.mimeType)
                        tearDownAndStop()
                    },
                    onShareFile = { file ->
                        ShortcutLauncher.shareFile(this@SpotLightOverlayService, file.uri, file.mimeType)
                    },
                    onOpenMedia = { media ->
                        ShortcutLauncher.openFile(this@SpotLightOverlayService, media.uri, media.mimeType)
                        tearDownAndStop()
                    },
                    onShareMedia = { media ->
                        ShortcutLauncher.shareFile(this@SpotLightOverlayService, media.uri, media.mimeType)
                    },
                    onCopyAnswer = { value ->
                        ShortcutLauncher.copyToClipboard(this@SpotLightOverlayService, "SpotLight", value)
                        vm.notifyCopied(value)
                    },
                    onSwapCurrency = vm::toggleCurrencySwap,
                    onSelectTipSplit = vm::setTipSplitDivisor,
                    onOpenCalculator = {
                        val calcIntent = Intent.makeMainSelectorActivity(
                            Intent.ACTION_MAIN,
                            Intent.CATEGORY_APP_CALCULATOR,
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        try {
                            startActivity(calcIntent)
                        } catch (_: RuntimeException) {
                        }
                        tearDownAndStop()
                    },
                    onOpenCalendar = {
                        val calIntent = Intent.makeMainSelectorActivity(
                            Intent.ACTION_MAIN,
                            Intent.CATEGORY_APP_CALENDAR,
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        val fallback = Intent(Intent.ACTION_VIEW, CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build())
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        try {
                            startActivity(calIntent)
                        } catch (_: RuntimeException) {
                            try {
                                startActivity(fallback)
                            } catch (_: RuntimeException) {
                            }
                        }
                        tearDownAndStop()
                    },
                    onHardwareAction = { type ->
                        if (type == HardwareActionType.FLASHLIGHT) {
                            val next = ShortcutLauncher.toggleFlashlight(this@SpotLightOverlayService, state.torchEnabled)
                            vm.setTorchEnabled(next)
                        } else {
                            ShortcutLauncher.openHardwareSetting(this@SpotLightOverlayService, type)
                            tearDownAndStop()
                        }
                    },
                    onTimerAlarmAction = { answer ->
                        if (answer.isTimer) {
                            ShortcutLauncher.startTimer(this@SpotLightOverlayService, answer.durationSeconds, answer.label)
                        } else {
                            ShortcutLauncher.setAlarm(this@SpotLightOverlayService, answer.hour24, answer.minute, answer.label)
                        }
                        tearDownAndStop()
                    },
                    onStartTimerPreset = { seconds ->
                        val label = "${SmartAnswerEngine.formatTimerDuration(seconds)} Timer"
                        ShortcutLauncher.startTimer(this@SpotLightOverlayService, seconds, label)
                        tearDownAndStop()
                    },
                    onSetAlarmPreset = { hour, minute ->
                        ShortcutLauncher.setAlarm(this@SpotLightOverlayService, hour, minute, "SpotLight Alarm")
                        tearDownAndStop()
                    },
                    onOpenClock = {
                        ShortcutLauncher.openClockApp(this@SpotLightOverlayService)
                        tearDownAndStop()
                    },
                    onSaveLocalNote = vm::saveLocalQuickNote,
                    onDeleteLocalNote = vm::deleteLocalQuickNote,
                    onSendNoteToApp = { text ->
                        ShortcutLauncher.saveQuickNote(this@SpotLightOverlayService, text)
                        tearDownAndStop()
                    },
                    onOpenNotesApp = {
                        ShortcutLauncher.openNotesApp(this@SpotLightOverlayService)
                        tearDownAndStop()
                    },
                    onContactCall = { contact ->
                        ShortcutLauncher.dialNumber(this@SpotLightOverlayService, contact.phoneNumber)
                        tearDownAndStop()
                    },
                    onContactWhatsApp = { contact ->
                        ShortcutLauncher.openWhatsApp(this@SpotLightOverlayService, contact.phoneNumber)
                        tearDownAndStop()
                    },
                    onContactSms = { contact ->
                        ShortcutLauncher.sendSms(this@SpotLightOverlayService, contact.phoneNumber)
                        tearDownAndStop()
                    },
                    onClipboardAction = { suggestion ->
                        when (suggestion.kind) {
                            ClipboardKind.URL -> ShortcutLauncher.openUrl(this@SpotLightOverlayService, suggestion.rawText)
                            ClipboardKind.PHONE -> ShortcutLauncher.dialNumber(this@SpotLightOverlayService, suggestion.rawText)
                            ClipboardKind.TEXT -> ShortcutLauncher.launchAi(this@SpotLightOverlayService, state.settings.aiProvider, suggestion.rawText)
                        }
                        vm.dismissClipboard()
                        tearDownAndStop()
                    },
                    onClipboardDismiss = vm::dismissClipboard,
                    onSelectFinish = vm::setFinish,
                    onSelectLayout = vm::setLayoutStyle,
                    onToggleFilesEnabled = vm::setFilesEnabled,
                    onToggleMediaEnabled = vm::setMediaEnabled,
                    onToggleContactsEnabled = vm::setContactsEnabled,
                    onToggleClipboardEnabled = vm::setClipboardSuggestionsEnabled,
                    onToggleAutoOpenEnabled = vm::setAutoOpenSingleApp,
                    onSelectAiProvider = vm::setAiProvider,
                    onSelectSearchProvider = vm::setSearchProvider,
                    onToggleLensShortcut = vm::setShowLensShortcut,
                    onToggleSongShortcut = vm::setShowSongShortcut,
                    onRequestMediaPermission = {
                        val intent = SpotlightActivity.createLaunchIntent(
                            context = this@SpotLightOverlayService,
                            requestPermission = SpotlightActivity.PERMISSION_MEDIA,
                        )
                        tearDownAndStop()
                        try {
                            startActivity(intent)
                        } catch (_: Throwable) {
                        }
                    },
                    onRequestContactsPermission = {
                        val intent = SpotlightActivity.createLaunchIntent(
                            context = this@SpotLightOverlayService,
                            requestPermission = SpotlightActivity.PERMISSION_CONTACTS,
                        )
                        tearDownAndStop()
                        try {
                            startActivity(intent)
                        } catch (_: Throwable) {
                        }
                    },
                    onOpenAssistantSettings = {
                        ShortcutLauncher.openDefaultAssistantSettings(this@SpotLightOverlayService)
                        tearDownAndStop()
                    },
                    onOpenAllFilesAccess = {
                        ShortcutLauncher.openAllFilesAccessSettings(this@SpotLightOverlayService)
                        tearDownAndStop()
                    },
                    onOpenOverlayPermission = {
                        ShortcutLauncher.openOverlayPermissionSettings(this@SpotLightOverlayService)
                        tearDownAndStop()
                    },
                )
            }
        }

        container.addView(
            composeView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )

        val params = createOverlayLayoutParams()
        try {
            wm.addView(container, params)
            rootView = container
            isShowing = true
            lifecycleOwner.onStartResume()
            if (vm.uiState.value.settings.clipboardSuggestionsEnabled) {
                container.post {
                    vm.updateClipboard(ShortcutLauncher.readClipboardSuggestion(this))
                }
            }
            showIme()
        } catch (_: Throwable) {
            blurApplyFailed = true
            crossWindowBlurEnabled = false
            // Fallback once without FLAG_BLUR_BEHIND in case OEM rejects blur flag on overlay
            try {
                params.flags = params.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
                params.blurBehindRadius = 0
                wm.addView(container, params)
                rootView = container
                isShowing = true
                lifecycleOwner.onStartResume()
                showIme()
            } catch (_: Throwable) {
                lifecycleOwner.onDestroy()
                owner = null
                viewModel = null
                stopSelf()
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun createOverlayLayoutParams(): WindowManager.LayoutParams {
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_DIM_BEHIND or
                WindowManager.LayoutParams.FLAG_BLUR_BEHIND,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            dimAmount = 0.10f
            blurBehindRadius = SpotLightMotion.BackdropBlurRadiusPx
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE or
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
            windowAnimations = 0
            fitInsetsTypes = 0
            title = "SpotLightOverlay"
        }

        // Request highest display refresh rate (120Hz) for crisp overlay motion
        try {
            val dm = getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
            val display = dm?.getDisplay(Display.DEFAULT_DISPLAY)
            if (display != null) {
                val current = display.mode
                val modes = display.supportedModes
                val best = modes
                    .filter {
                        it.physicalWidth == current.physicalWidth &&
                            it.physicalHeight == current.physicalHeight
                    }
                    .maxByOrNull { it.refreshRate }
                    ?: modes.maxByOrNull { it.refreshRate }
                if (best != null) {
                    params.preferredDisplayModeId = best.modeId
                    params.preferredRefreshRate = best.refreshRate
                }
            }
        } catch (_: RuntimeException) {
        }

        return params
    }

    private fun showIme() {
        val view = rootView ?: return
        view.post {
            view.requestFocus()
            val target = view.findFocus() ?: view
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.showSoftInput(target, InputMethodManager.SHOW_IMPLICIT)
        }
    }

    private fun hideIme() {
        val view = rootView ?: return
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(view.windowToken, 0)
    }

    private fun dismissOverlayAnimated() {
        if (!isShowing) return
        hideIme()
        isOverlayVisible = false
    }

    private fun tearDownAndStop() {
        tearDownOverlay()
        stopSelf()
    }

    private fun tearDownOverlay() {
        if (!isShowing && rootView == null && owner == null) return
        isShowing = false
        try {
            windowManager?.removeCrossWindowBlurEnabledListener(blurListener)
        } catch (_: RuntimeException) {
        }
        val view = rootView
        rootView = null
        if (view != null) {
            try {
                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                imm?.hideSoftInputFromWindow(view.windowToken, 0)
            } catch (_: Throwable) {
            }
            try {
                windowManager?.removeViewImmediate(view)
            } catch (_: Throwable) {
                try {
                    windowManager?.removeView(view)
                } catch (_: Throwable) {
                }
            }
        }
        owner?.onDestroy()
        owner = null
        viewModel = null
    }

    private class OverlayRootFrameLayout(
        context: Context,
        private val onBackPressed: () -> Unit,
    ) : FrameLayout(context) {
        override fun dispatchKeyEvent(event: KeyEvent): Boolean {
            if (event.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                onBackPressed()
                return true
            }
            return super.dispatchKeyEvent(event)
        }
    }

    private class OverlayLifecycleOwner :
        LifecycleOwner,
        ViewModelStoreOwner,
        SavedStateRegistryOwner {

        private val registry = LifecycleRegistry(this)
        private val savedStateController = SavedStateRegistryController.create(this)
        override val viewModelStore: ViewModelStore = ViewModelStore()

        override val lifecycle: Lifecycle
            get() = registry

        override val savedStateRegistry: SavedStateRegistry
            get() = savedStateController.savedStateRegistry

        fun onCreate() {
            savedStateController.performAttach()
            savedStateController.performRestore(null)
            registry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        }

        fun onStartResume() {
            registry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }

        fun onDestroy() {
            if (registry.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                registry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            }
            if (registry.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                registry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
            }
            if (registry.currentState.isAtLeast(Lifecycle.State.CREATED)) {
                registry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
            }
            viewModelStore.clear()
        }
    }

    companion object {
        const val ACTION_SHOW = "com.portfolio.spotlight.action.SHOW_OVERLAY"
        const val ACTION_TOGGLE = "com.portfolio.spotlight.action.TOGGLE_OVERLAY"
        const val ACTION_HIDE = "com.portfolio.spotlight.action.HIDE_OVERLAY"

        fun createShowIntent(context: Context): Intent =
            Intent(context, SpotLightOverlayService::class.java).setAction(ACTION_SHOW)

        fun createToggleIntent(context: Context): Intent =
            Intent(context, SpotLightOverlayService::class.java).setAction(ACTION_TOGGLE)
    }
}
