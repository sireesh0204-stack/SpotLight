package com.portfolio.spotlight.ui.components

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
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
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
 * Full Smart Inline Answer Hero Card (Currency, Tip & Bill Split, Math, Units, World Clock, Calendar).
 */
@Composable
fun SmartAnswerHeroCard(
    answer: SmartAnswer,
    onCopy: (String) -> Unit,
    onSwapCurrency: () -> Unit,
    onSelectSplit: (Int) -> Unit,
    onOpenCalculator: () -> Unit,
    onOpenCalendar: () -> Unit = {},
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
                            size = 38.dp,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = null,
                                tint = skin.textPrimary,
                                modifier = Modifier.size(19.dp),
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

                    is SmartAnswer.CalendarDateAnswer -> {
                        ActionOrbButton(
                            onClick = onOpenCalendar,
                            contentDescription = "Open Calendar",
                            size = 38.dp,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = skin.textPrimary,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }

                    else -> Unit
                }
            }

            Spacer(Modifier.height(10.dp))

            when (answer) {
                is SmartAnswer.CalendarDateAnswer -> {
                    Text(
                        text = answer.heroValue,
                        style = SpotLightTypography.sheetTitle,
                        color = skin.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = answer.subtitle,
                        style = SpotLightTypography.metaMono,
                        color = skin.textSecondary,
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        answer.weekDays.forEach { day ->
                            val bg = if (day.isHighlighted) skin.activePillStart else skin.keyFill.copy(alpha = 0.25f)
                            val numColor = if (day.isHighlighted) skin.activePillInk else skin.textPrimary
                            val labelColor = if (day.isHighlighted) skin.activePillInk.copy(alpha = 0.72f) else skin.textMuted
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 2.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(bg)
                                    .padding(vertical = 7.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = day.dayShort,
                                    style = SpotLightTypography.metaMono,
                                    color = labelColor,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = day.dayNum,
                                    style = SpotLightTypography.buttonLabel,
                                    color = numColor,
                                )
                            }
                        }
                    }
                }

                is SmartAnswer.WorldClockBoardAnswer -> {
                    val rows = answer.clocks.chunked(2)
                    rows.forEachIndexed { rIdx, row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            row.forEach { clock ->
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(SpotLightRadii.card))
                                        .background(skin.keyFill.copy(alpha = skin.keyFill.alpha * 0.45f))
                                        .border(0.75.dp, skin.divider, RoundedCornerShape(SpotLightRadii.card))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = clock.city,
                                            style = SpotLightTypography.iconLabel,
                                            color = skin.textSecondary,
                                            maxLines = 1,
                                        )
                                        Text(
                                            text = clock.code,
                                            style = SpotLightTypography.metaMono,
                                            color = skin.textMuted,
                                        )
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = clock.timeText,
                                        style = SpotLightTypography.sheetTitle,
                                        color = skin.textPrimary,
                                    )
                                    Text(
                                        text = clock.offsetText,
                                        style = SpotLightTypography.metaMono,
                                        color = skin.textSecondary,
                                    )
                                }
                            }
                        }
                        if (rIdx < rows.lastIndex) Spacer(Modifier.height(8.dp))
                    }
                }

                else -> {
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
                }
            }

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
                            contentDescription = null,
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

                when (answer) {
                    is SmartAnswer.CalendarDateAnswer -> {
                        LiquidGlassPill(
                            modifier = Modifier.tactilePress(onClick = onOpenCalendar),
                        ) {
                            Text(
                                text = "Open Calendar",
                                style = SpotLightTypography.buttonLabel,
                                color = skin.textPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            )
                        }
                    }

                    is SmartAnswer.WorldClockBoardAnswer -> Unit

                    else -> {
                        ActionOrbButton(
                            onClick = onOpenCalculator,
                            contentDescription = "Open Calculator",
                            size = 42.dp,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Calculate,
                                contentDescription = null,
                                tint = skin.textPrimary,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact Smart Island Hybrid ribbon:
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
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(skin.keyFill),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = when (answer) {
                        is SmartAnswer.WorldTimeAnswer,
                        is SmartAnswer.WorldClockBoardAnswer -> Icons.Rounded.Public
                        is SmartAnswer.CalendarDateAnswer -> Icons.Rounded.CalendarMonth
                        else -> Icons.Rounded.Calculate
                    },
                    contentDescription = null,
                    tint = skin.textPrimary,
                    modifier = Modifier.size(19.dp),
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
                size = 38.dp,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = null,
                    tint = skin.activePillInk,
                    modifier = Modifier.size(16.dp),
                )
            }
            Spacer(Modifier.width(6.dp))
            trailingOrbs()
        }
    }
}
