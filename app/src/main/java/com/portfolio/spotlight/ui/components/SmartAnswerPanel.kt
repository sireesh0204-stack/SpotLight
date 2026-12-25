package com.portfolio.spotlight.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.portfolio.spotlight.model.HardwareActionType
import com.portfolio.spotlight.model.QuickNoteItem
import com.portfolio.spotlight.model.QuickToolKind
import com.portfolio.spotlight.model.SmartAnswer
import com.portfolio.spotlight.ui.glass.LiquidGlassContainer
import com.portfolio.spotlight.ui.glass.LiquidGlassPill
import com.portfolio.spotlight.ui.motion.SpotLightMotion
import com.portfolio.spotlight.ui.motion.tactilePress
import com.portfolio.spotlight.ui.theme.LocalSpotLightSkin
import com.portfolio.spotlight.ui.theme.SpotLightRadii
import com.portfolio.spotlight.ui.theme.SpotLightSpacing
import com.portfolio.spotlight.ui.theme.SpotLightTypography

/**
 * Full Smart Inline Answer Hero Card:
 * Currency (Live/Ref), Tip & Bill Split, Math, Units, World Clock (with Local highlight),
 * Calendar, Hardware Controls (all 15 types), Timer/Alarm, Color Swatch, Quick Note,
 * and Quick Tools (Coin, Dice, Random, Password, Local IP).
 */
