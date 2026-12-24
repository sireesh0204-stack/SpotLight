package com.portfolio.spotlight.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.portfolio.spotlight.R
import com.portfolio.spotlight.model.AiProvider
import com.portfolio.spotlight.model.AppItem
import com.portfolio.spotlight.model.GlassFinish
import com.portfolio.spotlight.model.LayoutStyle
import com.portfolio.spotlight.model.SearchProvider
import com.portfolio.spotlight.model.SpotLightSettings
import com.portfolio.spotlight.ui.glass.LiquidGlassContainer
import com.portfolio.spotlight.ui.glass.LiquidGlassPill
import com.portfolio.spotlight.ui.motion.tactilePress
import com.portfolio.spotlight.ui.theme.LocalSpotLightSkin
import com.portfolio.spotlight.ui.theme.SpotLightRadii
import com.portfolio.spotlight.ui.theme.SpotLightSkins
import com.portfolio.spotlight.ui.theme.SpotLightSpacing
import com.portfolio.spotlight.ui.theme.SpotLightTypography

@Composable
fun SettingsSheet(
    settings: SpotLightSettings,
    hasUsageAccess: Boolean,
    hasAllFilesAccess: Boolean,
    hasContactsPermission: Boolean,
    onClose: () -> Unit,
    onToggleFiles: (Boolean) -> Unit,
    onToggleMedia: (Boolean) -> Unit,
    onToggleContacts: (Boolean) -> Unit,
    onToggleClipboard: (Boolean) -> Unit,
    onToggleAutoOpen: (Boolean) -> Unit,
    onSelectAi: (AiProvider) -> Unit,
    onSelectSearch: (SearchProvider) -> Unit,
    onSelectLayout: (LayoutStyle) -> Unit,
    onToggleLens: (Boolean) -> Unit,
    onToggleSong: (Boolean) -> Unit,
    onToggleOffHome: (Boolean) -> Unit,
    onSelectFinish: (GlassFinish) -> Unit,
    onOpenHomePicker: () -> Unit,
    onOpenAssistantSettings: () -> Unit,
    onRequestContactsPermission: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onOpenAllFilesAccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val skin = LocalSpotLightSkin.current
    LiquidGlassContainer(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 680.dp),
        shape = RoundedCornerShape(28.dp),
        sheenStrength = if (skin.isLight) 0.48f else 0.30f,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(SpotLightSpacing.gutter),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (skin.hasEspresso3D) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                painter = painterResource(R.drawable.espresso_orb_idle),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.matchParentSize(),
                            )
                            Image(
                                painter = painterResource(R.drawable.espresso_magnifier_badge_3d),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(skin.keyFill),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = skin.textPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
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

            Spacer(Modifier.height(14.dp))

            // 1. Search Scope
            SectionLabel("Search Scope")
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Apps always default
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(SpotLightRadii.card))
                        .background(skin.keyFill.copy(alpha = skin.keyFill.alpha * 0.65f))
                        .border(1.dp, skin.divider, RoundedCornerShape(SpotLightRadii.card))
                        .padding(10.dp),
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Apps, null, tint = skin.textPrimary, modifier = Modifier.size(16.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(SpotLightRadii.pill))
                                    .background(skin.activePillStart)
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Text("Default", style = SpotLightTypography.metaMono, color = skin.activePillInk)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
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

            Spacer(Modifier.height(14.dp))

            // 2. Default AI Assistant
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

            Spacer(Modifier.height(14.dp))

            // 3. Default Search App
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

            Spacer(Modifier.height(14.dp))

            // 4. Layout Style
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

            Spacer(Modifier.height(14.dp))

            // 5. Quick Action Keys & Off-Home setup
            SectionLabel("Quick Action Keys")
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TogglePillChip(
                    label = "Lens",
                    selected = settings.showLensShortcut,
                    onClick = { onToggleLens(!settings.showLensShortcut) },
                    modifier = Modifier.weight(1f),
                )
                TogglePillChip(
                    label = "Song",
                    selected = settings.showSongShortcut,
                    onClick = { onToggleSong(!settings.showSongShortcut) },
                    modifier = Modifier.weight(1f),
                )
                TogglePillChip(
                    label = "Off-Home",
                    selected = settings.showOffHomeFrequent,
                    onClick = { onToggleOffHome(!settings.showOffHomeFrequent) },
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TogglePillChip(
                    label = "Contacts",
                    selected = settings.contactsEnabled,
                    onClick = { onToggleContacts(!settings.contactsEnabled) },
                    modifier = Modifier.weight(1f),
                )
                TogglePillChip(
                    label = "Clipboard",
                    selected = settings.clipboardSuggestionsEnabled,
                    onClick = { onToggleClipboard(!settings.clipboardSuggestionsEnabled) },
                    modifier = Modifier.weight(1f),
                )
                TogglePillChip(
                    label = "Auto-open",
                    selected = settings.autoOpenSingleApp,
                    onClick = { onToggleAutoOpen(!settings.autoOpenSingleApp) },
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LiquidGlassPill(
                    modifier = Modifier
                        .weight(1f)
                        .tactilePress(onClick = onOpenAssistantSettings),
                ) {
                    Text(
                        text = "Default assistant",
                        style = SpotLightTypography.metaMono,
                        color = skin.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                    )
                }
                LiquidGlassPill(
                    modifier = Modifier
                        .weight(1f)
                        .tactilePress(onClick = onOpenHomePicker),
                ) {
                    Text(
                        text = "Exclude home (${settings.homeScreenPackages.size})",
                        style = SpotLightTypography.metaMono,
                        color = skin.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                    )
                }
            }

            if (!hasContactsPermission || !hasUsageAccess || !hasAllFilesAccess) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (!hasContactsPermission) {
                        LiquidGlassPill(
                            modifier = Modifier
                                .weight(1f)
                                .tactilePress(onClick = onRequestContactsPermission),
                        ) {
                            Text(
                                text = "Contacts access",
                                style = SpotLightTypography.metaMono,
                                color = skin.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                            )
                        }
                    }
                    if (!hasUsageAccess) {
                        LiquidGlassPill(
                            modifier = Modifier
                                .weight(1f)
                                .tactilePress(onClick = onOpenUsageAccess),
                        ) {
                            Text(
                                text = "Usage access",
                                style = SpotLightTypography.metaMono,
                                color = skin.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                            )
                        }
                    }
                    if (!hasAllFilesAccess) {
                        LiquidGlassPill(
                            modifier = Modifier
                                .weight(1f)
                                .tactilePress(onClick = onOpenAllFilesAccess),
                        ) {
                            Text(
                                text = "Files access",
                                style = SpotLightTypography.metaMono,
                                color = skin.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // 6. Glass Finish (8 metallic hardware swatches)
            SectionLabel("Glass Finish")
            Spacer(Modifier.height(8.dp))
            val skinRows = GlassFinish.entries.chunked(3)
            skinRows.forEachIndexed { idx, row ->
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
                    repeat(3 - row.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
                if (idx < skinRows.lastIndex) Spacer(Modifier.height(8.dp))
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
private fun ScopeSwitchCard(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val skin = LocalSpotLightSkin.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(SpotLightRadii.card))
            .background(skin.keyFill.copy(alpha = skin.keyFill.alpha * 0.55f))
            .border(1.dp, skin.divider, RoundedCornerShape(SpotLightRadii.card))
            .tactilePress { onCheckedChange(!checked) }
            .padding(10.dp),
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, null, tint = skin.textPrimary, modifier = Modifier.size(16.dp))
                Switch(
                    checked = checked,
                    onCheckedChange = null,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = skin.activePillInk,
                        checkedTrackColor = skin.activePillStart,
                        uncheckedThumbColor = skin.textSecondary,
                        uncheckedTrackColor = skin.keyFill,
                        uncheckedBorderColor = Color.Transparent,
                    ),
                    modifier = Modifier.height(20.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(label, style = SpotLightTypography.buttonLabel, color = skin.textPrimary)
        }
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
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(SpotLightRadii.card))
            .background(
                if (selected) skin.activePillStart else skin.keyFill.copy(alpha = skin.keyFill.alpha * 0.45f)
            )
            .border(
                width = 1.dp,
                color = if (selected) skin.rimTopLeft else skin.divider,
                shape = RoundedCornerShape(SpotLightRadii.card),
            )
            .tactilePress(onClick = onClick)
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
                color = if (selected) skin.activePillInk else skin.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = skin.activePillInk,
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
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(SpotLightRadii.card))
            .background(skin.keyFill.copy(alpha = if (selected) 0.55f else 0.25f))
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) skin.activePillStart else skin.divider,
                shape = RoundedCornerShape(SpotLightRadii.card),
            )
            .tactilePress(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 6.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Mini wireframe glyph
            Column(
                modifier = Modifier
                    .size(width = 40.dp, height = 26.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(skin.glassEnd.copy(alpha = 0.6f))
                    .border(1.dp, skin.divider, RoundedCornerShape(6.dp))
                    .padding(4.dp),
                verticalArrangement = when (style) {
                    LayoutStyle.TOP_CLASSIC -> Arrangement.Top
                    LayoutStyle.TITANIUM_ISLAND -> Arrangement.Center
                    LayoutStyle.THUMB_DECK -> Arrangement.Bottom
                },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(if (selected) skin.activePillStart else skin.textMuted),
                )
                if (style != LayoutStyle.TITANIUM_ISLAND) {
                    Spacer(Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(skin.textMuted.copy(alpha = 0.6f)),
                    )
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

@Composable
private fun TogglePillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val skin = LocalSpotLightSkin.current
    LiquidGlassPill(
        active = selected,
        modifier = modifier.tactilePress(onClick = onClick),
    ) {
        Text(
            text = label,
            style = SpotLightTypography.buttonLabel,
            color = if (selected) skin.activePillInk else skin.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 8.dp, vertical = 9.dp),
        )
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
    LiquidGlassPill(
        active = selected,
        modifier = modifier.tactilePress(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (preview.hasEspresso3D) {
                Image(
                    painter = painterResource(R.drawable.espresso_orb_active),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(15.dp)
                        .clip(CircleShape)
                        .border(0.75.dp, preview.rimTopLeft, CircleShape),
                )
            } else {
                val swatchBrush = if (preview.hasAuroraShader) {
                    Brush.linearGradient(
                        listOf(
                            Color(0xFF2574F1),
                            Color(0xFF16A75D),
                            Color(0xFFF4B911),
                            Color(0xFFEA4138),
                            Color(0xFF7D49EB),
                        )
                    )
                } else {
                    Brush.linearGradient(listOf(preview.swatchHighlight, preview.swatchCore))
                }
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(swatchBrush)
                        .border(0.75.dp, preview.rimTopLeft, CircleShape),
                )
            }
            Spacer(Modifier.width(5.dp))
            Text(
                text = finish.label,
                style = SpotLightTypography.iconLabel,
                color = if (selected) skin.activePillInk else skin.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun HomeAppsExcludePicker(
    allApps: List<AppItem>,
    excludedPackages: Set<String>,
    onTogglePackage: (String) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val skin = LocalSpotLightSkin.current
    LiquidGlassContainer(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 520.dp),
        shape = RoundedCornerShape(28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(SpotLightSpacing.gutter),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Home Screen Apps", style = SpotLightTypography.sheetTitle, color = skin.textPrimary)
                    Text("Checked apps stay hidden from Off-Home", style = SpotLightTypography.metaMono, color = skin.textSecondary)
                }
                LiquidGlassPill(
                    active = true,
                    modifier = Modifier.tactilePress(onClick = onDone),
                ) {
                    Text(
                        text = "Done",
                        style = SpotLightTypography.buttonLabel,
                        color = skin.activePillInk,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(allApps, key = { it.stableKey }) { app ->
                    val checked = app.packageName in excludedPackages
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(SpotLightRadii.chip))
                            .background(if (checked) skin.keyFill else Color.Transparent)
                            .tactilePress { onTogglePackage(app.packageName) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (app.icon != null) {
                            Image(
                                bitmap = app.icon,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(9.dp)),
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = app.label,
                            style = SpotLightTypography.bodyTitle,
                            color = skin.textPrimary,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (checked) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Excluded",
                                tint = skin.textPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
