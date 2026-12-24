package com.portfolio.spotlight.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.portfolio.spotlight.R
import com.portfolio.spotlight.data.FileMediaRepository
import com.portfolio.spotlight.model.AiProvider
import com.portfolio.spotlight.model.AppItem
import com.portfolio.spotlight.model.ClipboardSuggestion
import com.portfolio.spotlight.model.ContactItem
import com.portfolio.spotlight.model.FileItem
import com.portfolio.spotlight.model.GlassFinish
import com.portfolio.spotlight.model.HardwareActionType
import com.portfolio.spotlight.model.LayoutStyle
import com.portfolio.spotlight.model.MediaItem
import com.portfolio.spotlight.model.SearchProvider
import com.portfolio.spotlight.model.SearchScope
import com.portfolio.spotlight.model.SmartAnswer
import com.portfolio.spotlight.ui.components.ActiveAiSearchRow
import com.portfolio.spotlight.ui.components.ClipboardQuickChip
import com.portfolio.spotlight.ui.components.CompactIslandAppRibbon
import com.portfolio.spotlight.ui.components.CompactSmartAnswerRibbon
import com.portfolio.spotlight.ui.components.ContactQuickStrip
import com.portfolio.spotlight.ui.components.FilesResultPanel
import com.portfolio.spotlight.ui.components.FramelessAppGridPanel
import com.portfolio.spotlight.ui.components.HeroSearchBar
import com.portfolio.spotlight.ui.components.HomeAppsExcludePicker
import com.portfolio.spotlight.ui.components.IslandAiSearchOrbs
import com.portfolio.spotlight.ui.components.IslandLaunchOrbs
import com.portfolio.spotlight.ui.components.LaunchShortcutTilesRow
import com.portfolio.spotlight.ui.components.MediaResultPanel
import com.portfolio.spotlight.ui.components.ScopeSwitcherRow
import com.portfolio.spotlight.ui.components.SettingsSheet
import com.portfolio.spotlight.ui.components.SmartAnswerHeroCard
import com.portfolio.spotlight.ui.glass.LiquidGlassPill
import com.portfolio.spotlight.ui.glass.LocalAuroraTimeProvider
import com.portfolio.spotlight.ui.motion.SpotLightMotion
import com.portfolio.spotlight.ui.theme.LocalSpotLightSkin
import com.portfolio.spotlight.ui.theme.SpotLightSkins
import com.portfolio.spotlight.ui.theme.SpotLightSpacing
import com.portfolio.spotlight.ui.theme.SpotLightTypography

