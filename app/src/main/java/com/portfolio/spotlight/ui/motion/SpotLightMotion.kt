package com.portfolio.spotlight.ui.motion

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

object SpotLightMotion {
    val AquamorphicEasing = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)
    const val EnterDurationMs = 150
    const val ExitDurationMs = 110
    const val EnterStiffness = 900f
    const val EnterDamping = 0.90f
    const val EnterOffsetDp = 10f
    const val LayoutGlideMs = 260
    const val BackdropBlurRadiusPx = 44
    const val PressedScale = 0.965f

    /** ~30fps ambient shader cadence: silky slow drift with drastically reduced GPU/RenderThread load. */
    const val AuroraFrameIntervalNanos = 33_333_333L

    val PanelSpring: SpringSpec<IntSize> = spring(dampingRatio = 0.86f, stiffness = 620f)
    val SheetSpring: SpringSpec<Float> = spring(dampingRatio = 0.88f, stiffness = 540f)
    val MicroSpring: SpringSpec<Float> = spring(dampingRatio = 0.78f, stiffness = 720f)
    val TabSpring: SpringSpec<Float> = spring(dampingRatio = 0.82f, stiffness = 680f)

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
 * Intercepts unused drag delta past top/bottom boundaries and rebounds cleanly with spring physics,
 * keeping drag tracking synchronous to avoid rebound/snap races.
 */
