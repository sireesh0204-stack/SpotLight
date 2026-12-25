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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.portfolio.spotlight.model.AppItem
import com.portfolio.spotlight.ui.glass.LiquidGlassContainer
import com.portfolio.spotlight.ui.motion.tactilePress
import com.portfolio.spotlight.ui.theme.LocalSpotLightSkin
import com.portfolio.spotlight.ui.theme.SpotLightRadii
import com.portfolio.spotlight.ui.theme.SpotLightSpacing
import com.portfolio.spotlight.ui.theme.SpotLightTypography

/**
 * Frameless 4-column icon-over-label app grid inside a single unified liquid glass panel.
 * Real app icons bring the primary color; subtle edge rims keep dark icons crisp on smoked glass.
 */
@Composable
fun FramelessAppGridPanel(
    title: String,
    badgeText: String?,
    apps: List<AppItem>,
    onAppClick: (AppItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val skin = LocalSpotLightSkin.current
    LiquidGlassContainer(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(SpotLightRadii.panel),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SpotLightSpacing.gutter, vertical = SpotLightSpacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = SpotLightTypography.panelTitle,
                    color = skin.textSecondary,
                )
                if (!badgeText.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(SpotLightRadii.pill))
                            .background(skin.nestedSurface)
                            .border(0.5.dp, skin.divider, RoundedCornerShape(SpotLightRadii.pill))
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = badgeText,
                            style = SpotLightTypography.metaMono,
                            color = skin.textSecondary,
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            val rows = apps.chunked(4)
            rows.forEachIndexed { rowIndex, rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    rowItems.forEachIndexed { colIndex, app ->
                        FramelessAppTile(
                            app = app,
                            iconSize = 48.dp,
                            isTopMatch = rowIndex == 0 && colIndex == 0,
                            onClick = { onAppClick(app) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(4 - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
                if (rowIndex < rows.lastIndex) {
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
fun FramelessAppTile(
    app: AppItem,
    iconSize: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isTopMatch: Boolean = false,
) {
    val skin = LocalSpotLightSkin.current
    val iconShape = RoundedCornerShape(SpotLightRadii.icon)
    val fallbackRim = if (skin.isLight) skin.outerShadowRim else Color.White.copy(alpha = 0.16f)

    // Shape-agnostic soft radial aura behind icons: highlights index 0 without boxing circular icons,
    // and gently lifts dark app icons off smoked obsidian glass.
    val auraBrush = remember(isTopMatch, skin.accent, skin.isLight) {
        when {
            isTopMatch -> Brush.radialGradient(
                colors = listOf(
                    skin.accent.copy(alpha = if (skin.isLight) 0.30f else 0.42f),
                    skin.accent.copy(alpha = if (skin.isLight) 0.10f else 0.15f),
                    Color.Transparent,
                ),
            )
            !skin.isLight -> Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.11f),
                    Color.White.copy(alpha = 0.03f),
                    Color.Transparent,
                ),
            )
            else -> null
        }
    }

    Column(
        modifier = modifier
            .tactilePress(role = Role.Button, onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(iconSize + 8.dp)
                .then(
                    if (auraBrush != null) {
                        Modifier
                            .clip(CircleShape)
                            .background(auraBrush)
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (app.icon != null) {
                Image(
                    bitmap = app.icon,
                    contentDescription = app.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(iconSize)
                        .clip(iconShape),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(iconSize)
                        .clip(iconShape)
                        .background(
                            Brush.verticalGradient(listOf(skin.swatchHighlight, skin.swatchCore))
                        )
                        .border(width = 0.6.dp, color = fallbackRim, shape = iconShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = app.label.take(1).uppercase(),
                        style = SpotLightTypography.sheetTitle,
                        color = skin.monogramInk,
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = app.label,
            style = if (isTopMatch) {
                SpotLightTypography.iconLabel.copy(fontWeight = FontWeight.SemiBold)
            } else {
                SpotLightTypography.iconLabel
            },
            color = skin.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
        )
    }
}

/**
 * Single-row Compact Island ribbon: up to 4 left-anchored frameless apps + hairline divider + 2 circular orbs.
 * Trailing spacers keep 1–2 matched apps anchored predictably on the left instead of stretching across the row.
 */
@Composable
fun CompactIslandAppRibbon(
    apps: List<AppItem>,
    onAppClick: (AppItem) -> Unit,
    trailingOrbs: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val skin = LocalSpotLightSkin.current
    LiquidGlassContainer(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val visible = apps.take(4)
                if (visible.isEmpty()) {
                    Text(
                        text = "No matching apps",
                        style = SpotLightTypography.bodyTitle,
                        color = skin.textMuted,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                } else {
                    visible.forEachIndexed { idx, app ->
                        FramelessAppTile(
                            app = app,
                            iconSize = 40.dp,
                            isTopMatch = idx == 0,
                            onClick = { onAppClick(app) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(4 - visible.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(36.dp)
                    .background(skin.divider),
            )
            Spacer(Modifier.width(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                trailingOrbs()
            }
        }
    }
}

/**
 * Ultra-clean single-row Recent Apps strip shown when idle ONLY if the user has launched apps via SpotLight.
 * Leading history glyph + hairline divider keeps chrome minimal with zero verbose header text.
 */
@Composable
fun RecentAppsRibbon(
    apps: List<AppItem>,
    onAppClick: (AppItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (apps.isEmpty()) return
    val skin = LocalSpotLightSkin.current
    val visible = apps.take(4)

    LiquidGlassContainer(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        sheenStrength = if (skin.isLight) 0.34f else 0.20f,
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(skin.nestedSurface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = "Recent apps",
                    tint = skin.textMuted,
                    modifier = Modifier.size(15.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(32.dp)
                    .background(skin.divider),
            )
            Spacer(Modifier.width(8.dp))

            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                visible.forEach { app ->
                    FramelessAppTile(
                        app = app,
                        iconSize = 38.dp,
                        onClick = { onAppClick(app) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(4 - visible.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun ActionOrbButton(
    onClick: () -> Unit,
    contentDescription: String,
    highlighted: Boolean = false,
    size: Dp = 44.dp,
    content: @Composable () -> Unit,
) {
    val skin = LocalSpotLightSkin.current
    val bgBrush = remember(highlighted, skin) {
        if (highlighted) {
            Brush.verticalGradient(listOf(skin.activePillStart, skin.activePillEnd))
        } else if (skin.isLight) {
            Brush.verticalGradient(
                listOf(
                    skin.nestedSurface.copy(alpha = 0.14f),
                    skin.nestedSurface.copy(alpha = 0.20f),
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    skin.nestedSurface.copy(alpha = 0.18f),
                    skin.surfaceEnd.copy(alpha = 0.72f),
                )
            )
        }
    }
    val rimBrush = remember(highlighted, skin) {
        if (highlighted) {
            Brush.linearGradient(
                colors = listOf(
                    if (skin.isLight) Color(0x4DFFFFFF) else Color(0xCCFFFFFF),
                    skin.rimBottomRight.copy(alpha = 0.45f),
                ),
                start = Offset.Zero,
                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
            )
        } else if (skin.isLight) {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xD9FFFFFF),
                    skin.outerShadowRim,
                ),
                start = Offset.Zero,
                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    skin.rimTopLeft.copy(alpha = 0.42f),
                    skin.rimBottomRight,
                ),
                start = Offset.Zero,
                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
            )
        }
    }
    Box(
        modifier = modifierSafeSemantics(
            Modifier
                .size(size)
                .clip(CircleShape)
                .background(bgBrush)
                .border(width = 0.85.dp, brush = rimBrush, shape = CircleShape)
                .tactilePress(role = Role.Button, onClick = onClick),
            contentDescription = contentDescription,
        ),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

private fun modifierSafeSemantics(modifier: Modifier, contentDescription: String): Modifier =
    modifier.semantics { this.contentDescription = contentDescription }
