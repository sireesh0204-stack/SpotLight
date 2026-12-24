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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
 * Avoids nested boxes so real app icons bring the only vibrant color.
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
                            .background(skin.keyFill)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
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
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    rowItems.forEach { app ->
                        FramelessAppTile(
                            app = app,
                            iconSize = 48.dp,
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
) {
    val skin = LocalSpotLightSkin.current
    Column(
        modifier = modifier
            .tactilePress(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (app.icon != null) {
            Image(
                bitmap = app.icon,
                contentDescription = app.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(iconSize)
                    .clip(RoundedCornerShape(SpotLightRadii.icon)),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(iconSize)
                    .clip(RoundedCornerShape(SpotLightRadii.icon))
                    .background(
                        Brush.verticalGradient(listOf(skin.swatchHighlight, skin.swatchCore))
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = app.label.take(1).uppercase(),
                    style = SpotLightTypography.sheetTitle,
                    color = skin.activePillInk,
                )
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = app.label,
            style = SpotLightTypography.iconLabel,
            color = skin.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 3.dp),
        )
    }
}

/**
 * Single-row Compact Island ribbon: up to 4 frameless apps + hairline divider + 2 circular orbs.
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
        shape = RoundedCornerShape(28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val visible = apps.take(4)
                if (visible.isEmpty()) {
                    Text(
                        text = "No matching apps",
                        style = SpotLightTypography.bodyTitle,
                        color = skin.textMuted,
                    )
                } else {
                    visible.forEach { app ->
                        FramelessAppTile(
                            app = app,
                            iconSize = 40.dp,
                            onClick = { onAppClick(app) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(36.dp)
                    .background(skin.divider),
            )
            Spacer(Modifier.width(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                trailingOrbs()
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
        } else {
            Brush.verticalGradient(
                listOf(
                    skin.glassStart.copy(alpha = 0.72f),
                    skin.glassEnd.copy(alpha = 0.84f),
                )
            )
        }
    }
    val rimBrush = remember(highlighted, skin) {
        if (highlighted) {
            Brush.linearGradient(
                colors = listOf(
                    skin.rimTopLeft,
                    skin.rimBottomRight.copy(alpha = 0.45f),
                ),
                start = Offset.Zero,
                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    skin.rimTopLeft.copy(alpha = 0.34f),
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
