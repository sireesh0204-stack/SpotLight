package com.portfolio.spotlight.ui.motion

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.abs

object SpotLightMotion {
    val AquamorphicEasing = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)
    const val EnterDurationMs = 150
    const val ExitDurationMs = 110
    const val EnterStiffness = 900f
    const val EnterDamping = 0.90f
    const val EnterOffsetDp = 10f
    const val LayoutGlideMs = 340
    const val BackdropBlurRadiusPx = 44
    const val PressedScale = 0.965f

    /**
     * Hyperbolic iOS-style rubber-band resistance curve:
     * returns a smooth, symmetric visual offset strictly bounded below [maxVisualPx].
     */
    fun rubberBandOffset(rawOffsetPx: Float, maxVisualPx: Float, factor: Float = 0.55f): Float {
        if (rawOffsetPx == 0f || maxVisualPx <= 0f) return 0f
        val absX = abs(rawOffsetPx)
        val damped = (absX * factor * maxVisualPx) / (maxVisualPx + factor * absX)
        return if (rawOffsetPx > 0f) damped else -damped
    }
}

/**
 * 120Hz GPU-only iOS-style rubber-band overscroll modifier for vertical scrollables.
 * Intercepts unused drag delta past top/bottom boundaries and rebounds with spring physics.
 */
fun Modifier.rubberBandOverscroll(
    maxOverscrollDp: Dp = 64.dp,
): Modifier = composed {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val overscrollRaw = remember { Animatable(0f) }
    val maxVisualPx = with(density) { maxOverscrollDp.toPx() }
    val maxRawPx = maxVisualPx * 4f

    val connection = remember(maxVisualPx, scope) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.Drag) return Offset.Zero
                val current = overscrollRaw.value
                if (current == 0f || available.y == 0f) return Offset.Zero

                val pullingBackToCenter = (current > 0f && available.y < 0f) || (current < 0f && available.y > 0f)
                if (!pullingBackToCenter) return Offset.Zero

                val next = if (abs(available.y) >= abs(current)) 0f else current + available.y
                val consumedY = next - current
                scope.launch { overscrollRaw.snapTo(next) }
                return Offset(0f, consumedY)
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (source != NestedScrollSource.Drag || available.y == 0f) return Offset.Zero
                val next = (overscrollRaw.value + available.y).coerceIn(-maxRawPx, maxRawPx)
                scope.launch { overscrollRaw.snapTo(next) }
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (overscrollRaw.value != 0f) {
                    scope.launch {
                        overscrollRaw.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(dampingRatio = 0.78f, stiffness = 340f),
                        )
                    }
                    return available
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (overscrollRaw.value != 0f) {
                    scope.launch {
                        overscrollRaw.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(dampingRatio = 0.78f, stiffness = 340f),
                        )
                    }
                    return available
                }
                if (abs(available.y) > 140f) {
                    val impulse = (available.y * 0.06f).coerceIn(-maxRawPx * 0.45f, maxRawPx * 0.45f)
                    scope.launch {
                        overscrollRaw.animateTo(
                            targetValue = impulse,
                            animationSpec = spring(dampingRatio = 1.0f, stiffness = 700f),
                        )
                        overscrollRaw.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(dampingRatio = 0.76f, stiffness = 320f),
                        )
                    }
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    this
        .clipToBounds()
        .nestedScroll(connection)
        .graphicsLayer {
            translationY = SpotLightMotion.rubberBandOffset(overscrollRaw.value, maxVisualPx)
        }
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

    this
        .graphicsLayer {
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
