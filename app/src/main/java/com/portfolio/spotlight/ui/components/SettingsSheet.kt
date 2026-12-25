package com.portfolio.spotlight.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Assistant
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.portfolio.spotlight.model.AiProvider
import com.portfolio.spotlight.model.GlassFinish
import com.portfolio.spotlight.model.LayoutStyle
import com.portfolio.spotlight.model.SearchProvider
import com.portfolio.spotlight.model.SpotLightSettings
import com.portfolio.spotlight.ui.glass.LiquidGlassContainer
import com.portfolio.spotlight.ui.motion.SpotLightMotion
import com.portfolio.spotlight.ui.motion.rubberBandOverscroll
import com.portfolio.spotlight.ui.motion.tactilePress
import com.portfolio.spotlight.ui.theme.LocalSpotLightSkin
import com.portfolio.spotlight.ui.theme.SpotLightRadii
import com.portfolio.spotlight.ui.theme.SpotLightSkins
import com.portfolio.spotlight.ui.theme.SpotLightSpacing
import com.portfolio.spotlight.ui.theme.SpotLightTypography
import kotlinx.coroutines.launch

@Composable
fun SettingsSheet(
    settings: SpotLightSettings,
    hasAllFilesAccess: Boolean,
    hasContactsPermission: Boolean,
    recentAppsCount: Int = 0,
    onClose: () -> Unit,
    onToggleFiles: (Boolean) -> Unit,
    onToggleMedia: (Boolean) -> Unit,
    onToggleContacts: (Boolean) -> Unit,
    onToggleClipboard: (Boolean) -> Unit,
    onToggleAutoOpen: (Boolean) -> Unit,
    onToggleRecentApps: (Boolean) -> Unit = {},
    onClearRecentApps: () -> Unit = {},
    onSelectAi: (AiProvider) -> Unit,
    onSelectSearch: (SearchProvider) -> Unit,
    onSelectLayout: (LayoutStyle) -> Unit,
    onToggleLens: (Boolean) -> Unit,
    onToggleSong: (Boolean) -> Unit,
    onSelectFinish: (GlassFinish) -> Unit,
    onOpenAssistantSettings: () -> Unit,
    onRequestContactsPermission: () -> Unit,
    onOpenAllFilesAccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val skin = LocalSpotLightSkin.current
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val currentOnClose by rememberUpdatedState(onClose)
    val sheetDragOffset = remember { Animatable(0f) }
    val dismissThresholdPx = with(density) { 80.dp.toPx() }
    val maxSheetDragPx = dismissThresholdPx * 1.45f

    LiquidGlassContainer(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 660.dp)
            .graphicsLayer {
                val dy = sheetDragOffset.value
                if (dy > 0f) {
                    val fraction = (dy / dismissThresholdPx).coerceIn(0f, 1f)
                    translationY = dy
                    val s = 1f - 0.028f * fraction
                    scaleX = s
                    scaleY = s
                    alpha = 1f - 0.14f * fraction
                }
            },
        shape = RoundedCornerShape(28.dp),
        sheenStrength = if (skin.isLight) 0.42f else 0.28f,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Sticky non-scrolling header: dragging this glides the entire sheet smoothly without fighting body scroll
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(dismissThresholdPx) {
                        var rawDownPx = 0f
                        var crossed = false
                        detectVerticalDragGestures(
                            onDragStart = {
                                rawDownPx = 0f
                                crossed = false
                            },
                            onVerticalDrag = { _, dragAmount ->
                                rawDownPx = (rawDownPx + dragAmount).coerceAtLeast(0f)
                                val damped = SpotLightMotion.rubberBandOffset(rawDownPx, maxSheetDragPx, factor = 0.68f)
                                if (!crossed && damped >= dismissThresholdPx * 0.78f) {
                                    crossed = true
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                } else if (crossed && damped < dismissThresholdPx * 0.65f) {
                                    crossed = false
                                }
                                scope.launch { sheetDragOffset.snapTo(damped) }
                            },
                            onDragCancel = {
                                scope.launch { sheetDragOffset.animateTo(0f, SpotLightMotion.SheetSpring) }
                            },
                            onDragEnd = {
                                if (sheetDragOffset.value >= dismissThresholdPx * 0.78f) {
                                    scope.launch { sheetDragOffset.snapTo(0f) }
                                    currentOnClose()
                                } else {
                                    scope.launch { sheetDragOffset.animateTo(0f, SpotLightMotion.SheetSpring) }
                                }
                            },
                        )
                    }
                    .padding(top = 10.dp, start = SpotLightSpacing.gutter, end = SpotLightSpacing.gutter, bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 38.dp, height = 4.dp)
                        .clip(RoundedCornerShape(SpotLightRadii.pill))
                        .background(skin.divider),
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(skin.nestedSurface)
                                .border(0.6.dp, skin.divider, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = skin.accent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "SpotLight",
                            style = SpotLightTypography.sheetTitle,
                            color = skin.textPrimary,
                        )
                    }
                    ActionOrbButton(
                        onClick = onClose,
                        contentDescription = "Close settings",
                        size = 38.dp,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = skin.textPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.75.dp)
                    .background(skin.divider),
            )

            // Scrollable settings body with 120Hz rubber-band overscroll
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .rubberBandOverscroll()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = SpotLightSpacing.gutter, vertical = 14.dp),
            ) {
                // 1. Search Scope (3 identical-height cards using custom 36x20dp SpotLightToggle)
                SectionLabel("Search Scope")
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(SpotLightRadii.card))
                            .background(skin.nestedSurface)
                            .border(0.75.dp, skin.divider, RoundedCornerShape(SpotLightRadii.card))
                            .padding(10.dp),
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(22.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.Apps, null, tint = skin.accent, modifier = Modifier.size(16.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(SpotLightRadii.pill))
                                        .background(skin.accentMuted.copy(alpha = if (skin.isLight) 0.14f else 0.24f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                ) {
                                    Text("On", style = SpotLightTypography.metaMono, color = skin.accent)
                                }
                            }
                            Spacer(Modifier.height(9.dp))
                            Text("Apps", style = SpotLightTypography.buttonLabel, color = skin.textPrimary)
                        }
                    }

                    ScopeSwitchCard(
                        label = "Files",
                        icon = Icons.Rounded.FolderOpen,
                        checked = settings.filesEnabled,
                        onCheckedChange = onToggleFiles,
                        modifier = Modifier.weight(1f),
                    )
                    ScopeSwitchCard(
                        label = "Media",
                        icon = Icons.Rounded.PermMedia,
                        checked = settings.mediaEnabled,
                        onCheckedChange = onToggleMedia,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(Modifier.height(16.dp))

                // 2. Glass Finish (Flagship Aurora hero + symmetric 3x2 hardware metallics)
                SectionLabel("Glass Finish")
                Spacer(Modifier.height(8.dp))
                AuroraHeroSwatchCard(
                    selected = settings.finish == GlassFinish.AURORA,
                    onClick = { onSelectFinish(GlassFinish.AURORA) },
                )
                Spacer(Modifier.height(8.dp))
                val hardwareFinishes = listOf(
                    GlassFinish.TITANIUM,
                    GlassFinish.GRAPHITE,
                    GlassFinish.BRONZE,
                    GlassFinish.GLACIER,
                    GlassFinish.FOREST,
                    GlassFinish.SAPPHIRE,
                )
                hardwareFinishes.chunked(3).forEachIndexed { idx, row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        row.forEach { finish ->
                            SkinSwatchPill(
                                finish = finish,
                                selected = settings.finish == finish,
                                onClick = { onSelectFinish(finish) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    if (idx == 0) Spacer(Modifier.height(8.dp))
                }

                Spacer(Modifier.height(16.dp))

                // 3. Layout Style
                SectionLabel("Layout Style")
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LayoutStyle.entries.forEach { style ->
                        LayoutWireframeCard(
                            style = style,
                            selected = settings.layoutStyle == style,
                            onClick = { onSelectLayout(style) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                // 4. Default AI Assistant
                SectionLabel("Default AI Assistant")
                Spacer(Modifier.height(8.dp))
                val aiRows = AiProvider.entries.chunked(2)
                aiRows.forEachIndexed { idx, row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        row.forEach { provider ->
                            SelectorOptionCard(
                                label = provider.label,
                                selected = settings.aiProvider == provider,
                                onClick = { onSelectAi(provider) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    if (idx < aiRows.lastIndex) Spacer(Modifier.height(8.dp))
                }

                Spacer(Modifier.height(16.dp))

                // 5. Default Search App
                SectionLabel("Default Search App")
                Spacer(Modifier.height(8.dp))
                val searchRows = SearchProvider.entries.chunked(2)
                searchRows.forEachIndexed { idx, row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        row.forEach { provider ->
                            SelectorOptionCard(
                                label = provider.label,
                                selected = settings.searchProvider == provider,
                                onClick = { onSelectSearch(provider) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    if (idx < searchRows.lastIndex) Spacer(Modifier.height(8.dp))
                }

                Spacer(Modifier.height(16.dp))

                // 6. Quick Toggles (refined tonal pills instead of bright solid blocks)
                SectionLabel("Quick Toggles")
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TonalToggleChip(
                        label = "Lens",
                        selected = settings.showLensShortcut,
                        onClick = { onToggleLens(!settings.showLensShortcut) },
                        modifier = Modifier.weight(1f),
                    )
                    TonalToggleChip(
                        label = "Song",
                        selected = settings.showSongShortcut,
                        onClick = { onToggleSong(!settings.showSongShortcut) },
                        modifier = Modifier.weight(1f),
                    )
                    TonalToggleChip(
                        label = "Contacts",
                        selected = settings.contactsEnabled,
                        onClick = { onToggleContacts(!settings.contactsEnabled) },
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TonalToggleChip(
                        label = "Clipboard",
                        selected = settings.clipboardSuggestionsEnabled,
                        onClick = { onToggleClipboard(!settings.clipboardSuggestionsEnabled) },
                        modifier = Modifier.weight(1f),
                    )
                    TonalToggleChip(
                        label = "Auto-open",
                        selected = settings.autoOpenSingleApp,
                        onClick = { onToggleAutoOpen(!settings.autoOpenSingleApp) },
                        modifier = Modifier.weight(1f),
                    )
                    TonalToggleChip(
                        label = "Recents",
                        selected = settings.showRecentApps,
                        onClick = { onToggleRecentApps(!settings.showRecentApps) },
                        modifier = Modifier.weight(1f),
                    )
                }

                if (recentAppsCount > 0) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(SpotLightRadii.card))
                            .background(skin.nestedSurface)
                            .border(0.75.dp, skin.divider, RoundedCornerShape(SpotLightRadii.card))
                            .tactilePress(role = Role.Button, onClick = onClearRecentApps)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = skin.textSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Clear recent apps ($recentAppsCount)",
                            style = SpotLightTypography.buttonLabel,
                            color = skin.textSecondary,
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                // 7. Permissions & System (clean grouped sans-serif rows)
                SectionLabel("Permissions & System")
                Spacer(Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(SpotLightRadii.card))
                        .background(skin.nestedSurface)
                        .border(0.75.dp, skin.divider, RoundedCornerShape(SpotLightRadii.card)),
                ) {
                    SystemActionRow(
                        icon = Icons.Rounded.Assistant,
                        label = "Default Assistant",
                        statusText = null,
                        onClick = onOpenAssistantSettings,
                    )
                    if (!hasContactsPermission) {
                        RowDivider()
                        SystemActionRow(
                            icon = Icons.Rounded.Contacts,
                            label = "Contacts Access",
                            statusText = "Allow",
                            onClick = onRequestContactsPermission,
                        )
                    }
                    if (!hasAllFilesAccess) {
                        RowDivider()
                        SystemActionRow(
                            icon = Icons.Rounded.FolderOpen,
                            label = "All Files Access",
                            statusText = "Allow",
                            onClick = onOpenAllFilesAccess,
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    val skin = LocalSpotLightSkin.current
    Text(
        text = text,
        style = SpotLightTypography.panelTitle,
        color = skin.textSecondary,
    )
}

@Composable
private fun RowDivider() {
    val skin = LocalSpotLightSkin.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .height(0.6.dp)
            .background(skin.divider),
    )
}

/**
 * Custom 120Hz spring-animated 36×20dp liquid toggle matching SpotLight's glass hardware aesthetic.
 */
@Composable
private fun SpotLightToggle(
    checked: Boolean,
    modifier: Modifier = Modifier,
) {
    val skin = LocalSpotLightSkin.current
    val trackColor by animateColorAsState(
        targetValue = if (checked) skin.activePillStart else skin.divider,
        animationSpec = tween(180, easing = SpotLightMotion.AquamorphicEasing),
        label = "toggleTrack",
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) skin.activePillInk else skin.textSecondary,
        animationSpec = tween(180, easing = SpotLightMotion.AquamorphicEasing),
        label = "toggleThumb",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 16.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 680f),
        label = "toggleThumbOffset",
    )

    Box(
        modifier = modifier
            .size(width = 36.dp, height = 20.dp)
            .clip(RoundedCornerShape(SpotLightRadii.pill))
            .background(trackColor)
            .border(0.6.dp, if (checked) skin.rimTopLeft else skin.divider, RoundedCornerShape(SpotLightRadii.pill))
            .padding(2.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(16.dp)
                .clip(CircleShape)
                .background(thumbColor),
        )
    }
}

@Composable
private fun ScopeSwitchCard(
    label: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val skin = LocalSpotLightSkin.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(SpotLightRadii.card))
            .background(skin.nestedSurface)
            .border(0.75.dp, skin.divider, RoundedCornerShape(SpotLightRadii.card))
            .tactilePress(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(10.dp),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (checked) skin.textPrimary else skin.textMuted,
                    modifier = Modifier.size(16.dp),
                )
                SpotLightToggle(checked = checked)
            }
            Spacer(Modifier.height(9.dp))
            Text(
                text = label,
                style = SpotLightTypography.buttonLabel,
                color = if (checked) skin.textPrimary else skin.textSecondary,
            )
        }
    }
}

@Composable
private fun AuroraHeroSwatchCard(
    selected: Boolean,
    onClick: () -> Unit,
) {
    val skin = LocalSpotLightSkin.current
    val borderCol by animateColorAsState(
        targetValue = if (selected) skin.accent else skin.divider,
        animationSpec = tween(180, easing = SpotLightMotion.AquamorphicEasing),
        label = "auroraCardBorder",
    )
    val bgCol by animateColorAsState(
        targetValue = if (selected) skin.accentMuted.copy(alpha = if (skin.isLight) 0.14f else 0.22f) else skin.nestedSurface,
        animationSpec = tween(180, easing = SpotLightMotion.AquamorphicEasing),
        label = "auroraCardBg",
    )
    val jewelBrush = Brush.horizontalGradient(
        listOf(
            Color(0xFF1A45B8),
            Color(0xFF0F6E8C),
            Color(0xFF4236B8),
            Color(0xFF6E268A),
        )
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(SpotLightRadii.card))
            .background(bgCol)
            .border(if (selected) 1.25.dp else 0.75.dp, borderCol, RoundedCornerShape(SpotLightRadii.card))
            .tactilePress(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(width = 36.dp, height = 18.dp)
                .clip(RoundedCornerShape(SpotLightRadii.pill))
                .background(jewelBrush)
                .border(0.75.dp, Color(0x99E6F0FF), RoundedCornerShape(SpotLightRadii.pill)),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = "Aurora",
            style = SpotLightTypography.buttonLabel,
            color = skin.textPrimary,
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = "Live Shader",
            style = SpotLightTypography.metaMono,
            color = skin.textMuted,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Selected",
                tint = skin.accent,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun SkinSwatchPill(
    finish: GlassFinish,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val skin = LocalSpotLightSkin.current
    val preview = SpotLightSkins.forFinish(finish)
    val bgCol by animateColorAsState(
        targetValue = if (selected) skin.activePillStart else skin.nestedSurface,
        animationSpec = tween(180, easing = SpotLightMotion.AquamorphicEasing),
        label = "swatchBg_${finish.id}",
    )
    val textCol by animateColorAsState(
        targetValue = if (selected) skin.activePillInk else skin.textPrimary,
        animationSpec = tween(180, easing = SpotLightMotion.AquamorphicEasing),
        label = "swatchText_${finish.id}",
    )
    val borderCol by animateColorAsState(
        targetValue = if (selected) skin.rimTopLeft else skin.divider,
        animationSpec = tween(180, easing = SpotLightMotion.AquamorphicEasing),
        label = "swatchBorder_${finish.id}",
    )

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(SpotLightRadii.pill))
            .background(bgCol)
            .border(0.75.dp, borderCol, RoundedCornerShape(SpotLightRadii.pill))
            .tactilePress(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(13.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(preview.swatchHighlight, preview.swatchCore)))
                .border(0.75.dp, if (preview.isLight) Color(0x440F172A) else preview.rimTopLeft, CircleShape),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = finish.label,
            style = SpotLightTypography.iconLabel,
            color = textCol,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SelectorOptionCard(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val skin = LocalSpotLightSkin.current
    val bgCol by animateColorAsState(
        targetValue = if (selected) skin.activePillStart else skin.nestedSurface,
        animationSpec = tween(160, easing = SpotLightMotion.AquamorphicEasing),
        label = "optBg_$label",
    )
    val inkCol by animateColorAsState(
        targetValue = if (selected) skin.activePillInk else skin.textPrimary,
        animationSpec = tween(160, easing = SpotLightMotion.AquamorphicEasing),
        label = "optInk_$label",
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(SpotLightRadii.card))
            .background(bgCol)
            .border(
                width = 0.75.dp,
                color = if (selected) skin.rimTopLeft else skin.divider,
                shape = RoundedCornerShape(SpotLightRadii.card),
            )
            .tactilePress(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = SpotLightTypography.buttonLabel,
                color = inkCol,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = inkCol,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}

@Composable
private fun LayoutWireframeCard(
    style: LayoutStyle,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val skin = LocalSpotLightSkin.current
    val borderCol by animateColorAsState(
        targetValue = if (selected) skin.accent else skin.divider,
        animationSpec = tween(160, easing = SpotLightMotion.AquamorphicEasing),
        label = "layoutBorder_${style.id}",
    )
    val cardBg by animateColorAsState(
        targetValue = if (selected) skin.accentMuted.copy(alpha = if (skin.isLight) 0.14f else 0.22f) else skin.nestedSurface,
        animationSpec = tween(160, easing = SpotLightMotion.AquamorphicEasing),
        label = "layoutBg_${style.id}",
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(SpotLightRadii.card))
            .background(cardBg)
            .border(
                width = if (selected) 1.25.dp else 0.75.dp,
                color = borderCol,
                shape = RoundedCornerShape(SpotLightRadii.card),
            )
            .tactilePress(role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 6.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Accurate phone wireframe glyph:
            // Island = compact bottom floating bar; Thumb = expanded bottom deck; Top = classic top bar
            Column(
                modifier = Modifier
                    .size(width = 40.dp, height = 28.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(skin.canvasBottom.copy(alpha = if (skin.isLight) 0.85f else 0.75f))
                    .border(0.75.dp, skin.divider, RoundedCornerShape(7.dp))
                    .padding(4.dp),
                verticalArrangement = when (style) {
                    LayoutStyle.TOP_CLASSIC -> Arrangement.Top
                    LayoutStyle.TITANIUM_ISLAND,
                    LayoutStyle.THUMB_DECK -> Arrangement.Bottom
                },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when (style) {
                    LayoutStyle.TOP_CLASSIC -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(if (selected) skin.accent else skin.textMuted),
                        )
                        Spacer(Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(skin.textMuted.copy(alpha = 0.45f)),
                        )
                    }

                    LayoutStyle.TITANIUM_ISLAND -> {
                        // Subtle compact ribbon + bottom floating search pill
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.72f)
                                .height(3.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(skin.textMuted.copy(alpha = 0.55f)),
                        )
                        Spacer(Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(if (selected) skin.accent else skin.textMuted),
                        )
                    }

                    LayoutStyle.THUMB_DECK -> {
                        // Tall expanded results card + bottom search pill
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(skin.textMuted.copy(alpha = 0.45f)),
                        )
                        Spacer(Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(if (selected) skin.accent else skin.textMuted),
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = when (style) {
                    LayoutStyle.THUMB_DECK -> "Thumb"
                    LayoutStyle.TITANIUM_ISLAND -> "Island"
                    LayoutStyle.TOP_CLASSIC -> "Top"
                },
                style = SpotLightTypography.iconLabel,
                color = if (selected) skin.textPrimary else skin.textSecondary,
                maxLines = 1,
            )
        }
    }
}

/**
 * Refined tonal active toggle pill — avoids clashing solid-white blocks inside Settings.
 */
@Composable
private fun TonalToggleChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val skin = LocalSpotLightSkin.current
    val bgCol by animateColorAsState(
        targetValue = if (selected) {
            skin.accentMuted.copy(alpha = if (skin.isLight) 0.16f else 0.24f)
        } else {
            skin.nestedSurface
        },
        animationSpec = tween(160, easing = SpotLightMotion.AquamorphicEasing),
        label = "tonalBg_$label",
    )
    val borderCol by animateColorAsState(
        targetValue = if (selected) {
            skin.accent.copy(alpha = if (skin.isLight) 0.52f else 0.55f)
        } else {
            skin.divider
        },
        animationSpec = tween(160, easing = SpotLightMotion.AquamorphicEasing),
        label = "tonalBorder_$label",
    )
    val textCol by animateColorAsState(
        targetValue = if (selected) skin.textPrimary else skin.textSecondary,
        animationSpec = tween(160, easing = SpotLightMotion.AquamorphicEasing),
        label = "tonalText_$label",
    )

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(SpotLightRadii.pill))
            .background(bgCol)
            .border(0.85.dp, borderCol, RoundedCornerShape(SpotLightRadii.pill))
            .tactilePress(role = Role.Switch, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(skin.accent),
            )
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = label,
            style = SpotLightTypography.iconLabel,
            color = textCol,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SystemActionRow(
    icon: ImageVector,
    label: String,
    statusText: String?,
    onClick: () -> Unit,
) {
    val skin = LocalSpotLightSkin.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tactilePress(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = skin.textSecondary,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            style = SpotLightTypography.bodyTitle,
            color = skin.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (!statusText.isNullOrBlank()) {
            Text(
                text = statusText,
                style = SpotLightTypography.metaMono,
                color = skin.accent,
            )
            Spacer(Modifier.width(4.dp))
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = skin.textMuted,
            modifier = Modifier.size(18.dp),
        )
    }
}
