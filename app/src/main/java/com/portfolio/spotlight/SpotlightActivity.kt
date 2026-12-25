package com.portfolio.spotlight

import android.Manifest
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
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
import com.portfolio.spotlight.ui.theme.SpotLightSkins

class SpotlightActivity : ComponentActivity() {

    private val viewModel: SpotLightViewModel by viewModels()
    private var launchGeneration by mutableIntStateOf(1)
    private var isOverlayVisible by mutableStateOf(true)
    private var resetOnNextResume = false
    private var torchCameraId: String? = null
    private var torchCallbackRegistered = false
    private val mainHandler = Handler(Looper.getMainLooper())

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            val trackedId = torchCameraId
            if (trackedId == null || cameraId == trackedId) {
                viewModel.setTorchEnabled(enabled)
            }
        }

        override fun onTorchModeUnavailable(cameraId: String) {
            if (torchCameraId == null || cameraId == torchCameraId) {
                viewModel.setTorchEnabled(false)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requestHighRefreshRate()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        torchCameraId = ShortcutLauncher.findTorchCameraId(this)

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    val current = viewModel.uiState.value
                    when {
                        current.showSettings -> viewModel.setShowSettings(false)
                        else -> parkOverlay(resetState = true)
                    }
                }
            },
        )

        setContent {
            val state by viewModel.uiState.collectAsState()
            val skin = SpotLightSkins.forFinish(state.settings.finish)

            LaunchedEffect(skin.isLight) {
                val controller = WindowInsetsControllerCompat(window, window.decorView)
                controller.isAppearanceLightStatusBars = skin.isLight
                controller.isAppearanceLightNavigationBars = skin.isLight
            }

            LaunchedEffect(Unit) {
                viewModel.autoLaunchEvents.collect { app ->
                    if (isOverlayVisible) {
                        viewModel.recordAppLaunch(app)
                        ShortcutLauncher.launchApp(this@SpotlightActivity, app)
                        viewModel.resetForNewLaunch()
                        parkOverlay(resetState = true)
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

            SpotLightScreen(
                state = state,
                fileMediaRepo = viewModel.fileMediaRepo,
                launchGeneration = launchGeneration,
                isOverlayVisible = isOverlayVisible,
                onExitAnimationFinished = { parkOverlay(resetState = true) },
                onDismiss = { parkOverlay(resetState = true) },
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
                            parkOverlay(resetState = true)
                        }
                        smart is SmartAnswer.QuickNoteAnswer -> {
                            if (smart.noteText.isNotBlank()) {
                                viewModel.saveLocalQuickNote(smart.noteText)
                            } else {
                                ShortcutLauncher.openNotesApp(this)
                                parkOverlay(resetState = true)
                            }
                        }
                        smart is SmartAnswer.HardwareActionAnswer -> {
                            if (smart.actionType == HardwareActionType.FLASHLIGHT) {
                                val next = ShortcutLauncher.toggleFlashlight(this, state.torchEnabled)
                                viewModel.setTorchEnabled(next)
                            } else {
                                ShortcutLauncher.openHardwareSetting(this, smart.actionType)
                                parkOverlay(resetState = true)
                            }
                        }
                        smart != null -> {
                            if (smart.copyValue.isNotBlank()) {
                                ShortcutLauncher.copyToClipboard(this, "SpotLight", smart.copyValue)
                                viewModel.notifyCopied(smart.copyValue)
                            }
                        }
                        firstApp != null -> {
                            viewModel.recordAppLaunch(firstApp)
                            ShortcutLauncher.launchApp(this, firstApp)
                            parkOverlay(resetState = true)
                        }
                        state.query.isNotBlank() -> {
                            ShortcutLauncher.launchWebSearch(this, state.settings.searchProvider, state.query)
                            parkOverlay(resetState = true)
                        }
                    }
                },
                onSelectScope = viewModel::selectScope,
                onToggleIslandExpanded = viewModel::toggleIslandExpanded,
                onSetShowSettings = viewModel::setShowSettings,
                onAppClick = { app ->
                    viewModel.recordAppLaunch(app)
                    ShortcutLauncher.launchApp(this, app)
                    parkOverlay(resetState = true)
                },
                onAiClick = {
                    if (ShortcutLauncher.launchAi(this, state.settings.aiProvider, state.query)) {
                        parkOverlay(resetState = true)
                    }
                },
                onSearchClick = {
                    if (ShortcutLauncher.launchWebSearch(this, state.settings.searchProvider, state.query)) {
                        parkOverlay(resetState = true)
                    }
                },
                onLensClick = {
                    if (ShortcutLauncher.launchGoogleLens(this)) {
                        parkOverlay(resetState = true)
                    }
                },
                onVoiceClick = {
                    if (ShortcutLauncher.launchVoiceSearch(this)) {
                        parkOverlay(resetState = true)
                    }
                },
                onSongClick = {
                    if (ShortcutLauncher.launchSongSearch(this)) {
                        parkOverlay(resetState = true)
                    }
                },
                onOpenFile = { file ->
                    ShortcutLauncher.openFile(this, file.uri, file.mimeType)
                    parkOverlay(resetState = true)
                },
                onShareFile = { file ->
                    ShortcutLauncher.shareFile(this, file.uri, file.mimeType)
                },
                onOpenMedia = { media ->
                    ShortcutLauncher.openFile(this, media.uri, media.mimeType)
                    parkOverlay(resetState = true)
                },
                onShareMedia = { media ->
                    ShortcutLauncher.shareFile(this, media.uri, media.mimeType)
                },
                onCopyAnswer = { value ->
                    if (value.isNotBlank()) {
                        ShortcutLauncher.copyToClipboard(this, "SpotLight", value)
                        viewModel.notifyCopied(value)
                    }
                },
                onSwapCurrency = viewModel::toggleCurrencySwap,
                onSelectTipSplit = viewModel::setTipSplitDivisor,
                onRegenerateTool = viewModel::regenerateQuickTool,
                onOpenCalculator = {
                    val calcIntent = Intent.makeMainSelectorActivity(
                        Intent.ACTION_MAIN,
                        Intent.CATEGORY_APP_CALCULATOR,
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    try {
                        startActivity(calcIntent)
                        parkOverlay(resetState = true)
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
                        parkOverlay(resetState = true)
                    } catch (_: RuntimeException) {
                        try {
                            startActivity(fallback)
                            parkOverlay(resetState = true)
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
                        parkOverlay(resetState = true)
                    }
                },
                onTimerAlarmAction = { answer ->
                    if (answer.isTimer) {
                        ShortcutLauncher.startTimer(this, answer.durationSeconds, answer.label)
                    } else {
                        ShortcutLauncher.setAlarm(this, answer.hour24, answer.minute, answer.label)
                    }
                    parkOverlay(resetState = true)
                },
                onStartTimerPreset = { seconds ->
                    val label = "${SmartAnswerEngine.formatTimerDuration(seconds)} Timer"
                    ShortcutLauncher.startTimer(this, seconds, label)
                    parkOverlay(resetState = true)
                },
                onSetAlarmPreset = { hour, minute ->
                    ShortcutLauncher.setAlarm(this, hour, minute, "SpotLight Alarm")
                    parkOverlay(resetState = true)
                },
                onOpenClock = {
                    ShortcutLauncher.openClockApp(this)
                    parkOverlay(resetState = true)
                },
                onSaveLocalNote = viewModel::saveLocalQuickNote,
                onDeleteLocalNote = viewModel::deleteLocalQuickNote,
                onSendNoteToApp = { text ->
                    ShortcutLauncher.saveQuickNote(this, text)
                    parkOverlay(resetState = true)
                },
                onOpenNotesApp = {
                    ShortcutLauncher.openNotesApp(this)
                    parkOverlay(resetState = true)
                },
                onContactCall = { contact ->
                    ShortcutLauncher.dialNumber(this, contact.phoneNumber)
                    parkOverlay(resetState = true)
                },
                onContactWhatsApp = { contact ->
                    ShortcutLauncher.openWhatsApp(this, contact.phoneNumber)
                    parkOverlay(resetState = true)
                },
                onContactSms = { contact ->
                    ShortcutLauncher.sendSms(this, contact.phoneNumber)
                    parkOverlay(resetState = true)
                },
                onClipboardAction = { suggestion ->
                    when (suggestion.kind) {
                        ClipboardKind.URL -> ShortcutLauncher.openUrl(this, suggestion.rawText)
                        ClipboardKind.PHONE -> ShortcutLauncher.dialNumber(this, suggestion.rawText)
                        ClipboardKind.TEXT -> ShortcutLauncher.launchAi(this, state.settings.aiProvider, suggestion.rawText)
                    }
                    viewModel.dismissClipboard()
                    parkOverlay(resetState = true)
                },
                onClipboardDismiss = viewModel::dismissClipboard,
                onSelectFinish = viewModel::setFinish,
                onSelectLayout = viewModel::setLayoutStyle,
                onToggleFilesEnabled = viewModel::setFilesEnabled,
                onToggleMediaEnabled = viewModel::setMediaEnabled,
                onToggleContactsEnabled = viewModel::setContactsEnabled,
                onToggleClipboardEnabled = viewModel::setClipboardSuggestionsEnabled,
                onToggleAutoOpenEnabled = viewModel::setAutoOpenSingleApp,
                onToggleRecentApps = viewModel::setShowRecentApps,
                onClearRecentApps = viewModel::clearRecentApps,
                onSelectAiProvider = viewModel::setAiProvider,
                onSelectSearchProvider = viewModel::setSearchProvider,
                onToggleLensShortcut = viewModel::setShowLensShortcut,
                onToggleSongShortcut = viewModel::setShowSongShortcut,
                onRequestMediaPermission = {
                    resetOnNextResume = false
                    val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        arrayOf(
                            Manifest.permission.READ_MEDIA_IMAGES,
                            Manifest.permission.READ_MEDIA_VIDEO,
                        )
                    } else {
                        arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
                    }
                    mediaPermissionLauncher.launch(perms)
                },
                onRequestContactsPermission = {
                    resetOnNextResume = false
                    contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                },
                onOpenAssistantSettings = {
                    resetOnNextResume = false
                    ShortcutLauncher.openDefaultAssistantSettings(this)
                },
                onOpenAllFilesAccess = {
                    resetOnNextResume = false
                    ShortcutLauncher.openAllFilesAccessSettings(this)
                },
            )
        }
    }

    override fun onStart() {
        super.onStart()
        registerTorchSync()
    }

    override fun onStop() {
        super.onStop()
        unregisterTorchSync()
        isOverlayVisible = false
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            if (viewModel.uiState.value.settings.clipboardSuggestionsEnabled) {
                viewModel.updateClipboard(ShortcutLauncher.readClipboardSuggestion(this))
            } else {
                viewModel.updateClipboard(null)
            }
            if (isOverlayVisible && !viewModel.uiState.value.showSettings) {
                showIme()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        resetOnNextResume = false
        viewModel.resetForNewLaunch()
        isOverlayVisible = true
        launchGeneration++
        if (hasWindowFocus()) {
            showIme()
        }
    }

    override fun onResume() {
        super.onResume()
        if (resetOnNextResume) {
            resetOnNextResume = false
            viewModel.resetForNewLaunch()
        }
        if (!isOverlayVisible) {
            isOverlayVisible = true
            launchGeneration++
        }
        viewModel.refreshAppsAndPermissions(forceReloadApps = false)
        if (hasWindowFocus() && !viewModel.uiState.value.showSettings) {
            showIme()
        }
    }

    private fun registerTorchSync() {
        if (torchCallbackRegistered) return
        val cameraManager = getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
        try {
            cameraManager.registerTorchCallback(torchCallback, mainHandler)
            torchCallbackRegistered = true
        } catch (_: Throwable) {
        }
    }

    private fun unregisterTorchSync() {
        if (!torchCallbackRegistered) return
        val cameraManager = getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
        try {
            cameraManager.unregisterTorchCallback(torchCallback)
        } catch (_: Throwable) {
        } finally {
            torchCallbackRegistered = false
        }
    }

    private fun showIme() {
        window.decorView.post {
            if (hasWindowFocus() && isOverlayVisible && !viewModel.uiState.value.showSettings) {
                WindowInsetsControllerCompat(window, window.decorView).show(WindowInsetsCompat.Type.ime())
            }
        }
    }

    private fun hideIme() {
        WindowInsetsControllerCompat(window, window.decorView).hide(WindowInsetsCompat.Type.ime())
    }

    private fun parkOverlay(resetState: Boolean) {
        resetOnNextResume = resetState
        isOverlayVisible = false
        hideIme()
        moveTaskToBack(true)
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
        fun createLaunchIntent(context: Context): Intent =
            Intent(context, SpotlightActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
    }
}
