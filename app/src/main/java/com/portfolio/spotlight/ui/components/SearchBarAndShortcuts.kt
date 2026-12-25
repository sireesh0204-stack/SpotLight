package com.portfolio.spotlight.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CenterFocusWeak
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.portfolio.spotlight.model.AiProvider
import com.portfolio.spotlight.model.SearchProvider
import com.portfolio.spotlight.model.SearchScope
import com.portfolio.spotlight.ui.glass.LiquidGlassContainer
import com.portfolio.spotlight.ui.glass.LiquidGlassPill
import com.portfolio.spotlight.ui.motion.SpotLightMotion
import com.portfolio.spotlight.ui.motion.tactilePress
import com.portfolio.spotlight.ui.theme.LocalSpotLightSkin
import com.portfolio.spotlight.ui.theme.SpotLightRadii
import com.portfolio.spotlight.ui.theme.SpotLightTypography

@Composable
fun HeroSearchBar(
    query: String,
    focusRequester: FocusRequester,
    showExpandChevron: Boolean,
    isExpanded: Boolean,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onVoiceClick: () -> Unit,
    onToggleExpand: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val skin = LocalSpotLightSkin.current
    var isFocused by remember { mutableStateOf(false) }

    val searchIconTint by animateColorAsState(
        targetValue = if (query.isNotEmpty()) skin.accent else skin.textSecondary,
        animationSpec = tween(160, easing = SpotLightMotion.AquamorphicEasing),
        label = "searchIconTint",
    )
    val chevronRotationState = animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = SpotLightMotion.MicroSpring,
        label = "expandChevronRotation",
    )

    LiquidGlassPill(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp),
        active = false,
        focused = isFocused || query.isNotEmpty(),
        skin = skin,
        content = {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 16.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = searchIconTint,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Search apps, math, time…",
                            style = SpotLightTypography.searchInput,
                            color = skin.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = SpotLightTypography.searchInput.copy(color = skin.textPrimary),
                        cursorBrush = SolidColor(skin.accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .onFocusChanged { isFocused = it.isFocused },
                    )
                }

                Spacer(Modifier.width(6.dp))

                AnimatedContent(
                    targetState = query.isNotEmpty(),
                    transitionSpec = {
                        (fadeIn(tween(110)) + scaleIn(tween(130, easing = SpotLightMotion.AquamorphicEasing), initialScale = 0.82f)) togetherWith
                            (fadeOut(tween(90)) + scaleOut(tween(90), targetScale = 0.82f))
                    },
                    label = "micOrClearOrb",
                ) { hasQuery ->
                    if (hasQuery) {
                        ActionOrbButton(
                            onClick = { onQueryChange("") },
                            contentDescription = "Clear search",
                            size = 38.dp,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = null,
                                tint = skin.textPrimary,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    } else {
                        ActionOrbButton(
                            onClick = onVoiceClick,
                            contentDescription = "Voice search",
                            size = 38.dp,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = null,
                                tint = skin.textSecondary,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                }

                if (showExpandChevron) {
                    Spacer(Modifier.width(5.dp))
                    ActionOrbButton(
                        onClick = onToggleExpand,
                        contentDescription = if (isExpanded) "Collapse" else "Expand",
                        size = 38.dp,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = null,
                            tint = skin.textPrimary,
                            modifier = Modifier
                                .size(20.dp)
                                .graphicsLayer { rotationZ = chevronRotationState.value },
                        )
                    }
                }

                Spacer(Modifier.width(5.dp))
                ActionOrbButton(
                    onClick = onOpenSettings,
                    contentDescription = "Settings",
                    size = 38.dp,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = null,
                        tint = skin.textPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        },
    )
}

/**
 * Starting-only 4-tile shortcut deck:
 * AI Assistant, Web Search, Lens, Song — each framed in a subtle tinted halo well for 50ms scannability.
 */
