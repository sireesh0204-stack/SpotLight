package com.portfolio.spotlight

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.CalendarContract
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.portfolio.spotlight.data.ShortcutLauncher
import com.portfolio.spotlight.domain.SmartAnswerEngine
import com.portfolio.spotlight.model.ClipboardKind
import com.portfolio.spotlight.model.HardwareActionType
import com.portfolio.spotlight.model.SearchScope
import com.portfolio.spotlight.model.SmartAnswer
import com.portfolio.spotlight.ui.SpotLightScreen
import com.portfolio.spotlight.ui.SpotLightViewModel
import com.portfolio.spotlight.ui.motion.SpotLightMotion
import java.util.function.Consumer

class SpotlightActivity : ComponentActivity() {

    private val viewModel: SpotLightViewModel by viewModels()
    private var blurApplyFailed = false
    private var crossWindowBlurEnabled by mutableStateOf(true)
    private var launchGeneration by mutableIntStateOf(1)
    private var isOverlayVisible by mutableStateOf(true)
    private var pendingPermissionRequest by mutableStateOf<String?>(null)
    private val blurListener = Consumer<Boolean> { enabled ->
        crossWindowBlurEnabled = enabled && !blurApplyFailed
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        suppressActivityTransition(isOpen = true)
        window.setWindowAnimations(R.style.SpotLightNoWindowAnimation)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                setTranslucent(true)
            }
        } catch (_: Throwable) {
        }
        requestHighRefreshRate()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        handleIncomingExtras(intent)

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    val current = viewModel.uiState.value
                    when {
                        current.showSettings -> viewModel.setShowSettings(false)
                        else -> dismissOverlayAnimated()
                    }
                }
            },
        )
        crossWindowBlurEnabled = try {
            windowManager.isCrossWindowBlurEnabled
        } catch (_: RuntimeException) {
            false
        }
        try {
            windowManager.addCrossWindowBlurEnabledListener(mainExecutor, blurListener)
        } catch (_: RuntimeException) {
        }

        setContent {
            val state by viewModel.uiState.collectAsState()

            LaunchedEffect(Unit) {
                viewModel.autoLaunchEvents.collect { app ->
                    if (isOverlayVisible) {
                        ShortcutLauncher.launchApp(this@SpotlightActivity, app)
                        viewModel.resetForNewLaunch()
                        finishOverlay()
                    }
                }
            }

            val mediaPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions(),
            ) {
                viewModel.refreshAppsAndPermissions()
                if (state.query.isNotBlank()) {
                    viewModel.selectScope(SearchScope.MEDIA)
                }
            }

            val contactsPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission(),
            ) {
                viewModel.refreshAppsAndPermissions()
                if (state.query.isNotBlank()) {
                    viewModel.onQueryChange(state.query)
                }
            }

            LaunchedEffect(pendingPermissionRequest) {
                when (pendingPermissionRequest) {
                    PERMISSION_MEDIA -> {
                        pendingPermissionRequest = null
                        val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            arrayOf(
                                Manifest.permission.READ_MEDIA_IMAGES,
                                Manifest.permission.READ_MEDIA_VIDEO,
                            )
                        } else {
                            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
                        }
                        mediaPermissionLauncher.launch(perms)
                    }
                    PERMISSION_CONTACTS -> {
                        pendingPermissionRequest = null
                        contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                    }
                }
            }

            SpotLightScreen(
                state = state,
                fileMediaRepo = viewModel.fileMediaRepo,
                isCrossWindowBlurEnabled = crossWindowBlurEnabled,
                launchGeneration = launchGeneration,
                isOverlayVisible = isOverlayVisible,
                onExitAnimationFinished = { parkOverlay() },
                onDismiss = { dismissOverlayAnimated() },
                onQueryChange = viewModel::onQueryChange,
                onSubmitQuery = {
                    val smart = state.smartAnswer
                    val firstApp = state.matchedApps.firstOrNull()
                    when {
                        smart is SmartAnswer.TimerAlarmAnswer -> {
                            if (smart.isTimer) {
                                ShortcutLauncher.startTimer(this, smart.durationSeconds, smart.label)
                            } else {
                                ShortcutLauncher.setAlarm(this, smart.hour24, smart.minute, smart.label)
                            }
                            finishOverlay()
                        }
                        smart is SmartAnswer.QuickNoteAnswer -> {
                            if (smart.noteText.isNotBlank()) {
                                viewModel.saveLocalQuickNote(smart.noteText)
                            } else {
                                ShortcutLauncher.openNotesApp(this)
                                finishOverlay()
                            }
                        }
                        smart is SmartAnswer.HardwareActionAnswer -> {
                            if (smart.actionType == HardwareActionType.FLASHLIGHT) {
                                val next = ShortcutLauncher.toggleFlashlight(this, state.torchEnabled)
                                viewModel.setTorchEnabled(next)
                            } else {
                                ShortcutLauncher.openHardwareSetting(this, smart.actionType)
                                finishOverlay()
                            }
                        }
                        smart != null -> {
                            ShortcutLauncher.copyToClipboard(this, "SpotLight", smart.copyValue)
                            viewModel.notifyCopied(smart.copyValue)
                        }
                        firstApp != null -> {
                            ShortcutLauncher.launchApp(this, firstApp)
                            finishOverlay()
                        }
                        state.query.isNotBlank() -> {
                            ShortcutLauncher.launchWebSearch(this, state.settings.searchProvider, state.query)
                            finishOverlay()
                        }
                    }
                },
                onSelectScope = viewModel::selectScope,
                onToggleIslandExpanded = viewModel::toggleIslandExpanded,
                onSetShowSettings = viewModel::setShowSettings,
                onAppClick = { app ->
                    ShortcutLauncher.launchApp(this, app)
                    finishOverlay()
                },
                onAiClick = {
                    ShortcutLauncher.launchAi(this, state.settings.aiProvider, state.query)
                    finishOverlay()
                },
                onSearchClick = {
                    ShortcutLauncher.launchWebSearch(this, state.settings.searchProvider, state.query)
                    finishOverlay()
                },
                onLensClick = {
                    ShortcutLauncher.launchGoogleLens(this)
                    finishOverlay()
                },
                onSongClick = {
                    ShortcutLauncher.launchSongSearch(this)
                    finishOverlay()
                },
                onOpenFile = { file ->
                    ShortcutLauncher.openFile(this, file.uri, file.mimeType)
                    finishOverlay()
                },
                onShareFile = { file ->
                    ShortcutLauncher.shareFile(this, file.uri, file.mimeType)
                },
                onOpenMedia = { media ->
                    ShortcutLauncher.openFile(this, media.uri, media.mimeType)
                    finishOverlay()
                },
                onShareMedia = { media ->
                    ShortcutLauncher.shareFile(this, media.uri, media.mimeType)
                },
                onCopyAnswer = { value ->
                    ShortcutLauncher.copyToClipboard(this, "SpotLight", value)
                    viewModel.notifyCopied(value)
                },
                onSwapCurrency = viewModel::toggleCurrencySwap,
                onSelectTipSplit = viewModel::setTipSplitDivisor,
                onOpenCalculator = {
                    val calcIntent = Intent.makeMainSelectorActivity(
                        Intent.ACTION_MAIN,
                        Intent.CATEGORY_APP_CALCULATOR,
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    try {
                        startActivity(calcIntent)
                        finishOverlay()
                    } catch (_: RuntimeException) {
                    }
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
                        finishOverlay()
                    } catch (_: RuntimeException) {
                        try {
                            startActivity(fallback)
                            finishOverlay()
                        } catch (_: RuntimeException) {
                        }
                    }
                },
                onHardwareAction = { type ->
                    if (type == HardwareActionType.FLASHLIGHT) {
                        val next = ShortcutLauncher.toggleFlashlight(this, state.torchEnabled)
                        viewModel.setTorchEnabled(next)
                    } else {
                        ShortcutLauncher.openHardwareSetting(this, type)
                        finishOverlay()
                    }
                },
                onTimerAlarmAction = { answer ->
                    if (answer.isTimer) {
                        ShortcutLauncher.startTimer(this, answer.durationSeconds, answer.label)
                    } else {
                        ShortcutLauncher.setAlarm(this, answer.hour24, answer.minute, answer.label)
                    }
                    finishOverlay()
                },
                onStartTimerPreset = { seconds ->
                    val label = "${SmartAnswerEngine.formatTimerDuration(seconds)} Timer"
                    ShortcutLauncher.startTimer(this, seconds, label)
                    finishOverlay()
                },
                onSetAlarmPreset = { hour, minute ->
                    ShortcutLauncher.setAlarm(this, hour, minute, "SpotLight Alarm")
                    finishOverlay()
                },
                onOpenClock = {
                    ShortcutLauncher.openClockApp(this)
                    finishOverlay()
                },
                onSaveLocalNote = viewModel::saveLocalQuickNote,
                onDeleteLocalNote = viewModel::deleteLocalQuickNote,
                onSendNoteToApp = { text ->
                    ShortcutLauncher.saveQuickNote(this, text)
                    finishOverlay()
                },
                onOpenNotesApp = {
                    ShortcutLauncher.openNotesApp(this)
                    finishOverlay()
                },
                onContactCall = { contact ->
                    ShortcutLauncher.dialNumber(this, contact.phoneNumber)
                    finishOverlay()
                },
                onContactWhatsApp = { contact ->
                    ShortcutLauncher.openWhatsApp(this, contact.phoneNumber)
                    finishOverlay()
                },
                onContactSms = { contact ->
                    ShortcutLauncher.sendSms(this, contact.phoneNumber)
                    finishOverlay()
                },
                onClipboardAction = { suggestion ->
                    when (suggestion.kind) {
                        ClipboardKind.URL -> ShortcutLauncher.openUrl(this, suggestion.rawText)
                        ClipboardKind.PHONE -> ShortcutLauncher.dialNumber(this, suggestion.rawText)
                        ClipboardKind.TEXT -> ShortcutLauncher.launchAi(this, state.settings.aiProvider, suggestion.rawText)
                    }
                    viewModel.dismissClipboard()
                    finishOverlay()
                },
                onClipboardDismiss = viewModel::dismissClipboard,
                onSelectFinish = viewModel::setFinish,
                onSelectLayout = viewModel::setLayoutStyle,
                onToggleFilesEnabled = viewModel::setFilesEnabled,
                onToggleMediaEnabled = viewModel::setMediaEnabled,
                onToggleContactsEnabled = viewModel::setContactsEnabled,
                onToggleClipboardEnabled = viewModel::setClipboardSuggestionsEnabled,
                onToggleAutoOpenEnabled = viewModel::setAutoOpenSingleApp,
                onSelectAiProvider = viewModel::setAiProvider,
                onSelectSearchProvider = viewModel::setSearchProvider,
                onToggleLensShortcut = viewModel::setShowLensShortcut,
                onToggleSongShortcut = viewModel::setShowSongShortcut,
                onRequestMediaPermission = {
                    pendingPermissionRequest = PERMISSION_MEDIA
                },
                onRequestContactsPermission = {
                    pendingPermissionRequest = PERMISSION_CONTACTS
                },
                onOpenAssistantSettings = {
                    ShortcutLauncher.openDefaultAssistantSettings(this)
                },
                onOpenAllFilesAccess = {
                    ShortcutLauncher.openAllFilesAccessSettings(this)
                },
                onOpenOverlayPermission = {
                    ShortcutLauncher.openOverlayPermissionSettings(this)
                },
            )
        }

        // Apply live window blur only after setContent installs PhoneWindow.mDecor (BUG-001)
        try {
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            window.attributes = window.attributes.apply {
                blurBehindRadius = SpotLightMotion.BackdropBlurRadiusPx
            }
        } catch (_: RuntimeException) {
            blurApplyFailed = true
            crossWindowBlurEnabled = false
        }
    }

    private fun handleIncomingExtras(intent: Intent?) {
        intent?.getStringExtra(EXTRA_REQUEST_PERMISSION)?.let { req ->
            pendingPermissionRequest = req
        }
        intent?.getStringExtra(EXTRA_TOAST_MESSAGE)?.let { msg ->
            if (msg.isNotBlank()) {
                viewModel.showToast(msg)
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            if (viewModel.uiState.value.settings.clipboardSuggestionsEnabled) {
                viewModel.updateClipboard(ShortcutLauncher.readClipboardSuggestion(this))
            } else {
                viewModel.updateClipboard(null)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        suppressActivityTransition(isOpen = true)
        viewModel.resetForNewLaunch()
        handleIncomingExtras(intent)
        isOverlayVisible = true
        launchGeneration++
        showIme()
    }

    override fun onResume() {
        super.onResume()
        if (!isOverlayVisible) {
            suppressActivityTransition(isOpen = true)
            isOverlayVisible = true
            launchGeneration++
        }
        viewModel.refreshAppsAndPermissions(forceReloadApps = false)
        showIme()
    }

    override fun onDestroy() {
        try {
            windowManager.removeCrossWindowBlurEnabledListener(blurListener)
        } catch (_: RuntimeException) {
        }
        super.onDestroy()
    }

    private fun showIme() {
        window.decorView.post {
            WindowInsetsControllerCompat(window, window.decorView).show(WindowInsetsCompat.Type.ime())
        }
    }

    private fun hideIme() {
        WindowInsetsControllerCompat(window, window.decorView).hide(WindowInsetsCompat.Type.ime())
    }

    private fun dismissOverlayAnimated() {
        hideIme()
        isOverlayVisible = false
    }

    private fun parkOverlay() {
        hideIme()
        moveTaskToBack(true)
        suppressActivityTransition(isOpen = false)
    }

    private fun finishOverlay() {
        parkOverlay()
    }

    private fun suppressActivityTransition(isOpen: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(
                if (isOpen) OVERRIDE_TRANSITION_OPEN else OVERRIDE_TRANSITION_CLOSE,
                0,
                0,
            )
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }

    private fun requestHighRefreshRate() {
        try {
            val activeDisplay = display ?: return
            val currentMode = activeDisplay.mode
            val modes = activeDisplay.supportedModes
            val bestMode = modes
                .filter {
                    it.physicalWidth == currentMode.physicalWidth &&
                        it.physicalHeight == currentMode.physicalHeight
                }
                .maxByOrNull { it.refreshRate }
                ?: modes.maxByOrNull { it.refreshRate }
                ?: return
            window.attributes = window.attributes.apply {
                preferredDisplayModeId = bestMode.modeId
                preferredRefreshRate = bestMode.refreshRate
            }
        } catch (_: RuntimeException) {
        }
    }

    companion object {
        const val EXTRA_REQUEST_PERMISSION = "extra_request_permission"
        const val EXTRA_TOAST_MESSAGE = "extra_toast_message"
        const val PERMISSION_MEDIA = "media"
        const val PERMISSION_CONTACTS = "contacts"

        fun createLaunchIntent(
            context: Context,
            requestPermission: String? = null,
            toastMessage: String? = null,
        ): Intent = Intent(context, SpotlightActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP,
            )
            if (requestPermission != null) putExtra(EXTRA_REQUEST_PERMISSION, requestPermission)
            if (toastMessage != null) putExtra(EXTRA_TOAST_MESSAGE, toastMessage)
        }
    }
}
