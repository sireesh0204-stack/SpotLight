package com.portfolio.spotlight.ui

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.portfolio.spotlight.ui.components.IslandAiSearchOrbs
import com.portfolio.spotlight.ui.components.LaunchShortcutTilesRow
import com.portfolio.spotlight.ui.components.MediaResultPanel
import com.portfolio.spotlight.ui.components.RecentAppsRibbon
import com.portfolio.spotlight.ui.components.ScopeSwitcherRow
import com.portfolio.spotlight.ui.components.SettingsSheet
import com.portfolio.spotlight.ui.components.SmartAnswerHeroCard
import com.portfolio.spotlight.ui.glass.LiquidGlassPill
import com.portfolio.spotlight.ui.glass.LocalAuroraTimeProvider
import com.portfolio.spotlight.ui.glass.solidAuroraBackdrop
import com.portfolio.spotlight.ui.motion.SpotLightMotion
import com.portfolio.spotlight.ui.motion.elasticDismissDrag
import com.portfolio.spotlight.ui.theme.LocalSpotLightSkin
import com.portfolio.spotlight.ui.theme.SpotLightSkins
import com.portfolio.spotlight.ui.theme.SpotLightSpacing
import com.portfolio.spotlight.ui.theme.SpotLightTypography
import com.portfolio.spotlight.ui.theme.animateSpotLightSkin
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SpotLightScreen(
    state: SpotLightUiState,
    fileMediaRepo: FileMediaRepository,
    launchGeneration: Int = 0,
    isOverlayVisible: Boolean = true,
    @Suppress("UNUSED_PARAMETER") onExitAnimationFinished: () -> Unit = {},
    onDismiss: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSubmitQuery: () -> Unit,
    onSelectScope: (SearchScope) -> Unit,
    onToggleIslandExpanded: () -> Unit,
    onSetShowSettings: (Boolean) -> Unit,
    onAppClick: (AppItem) -> Unit,
    onAiClick: () -> Unit,
    onSearchClick: () -> Unit,
    onLensClick: () -> Unit,
    onVoiceClick: () -> Unit = {},
    onSongClick: () -> Unit,
    onOpenFile: (FileItem) -> Unit,
    onShareFile: (FileItem) -> Unit,
    onOpenMedia: (MediaItem) -> Unit,
    onShareMedia: (MediaItem) -> Unit,
    onCopyAnswer: (String) -> Unit,
    onSwapCurrency: () -> Unit,
    onSelectTipSplit: (Int) -> Unit,
    onRegenerateTool: () -> Unit = {},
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
    onToggleRecentApps: (Boolean) -> Unit = {},
    onClearRecentApps: () -> Unit = {},
    onSelectAiProvider: (AiProvider) -> Unit,
    onSelectSearchProvider: (SearchProvider) -> Unit,
    onToggleLensShortcut: (Boolean) -> Unit,
    onToggleSongShortcut: (Boolean) -> Unit,
    onRequestMediaPermission: () -> Unit,
    onRequestContactsPermission: () -> Unit,
    onOpenAssistantSettings: () -> Unit,
    onOpenAllFilesAccess: () -> Unit,
) {
    val targetSkin = SpotLightSkins.forFinish(state.settings.finish)
    val skin = animateSpotLightSkin(targetSkin)
    val focusRequester = remember { FocusRequester() }
    val overlayProgress = remember { Animatable(0f) }
    val auroraTimeState = remember { mutableFloatStateOf(0f) }
    val auroraTimeProvider = remember { { auroraTimeState.floatValue } }

    val focusBoostState = animateFloatAsState(
        targetValue = if (state.query.isNotBlank() || state.smartAnswer != null) 1f else 0f,
        animationSpec = tween(260, easing = SpotLightMotion.AquamorphicEasing),
        label = "auroraFocusBoost",
    )
    val focusBoostProvider = remember { { focusBoostState.value } }

    // Throttled ~28fps ambient Aurora ticker: pauses off-screen & while Settings covers canvas,
    // and yields 180ms on launch so IME + entrance spring get 100% of UI/RenderThread budget.
    LaunchedEffect(targetSkin.hasAuroraShader, isOverlayVisible, state.showSettings) {
        if (!targetSkin.hasAuroraShader || !isOverlayVisible || state.showSettings) return@LaunchedEffect
        delay(180L)
        val intervalMs = (SpotLightMotion.AuroraFrameIntervalNanos / 1_000_000L).coerceAtLeast(30L)
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                val dt = if (lastNanos == 0L) {
                    intervalMs / 1000f
                } else {
                    ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.01f, 0.08f)
                }
                lastNanos = frameNanos
                auroraTimeState.floatValue = (auroraTimeState.floatValue + dt * 0.42f) % 10_000f
            }
            delay(intervalMs)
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
            overlayProgress.snapTo(0f)
        }
    }

    LaunchedEffect(launchGeneration, isOverlayVisible, state.showSettings) {
        if (isOverlayVisible && !state.showSettings) {
            try {
                focusRequester.requestFocus()
            } catch (_: Throwable) {
            }
        }
    }

    CompositionLocalProvider(
        LocalSpotLightSkin provides skin,
        LocalAuroraTimeProvider provides auroraTimeProvider,
        LocalOverscrollConfiguration provides null,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .solidAuroraBackdrop(
                    timeProvider = auroraTimeProvider,
                    skin = skin,
                    focusBoostProvider = focusBoostProvider,
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        if (state.showSettings) onSetShowSettings(false) else onDismiss()
                    },
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = SpotLightSpacing.gutter, vertical = 12.dp),
        ) {
            // Copied toast pill pinned at top
            AnimatedVisibility(
                visible = state.copiedToast != null,
                enter = fadeIn(tween(140)) + slideInVertically(tween(160, easing = SpotLightMotion.AquamorphicEasing)) { -it / 2 },
                exit = fadeOut(tween(130)) + slideOutVertically(tween(130)) { -it / 2 },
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

            // Draw-phase launch animation: reads overlayProgress strictly inside graphicsLayer (0 launch recompositions)
            val enterGraphicsModifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = overlayProgress.value.coerceIn(0f, 1f)
                    alpha = p
                    val s = 0.97f + (0.03f * p)
                    scaleX = s
                    scaleY = s
                    translationY = (1f - p) * SpotLightMotion.EnterOffsetDp.dp.toPx()
                }

            AnimatedContent(
                targetState = state.showSettings,
                transitionSpec = {
                    if (targetState) {
                        (fadeIn(tween(180)) + slideInVertically(tween(220, easing = SpotLightMotion.AquamorphicEasing)) { it / 6 } + scaleIn(tween(200), initialScale = 0.97f)) togetherWith
                            (fadeOut(tween(120)) + scaleOut(tween(140), targetScale = 0.96f))
                    } else {
                        (fadeIn(tween(160)) + scaleIn(tween(180, easing = SpotLightMotion.AquamorphicEasing), initialScale = 0.97f)) togetherWith
                            (fadeOut(tween(130)) + slideOutVertically(tween(160)) { it / 6 })
                    }
                },
                modifier = enterGraphicsModifier,
                label = "settingsOrMainOverlay",
            ) { showingSettings ->
                if (showingSettings) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        SettingsSheet(
                            settings = state.settings,
                            hasAllFilesAccess = state.hasAllFilesAccess,
                            hasContactsPermission = state.hasContactsPermission,
                            recentAppsCount = state.recentApps.size,
                            onClose = { onSetShowSettings(false) },
                            onToggleFiles = onToggleFilesEnabled,
                            onToggleMedia = onToggleMediaEnabled,
                            onToggleContacts = onToggleContactsEnabled,
                            onToggleClipboard = onToggleClipboardEnabled,
                            onToggleAutoOpen = onToggleAutoOpenEnabled,
                            onToggleRecentApps = onToggleRecentApps,
                            onClearRecentApps = onClearRecentApps,
                            onSelectAi = onSelectAiProvider,
                            onSelectSearch = onSelectSearchProvider,
                            onSelectLayout = onSelectLayout,
                            onToggleLens = onToggleLensShortcut,
                            onToggleSong = onToggleSongShortcut,
                            onSelectFinish = onSelectFinish,
                            onOpenAssistantSettings = onOpenAssistantSettings,
                            onRequestContactsPermission = onRequestContactsPermission,
                            onOpenAllFilesAccess = onOpenAllFilesAccess,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {},
                                ),
                        )
                    }
                } else {
                    val isTop = state.settings.layoutStyle == LayoutStyle.TOP_CLASSIC
                    val isCompactIsland = state.settings.layoutStyle == LayoutStyle.TITANIUM_ISLAND && !state.isIslandExpanded

                    if (isTop) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateContentSize(animationSpec = SpotLightMotion.PanelSpring)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = {},
                                    ),
                                verticalArrangement = Arrangement.spacedBy(SpotLightSpacing.panelGap),
                            ) {
                                HeroSearchBar(
                                    query = state.query,
                                    focusRequester = focusRequester,
                                    showExpandChevron = false,
                                    isExpanded = true,
                                    onQueryChange = onQueryChange,
                                    onSubmit = onSubmitQuery,
                                    onVoiceClick = onVoiceClick,
                                    onToggleExpand = onToggleIslandExpanded,
                                    onOpenSettings = { onSetShowSettings(true) },
                                )

                                TopClassicDeckBody(
                                    state = state,
                                    fileMediaRepo = fileMediaRepo,
                                    onAppClick = onAppClick,
                                    onAiClick = onAiClick,
                                    onSearchClick = onSearchClick,
                                    onLensClick = onLensClick,
                                    onSongClick = onSongClick,
                                    onSelectScope = onSelectScope,
                                    onOpenFile = onOpenFile,
                                    onShareFile = onShareFile,
                                    onOpenMedia = onOpenMedia,
                                    onShareMedia = onShareMedia,
                                    onCopyAnswer = onCopyAnswer,
                                    onSwapCurrency = onSwapCurrency,
                                    onSelectTipSplit = onSelectTipSplit,
                                    onRegenerateTool = onRegenerateTool,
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
                                    onClipboardAction = onClipboardAction,
                                    onClipboardDismiss = onClipboardDismiss,
                                    onRequestMediaPermission = onRequestMediaPermission,
                                    onOpenAllFilesAccess = onOpenAllFilesAccess,
                                )
                            }

                            // Elastic swipe-down-to-dismiss canvas below Top Classic deck
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .elasticDismissDrag(onDismiss = onDismiss),
                            )
                        }
                    } else {
                        // Unified bottom-docked layout for BOTH Titanium Island (collapsed & expanded)
                        // and Thumb Deck. HeroSearchBar stays in ONE single persistent composition slot
                        // so toggling the expand chevron NEVER unmounts BasicTextField or drops IME focus!
                        Column(
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            // Upper canvas: serene Ambient Glance Clock when idle + swipe-down-to-dismiss
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .elasticDismissDrag(onDismiss = onDismiss),
                                contentAlignment = Alignment.Center,
                            ) {
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = state.query.isBlank() && !state.isIslandExpanded,
                                    enter = fadeIn(tween(180)) + slideInVertically(tween(200, easing = SpotLightMotion.AquamorphicEasing)) { -it / 5 },
                                    exit = fadeOut(tween(110)) + slideOutVertically(tween(130)) { -it / 4 },
                                ) {
                                    AmbientGlanceHeader()
                                }
                            }

                            // Persistent bottom deck + single persistent HeroSearchBar
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = {},
                                    ),
                                verticalArrangement = Arrangement.spacedBy(SpotLightSpacing.panelGap),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateContentSize(animationSpec = SpotLightMotion.PanelSpring),
                                    verticalArrangement = Arrangement.spacedBy(SpotLightSpacing.panelGap),
                                ) {
                                    if (isCompactIsland) {
                                        CompactIslandUpperDeck(
                                            state = state,
                                            onAppClick = onAppClick,
                                            onAiClick = onAiClick,
                                            onSearchClick = onSearchClick,
                                            onLensClick = onLensClick,
                                            onSongClick = onSongClick,
                                            onCopyAnswer = onCopyAnswer,
                                            onSwapCurrency = onSwapCurrency,
                                            onSelectTipSplit = onSelectTipSplit,
                                            onRegenerateTool = onRegenerateTool,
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
                                            onClipboardAction = onClipboardAction,
                                            onClipboardDismiss = onClipboardDismiss,
                                        )
                                    } else {
                                        ExpandedDeckUpperSection(
                                            state = state,
                                            fileMediaRepo = fileMediaRepo,
                                            onAppClick = onAppClick,
                                            onAiClick = onAiClick,
                                            onSearchClick = onSearchClick,
                                            onLensClick = onLensClick,
                                            onSongClick = onSongClick,
                                            onSelectScope = onSelectScope,
                                            onOpenFile = onOpenFile,
                                            onShareFile = onShareFile,
                                            onOpenMedia = onOpenMedia,
                                            onShareMedia = onShareMedia,
                                            onCopyAnswer = onCopyAnswer,
                                            onSwapCurrency = onSwapCurrency,
                                            onSelectTipSplit = onSelectTipSplit,
                                            onRegenerateTool = onRegenerateTool,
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
                                            onClipboardAction = onClipboardAction,
                                            onClipboardDismiss = onClipboardDismiss,
                                            onRequestMediaPermission = onRequestMediaPermission,
                                            onOpenAllFilesAccess = onOpenAllFilesAccess,
                                        )
                                    }
                                }

                                // SINGLE persistent HeroSearchBar across Compact Island, Expanded Island, and Thumb Deck
                                HeroSearchBar(
                                    query = state.query,
                                    focusRequester = focusRequester,
                                    showExpandChevron = state.settings.layoutStyle == LayoutStyle.TITANIUM_ISLAND,
                                    isExpanded = state.isIslandExpanded,
                                    onQueryChange = onQueryChange,
                                    onSubmit = onSubmitQuery,
                                    onVoiceClick = onVoiceClick,
                                    onToggleExpand = onToggleIslandExpanded,
                                    onOpenSettings = { onSetShowSettings(true) },
                                )
                                Spacer(Modifier.height(2.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Whisper-clean ambient live clock + tracked date header centered in the idle upper canvas.
 * Minute-aligned ticker wakes once per minute (zero polling, zero marketing clutter).
 */
@Composable
private fun AmbientGlanceHeader(
    modifier: Modifier = Modifier,
) {
    val skin = LocalSpotLightSkin.current
    val context = LocalContext.current
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            val current = System.currentTimeMillis()
            nowMillis = current
            val msToNextMinute = 60_000L - (current % 60_000L) + 50L
            delay(msToNextMinute)
        }
    }

    val zdt = remember(nowMillis) {
        Instant.ofEpochMilli(nowMillis).atZone(ZoneId.systemDefault())
    }
    val timeText = remember(zdt, is24Hour) {
        val pattern = if (is24Hour) "HH:mm" else "h:mm"
        zdt.format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()))
    }
    val periodText = remember(zdt, is24Hour) {
        if (is24Hour) "" else zdt.format(DateTimeFormatter.ofPattern("a", Locale.US)).uppercase(Locale.US)
    }
    val dateText = remember(zdt) {
        zdt.format(DateTimeFormatter.ofPattern("EEE · MMM d", Locale.getDefault())).uppercase(Locale.getDefault())
    }

    Column(
        modifier = modifier.padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = timeText,
                style = SpotLightTypography.ambientClock,
                color = skin.textPrimary.copy(alpha = if (skin.isLight) 0.90f else 0.92f),
            )
            if (periodText.isNotEmpty()) {
                Spacer(Modifier.width(5.dp))
                Text(
                    text = periodText,
                    style = SpotLightTypography.panelTitle.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                    ),
                    color = skin.textSecondary.copy(alpha = 0.80f),
                    modifier = Modifier.padding(bottom = 10.dp),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = dateText,
            style = SpotLightTypography.ambientDate,
            color = skin.textSecondary.copy(alpha = 0.84f),
        )
    }
}