@Composable
fun SpotLightScreen(
    state: SpotLightUiState,
    fileMediaRepo: FileMediaRepository,
    isCrossWindowBlurEnabled: Boolean = true,
    launchGeneration: Int = 0,
    isOverlayVisible: Boolean = true,
    onExitAnimationFinished: () -> Unit = {},
    onDismiss: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSubmitQuery: () -> Unit,
    onSelectScope: (SearchScope) -> Unit,
    onToggleIslandExpanded: () -> Unit,
    onSetShowSettings: (Boolean) -> Unit,
    onSetShowHomePicker: (Boolean) -> Unit,
    onAppClick: (AppItem) -> Unit,
    onAiClick: () -> Unit,
    onSearchClick: () -> Unit,
    onLensClick: () -> Unit,
    onSongClick: () -> Unit,
    onOpenFile: (FileItem) -> Unit,
    onShareFile: (FileItem) -> Unit,
    onOpenMedia: (MediaItem) -> Unit,
    onShareMedia: (MediaItem) -> Unit,
    onCopyAnswer: (String) -> Unit,
    onSwapCurrency: () -> Unit,
    onSelectTipSplit: (Int) -> Unit,
    onOpenCalculator: () -> Unit,
    onOpenCalendar: () -> Unit = {},
    onHardwareAction: (HardwareActionType) -> Unit = {},
    onTimerAlarmAction: (SmartAnswer.TimerAlarmAnswer) -> Unit = {},
    onStartTimerPreset: (Int) -> Unit = {},
    onSetAlarmPreset: (Int, Int) -> Unit = { _, _ -> },
    onOpenClock: () -> Unit = {},
    onSaveLocalNote: (String) -> Unit = {},
    onDeleteLocalNote: (String) -> Unit = {},
    onSendNoteToApp: (String) -> Unit = {},
    onOpenNotesApp: () -> Unit = {},
    onContactCall: (ContactItem) -> Unit = {},
    onContactWhatsApp: (ContactItem) -> Unit = {},
    onContactSms: (ContactItem) -> Unit = {},
    onClipboardAction: (ClipboardSuggestion) -> Unit = {},
    onClipboardDismiss: () -> Unit = {},
    onSelectFinish: (GlassFinish) -> Unit,
    onSelectLayout: (LayoutStyle) -> Unit,
    onToggleFilesEnabled: (Boolean) -> Unit,
    onToggleMediaEnabled: (Boolean) -> Unit,
    onToggleContactsEnabled: (Boolean) -> Unit,
    onToggleClipboardEnabled: (Boolean) -> Unit,
    onToggleAutoOpenEnabled: (Boolean) -> Unit,
    onSelectAiProvider: (AiProvider) -> Unit,
    onSelectSearchProvider: (SearchProvider) -> Unit,
    onToggleLensShortcut: (Boolean) -> Unit,
    onToggleSongShortcut: (Boolean) -> Unit,
    onToggleOffHomeFrequent: (Boolean) -> Unit,
    onToggleHomeExcluded: (String) -> Unit,
    onRequestMediaPermission: () -> Unit,
    onRequestContactsPermission: () -> Unit,
    onOpenAssistantSettings: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onOpenAllFilesAccess: () -> Unit,
) {
    val skin = SpotLightSkins.forFinish(state.settings.finish)
    val focusRequester = remember { FocusRequester() }
    val overlayProgress = remember { Animatable(0f) }
    val auroraTimeState = remember { mutableFloatStateOf(0f) }
    val auroraTimeProvider = remember { { auroraTimeState.floatValue } }

    LaunchedEffect(skin.hasAuroraShader, isOverlayVisible) {
        if (!skin.hasAuroraShader || !isOverlayVisible) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                val dt = if (lastNanos == 0L) {
                    0.016f
                } else {
                    ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.002f, 0.05f)
                }
                lastNanos = frameNanos
                auroraTimeState.floatValue = (auroraTimeState.floatValue + dt * 0.44f) % 10_000f
            }
        }
    }

    LaunchedEffect(launchGeneration, isOverlayVisible) {
        if (isOverlayVisible) {
            overlayProgress.snapTo(0f)
            overlayProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = SpotLightMotion.EnterDurationMs,
                    easing = SpotLightMotion.AquamorphicEasing,
                ),
            )
        } else {
            overlayProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = SpotLightMotion.ExitDurationMs,
                    easing = FastOutSlowInEasing,
                ),
            )
            onExitAnimationFinished()
        }
    }

    LaunchedEffect(launchGeneration, isOverlayVisible, state.showSettings, state.showHomeAppPicker) {
        if (isOverlayVisible && !state.showSettings && !state.showHomeAppPicker) {
            try {
                focusRequester.requestFocus()
            } catch (_: Throwable) {
            }
        }
    }

    val progress = overlayProgress.value.coerceIn(0f, 1f)
    val effectiveScrim = if (isCrossWindowBlurEnabled) {
        skin.backdropScrim
    } else {
        skin.backdropScrim.copy(alpha = if (skin.isLight) 0.78f else 0.72f)
    }.let { it.copy(alpha = it.alpha * progress) }

    CompositionLocalProvider(
        LocalSpotLightSkin provides skin,
        LocalAuroraTimeProvider provides auroraTimeProvider,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (skin.hasEspresso3D) {
                Image(
                    painter = painterResource(R.drawable.espresso_studio_backdrop),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = (if (isCrossWindowBlurEnabled) 0.56f else 0.92f) * progress
                            val bgScale = 1.04f - (0.04f * progress)
                            scaleX = bgScale
                            scaleY = bgScale
                        },
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(effectiveScrim)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            when {
                                state.showHomeAppPicker -> onSetShowHomePicker(false)
                                state.showSettings -> onSetShowSettings(false)
                                else -> onDismiss()
                            }
                        },
                    )
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = SpotLightSpacing.gutter, vertical = 12.dp),
            ) {
            // Copied toast pill at top
            AnimatedVisibility(
                visible = state.copiedToast != null,
                enter = fadeIn(tween(150)) + slideInVertically { -it / 2 },
                exit = fadeOut(tween(150)) + slideOutVertically { -it / 2 },
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                LiquidGlassPill(active = true) {
                    Text(
                        text = state.copiedToast.orEmpty(),
                        style = SpotLightTypography.buttonLabel,
                        color = skin.activePillInk,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }

            val contentModifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = progress
                    val scale = 0.93f + (0.07f * progress)
                    scaleX = scale
                    scaleY = scale
                    translationY = (1f - progress) * SpotLightMotion.EnterOffsetDp.dp.toPx()
                    if (skin.hasEspresso3D) {
                        cameraDistance = 14f * density
                        rotationX = (1f - progress) * 8f
                    }
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )

            when {
                state.showHomeAppPicker -> {
                    HomeAppsExcludePicker(
                        allApps = state.allApps,
                        excludedPackages = state.settings.homeScreenPackages,
                        onTogglePackage = onToggleHomeExcluded,
                        onDone = { onSetShowHomePicker(false) },
                        modifier = contentModifier.align(Alignment.BottomCenter),
                    )
                }

                state.showSettings -> {
                    SettingsSheet(
                        settings = state.settings,
                        hasUsageAccess = state.hasUsageAccess,
                        hasAllFilesAccess = state.hasAllFilesAccess,
                        hasContactsPermission = state.hasContactsPermission,
                        onClose = { onSetShowSettings(false) },
                        onToggleFiles = onToggleFilesEnabled,
                        onToggleMedia = onToggleMediaEnabled,
                        onToggleContacts = onToggleContactsEnabled,
                        onToggleClipboard = onToggleClipboardEnabled,
                        onToggleAutoOpen = onToggleAutoOpenEnabled,
                        onSelectAi = onSelectAiProvider,
                        onSelectSearch = onSelectSearchProvider,
                        onSelectLayout = onSelectLayout,
                        onToggleLens = onToggleLensShortcut,
                        onToggleSong = onToggleSongShortcut,
                        onToggleOffHome = onToggleOffHomeFrequent,
                        onSelectFinish = onSelectFinish,
                        onOpenHomePicker = { onSetShowHomePicker(true) },
                        onOpenAssistantSettings = onOpenAssistantSettings,
                        onRequestContactsPermission = onRequestContactsPermission,
                        onOpenUsageAccess = onOpenUsageAccess,
                        onOpenAllFilesAccess = onOpenAllFilesAccess,
                        modifier = contentModifier.align(Alignment.BottomCenter),
                    )
                }

                else -> {
                    val isTop = state.settings.layoutStyle == LayoutStyle.TOP_CLASSIC
                    val align = if (isTop) Alignment.TopCenter else Alignment.BottomCenter

                    Column(
                        modifier = contentModifier.align(align),
                        verticalArrangement = Arrangement.spacedBy(SpotLightSpacing.panelGap),
                    ) {
                        if (isTop) {
                            HeroSearchBar(
                                query = state.query,
                                focusRequester = focusRequester,
                                showExpandChevron = false,
                                isExpanded = true,
                                onQueryChange = onQueryChange,
                                onSubmit = onSubmitQuery,
                                onVoiceClick = onSongClick,
                                onToggleExpand = onToggleIslandExpanded,
                                onOpenSettings = { onSetShowSettings(true) },
                            )
                            if (state.query.isBlank()) {
                                if (state.settings.clipboardSuggestionsEnabled) {
                                    state.clipboardSuggestion?.let { clip ->
                                        ClipboardQuickChip(
                                            suggestion = clip,
                                            onAction = onClipboardAction,
                                            onDismiss = onClipboardDismiss,
                                        )
                                    }
                                }
                                LaunchShortcutTilesRow(
                                    aiProvider = state.settings.aiProvider,
                                    searchProvider = state.settings.searchProvider,
                                    showLens = state.settings.showLensShortcut,
                                    showSong = state.settings.showSongShortcut,
                                    onAiClick = onAiClick,
                                    onSearchClick = onSearchClick,
                                    onLensClick = onLensClick,
                                    onSongClick = onSongClick,
                                )
                            } else {
                                ActiveAiSearchRow(
                                    aiProvider = state.settings.aiProvider,
                                    searchProvider = state.settings.searchProvider,
                                    onAiClick = onAiClick,
                                    onSearchClick = onSearchClick,
                                )
                                ScopeSwitcherRow(
                                    activeScope = state.activeScope,
                                    filesEnabled = state.settings.filesEnabled,
                                    mediaEnabled = state.settings.mediaEnabled,
                                    onSelectScope = onSelectScope,
                                )
                            }
                            ResultsPanelSection(
                                state = state,
                                fileMediaRepo = fileMediaRepo,
                                onAppClick = onAppClick,
                                onOpenFile = onOpenFile,
                                onShareFile = onShareFile,
                                onOpenMedia = onOpenMedia,
                                onShareMedia = onShareMedia,
                                onCopyAnswer = onCopyAnswer,
                                onSwapCurrency = onSwapCurrency,
                                onSelectTipSplit = onSelectTipSplit,
                                onOpenCalculator = onOpenCalculator,
                                onOpenCalendar = onOpenCalendar,
                                onHardwareAction = onHardwareAction,
                                onTimerAlarmAction = onTimerAlarmAction,
                                onStartTimerPreset = onStartTimerPreset,
                                onSetAlarmPreset = onSetAlarmPreset,
                                onOpenClock = onOpenClock,
                                onSaveLocalNote = onSaveLocalNote,
                                onDeleteLocalNote = onDeleteLocalNote,
                                onSendNoteToApp = onSendNoteToApp,
                                onOpenNotesApp = onOpenNotesApp,
                                onContactCall = onContactCall,
                                onContactWhatsApp = onContactWhatsApp,
                                onContactSms = onContactSms,
                                onRequestMediaPermission = onRequestMediaPermission,
                                onOpenAllFilesAccess = onOpenAllFilesAccess,
                            )
                        } else if (state.settings.layoutStyle == LayoutStyle.TITANIUM_ISLAND && !state.isIslandExpanded) {
                            // Compact Titanium Island (default)
                            val smart = state.smartAnswer
                            if (state.query.isBlank()) {
                                if (state.settings.clipboardSuggestionsEnabled) {
                                    state.clipboardSuggestion?.let { clip ->
                                        ClipboardQuickChip(
                                            suggestion = clip,
                                            onAction = onClipboardAction,
                                            onDismiss = onClipboardDismiss,
                                        )
                                    }
                                }
                            } else if (state.matchedContacts.isNotEmpty() && state.activeScope == SearchScope.APPS && smart == null) {
                                ContactQuickStrip(
                                    contacts = state.matchedContacts.take(2),
                                    onCall = onContactCall,
                                    onWhatsApp = onContactWhatsApp,
                                    onSms = onContactSms,
                                )
                            }

                            when {
                                smart != null && smart.isCompactPreferred -> {
                                    CompactSmartAnswerRibbon(
                                        answer = smart,
                                        onCopy = onCopyAnswer,
                                        trailingOrbs = {
                                            IslandAiSearchOrbs(
                                                aiLabel = state.settings.aiProvider.label,
                                                searchLabel = state.settings.searchProvider.label,
                                                onAiClick = onAiClick,
                                                onSearchClick = onSearchClick,
                                            )
                                        },
                                    )
                                }

                                smart != null -> {
                                    SmartAnswerHeroCard(
                                        answer = smart,
                                        onCopy = onCopyAnswer,
                                        onSwapCurrency = onSwapCurrency,
                                        onSelectSplit = onSelectTipSplit,
                                        onOpenCalculator = onOpenCalculator,
                                        onOpenCalendar = onOpenCalendar,
                                        onHardwareAction = onHardwareAction,
                                        onTimerAlarmAction = onTimerAlarmAction,
                                        onStartTimerPreset = onStartTimerPreset,
                                        onSetAlarmPreset = onSetAlarmPreset,
                                        onOpenClock = onOpenClock,
                                        savedNotes = state.savedNotes,
                                        onSaveLocalNote = onSaveLocalNote,
                                        onDeleteLocalNote = onDeleteLocalNote,
                                        onSendNoteToApp = onSendNoteToApp,
                                        onOpenNotesApp = onOpenNotesApp,
                                    )
                                    if (state.matchedApps.isNotEmpty()) {
                                        CompactIslandAppRibbon(
                                            apps = state.matchedApps,
                                            onAppClick = onAppClick,
                                            trailingOrbs = {
                                                IslandAiSearchOrbs(
                                                    aiLabel = state.settings.aiProvider.label,
                                                    searchLabel = state.settings.searchProvider.label,
                                                    onAiClick = onAiClick,
                                                    onSearchClick = onSearchClick,
                                                )
                                            },
                                        )
                                    } else {
                                        ActiveAiSearchRow(
                                            aiProvider = state.settings.aiProvider,
                                            searchProvider = state.settings.searchProvider,
                                            onAiClick = onAiClick,
                                            onSearchClick = onSearchClick,
                                        )
                                    }
                                }

                                state.query.isBlank() -> {
                                    if (state.settings.showOffHomeFrequent && state.offHomeApps.isNotEmpty()) {
                                        CompactIslandAppRibbon(
                                            apps = state.offHomeApps,
                                            onAppClick = onAppClick,
                                            trailingOrbs = {
                                                IslandLaunchOrbs(
                                                    showLens = state.settings.showLensShortcut,
                                                    showSong = state.settings.showSongShortcut,
                                                    aiLabel = state.settings.aiProvider.label,
                                                    searchLabel = state.settings.searchProvider.label,
                                                    onLensClick = onLensClick,
                                                    onSongClick = onSongClick,
                                                    onAiClick = onAiClick,
                                                    onSearchClick = onSearchClick,
                                                )
                                            },
                                        )
                                    }
                                }

                                else -> {
                                    CompactIslandAppRibbon(
                                        apps = state.matchedApps,
                                        onAppClick = onAppClick,
                                        trailingOrbs = {
                                            IslandAiSearchOrbs(
                                                aiLabel = state.settings.aiProvider.label,
                                                searchLabel = state.settings.searchProvider.label,
                                                onAiClick = onAiClick,
                                                onSearchClick = onSearchClick,
                                            )
                                        },
                                    )
                                }
                            }

                            HeroSearchBar(
                                query = state.query,
                                focusRequester = focusRequester,
                                showExpandChevron = true,
                                isExpanded = false,
                                onQueryChange = onQueryChange,
                                onSubmit = onSubmitQuery,
                                onVoiceClick = onSongClick,
                                onToggleExpand = onToggleIslandExpanded,
                                onOpenSettings = { onSetShowSettings(true) },
                            )
                        } else {
                            // Thumb Deck (or expanded Titanium Island)
                            if (state.query.isBlank()) {
                                if (state.settings.clipboardSuggestionsEnabled) {
                                    state.clipboardSuggestion?.let { clip ->
                                        ClipboardQuickChip(
                                            suggestion = clip,
                                            onAction = onClipboardAction,
                                            onDismiss = onClipboardDismiss,
                                        )
                                    }
                                }
                            }

                            ResultsPanelSection(
                                state = state,
                                fileMediaRepo = fileMediaRepo,
                                onAppClick = onAppClick,
                                onOpenFile = onOpenFile,
                                onShareFile = onShareFile,
                                onOpenMedia = onOpenMedia,
                                onShareMedia = onShareMedia,
                                onCopyAnswer = onCopyAnswer,
                                onSwapCurrency = onSwapCurrency,
                                onSelectTipSplit = onSelectTipSplit,
                                onOpenCalculator = onOpenCalculator,
                                onOpenCalendar = onOpenCalendar,
                                onHardwareAction = onHardwareAction,
                                onTimerAlarmAction = onTimerAlarmAction,
                                onStartTimerPreset = onStartTimerPreset,
                                onSetAlarmPreset = onSetAlarmPreset,
                                onOpenClock = onOpenClock,
                                onSaveLocalNote = onSaveLocalNote,
                                onDeleteLocalNote = onDeleteLocalNote,
                                onSendNoteToApp = onSendNoteToApp,
                                onOpenNotesApp = onOpenNotesApp,
                                onContactCall = onContactCall,
                                onContactWhatsApp = onContactWhatsApp,
                                onContactSms = onContactSms,
                                onRequestMediaPermission = onRequestMediaPermission,
                                onOpenAllFilesAccess = onOpenAllFilesAccess,
                            )

                            if (state.query.isBlank()) {
                                LaunchShortcutTilesRow(
                                    aiProvider = state.settings.aiProvider,
                                    searchProvider = state.settings.searchProvider,
                                    showLens = state.settings.showLensShortcut,
                                    showSong = state.settings.showSongShortcut,
                                    onAiClick = onAiClick,
                                    onSearchClick = onSearchClick,
                                    onLensClick = onLensClick,
                                    onSongClick = onSongClick,
                                )
                            } else {
                                ScopeSwitcherRow(
                                    activeScope = state.activeScope,
                                    filesEnabled = state.settings.filesEnabled,
                                    mediaEnabled = state.settings.mediaEnabled,
                                    onSelectScope = onSelectScope,
                                )
                                ActiveAiSearchRow(
                                    aiProvider = state.settings.aiProvider,
                                    searchProvider = state.settings.searchProvider,
                                    onAiClick = onAiClick,
                                    onSearchClick = onSearchClick,
                                )
                            }

                            HeroSearchBar(
                                query = state.query,
                                focusRequester = focusRequester,
                                showExpandChevron = state.settings.layoutStyle == LayoutStyle.TITANIUM_ISLAND,
                                isExpanded = state.isIslandExpanded,
                                onQueryChange = onQueryChange,
                                onSubmit = onSubmitQuery,
                                onVoiceClick = onSongClick,
                                onToggleExpand = onToggleIslandExpanded,
                                onOpenSettings = { onSetShowSettings(true) },
                            )
                        }

                        if (!isTop) Spacer(Modifier.height(2.dp))
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun ResultsPanelSection(
    state: SpotLightUiState,
    fileMediaRepo: FileMediaRepository,
    onAppClick: (AppItem) -> Unit,
    onOpenFile: (FileItem) -> Unit,
    onShareFile: (FileItem) -> Unit,
    onOpenMedia: (MediaItem) -> Unit,
    onShareMedia: (MediaItem) -> Unit,
    onCopyAnswer: (String) -> Unit,
    onSwapCurrency: () -> Unit,
    onSelectTipSplit: (Int) -> Unit,
    onOpenCalculator: () -> Unit,
    onOpenCalendar: () -> Unit,
    onHardwareAction: (HardwareActionType) -> Unit,
    onTimerAlarmAction: (SmartAnswer.TimerAlarmAnswer) -> Unit,
    onStartTimerPreset: (Int) -> Unit,
    onSetAlarmPreset: (Int, Int) -> Unit,
    onOpenClock: () -> Unit,
    onSaveLocalNote: (String) -> Unit,
    onDeleteLocalNote: (String) -> Unit,
    onSendNoteToApp: (String) -> Unit,
    onOpenNotesApp: () -> Unit,
    onContactCall: (ContactItem) -> Unit,
    onContactWhatsApp: (ContactItem) -> Unit,
    onContactSms: (ContactItem) -> Unit,
    onRequestMediaPermission: () -> Unit,
    onOpenAllFilesAccess: () -> Unit,
) {
    val smart = state.smartAnswer
    if (smart != null && state.activeScope == SearchScope.APPS) {
        SmartAnswerHeroCard(
            answer = smart,
            onCopy = onCopyAnswer,
            onSwapCurrency = onSwapCurrency,
            onSelectSplit = onSelectTipSplit,
            onOpenCalculator = onOpenCalculator,
            onOpenCalendar = onOpenCalendar,
            onHardwareAction = onHardwareAction,
            onTimerAlarmAction = onTimerAlarmAction,
            onStartTimerPreset = onStartTimerPreset,
            onSetAlarmPreset = onSetAlarmPreset,
            onOpenClock = onOpenClock,
            savedNotes = state.savedNotes,
            onSaveLocalNote = onSaveLocalNote,
            onDeleteLocalNote = onDeleteLocalNote,
            onSendNoteToApp = onSendNoteToApp,
            onOpenNotesApp = onOpenNotesApp,
        )
        if (state.matchedApps.isNotEmpty()) {
            FramelessAppGridPanel(
                title = "Apps",
                badgeText = "${state.matchedApps.size} matched",
                apps = state.matchedApps.take(4),
                onAppClick = onAppClick,
            )
        }
        return
    }

    when {
        state.query.isBlank() -> {
            if (state.settings.showOffHomeFrequent && state.offHomeApps.isNotEmpty()) {
                FramelessAppGridPanel(
                    title = "Off-Home Frequent",
                    badgeText = "Not on home",
                    apps = state.offHomeApps,
                    onAppClick = onAppClick,
                )
            }
        }

        state.activeScope == SearchScope.FILES -> {
            FilesResultPanel(
                files = state.matchedFiles,
                isLoading = state.isLoadingLazyScope,
                hasAllFilesAccess = state.hasAllFilesAccess,
                onOpenFile = onOpenFile,
                onShareFile = onShareFile,
                onGrantAllFiles = onOpenAllFilesAccess,
            )
        }

        state.activeScope == SearchScope.MEDIA -> {
            MediaResultPanel(
                media = state.matchedMedia,
                isLoading = state.isLoadingLazyScope,
                hasMediaPermission = state.hasMediaPermission,
                fileMediaRepo = fileMediaRepo,
                onOpenMedia = onOpenMedia,
                onShareMedia = onShareMedia,
                onRequestPermission = onRequestMediaPermission,
            )
        }

        else -> {
            if (state.matchedContacts.isNotEmpty()) {
                ContactQuickStrip(
                    contacts = state.matchedContacts,
                    onCall = onContactCall,
                    onWhatsApp = onContactWhatsApp,
                    onSms = onContactSms,
                )
            }
            if (state.matchedApps.isNotEmpty()) {
                FramelessAppGridPanel(
                    title = "Apps",
                    badgeText = "${state.matchedApps.size} matched",
                    apps = state.matchedApps,
                    onAppClick = onAppClick,
                )
            }
        }
    }
}
