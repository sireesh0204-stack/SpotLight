package com.portfolio.spotlight.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.portfolio.spotlight.R
import com.portfolio.spotlight.model.AiProvider
import com.portfolio.spotlight.model.SearchProvider
import com.portfolio.spotlight.model.SearchScope
import com.portfolio.spotlight.ui.glass.LiquidGlassContainer
import com.portfolio.spotlight.ui.glass.LiquidGlassPill
import com.portfolio.spotlight.ui.motion.tactilePress
import com.portfolio.spotlight.ui.theme.LocalSpotLightSkin
import com.portfolio.spotlight.ui.theme.SpotLightRadii
import com.portfolio.spotlight.ui.theme.SpotLightTypography

private val GeminiBrandColor = Color(0xFF7B9CFF)
private val GoogleBrandColor = Color(0xFF4285F4)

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
    val innerRow: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = if (skin.hasEspresso3D) 14.dp else 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (skin.hasEspresso3D) {
                Image(
                    painter = painterResource(R.drawable.espresso_magnifier_badge_3d),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(24.dp),
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = skin.textSecondary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(if (skin.hasEspresso3D) 8.dp else 10.dp))

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search apps...",
                        style = SpotLightTypography.searchInput,
                        color = skin.textMuted,
                        maxLines = 1,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = SpotLightTypography.searchInput.copy(color = skin.textPrimary),
                    cursorBrush = SolidColor(skin.textPrimary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                )
            }

            Spacer(Modifier.width(6.dp))

            if (query.isNotEmpty()) {
                ActionOrbButton(
                    onClick = { onQueryChange("") },
                    contentDescription = "Clear search",
                    size = 36.dp,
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
                    size = 36.dp,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = null,
                        tint = skin.textSecondary,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }

            if (showExpandChevron) {
                Spacer(Modifier.width(6.dp))
                ActionOrbButton(
                    onClick = onToggleExpand,
                    contentDescription = if (isExpanded) "Collapse" else "Expand",
                    size = 36.dp,
                ) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                        contentDescription = null,
                        tint = skin.textPrimary,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }

            Spacer(Modifier.width(6.dp))
            ActionOrbButton(
                onClick = onOpenSettings,
                contentDescription = "Settings",
                size = 36.dp,
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = null,
                    tint = skin.textPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }

    if (skin.hasEspresso3D) {
        val pillShape = RoundedCornerShape(SpotLightRadii.pill)
        val tiBevelRim = remember {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xE6FFFBF2),
                    Color(0x99E0D9CD),
                    Color(0x66AEA699),
                    Color(0x407A7368),
                ),
                start = Offset.Zero,
                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
            )
        }
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(52.dp)
                .shadow(
                    elevation = 16.dp,
                    shape = pillShape,
                    ambientColor = Color(0xCC040302),
                    spotColor = Color(0xF5000000),
                )
                .clip(pillShape)
                .border(width = 1.dp, brush = tiBevelRim, shape = pillShape),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.espresso_search_hero_3d),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.matchParentSize(),
            )
            innerRow()
        }
    } else {
        LiquidGlassPill(
            modifier = modifier
                .fillMaxWidth()
                .height(52.dp),
            active = false,
            skin = skin,
            content = { innerRow() },
        )
    }
}

/**
 * Starting-only 4-tile shortcut deck (Thumb Deck launch state):
 * Gemini/AI, Google/Search, Lens, Song.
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
            iconTint = GeminiBrandColor,
            onClick = onAiClick,
            modifier = Modifier.weight(1f),
        )
        LaunchShortcutTile(
            label = searchProvider.label,
            icon = Icons.Rounded.Search,
            iconTint = GoogleBrandColor,
            onClick = onSearchClick,
            modifier = Modifier.weight(1f),
        )
        if (showLens) {
            LaunchShortcutTile(
                label = "Lens",
                icon = Icons.Rounded.CenterFocusWeak,
                iconTint = skin.textPrimary,
                onClick = onLensClick,
                modifier = Modifier.weight(1f),
            )
        }
        if (showSong) {
            LaunchShortcutTile(
                label = "Song",
                icon = Icons.Rounded.MusicNote,
                iconTint = skin.textPrimary,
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
    LiquidGlassContainer(
        modifier = modifier.tactilePress(onClick = onClick),
        shape = RoundedCornerShape(SpotLightRadii.card),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 11.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.height(5.dp))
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
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LiquidGlassPill(
            modifier = Modifier
                .weight(1f)
                .height(44.dp)
                .tactilePress(onClick = onAiClick),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = GeminiBrandColor,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(7.dp))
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
                .height(44.dp)
                .tactilePress(onClick = onSearchClick),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = GoogleBrandColor,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(7.dp))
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
 * On-demand scope switcher: Apps (default), Files, Media.
 * Files/Media buttons disappear cleanly when toggled OFF in Settings.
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
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        scopes.forEach { scope ->
            val active = activeScope == scope
            val icon = when (scope) {
                SearchScope.APPS -> Icons.Rounded.Apps
                SearchScope.FILES -> Icons.Rounded.FolderOpen
                SearchScope.MEDIA -> Icons.Rounded.PermMedia
            }
            LiquidGlassPill(
                active = active,
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .tactilePress { onSelectScope(scope) },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = scope.label,
                        tint = if (active) skin.activePillInk else skin.textSecondary,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = scope.label,
                        style = SpotLightTypography.buttonLabel,
                        color = if (active) skin.activePillInk else skin.textPrimary,
                        maxLines = 1,
                    )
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
) {
    ActionOrbButton(
        onClick = onAiClick,
        contentDescription = "Ask $aiLabel",
        size = 38.dp,
    ) {
        Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = GeminiBrandColor,
            modifier = Modifier.size(17.dp),
        )
    }
    ActionOrbButton(
        onClick = onSearchClick,
        contentDescription = searchLabel,
        size = 38.dp,
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = GoogleBrandColor,
            modifier = Modifier.size(17.dp),
        )
    }
}

@Composable
fun IslandLaunchOrbs(
    showLens: Boolean,
    showSong: Boolean,
    aiLabel: String,
    searchLabel: String,
    onLensClick: () -> Unit,
    onSongClick: () -> Unit,
    onAiClick: () -> Unit,
    onSearchClick: () -> Unit,
) {
    val skin = LocalSpotLightSkin.current
    if (showLens) {
        ActionOrbButton(
            onClick = onLensClick,
            contentDescription = "Google Lens",
            size = 38.dp,
        ) {
            Icon(
                imageVector = Icons.Rounded.CenterFocusWeak,
                contentDescription = null,
                tint = skin.textPrimary,
                modifier = Modifier.size(17.dp),
            )
        }
    } else {
        ActionOrbButton(
            onClick = onAiClick,
            contentDescription = "Ask $aiLabel",
            size = 38.dp,
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = GeminiBrandColor,
                modifier = Modifier.size(17.dp),
            )
        }
    }

    if (showSong) {
        ActionOrbButton(
            onClick = onSongClick,
            contentDescription = "Song Search",
            size = 38.dp,
        ) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = skin.textPrimary,
                modifier = Modifier.size(17.dp),
            )
        }
    } else {
        ActionOrbButton(
            onClick = onSearchClick,
            contentDescription = searchLabel,
            size = 38.dp,
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = GoogleBrandColor,
                modifier = Modifier.size(17.dp),
            )
        }
    }
}
