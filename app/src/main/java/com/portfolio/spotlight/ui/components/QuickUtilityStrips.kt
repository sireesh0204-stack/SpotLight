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
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.portfolio.spotlight.model.ClipboardKind
import com.portfolio.spotlight.model.ClipboardSuggestion
import com.portfolio.spotlight.model.ContactItem
import com.portfolio.spotlight.ui.glass.LiquidGlassContainer
import com.portfolio.spotlight.ui.glass.LiquidGlassPill
import com.portfolio.spotlight.ui.motion.tactilePress
import com.portfolio.spotlight.ui.theme.LocalSpotLightSkin
import com.portfolio.spotlight.ui.theme.SpotLightRadii
import com.portfolio.spotlight.ui.theme.SpotLightSpacing
import com.portfolio.spotlight.ui.theme.SpotLightTypography

@Composable
fun ContactQuickStrip(
    contacts: List<ContactItem>,
    onCall: (ContactItem) -> Unit,
    onWhatsApp: (ContactItem) -> Unit,
    onSms: (ContactItem) -> Unit,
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
                .padding(horizontal = SpotLightSpacing.md, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            contacts.forEachIndexed { idx, contact ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Brush.verticalGradient(listOf(skin.swatchHighlight, skin.swatchCore)))
                            .border(0.6.dp, skin.rimTopLeft.copy(alpha = 0.5f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = contact.name.take(1).uppercase(),
                            style = SpotLightTypography.buttonLabel,
                            color = skin.monogramInk,
                        )
                    }

                    Spacer(Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = contact.name,
                            style = SpotLightTypography.bodyTitle,
                            color = skin.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = contact.phoneNumber,
                            style = SpotLightTypography.metaMono,
                            color = skin.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(Modifier.width(6.dp))

                    ActionOrbButton(
                        onClick = { onCall(contact) },
                        contentDescription = "Call ${contact.name}",
                        highlighted = true,
                        size = 38.dp,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = null,
                            tint = skin.activePillInk,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    ActionOrbButton(
                        onClick = { onWhatsApp(contact) },
                        contentDescription = "WhatsApp ${contact.name}",
                        size = 38.dp,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Chat,
                            contentDescription = null,
                            tint = skin.iconBrandPositive,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    ActionOrbButton(
                        onClick = { onSms(contact) },
                        contentDescription = "SMS ${contact.name}",
                        size = 38.dp,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sms,
                            contentDescription = null,
                            tint = skin.textPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                if (idx < contacts.lastIndex) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(0.6.dp)
                            .background(skin.divider),
                    )
                }
            }
        }
    }
}

@Composable
fun ClipboardQuickChip(
    suggestion: ClipboardSuggestion,
    onAction: (ClipboardSuggestion) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val skin = LocalSpotLightSkin.current
    val (icon, actionText) = when (suggestion.kind) {
        ClipboardKind.URL -> Icons.Rounded.Link to "Open"
        ClipboardKind.PHONE -> Icons.Rounded.Call to "Call"
        ClipboardKind.TEXT -> Icons.Rounded.AutoAwesome to "Ask AI"
    }

    LiquidGlassPill(
        modifier = modifier
            .fillMaxWidth()
            .tactilePress(role = Role.Button) { onAction(suggestion) },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 13.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.ContentPaste,
                contentDescription = null,
                tint = skin.accent,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = suggestion.displaySnippet,
                style = SpotLightTypography.metaMono,
                color = skin.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(SpotLightRadii.pill))
                    .background(skin.activePillStart)
                    .border(0.6.dp, skin.rimTopLeft, RoundedCornerShape(SpotLightRadii.pill))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = skin.activePillInk,
                        modifier = Modifier.size(12.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = actionText,
                        style = SpotLightTypography.metaMono,
                        color = skin.activePillInk,
                    )
                }
            }
            Spacer(Modifier.width(5.dp))
            ActionOrbButton(
                onClick = onDismiss,
                contentDescription = "Dismiss clipboard",
                size = 32.dp,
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