@Composable
fun LaunchShortcutTilesRow(
    aiProvider: AiProvider,
    searchProvider: SearchProvider,
    showLens: Boolean,
    showSong: Boolean,
    onAiClick: () -> Unit,
    onSearchClick: () -> Unit,
    onLensClick: () -> Unit,
    onSongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val skin = LocalSpotLightSkin.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LaunchShortcutTile(
            label = aiProvider.label,
            icon = Icons.Rounded.AutoAwesome,
            iconTint = skin.iconBrandAi,
            onClick = onAiClick,
            modifier = Modifier.weight(1f),
        )
        LaunchShortcutTile(
            label = searchProvider.label,
            icon = Icons.Rounded.Search,
            iconTint = skin.iconBrandSearch,
            onClick = onSearchClick,
            modifier = Modifier.weight(1f),
        )
        if (showLens) {
            LaunchShortcutTile(
                label = "Lens",
                icon = Icons.Rounded.CenterFocusWeak,
                iconTint = skin.iconBrandLens,
                onClick = onLensClick,
                modifier = Modifier.weight(1f),
            )
        }
        if (showSong) {
            LaunchShortcutTile(
                label = "Song",
                icon = Icons.Rounded.MusicNote,
                iconTint = skin.iconBrandSong,
                onClick = onSongClick,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun LaunchShortcutTile(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val skin = LocalSpotLightSkin.current
    val haloAlpha = if (skin.isLight) 0.13f else 0.17f

    LiquidGlassContainer(
        modifier = modifier.tactilePress(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(SpotLightRadii.card),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(iconTint.copy(alpha = haloAlpha))
                    .border(
                        width = 0.6.dp,
                        color = iconTint.copy(alpha = if (skin.isLight) 0.24f else 0.30f),
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = SpotLightTypography.iconLabel,
                color = skin.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Active-typing shortcut bar: ONLY Ask <AI> and <Search> (Lens & Song hidden when typing).
 */
@Composable
fun ActiveAiSearchRow(
    aiProvider: AiProvider,
    searchProvider: SearchProvider,
    onAiClick: () -> Unit,
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val skin = LocalSpotLightSkin.current
    val haloAlpha = if (skin.isLight) 0.13f else 0.18f

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LiquidGlassPill(
            modifier = Modifier
                .weight(1f)
                .height(46.dp)
                .tactilePress(role = Role.Button, onClick = onAiClick),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(skin.iconBrandAi.copy(alpha = haloAlpha)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = skin.iconBrandAi,
                        modifier = Modifier.size(14.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Ask ${aiProvider.label}",
                    style = SpotLightTypography.buttonLabel,
                    color = skin.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        LiquidGlassPill(
            modifier = Modifier
                .weight(1f)
                .height(46.dp)
                .tactilePress(role = Role.Button, onClick = onSearchClick),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(skin.iconBrandSearch.copy(alpha = haloAlpha)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = skin.iconBrandSearch,
                        modifier = Modifier.size(14.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = searchProvider.label,
                    style = SpotLightTypography.buttonLabel,
                    color = skin.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Unified Apple-style frosted segmented scope switcher: Apps (default), Files, Media.
 * Files/Media segments disappear cleanly when toggled OFF in Settings.
 */
@Composable
fun ScopeSwitcherRow(
    activeScope: SearchScope,
    filesEnabled: Boolean,
    mediaEnabled: Boolean,
    onSelectScope: (SearchScope) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scopes = buildList {
        add(SearchScope.APPS)
        if (filesEnabled) add(SearchScope.FILES)
        if (mediaEnabled) add(SearchScope.MEDIA)
    }
    if (scopes.size <= 1) return

    val skin = LocalSpotLightSkin.current
    LiquidGlassContainer(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp),
        shape = RoundedCornerShape(SpotLightRadii.pill),
        sheenStrength = if (skin.isLight) 0.34f else 0.20f,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            scopes.forEach { scope ->
                val active = activeScope == scope
                val icon = when (scope) {
                    SearchScope.APPS -> Icons.Rounded.Apps
                    SearchScope.FILES -> Icons.Rounded.FolderOpen
                    SearchScope.MEDIA -> Icons.Rounded.PermMedia
                }
                val segBg by animateColorAsState(
                    targetValue = if (active) skin.activePillStart else Color.Transparent,
                    animationSpec = tween(180, easing = SpotLightMotion.AquamorphicEasing),
                    label = "scopeBg_${scope.name}",
                )
                val segInk by animateColorAsState(
                    targetValue = if (active) skin.activePillInk else skin.textSecondary,
                    animationSpec = tween(180, easing = SpotLightMotion.AquamorphicEasing),
                    label = "scopeInk_${scope.name}",
                )
                val segText by animateColorAsState(
                    targetValue = if (active) skin.activePillInk else skin.textPrimary,
                    animationSpec = tween(180, easing = SpotLightMotion.AquamorphicEasing),
                    label = "scopeText_${scope.name}",
                )
                val segBorder by animateColorAsState(
                    targetValue = if (active) {
                        if (skin.isLight) Color(0x33FFFFFF) else Color(0x99FFFFFF)
                    } else {
                        Color.Transparent
                    },
                    animationSpec = tween(180, easing = SpotLightMotion.AquamorphicEasing),
                    label = "scopeBorder_${scope.name}",
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(SpotLightRadii.pill))
                        .background(segBg)
                        .border(0.75.dp, segBorder, RoundedCornerShape(SpotLightRadii.pill))
                        .tactilePress(role = Role.Tab) { onSelectScope(scope) },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = segInk,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = scope.label,
                            style = SpotLightTypography.buttonLabel,
                            color = segText,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun IslandAiSearchOrbs(
    aiLabel: String,
    searchLabel: String,
    onAiClick: () -> Unit,
    onSearchClick: () -> Unit,
    orbSize: Dp = 38.dp,
) {
    val skin = LocalSpotLightSkin.current
    val iconSize = if (orbSize <= 34.dp) 15.dp else 17.dp
    ActionOrbButton(
        onClick = onAiClick,
        contentDescription = "Ask $aiLabel",
        size = orbSize,
    ) {
        Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = skin.iconBrandAi,
            modifier = Modifier.size(iconSize),
        )
    }
    ActionOrbButton(
        onClick = onSearchClick,
        contentDescription = searchLabel,
        size = orbSize,
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = skin.iconBrandSearch,
            modifier = Modifier.size(iconSize),
        )
    }
}
