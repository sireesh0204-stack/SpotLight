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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.portfolio.spotlight.model.HardwareActionType
import com.portfolio.spotlight.model.QuickNoteItem
import com.portfolio.spotlight.model.SmartAnswer
import com.portfolio.spotlight.ui.glass.LiquidGlassContainer
import com.portfolio.spotlight.ui.glass.LiquidGlassPill
import com.portfolio.spotlight.ui.motion.tactilePress
import com.portfolio.spotlight.ui.theme.LocalSpotLightSkin
import com.portfolio.spotlight.ui.theme.SpotLightRadii
import com.portfolio.spotlight.ui.theme.SpotLightSpacing
import com.portfolio.spotlight.ui.theme.SpotLightTypography

/**
 * Full Smart Inline Answer Hero Card:
 * Currency (Live/Ref), Tip & Bill Split, Math, Units, World Clock, Calendar,
 * Hardware Controls (Torch/Wi-Fi/BT/etc.), Timer/Alarm, Color Swatch, Quick Note.
 */
@Composable
fun SmartAnswerHeroCard(
    answer: SmartAnswer,
    onCopy: (String) -> Unit,
    onSwapCurrency: () -> Unit,
    onSelectSplit: (Int) -> Unit,
    onRegenerateTool: () -> Unit = {}, // TEMP_STUB_FOR_UX_MERGE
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
                                Text(text = day.dayShort, style = SpotLightTypography.metaMono, color = labelColor)
                                Spacer(Modifier.height(2.dp))
                                Text(text = day.dayNum, style = SpotLightTypography.buttonLabel, color = numColor)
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
                                        Text(text = clock.city, style = SpotLightTypography.iconLabel, color = skin.textSecondary, maxLines = 1)
                                        Text(text = clock.code, style = SpotLightTypography.metaMono, color = skin.textMuted)
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    Text(text = clock.timeText, style = SpotLightTypography.sheetTitle, color = skin.textPrimary)
                                    Text(text = clock.offsetText, style = SpotLightTypography.metaMono, color = skin.textSecondary)
                                }
                            }
                        }
                        if (rIdx < rows.lastIndex) Spacer(Modifier.height(8.dp))
                    }
                }

                is SmartAnswer.ColorSwatchAnswer -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(answer.argbInt))
                                .border(1.dp, skin.rimTopLeft, RoundedCornerShape(14.dp)),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(text = answer.heroValue, style = SpotLightTypography.answerHero, color = skin.textPrimary, maxLines = 1)
                            Text(text = answer.subtitle, style = SpotLightTypography.metaMono, color = skin.textSecondary, maxLines = 1)
                        }
                    }
                }

                is SmartAnswer.HardwareActionAnswer -> {
                    val icon = when (answer.actionType) {
                        HardwareActionType.FLASHLIGHT -> Icons.Rounded.FlashlightOn
                        HardwareActionType.WIFI -> Icons.Rounded.Wifi
                        HardwareActionType.BLUETOOTH -> Icons.Rounded.Bluetooth
                        HardwareActionType.HOTSPOT -> Icons.Rounded.WifiTethering
                        HardwareActionType.DND -> Icons.Rounded.DoNotDisturbOn
                        HardwareActionType.BRIGHTNESS -> Icons.Rounded.Brightness6
                        HardwareActionType.BATTERY -> Icons.Rounded.BatteryChargingFull
                        HardwareActionType.SOUND -> Icons.AutoMirrored.Rounded.VolumeUp
                        // TEMP_STUB_FOR_UX_MERGE
                        HardwareActionType.SETTINGS,
                        HardwareActionType.STORAGE,
                        HardwareActionType.DEVELOPER,
                        HardwareActionType.AIRPLANE,
                        HardwareActionType.LOCATION,
                        HardwareActionType.NFC,
                        HardwareActionType.APPS -> Icons.Rounded.Settings
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(skin.keyFill),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(imageVector = icon, contentDescription = null, tint = skin.textPrimary, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(text = answer.heroValue, style = SpotLightTypography.sheetTitle, color = skin.textPrimary, maxLines = 1)
                            Text(text = answer.subtitle, style = SpotLightTypography.metaMono, color = skin.textSecondary, maxLines = 1)
                        }
                    }
                }

                is SmartAnswer.TimerAlarmAnswer -> {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(skin.keyFill),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (answer.isTimer) Icons.Rounded.Timer else Icons.Rounded.Alarm,
                                    contentDescription = null,
                                    tint = skin.textPrimary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(text = answer.heroValue, style = SpotLightTypography.answerHero, color = skin.textPrimary, maxLines = 1)
                                Text(text = answer.subtitle, style = SpotLightTypography.metaMono, color = skin.textSecondary, maxLines = 1)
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
                                    LiquidGlassPill(
                                        active = active,
                                        modifier = Modifier
                                            .weight(1f)
                                            .tactilePress { onStartTimerPreset(secs) },
                                    ) {
                                        Text(
                                            text = label,
                                            style = SpotLightTypography.metaMono,
                                            color = if (active) skin.activePillInk else skin.textPrimary,
                                            maxLines = 1,
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .padding(vertical = 7.dp),
                                        )
                                    }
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
                                    LiquidGlassPill(
                                        active = active,
                                        modifier = Modifier
                                            .weight(1f)
                                            .tactilePress { onSetAlarmPreset(h, m) },
                                    ) {
                                        Text(
                                            text = label,
                                            style = SpotLightTypography.metaMono,
                                            color = if (active) skin.activePillInk else skin.textPrimary,
                                            maxLines = 1,
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .padding(vertical = 7.dp),
                                        )
                                    }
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
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(skin.keyFill),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(imageVector = Icons.Rounded.EditNote, contentDescription = null, tint = skin.textPrimary, modifier = Modifier.size(22.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = answer.heroValue, style = SpotLightTypography.bodyTitle, color = skin.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(2.dp))
                                Text(text = answer.subtitle, style = SpotLightTypography.metaMono, color = skin.textSecondary, maxLines = 1)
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
                                            .background(skin.keyFill.copy(alpha = skin.keyFill.alpha * 0.45f))
                                            .border(0.75.dp, skin.divider, RoundedCornerShape(SpotLightRadii.card))
                                            .tactilePress { onCopy(note.text) }
                                            .padding(start = 12.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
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
                                            size = 28.dp,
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
                            modifier = Modifier.tactilePress { onHardwareAction(answer.actionType) },
                        ) {
                            Text(
                                text = answer.actionLabel,
                                style = SpotLightTypography.buttonLabel,
                                color = skin.activePillInk,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                            )
                        }
                    }

                    is SmartAnswer.TimerAlarmAnswer -> {
                        LiquidGlassPill(
                            active = true,
                            modifier = Modifier.tactilePress { onTimerAlarmAction(answer) },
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
                                    modifier = Modifier.tactilePress { onSaveLocalNote(answer.noteText) },
                                ) {
                                    Text(
                                        text = "Save Note",
                                        style = SpotLightTypography.buttonLabel,
                                        color = skin.activePillInk,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    )
                                }
                                LiquidGlassPill(
                                    modifier = Modifier.tactilePress { onSendNoteToApp(answer.noteText) },
                                ) {
                                    Text(
                                        text = "Send to Keep",
                                        style = SpotLightTypography.buttonLabel,
                                        color = skin.textPrimary,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    )
                                }
                            }
                            ActionOrbButton(
                                onClick = { onCopy(answer.copyValue) },
                                contentDescription = "Copy note",
                                size = 40.dp,
                            ) {
                                Icon(imageVector = Icons.Rounded.ContentCopy, contentDescription = null, tint = skin.textPrimary, modifier = Modifier.size(17.dp))
                            }
                        } else {
                            LiquidGlassPill(
                                active = true,
                                modifier = Modifier.tactilePress(onClick = onOpenNotesApp),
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

                            is SmartAnswer.WorldClockBoardAnswer,
                            is SmartAnswer.ColorSwatchAnswer -> Unit

                            // TEMP_STUB_FOR_UX_MERGE
                            is SmartAnswer.QuickToolAnswer -> {
                                if (answer.canRegenerate) {
                                    ActionOrbButton(
                                        onClick = onRegenerateTool,
                                        contentDescription = "Regenerate",
                                        size = 42.dp,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            tint = skin.textPrimary,
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }
                                }
                            }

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