@Composable
fun SmartAnswerHeroCard(
    answer: SmartAnswer,
    onCopy: (String) -> Unit,
    onSwapCurrency: () -> Unit,
    onSelectSplit: (Int) -> Unit,
    onRegenerateTool: () -> Unit = {},
    onOpenCalculator: () -> Unit,
    onOpenCalendar: () -> Unit = {},
    onHardwareAction: (HardwareActionType) -> Unit = {},
    onTimerAlarmAction: (SmartAnswer.TimerAlarmAnswer) -> Unit = {},
    onStartTimerPreset: (Int) -> Unit = {},
    onSetAlarmPreset: (Int, Int) -> Unit = { _, _ -> },
    onOpenClock: () -> Unit = {},
    savedNotes: List<QuickNoteItem> = emptyList(),
    onSaveLocalNote: (String) -> Unit = {},
    onDeleteLocalNote: (String) -> Unit = {},
    onSendNoteToApp: (String) -> Unit = {},
    onOpenNotesApp: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val skin = LocalSpotLightSkin.current
    var swapSpinSteps by remember { mutableIntStateOf(0) }
    val swapRotationState = animateFloatAsState(
        targetValue = swapSpinSteps * 180f,
        animationSpec = SpotLightMotion.MicroSpring,
        label = "currencySwapSpin",
    )
    var regenSpinSteps by remember { mutableIntStateOf(0) }
    val regenRotationState = animateFloatAsState(
        targetValue = regenSpinSteps * 360f,
        animationSpec = SpotLightMotion.MicroSpring,
        label = "toolRegenSpin",
    )

    LiquidGlassContainer(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(SpotLightRadii.panel),
        sheenStrength = if (skin.isLight) 0.44f else 0.30f,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(SpotLightSpacing.gutter),
        ) {
            // Top eyebrow + contextual action bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                EyebrowBadge(answer = answer)

                when (answer) {
                    is SmartAnswer.CurrencyAnswer -> {
                        ActionOrbButton(
                            onClick = {
                                swapSpinSteps++
                                onSwapCurrency()
                            },
                            contentDescription = "Swap currency",
                            size = 38.dp,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = null,
                                tint = skin.textPrimary,
                                modifier = Modifier
                                    .size(19.dp)
                                    .graphicsLayer { rotationZ = swapRotationState.value },
                            )
                        }
                    }

                    is SmartAnswer.TipSplitAnswer -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(2, 3, 4).forEach { divisor ->
                                val active = answer.splitCount == divisor
                                val pillBg by animateColorAsState(
                                    targetValue = if (active) skin.activePillStart else skin.nestedSurface,
                                    animationSpec = tween(160, easing = SpotLightMotion.AquamorphicEasing),
                                    label = "tipSplitBg_$divisor",
                                )
                                val pillInk by animateColorAsState(
                                    targetValue = if (active) skin.activePillInk else skin.textPrimary,
                                    animationSpec = tween(160, easing = SpotLightMotion.AquamorphicEasing),
                                    label = "tipSplitInk_$divisor",
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(SpotLightRadii.pill))
                                        .background(pillBg)
                                        .border(
                                            width = 0.75.dp,
                                            color = if (active) skin.rimTopLeft else skin.divider,
                                            shape = RoundedCornerShape(SpotLightRadii.pill),
                                        )
                                        .tactilePress(role = Role.RadioButton) { onSelectSplit(divisor) }
                                        .padding(horizontal = 11.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        text = "÷$divisor",
                                        style = SpotLightTypography.metaMono,
                                        color = pillInk,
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

            // Hero body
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
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        answer.weekDays.forEach { day ->
                            val bg = if (day.isHighlighted) skin.activePillStart else skin.nestedSurface
                            val numColor = if (day.isHighlighted) skin.activePillInk else skin.textPrimary
                            val labelColor = if (day.isHighlighted) {
                                skin.activePillInk.copy(alpha = 0.85f)
                            } else {
                                skin.textSecondary
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(bg)
                                    .border(
                                        width = 0.75.dp,
                                        color = if (day.isHighlighted) skin.rimTopLeft else skin.divider,
                                        shape = RoundedCornerShape(12.dp),
                                    )
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(text = day.dayShort, style = SpotLightTypography.metaMono, color = labelColor)
                                Spacer(Modifier.height(3.dp))
                                Text(text = day.dayNum, style = SpotLightTypography.buttonLabel, color = numColor)
                            }
                        }
                    }
                }

                is SmartAnswer.WorldClockBoardAnswer -> {
                    val localClock = answer.clocks.firstOrNull { it.isLocal }
                    val worldClocks = answer.clocks.filterNot { it.isLocal }

                    if (localClock != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(SpotLightRadii.card))
                                .background(skin.accentMuted.copy(alpha = if (skin.isLight) 0.13f else 0.18f))
                                .border(
                                    width = 1.dp,
                                    color = skin.accent.copy(alpha = if (skin.isLight) 0.50f else 0.46f),
                                    shape = RoundedCornerShape(SpotLightRadii.card),
                                )
                                .tactilePress(role = Role.Button) { onCopy("${localClock.city}: ${localClock.timeText}") }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (localClock.city.equals("Local", ignoreCase = true)) "Local Time" else localClock.city,
                                        style = SpotLightTypography.buttonLabel,
                                        color = skin.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (localClock.code.isNotBlank() && !localClock.code.equals("LOCAL", ignoreCase = true)) {
                                        Spacer(Modifier.width(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(SpotLightRadii.pill))
                                                .background(skin.accent.copy(alpha = if (skin.isLight) 0.16f else 0.24f))
                                                .padding(horizontal = 6.dp, vertical = 1.dp),
                                        ) {
                                            Text(
                                                text = localClock.code,
                                                style = SpotLightTypography.metaMono,
                                                color = skin.accent,
                                            )
                                        }
                                    }
                                }
                                if (localClock.offsetText.isNotBlank()) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = localClock.offsetText,
                                        style = SpotLightTypography.metaMono,
                                        color = skin.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = localClock.timeText,
                                style = SpotLightTypography.compactAnswerHero,
                                color = skin.textPrimary,
                                maxLines = 1,
                            )
                        }
                        if (worldClocks.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                        }
                    }

                    val rows = worldClocks.chunked(2)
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
                                        .background(skin.nestedSurface)
                                        .border(0.75.dp, skin.divider, RoundedCornerShape(SpotLightRadii.card))
                                        .tactilePress(role = Role.Button) { onCopy("${clock.city}: ${clock.timeText}") }
                                        .padding(horizontal = 11.dp, vertical = 9.dp),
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
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = clock.code,
                                            style = SpotLightTypography.metaMono,
                                            color = skin.textMuted,
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = clock.timeText,
                                        style = SpotLightTypography.compactAnswerHero,
                                        color = skin.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = clock.offsetText,
                                        style = SpotLightTypography.metaMono,
                                        color = skin.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            repeat(2 - row.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                        if (rIdx < rows.lastIndex) Spacer(Modifier.height(8.dp))
                    }
                }

                is SmartAnswer.ColorSwatchAnswer -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(answer.argbInt))
                                .border(1.25.dp, skin.rimTopLeft, RoundedCornerShape(16.dp)),
                        ) {
                            // Subtle specular glaze on top edge of color specimen
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(22.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.White.copy(alpha = 0.24f), Color.Transparent),
                                        )
                                    ),
                            )
                        }
                        Spacer(Modifier.width(13.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = answer.heroValue,
                                style = SpotLightTypography.responsiveHeroStyle(answer.heroValue).copy(
                                    fontFamily = FontFamily.Monospace,
                                ),
                                color = skin.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = answer.rgbText,
                                style = SpotLightTypography.metaMono,
                                color = skin.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(1.dp))
                            Text(
                                text = answer.hslText,
                                style = SpotLightTypography.metaMono,
                                color = skin.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                is SmartAnswer.HardwareActionAnswer -> {
                    val icon = hardwareActionIcon(answer.actionType)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(skin.accentMuted.copy(alpha = if (skin.isLight) 0.14f else 0.22f))
                                .border(0.75.dp, skin.accent.copy(alpha = 0.35f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = skin.accent,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = answer.heroValue,
                                style = SpotLightTypography.sheetTitle,
                                color = skin.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (answer.subtitle.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = answer.subtitle,
                                    style = SpotLightTypography.metaMono,
                                    color = skin.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                is SmartAnswer.QuickToolAnswer -> {
                    val icon = quickToolIcon(answer.toolKind)
                    val isMonoHero = answer.toolKind == QuickToolKind.PASSWORD || answer.toolKind == QuickToolKind.LOCAL_IP
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(skin.accentMuted.copy(alpha = if (skin.isLight) 0.14f else 0.22f))
                                .border(0.75.dp, skin.accent.copy(alpha = 0.35f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = skin.accent,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            val baseStyle = SpotLightTypography.responsiveHeroStyle(answer.heroValue)
                            Text(
                                text = answer.heroValue,
                                style = if (isMonoHero) {
                                    baseStyle.copy(fontFamily = FontFamily.Monospace)
                                } else {
                                    baseStyle
                                },
                                color = skin.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (answer.subtitle.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = answer.subtitle,
                                    style = SpotLightTypography.metaMono,
                                    color = skin.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                is SmartAnswer.TimerAlarmAnswer -> {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(skin.nestedSurface)
                                    .border(0.75.dp, skin.divider, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (answer.isTimer) Icons.Rounded.Timer else Icons.Rounded.Alarm,
                                    contentDescription = null,
                                    tint = skin.accent,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = answer.heroValue,
                                    style = SpotLightTypography.responsiveHeroStyle(answer.heroValue),
                                    color = skin.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (answer.subtitle.isNotBlank()) {
                                    Text(
                                        text = answer.subtitle,
                                        style = SpotLightTypography.metaMono,
                                        color = skin.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        if (answer.isTimer) {
                            val presets = listOf("1m" to 60, "5m" to 300, "10m" to 600, "15m" to 900, "30m" to 1800)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                presets.forEach { (label, secs) ->
                                    val active = answer.durationSeconds == secs
                                    PresetChoiceChip(
                                        label = label,
                                        active = active,
                                        onClick = { onStartTimerPreset(secs) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        } else {
                            val alarmPresets = listOf(
                                Triple("7:00 AM", 7, 0),
                                Triple("7:30 AM", 7, 30),
                                Triple("8:00 AM", 8, 0),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                alarmPresets.forEach { (label, h, m) ->
                                    val active = answer.hour24 == h && answer.minute == m
                                    PresetChoiceChip(
                                        label = label,
                                        active = active,
                                        onClick = { onSetAlarmPreset(h, m) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }

                is SmartAnswer.QuickNoteAnswer -> {
                    if (answer.noteText.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(skin.nestedSurface)
                                    .border(0.75.dp, skin.divider, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EditNote,
                                    contentDescription = null,
                                    tint = skin.accent,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = answer.heroValue,
                                    style = SpotLightTypography.sheetTitle,
                                    color = skin.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (answer.subtitle.isNotBlank()) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = answer.subtitle,
                                        style = SpotLightTypography.metaMono,
                                        color = skin.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = answer.heroValue,
                                style = SpotLightTypography.sheetTitle,
                                color = skin.textPrimary,
                                maxLines = 1,
                            )
                            if (savedNotes.isEmpty()) {
                                Text(
                                    text = "Type note <text> to save",
                                    style = SpotLightTypography.metaMono,
                                    color = skin.textSecondary,
                                    maxLines = 1,
                                )
                            } else {
                                savedNotes.take(3).forEach { note ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(SpotLightRadii.card))
                                            .background(skin.nestedSurface)
                                            .border(0.75.dp, skin.divider, RoundedCornerShape(SpotLightRadii.card))
                                            .tactilePress(role = Role.Button) { onCopy(note.text) }
                                            .padding(start = 11.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(skin.accent),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = note.text,
                                            style = SpotLightTypography.bodyTitle,
                                            color = skin.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        ActionOrbButton(
                                            onClick = { onDeleteLocalNote(note.id) },
                                            contentDescription = "Delete note",
                                            size = 30.dp,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = null,
                                                tint = skin.textSecondary,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    Text(
                        text = answer.heroValue,
                        style = SpotLightTypography.responsiveHeroStyle(answer.heroValue),
                        color = skin.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (answer.subtitle.isNotBlank()) {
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
            }

            Spacer(Modifier.height(14.dp))

            // Primary action footer row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when (answer) {
                    is SmartAnswer.HardwareActionAnswer -> {
                        LiquidGlassPill(
                            active = true,
                            modifier = Modifier.tactilePress(role = Role.Button) { onHardwareAction(answer.actionType) },
                        ) {
                            Text(
                                text = answer.actionLabel,
                                style = SpotLightTypography.buttonLabel,
                                color = skin.activePillInk,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                            )
                        }
                    }

                    is SmartAnswer.QuickToolAnswer -> {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (answer.copyValue.isNotBlank()) {
                                LiquidGlassPill(
                                    active = true,
                                    modifier = Modifier.tactilePress(role = Role.Button) { onCopy(answer.copyValue) },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = null,
                                            tint = skin.activePillInk,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "Copy",
                                            style = SpotLightTypography.buttonLabel,
                                            color = skin.activePillInk,
                                        )
                                    }
                                }
                            }

                            if (answer.canRegenerate) {
                                val regenLabel = when (answer.toolKind) {
                                    QuickToolKind.COIN -> "Flip"
                                    QuickToolKind.DICE -> "Roll"
                                    QuickToolKind.RANDOM -> "Again"
                                    QuickToolKind.PASSWORD -> "New"
                                    QuickToolKind.LOCAL_IP -> "Refresh"
                                }
                                LiquidGlassPill(
                                    modifier = Modifier.tactilePress(role = Role.Button) {
                                        regenSpinSteps++
                                        onRegenerateTool()
                                    },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            tint = skin.accent,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .graphicsLayer { rotationZ = regenRotationState.value },
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = regenLabel,
                                            style = SpotLightTypography.buttonLabel,
                                            color = skin.textPrimary,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    is SmartAnswer.ColorSwatchAnswer -> {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            LiquidGlassPill(
                                active = true,
                                modifier = Modifier.tactilePress(role = Role.Button) { onCopy(answer.hexCode) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = null,
                                        tint = skin.activePillInk,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Copy HEX",
                                        style = SpotLightTypography.buttonLabel,
                                        color = skin.activePillInk,
                                    )
                                }
                            }
                            LiquidGlassPill(
                                modifier = Modifier.tactilePress(role = Role.Button) { onCopy(answer.rgbText) },
                            ) {
                                Text(
                                    text = "Copy RGB",
                                    style = SpotLightTypography.buttonLabel,
                                    color = skin.textPrimary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }

                    is SmartAnswer.TimerAlarmAnswer -> {
                        LiquidGlassPill(
                            active = true,
                            modifier = Modifier.tactilePress(role = Role.Button) { onTimerAlarmAction(answer) },
                        ) {
                            Text(
                                text = if (answer.isTimer) "Start Timer" else "Set Alarm",
                                style = SpotLightTypography.buttonLabel,
                                color = skin.activePillInk,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                            )
                        }
                        ActionOrbButton(
                            onClick = onOpenClock,
                            contentDescription = "Open Clock",
                            size = 40.dp,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = skin.textPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    is SmartAnswer.QuickNoteAnswer -> {
                        if (answer.noteText.isNotBlank()) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                LiquidGlassPill(
                                    active = true,
                                    modifier = Modifier.tactilePress(role = Role.Button) { onSaveLocalNote(answer.noteText) },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.BookmarkAdd,
                                            contentDescription = null,
                                            tint = skin.activePillInk,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "Save",
                                            style = SpotLightTypography.buttonLabel,
                                            color = skin.activePillInk,
                                        )
                                    }
                                }
                                LiquidGlassPill(
                                    modifier = Modifier.tactilePress(role = Role.Button) { onSendNoteToApp(answer.noteText) },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                            contentDescription = null,
                                            tint = skin.textPrimary,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = "Keep",
                                            style = SpotLightTypography.buttonLabel,
                                            color = skin.textPrimary,
                                        )
                                    }
                                }
                            }
                            ActionOrbButton(
                                onClick = { onCopy(answer.copyValue) },
                                contentDescription = "Copy note",
                                size = 40.dp,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = null,
                                    tint = skin.textPrimary,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        } else {
                            LiquidGlassPill(
                                active = true,
                                modifier = Modifier.tactilePress(role = Role.Button, onClick = onOpenNotesApp),
                            ) {
                                Text(
                                    text = "Open Notes",
                                    style = SpotLightTypography.buttonLabel,
                                    color = skin.activePillInk,
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }

                    else -> {
                        LiquidGlassPill(
                            active = true,
                            modifier = Modifier.tactilePress(role = Role.Button) { onCopy(answer.copyValue) },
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
                                    modifier = Modifier.tactilePress(role = Role.Button, onClick = onOpenCalendar),
                                ) {
                                    Text(
                                        text = "Open Calendar",
                                        style = SpotLightTypography.buttonLabel,
                                        color = skin.textPrimary,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    )
                                }
                            }

                            is SmartAnswer.WorldClockBoardAnswer,
                            is SmartAnswer.WorldTimeAnswer -> Unit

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
    }
}

@Composable
private fun EyebrowBadge(answer: SmartAnswer) {
    val skin = LocalSpotLightSkin.current
    val isLiveFx = answer is SmartAnswer.CurrencyAnswer && answer.isLive
    val eyebrowIcon = when (answer) {
        is SmartAnswer.CurrencyAnswer -> Icons.Rounded.CurrencyExchange
        is SmartAnswer.TipSplitAnswer -> Icons.Rounded.Percent
        is SmartAnswer.MathAnswer -> Icons.Rounded.Calculate
        is SmartAnswer.UnitAnswer -> Icons.Rounded.Straighten
        is SmartAnswer.WorldTimeAnswer,
        is SmartAnswer.WorldClockBoardAnswer -> Icons.Rounded.Public
        is SmartAnswer.CalendarDateAnswer -> Icons.Rounded.CalendarMonth
        is SmartAnswer.HardwareActionAnswer -> Icons.Rounded.Tune
        is SmartAnswer.TimerAlarmAnswer -> if (answer.isTimer) Icons.Rounded.Timer else Icons.Rounded.Alarm
        is SmartAnswer.ColorSwatchAnswer -> Icons.Rounded.Palette
        is SmartAnswer.QuickNoteAnswer -> Icons.Rounded.EditNote
        is SmartAnswer.QuickToolAnswer -> quickToolIcon(answer.toolKind)
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(SpotLightRadii.pill))
            .background(skin.nestedSurface)
            .border(0.6.dp, skin.divider, RoundedCornerShape(SpotLightRadii.pill))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isLiveFx) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(skin.iconBrandPositive),
            )
            Spacer(Modifier.width(6.dp))
        } else {
            Icon(
                imageVector = eyebrowIcon,
                contentDescription = null,
                tint = skin.accent,
                modifier = Modifier.size(12.dp),
            )
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = answer.eyebrow,
            style = SpotLightTypography.metaMono,
            color = skin.textSecondary,
        )
    }
}

@Composable
private fun PresetChoiceChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val skin = LocalSpotLightSkin.current
    val bg by animateColorAsState(
        targetValue = if (active) skin.activePillStart else skin.nestedSurface,
        animationSpec = tween(160, easing = SpotLightMotion.AquamorphicEasing),
        label = "presetBg_$label",
    )
    val ink by animateColorAsState(
        targetValue = if (active) skin.activePillInk else skin.textPrimary,
        animationSpec = tween(160, easing = SpotLightMotion.AquamorphicEasing),
        label = "presetInk_$label",
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(SpotLightRadii.pill))
            .background(bg)
            .border(0.75.dp, if (active) skin.rimTopLeft else skin.divider, RoundedCornerShape(SpotLightRadii.pill))
            .tactilePress(role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = SpotLightTypography.metaMono,
            color = ink,
            maxLines = 1,
        )
    }
}

/**
 * Compact Smart Answer Ribbon:
 * Whole left answer zone is tappable-to-copy (with inline copy micro-cue), freeing ~60dp of
 * horizontal room so 12h+24h World Time and California subtitles never truncate!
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
        shape = RoundedCornerShape(26.dp),
        sheenStrength = if (skin.isLight) 0.42f else 0.30f,
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 10.dp, top = 9.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Entire left answer zone is 1-tap copyable for effortless thumb speed & maximum text width
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .tactilePress(role = Role.Button) { onCopy(answer.copyValue) }
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(skin.nestedSurface)
                        .border(0.6.dp, skin.divider, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = when (answer) {
                            is SmartAnswer.WorldTimeAnswer,
                            is SmartAnswer.WorldClockBoardAnswer -> Icons.Rounded.Public
                            is SmartAnswer.CalendarDateAnswer -> Icons.Rounded.CalendarMonth
                            is SmartAnswer.UnitAnswer -> Icons.Rounded.Straighten
                            else -> Icons.Rounded.Calculate
                        },
                        contentDescription = null,
                        tint = skin.accent,
                        modifier = Modifier.size(17.dp),
                    )
                }

                Spacer(Modifier.width(9.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = answer.heroValue,
                            style = SpotLightTypography.compactAnswerHero,
                            color = skin.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Spacer(Modifier.width(5.dp))
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Tap to copy",
                            tint = skin.textMuted,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                    if (answer.subtitle.isNotBlank()) {
                        Text(
                            text = answer.subtitle,
                            style = SpotLightTypography.metaMono,
                            color = skin.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(30.dp)
                    .background(skin.divider),
            )
            Spacer(Modifier.width(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                trailingOrbs()
            }
        }
    }
}

private fun hardwareActionIcon(type: HardwareActionType): ImageVector = when (type) {
    HardwareActionType.FLASHLIGHT -> Icons.Rounded.FlashlightOn
    HardwareActionType.WIFI -> Icons.Rounded.Wifi
    HardwareActionType.BLUETOOTH -> Icons.Rounded.Bluetooth
    HardwareActionType.HOTSPOT -> Icons.Rounded.WifiTethering
    HardwareActionType.DND -> Icons.Rounded.DoNotDisturbOn
    HardwareActionType.BRIGHTNESS -> Icons.Rounded.Brightness6
    HardwareActionType.BATTERY -> Icons.Rounded.BatteryChargingFull
    HardwareActionType.SOUND -> Icons.AutoMirrored.Rounded.VolumeUp
    HardwareActionType.SETTINGS -> Icons.Rounded.Settings
    HardwareActionType.STORAGE -> Icons.Rounded.Storage
    HardwareActionType.DEVELOPER -> Icons.Rounded.DeveloperMode
    HardwareActionType.AIRPLANE -> Icons.Rounded.AirplanemodeActive
    HardwareActionType.LOCATION -> Icons.Rounded.LocationOn
    HardwareActionType.NFC -> Icons.Rounded.Nfc
    HardwareActionType.APPS -> Icons.Rounded.Apps
}

private fun quickToolIcon(kind: QuickToolKind): ImageVector = when (kind) {
    QuickToolKind.COIN -> Icons.Rounded.MonetizationOn
    QuickToolKind.DICE -> Icons.Rounded.Casino
    QuickToolKind.RANDOM -> Icons.Rounded.Shuffle
    QuickToolKind.PASSWORD -> Icons.Rounded.Key
    QuickToolKind.LOCAL_IP -> Icons.Rounded.Router
}
