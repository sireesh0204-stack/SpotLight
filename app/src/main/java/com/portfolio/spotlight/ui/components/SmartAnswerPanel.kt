package com.portfolio.spotlight.ui.components

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.portfolio.spotlight.model.SmartAnswer
import com.portfolio.spotlight.ui.glass.LiquidGlassContainer
import com.portfolio.spotlight.ui.glass.LiquidGlassPill
import com.portfolio.spotlight.ui.motion.tactilePress
import com.portfolio.spotlight.ui.theme.LocalSpotLightSkin
import com.portfolio.spotlight.ui.theme.SpotLightRadii
import com.portfolio.spotlight.ui.theme.SpotLightSpacing
import com.portfolio.spotlight.ui.theme.SpotLightTypography

/**
 * Full Smart Inline Answer Hero Card (Currency, Tip & Bill Split, Math, Units).
 */
@Composable
fun SmartAnswerHeroCard(
    answer: SmartAnswer,
    onCopy: (String) -> Unit,
    onSwapCurrency: () -> Unit,
    onSelectSplit: (Int) -> Unit,
    onOpenCalculator: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val skin = LocalSpotLightSkin.current
    LiquidGlassContainer(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(SpotLightRadii.panel),
        sheenStrength = if (skin.isLight) 0.50f else 0.34f,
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
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(SpotLightRadii.pill))
                        .background(skin.keyFill)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = answer.eyebrow,
                        style = SpotLightTypography.metaMono,
                        color = skin.textSecondary,
                    )
                }

                when (answer) {
                    is SmartAnswer.CurrencyAnswer -> {
                        ActionOrbButton(
                            onClick = onSwapCurrency,
                            contentDescription = "Swap currency",
                            size = 40.dp,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = null,
                                tint = skin.textPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    is SmartAnswer.TipSplitAnswer -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(2, 3, 4).forEach { divisor ->
                                val active = answer.splitCount == divisor
                                LiquidGlassPill(
                                    active = active,
                                    modifier = Modifier.tactilePress { onSelectSplit(divisor) },
                                ) {
                                    Text(
                                        text = "÷$divisor",
                                        style = SpotLightTypography.metaMono,
                                        color = if (active) skin.activePillInk else skin.textSecondary,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }

                    else -> Unit
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = answer.heroValue,
                style = SpotLightTypography.answerHero,
                color = skin.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(Modifier.height(3.dp))

            Text(
                text = answer.subtitle,
                style = SpotLightTypography.metaMono,
                color = skin.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LiquidGlassPill(
                    active = true,
                    modifier = Modifier.tactilePress { onCopy(answer.copyValue) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy",
                            tint = skin.activePillInk,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = "Copy",
                            style = SpotLightTypography.buttonLabel,
                            color = skin.activePillInk,
                        )
                    }
                }

                ActionOrbButton(
                    onClick = onOpenCalculator,
                    contentDescription = "Open Calculator",
                    size = 44.dp,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Calculate,
                        contentDescription = null,
                        tint = skin.textPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

/**
 * Compact Smart Island Hybrid ribbon (inspired by Midnight Sapphire showcase):
 * icon + bold inline answer + hairline divider + bright Copy orb + AI/Search orbs.
 */
@Composable
fun CompactSmartAnswerRibbon(
    answer: SmartAnswer,
    onCopy: (String) -> Unit,
    trailingOrbs: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val skin = LocalSpotLightSkin.current
    LiquidGlassContainer(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(SpotLightRadii.pill),
        sheenStrength = if (skin.isLight) 0.48f else 0.34f,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(skin.keyFill),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (answer is SmartAnswer.WorldTimeAnswer) {
                        Icons.Rounded.Public
                    } else {
                        Icons.Rounded.Calculate
                    },
                    contentDescription = null,
                    tint = skin.textPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }

            Spacer(Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = answer.heroValue,
                    style = SpotLightTypography.compactAnswerHero,
                    color = skin.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = answer.subtitle,
                    style = SpotLightTypography.metaMono,
                    color = skin.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(34.dp)
                    .background(skin.divider),
            )
            Spacer(Modifier.width(8.dp))

            ActionOrbButton(
                onClick = { onCopy(answer.copyValue) },
                contentDescription = "Copy result",
                highlighted = true,
                size = 40.dp,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = null,
                    tint = skin.activePillInk,
                    modifier = Modifier.size(17.dp),
                )
            }
            Spacer(Modifier.width(6.dp))
            trailingOrbs()
        }
    }
}
