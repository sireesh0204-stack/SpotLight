package com.portfolio.spotlight.ui.motion

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role

object SpotLightMotion {
    val AquamorphicEasing = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)
    const val EnterDurationMs = 230
    const val ExitDurationMs = 130
    const val EnterStiffness = 900f
    const val EnterDamping = 0.90f
    const val EnterOffsetDp = 24f
    const val LayoutGlideMs = 340
    const val BackdropBlurRadiusPx = 44
    const val PressedScale = 0.965f
}

/**
 * Zero-reflow tactile spring press coupled with Android LRA CLOCK_TICK feedback.
 * Compression uses underdamped zeta ~0.45, release rebounds cleanly at zeta ~1.0.
 */
fun Modifier.tactilePress(
    enabled: Boolean = true,
    role: Role? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) SpotLightMotion.PressedScale else 1f,
        animationSpec = if (pressed) {
            spring(dampingRatio = 0.45f, stiffness = 900f)
        } else {
            spring(dampingRatio = 1.0f, stiffness = 420f)
        },
        label = "tactileScale",
    )
    val tiltX by animateFloatAsState(
        targetValue = if (pressed && enabled) 4f else 0f,
        animationSpec = if (pressed) {
            spring(dampingRatio = 0.45f, stiffness = 900f)
        } else {
            spring(dampingRatio = 1.0f, stiffness = 420f)
        },
        label = "tactileTiltX",
    )

    this
        .graphicsLayer {
            cameraDistance = 12f * density
            rotationX = tiltX
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            enabled = enabled,
            role = role,
            interactionSource = interactionSource,
            indication = null,
            onClick = {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onClick()
            },
        )
}