@Composable
private fun CompactIslandUpperDeck(
    state: SpotLightUiState,
    onAppClick: (AppItem) -> Unit,
    onAiClick: () -> Unit,
    onSearchClick: () -> Unit,
    onLensClick: () -> Unit,
    onSongClick: () -> Unit,
    onCopyAnswer: (String) -> Unit,
    onSwapCurrency: () -> Unit,
    onSelectTipSplit: (Int) -> Unit,
    onRegenerateTool: () -> Unit,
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
    onClipboardAction: (ClipboardSuggestion) -> Unit,
    onClipboardDismiss: () -> Unit,
) {
    val smart = state.smartAnswer

    AnimatedVisibility(
        visible = state.query.isBlank() && state.settings.clipboardSuggestionsEnabled && state.clipboardSuggestion != null,
        enter = fadeIn(tween(140)) + expandVertically(SpotLightMotion.PanelSpring),
        exit = fadeOut(tween(100)) + shrinkVertically(SpotLightMotion.PanelSpring),
    ) {
        state.clipboardSuggestion?.let { clip ->
            ClipboardQuickChip(
                suggestion = clip,
                onAction = onClipboardAction,
                onDismiss = onClipboardDismiss,
            )
        }
    }

    if (state.query.isNotBlank() && state.matchedContacts.isNotEmpty() && state.activeScope == SearchScope.APPS && smart == null) {
        ContactQuickStrip(
            contacts = state.matchedContacts.take(2),
            onCall = onContactCall,
            onWhatsApp = onContactWhatsApp,
            onSms = onContactSms,
        )
    }

    val slotKey = when {
        state.query.isBlank() -> "idle"
        smart != null && smart.isCompactPreferred -> "compactSmart:${smart::class.simpleName}"
        smart != null -> "heroSmart:${smart::class.simpleName}"
        state.matchedApps.isEmpty() -> "activeSearchFallback"
        else -> "compactApps"
    }

    AnimatedContent(
        targetState = slotKey,
        transitionSpec = {
            (fadeIn(tween(140)) + slideInVertically(tween(160, easing = SpotLightMotion.AquamorphicEasing)) { it / 8 }) togetherWith
                fadeOut(tween(80))
        },
        label = "compactIslandSlot",
    ) { key ->
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(SpotLightSpacing.panelGap),
        ) {
            when {
                key == "idle" -> {
                    if (state.settings.showRecentApps && state.recentApps.isNotEmpty()) {
                        RecentAppsRibbon(
                            apps = state.recentApps,
                            onAppClick = onAppClick,
                        )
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
                }

                key.startsWith("compactSmart:") && smart != null -> {
                    CompactSmartAnswerRibbon(
                        answer = smart,
                        onCopy = onCopyAnswer,
                        trailingOrbs = {
                            IslandAiSearchOrbs(
                                aiLabel = state.settings.aiProvider.label,
                                searchLabel = state.settings.searchProvider.label,
                                onAiClick = onAiClick,
                                onSearchClick = onSearchClick,
                                orbSize = 34.dp,
                            )
                        },
                    )
                }

                key.startsWith("heroSmart:") && smart != null -> {
                    SmartAnswerHeroCard(
                        answer = smart,
                        onCopy = onCopyAnswer,
                        onSwapCurrency = onSwapCurrency,
                        onSelectSplit = onSelectTipSplit,
                        onRegenerateTool = onRegenerateTool,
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
                    if (!shouldSuppressRedundantAppRibbon(smart, state.matchedApps)) {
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

                key == "activeSearchFallback" -> {
                    ActiveAiSearchRow(
                        aiProvider = state.settings.aiProvider,
                        searchProvider = state.settings.searchProvider,
                        onAiClick = onAiClick,
                        onSearchClick = onSearchClick,
                    )
                }

                key == "compactApps" -> {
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
        }
    }
}

@Composable
private fun ExpandedDeckUpperSection(
    state: SpotLightUiState,
    fileMediaRepo: FileMediaRepository,
    onAppClick: (AppItem) -> Unit,
    onAiClick: () -> Unit,
    onSearchClick: () -> Unit,
    onLensClick: () -> Unit,
    onSongClick: () -> Unit,
    onSelectScope: (SearchScope) -> Unit,
    onOpenFile: (FileItem) -> Unit,
    onShareFile: (FileItem) -> Unit,
    onOpenMedia: (MediaItem) -> Unit,
    onShareMedia: (MediaItem) -> Unit,
    onCopyAnswer: (String) -> Unit,
    onSwapCurrency: () -> Unit,
    onSelectTipSplit: (Int) -> Unit,
    onRegenerateTool: () -> Unit,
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
    onClipboardAction: (ClipboardSuggestion) -> Unit,
    onClipboardDismiss: () -> Unit,
    onRequestMediaPermission: () -> Unit,
    onOpenAllFilesAccess: () -> Unit,
) {
    AnimatedVisibility(
        visible = state.query.isBlank() && state.settings.clipboardSuggestionsEnabled && state.clipboardSuggestion != null,
        enter = fadeIn(tween(140)) + expandVertically(SpotLightMotion.PanelSpring),
        exit = fadeOut(tween(100)) + shrinkVertically(SpotLightMotion.PanelSpring),
    ) {
        state.clipboardSuggestion?.let { clip ->
            ClipboardQuickChip(
                suggestion = clip,
                onAction = onClipboardAction,
                onDismiss = onClipboardDismiss,
            )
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
        onRegenerateTool = onRegenerateTool,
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

    AnimatedContent(
        targetState = state.query.isBlank(),
        transitionSpec = { fadeIn(tween(130)) togetherWith fadeOut(tween(90)) },
        label = "expandedControlsRow",
    ) { isIdle ->
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(SpotLightSpacing.panelGap),
        ) {
            if (isIdle) {
                if (state.settings.showRecentApps && state.recentApps.isNotEmpty()) {
                    RecentAppsRibbon(
                        apps = state.recentApps,
                        onAppClick = onAppClick,
                    )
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
        }
    }
}

@Composable
private fun TopClassicDeckBody(
    state: SpotLightUiState,
    fileMediaRepo: FileMediaRepository,
    onAppClick: (AppItem) -> Unit,
    onAiClick: () -> Unit,
    onSearchClick: () -> Unit,
    onLensClick: () -> Unit,
    onSongClick: () -> Unit,
    onSelectScope: (SearchScope) -> Unit,
    onOpenFile: (FileItem) -> Unit,
    onShareFile: (FileItem) -> Unit,
    onOpenMedia: (MediaItem) -> Unit,
    onShareMedia: (MediaItem) -> Unit,
    onCopyAnswer: (String) -> Unit,
    onSwapCurrency: () -> Unit,
    onSelectTipSplit: (Int) -> Unit,
    onRegenerateTool: () -> Unit,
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
    onClipboardAction: (ClipboardSuggestion) -> Unit,
    onClipboardDismiss: () -> Unit,
    onRequestMediaPermission: () -> Unit,
    onOpenAllFilesAccess: () -> Unit,
) {
    AnimatedContent(
        targetState = state.query.isBlank(),
        transitionSpec = { fadeIn(tween(130)) togetherWith fadeOut(tween(90)) },
        label = "topClassicControls",
    ) { isIdle ->
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(SpotLightSpacing.panelGap),
        ) {
            if (isIdle) {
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
                if (state.settings.showRecentApps && state.recentApps.isNotEmpty()) {
                    RecentAppsRibbon(
                        apps = state.recentApps,
                        onAppClick = onAppClick,
                    )
                }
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
        onRegenerateTool = onRegenerateTool,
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
    onRegenerateTool: () -> Unit,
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
    if (state.query.isBlank()) return

    val smart = state.smartAnswer
    val panelKey = when {
        smart != null && state.activeScope == SearchScope.APPS -> "smart:${smart::class.simpleName}"
        else -> "scope:${state.activeScope.name}"
    }

    AnimatedContent(
        targetState = panelKey,
        transitionSpec = {
            (fadeIn(tween(140)) + slideInVertically(tween(160, easing = SpotLightMotion.AquamorphicEasing)) { it / 10 }) togetherWith
                fadeOut(tween(80))
        },
        label = "resultsPanelScope",
    ) { key ->
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(SpotLightSpacing.panelGap),
        ) {
            if (key.startsWith("smart:") && smart != null && state.activeScope == SearchScope.APPS) {
                SmartAnswerHeroCard(
                    answer = smart,
                    onCopy = onCopyAnswer,
                    onSwapCurrency = onSwapCurrency,
                    onSelectSplit = onSelectTipSplit,
                    onRegenerateTool = onRegenerateTool,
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
                if (!shouldSuppressRedundantAppRibbon(smart, state.matchedApps)) {
                    FramelessAppGridPanel(
                        title = "Apps",
                        badgeText = "${state.matchedApps.size} matched",
                        apps = state.matchedApps.take(4),
                        onAppClick = onAppClick,
                    )
                }
                return@AnimatedContent
            }

            when (key) {
                "scope:${SearchScope.FILES.name}" -> {
                    FilesResultPanel(
                        files = state.matchedFiles,
                        isLoading = state.isLoadingLazyScope,
                        hasAllFilesAccess = state.hasAllFilesAccess,
                        onOpenFile = onOpenFile,
                        onShareFile = onShareFile,
                        onGrantAllFiles = onOpenAllFilesAccess,
                    )
                }

                "scope:${SearchScope.MEDIA.name}" -> {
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

                "scope:${SearchScope.APPS.name}" -> {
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
    }
}

/**
 * Suppresses redundant single-app ribbons when the SmartAnswer hero card already exposes
 * a direct primary action to launch that exact utility app (e.g. Calendar, Clock, Notes, Calculator, Settings).
 */
private fun shouldSuppressRedundantAppRibbon(
    smart: SmartAnswer,
    apps: List<AppItem>,
): Boolean {
    if (apps.isEmpty()) return true
    if (apps.size != 1) return false
    val app = apps.first()
    val combined = "${app.searchLabel} ${app.packageName.lowercase(Locale.US)}"
    return when (smart) {
        is SmartAnswer.CalendarDateAnswer -> combined.contains("calendar")
        is SmartAnswer.TimerAlarmAnswer -> combined.contains("clock") || combined.contains("deskclock") || combined.contains("timer") || combined.contains("alarm")
        is SmartAnswer.QuickNoteAnswer -> combined.contains("note") || combined.contains("keep")
        is SmartAnswer.MathAnswer -> combined.contains("calc")
        is SmartAnswer.HardwareActionAnswer -> smart.actionType == HardwareActionType.SETTINGS && combined.contains("settings")
        else -> false
    }
}