fun Modifier.rubberBandOverscroll(
    maxOverscrollDp: Dp = 64.dp,
    enabled: Boolean = true,
): Modifier = composed {
    if (!enabled) return@composed this

    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val overscrollRaw = remember { Animatable(0f) }
    val maxVisualPx = with(density) { maxOverscrollDp.toPx() }
    val maxRawPx = maxVisualPx * 4f

    val connection = remember(maxVisualPx, scope) {
        var activeRebound: Job? = null
        var rawCurrent = 0f

        fun syncSnap(value: Float) {
            rawCurrent = value
            activeRebound?.cancel()
            activeRebound = null
            scope.launch { overscrollRaw.snapTo(value) }
        }

        fun startRebound() {
            activeRebound?.cancel()
            activeRebound = scope.launch {
                overscrollRaw.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.80f, stiffness = 360f),
                )
                rawCurrent = 0f
            }
        }

        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.Drag) return Offset.Zero
                if (activeRebound != null) {
                    rawCurrent = overscrollRaw.value
                }
                if (rawCurrent == 0f || available.y == 0f) return Offset.Zero

                val pullingBackToCenter = (rawCurrent > 0f && available.y < 0f) || (rawCurrent < 0f && available.y > 0f)
                if (!pullingBackToCenter) return Offset.Zero

                val next = if (abs(available.y) >= abs(rawCurrent)) 0f else rawCurrent + available.y
                val consumedY = next - rawCurrent
                syncSnap(next)
                return Offset(0f, consumedY)
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (source != NestedScrollSource.Drag || available.y == 0f) return Offset.Zero
                if (activeRebound != null) {
                    rawCurrent = overscrollRaw.value
                }
                val next = (rawCurrent + available.y).coerceIn(-maxRawPx, maxRawPx)
                syncSnap(next)
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (rawCurrent != 0f || overscrollRaw.value != 0f) {
                    startRebound()
                    return available
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (rawCurrent != 0f || overscrollRaw.value != 0f) {
                    startRebound()
                    return available
                }
                if (abs(available.y) > 160f) {
                    val impulse = (available.y * 0.055f).coerceIn(-maxRawPx * 0.42f, maxRawPx * 0.42f)
                    activeRebound?.cancel()
                    activeRebound = scope.launch {
                        overscrollRaw.animateTo(
                            targetValue = impulse,
                            animationSpec = spring(dampingRatio = 1.0f, stiffness = 700f),
                        )
                        overscrollRaw.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(dampingRatio = 0.78f, stiffness = 340f),
                        )
                        rawCurrent = 0f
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
 * Downward elastic swipe-to-dismiss gesture for open backdrop areas and sheet drag handles.
 * Runs strictly in GPU graphicsLayer with rubber-band resistance and tactile threshold feedback.
 */
fun Modifier.elasticDismissDrag(
    thresholdDp: Dp = 88.dp,
    enabled: Boolean = true,
    onDismiss: () -> Unit,
): Modifier = composed {
    if (!enabled) return@composed this

    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val dragOffset = remember { Animatable(0f) }
    val thresholdPx = with(density) { thresholdDp.toPx() }
    val maxVisualPx = thresholdPx * 1.45f

    this
        .pointerInput(thresholdPx) {
            var rawDownPx = 0f
            var crossedThreshold = false

            detectVerticalDragGestures(
                onDragStart = {
                    rawDownPx = 0f
                    crossedThreshold = false
                },
                onVerticalDrag = { _, dragAmount ->
                    rawDownPx = (rawDownPx + dragAmount).coerceAtLeast(0f)
                    val damped = SpotLightMotion.rubberBandOffset(rawDownPx, maxVisualPx, factor = 0.65f)
                    if (!crossedThreshold && damped >= thresholdPx * 0.78f) {
                        crossedThreshold = true
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    } else if (crossedThreshold && damped < thresholdPx * 0.65f) {
                        crossedThreshold = false
                    }
                    scope.launch { dragOffset.snapTo(damped) }
                },
                onDragCancel = {
                    scope.launch {
                        dragOffset.animateTo(0f, animationSpec = SpotLightMotion.SheetSpring)
                    }
                },
                onDragEnd = {
                    val shouldDismiss = dragOffset.value >= thresholdPx * 0.78f
                    if (shouldDismiss) {
                        scope.launch {
                            dragOffset.snapTo(0f)
                        }
                        currentOnDismiss()
                    } else {
                        scope.launch {
                            dragOffset.animateTo(0f, animationSpec = SpotLightMotion.SheetSpring)
                        }
                    }
                },
            )
        }
        .graphicsLayer {
            val dy = dragOffset.value
            if (dy > 0f) {
                val fraction = (dy / thresholdPx).coerceIn(0f, 1f)
                translationY = dy
                val s = 1f - 0.032f * fraction
                scaleX = s
                scaleY = s
                alpha = 1f - 0.14f * fraction
            }
        }
}

/**
 * Lightweight GPU-only staggered micro-entrance (max 64ms total stagger) that never triggers
 * layout reflow or recompositions while settling.
 */
fun Modifier.staggeredEntrance(
    index: Int,
    key: Any = Unit,
): Modifier = composed {
    val progress = remember(key) { Animatable(0f) }
    val density = LocalDensity.current
    val slidePx = with(density) { 8.dp.toPx() }

    LaunchedEffect(key, index) {
        progress.snapTo(0f)
        val staggerMs = (index.coerceIn(0, 4) * 16L)
        if (staggerMs > 0L) delay(staggerMs)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 150,
                easing = SpotLightMotion.AquamorphicEasing,
            ),
        )
    }

    this.graphicsLayer {
        val p = progress.value
        alpha = p
        translationY = (1f - p) * slidePx
        val s = 0.965f + 0.035f * p
        scaleX = s
        scaleY = s
    }
}

/**
 * Zero-reflow, zero-recomposition-per-frame tactile spring press coupled with Android LRA CLOCK_TICK feedback.
 * Scale state is read strictly inside graphicsLayer so presses run at full 120Hz on the render thread.
 */
fun Modifier.tactilePress(
    enabled: Boolean = true,
    role: Role? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (pressed && enabled) SpotLightMotion.PressedScale else 1f,
        animationSpec = if (pressed) {
            spring(dampingRatio = 0.48f, stiffness = 900f)
        } else {
            spring(dampingRatio = 0.92f, stiffness = 460f)
        },
        label = "tactileScale",
    )

    this
        .graphicsLayer {
            val s = scaleState.value
            scaleX = s
            scaleY = s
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
