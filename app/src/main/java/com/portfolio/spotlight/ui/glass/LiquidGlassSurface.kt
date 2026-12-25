package com.portfolio.spotlight.ui.glass

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.RadialGradient
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.portfolio.spotlight.ui.motion.SpotLightMotion
import com.portfolio.spotlight.ui.theme.LocalSpotLightSkin
import com.portfolio.spotlight.ui.theme.SpotLightRadii
import com.portfolio.spotlight.ui.theme.SpotLightSkinPalette
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Shared single-clock time provider (seconds) read strictly during the draw phase
 * so ambient Aurora motion incurs zero Compose recompositions.
 */
val LocalAuroraTimeProvider = staticCompositionLocalOf<() -> Float> { { 0f } }

/**
 * Ultra-lightweight AGSL sheen shader (API 33+):
 * Replaces expensive per-pixel pow() calls with pure polynomial multiplies for smooth 120Hz cards.
 */
private const val LIQUID_GLASS_AGSL = """
uniform float2 uSize;
layout(color) uniform half4 uTint;
uniform half uStrength;

half4 main(float2 coord) {
    float2 uv = coord / max(uSize, float2(1.0));
    float invY = clamp(1.0 - uv.y, 0.0, 1.0);
    float topBand = invY * invY * invY;

    float2 d = (uv - float2(0.15, 0.05)) * float2(0.85, 1.65);
    float corner = clamp(1.0 - dot(d, d), 0.0, 1.0);
    float cornerCatch = corner * corner;

    float bot = clamp(uv.y - 0.66, 0.0, 1.0);
    float bottomBounce = bot * bot * 0.42;

    float alpha = clamp((topBand * 0.40 + cornerCatch * 0.56 + bottomBounce) * uStrength, 0.0, 0.28);
    return half4(uTint.rgb * alpha, alpha);
}
"""

/**
 * Deep-space jewel-toned Aurora AGSL backdrop (API 33+):
 * - Zero muddy yellow/red/green RGB mixing: strictly harmonious cobalt, cyan-teal, indigo, violet & orchid.
 * - Zero sin/cos/exp/pow/branching per pixel: orbital positions & jewel colors are computed once per frame
 *   on CPU and fed as uniforms, slashing GPU/RenderThread fragment cost by ~80%.
 * - Dual focal lighting lifted into visible upper canvas (y~0.25) and above-IME island dock (y~0.57).
 */
private const val AURORA_BACKDROP_AGSL = """
uniform float2 uSize;
uniform float2 uOrb1;
uniform float2 uOrb2;
uniform float2 uOrb3;
uniform float3 uCol1;
uniform float3 uCol2;
uniform float3 uCol3;
uniform float uBoost;

float fastGrain(float2 p) {
    float3 p3 = fract(float3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

half4 main(float2 fragCoord) {
    float2 safeSize = max(uSize, float2(1.0));
    float2 uv = fragCoord / safeSize;
    float aspect = safeSize.x / safeSize.y;
    float2 p = float2((uv.x - 0.5) * aspect, uv.y);

    float2 d1 = p - uOrb1;
    float2 d2 = p - uOrb2;
    float2 d3 = p - uOrb3;

    // Smooth rational Lorentzian falloff (zero exp/sqrt per pixel)
    float w1 = 1.0 / (1.0 + dot(d1, d1) * 5.2);
    float w2 = 1.0 / (1.0 + dot(d2, d2) * 5.8);
    float w3 = 1.0 / (1.0 + dot(d3, d3) * 4.8);

    // Subtle deep-space obsidian base (#060913 -> #090D1A)
    half3 baseCol = mix(half3(0.024, 0.035, 0.075), half3(0.035, 0.051, 0.102), half(uv.y));

    half3 glow = half3(uCol1) * half(w1 * 0.44)
               + half3(uCol2) * half(w2 * 0.34)
               + half3(uCol3) * half(w3 * (0.36 + 0.12 * uBoost));

    // Gentle top-stage + above-IME focal lift so upper canvas feels luminous and intentional
    float upperDist = uv.y - 0.25;
    float dockDist = uv.y - 0.58;
    float lift = 0.84 + 0.20 / (1.0 + upperDist * upperDist * 14.0)
                      + (0.14 + 0.08 * uBoost) / (1.0 + dockDist * dockDist * 18.0);

    half3 col = baseCol + glow * half(lift);

    // Fine anti-banded film grain across the obsidian canvas
    float grain = fastGrain(floor(fragCoord * 0.75)) - 0.5;
    col += half3(grain) * half(0.022);

    return half4(clamp(col, 0.0, 1.0), 1.0);
}
"""

private val fallbackGrainPaint by lazy {
    val size = 64
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    var seed = 0x517CC1B7L
    val pixels = IntArray(size * size)
    for (i in pixels.indices) {
        seed = seed * 6364136223846793005L + 1442695040888963407L
        val lum = ((seed ushr 32) and 0xFFL).toInt()
        pixels[i] = android.graphics.Color.argb(255, lum, lum, lum)
    }
    bmp.setPixels(pixels, 0, size, 0, 0, size, size)
    android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        shader = BitmapShader(bmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        alpha = 13
    }
}

private fun lerpF(a: Float, b: Float, t: Float): Float = a + (b - a) * t

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun Modifier.agslGlassSheen(tint: Color, strength: Float): Modifier = drawWithCache {
    val brush = try {
        val shader = RuntimeShader(LIQUID_GLASS_AGSL)
        shader.setFloatUniform("uSize", size.width, size.height)
        shader.setColorUniform(
            "uTint",
            android.graphics.Color.argb(
                (tint.alpha * 255).toInt(),
                (tint.red * 255).toInt(),
                (tint.green * 255).toInt(),
                (tint.blue * 255).toInt(),
            ),
        )
        shader.setFloatUniform("uStrength", strength)
        ShaderBrush(shader)
    } catch (_: Throwable) {
        null
    }
    onDrawBehind {
        if (brush != null) {
            try {
                drawRect(brush = brush)
            } catch (_: Throwable) {
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun Modifier.agslAuroraBackdrop(
    timeProvider: () -> Float,
    focusBoostProvider: () -> Float,
): Modifier = drawWithCache {
    val shader = try {
        RuntimeShader(AURORA_BACKDROP_AGSL).also {
            it.setFloatUniform("uSize", size.width, size.height)
        }
    } catch (_: Throwable) {
        null
    }
    val brush = shader?.let { ShaderBrush(it) }
    val aspect = if (size.height > 0f) size.width / size.height else 0.45f

    onDrawBehind {
        if (shader != null && brush != null) {
            try {
                val t = timeProvider()
                val boost = focusBoostProvider().coerceIn(0f, 1f)

                // Jewel harmonics computed ONCE per frame (zero trig/branching in GPU shader!)
                val w1 = 0.5f + 0.5f * sin(t * 0.42f)
                val w2 = 0.5f + 0.5f * cos(t * 0.34f + 1.4f)
                val w3 = 0.5f + 0.5f * sin(t * 0.30f + 2.8f)

                // Orb 1: Deep Cobalt (#1A45B8) <-> Electric Sapphire (#2D6CF0)
                val r1 = lerpF(0.102f, 0.176f, w1)
                val g1 = lerpF(0.271f, 0.424f, w1)
                val b1 = lerpF(0.722f, 0.941f, w1)

                // Orb 2: Cyan-Teal (#0F6E8C) <-> Royal Indigo (#4236B8)
                val r2 = lerpF(0.059f, 0.259f, w2)
                val g2 = lerpF(0.431f, 0.212f, w2)
                val b2 = lerpF(0.549f, 0.722f, w2)

                // Orb 3: Royal Violet (#4A2090) <-> Soft Orchid (#6E268A)
                val r3 = lerpF(0.290f, 0.431f, w3)
                val g3 = lerpF(0.125f, 0.149f, w3)
                val b3 = lerpF(0.565f, 0.541f, w3)

                // Dual-stage orbital centers: upper idle stage (y~0.23..0.34) + above-IME dock (y~0.54..0.62)
                val x1 = aspect * 0.34f * sin(t * 0.36f)
                val y1 = 0.23f + 0.08f * cos(t * 0.44f)

                val x2 = aspect * 0.38f * cos(t * 0.28f + 1.7f)
                val y2 = 0.36f + 0.09f * sin(t * 0.38f + 0.9f)

                val x3 = aspect * 0.30f * sin(t * 0.31f + 3.5f)
                val y3 = 0.57f + 0.06f * cos(t * 0.40f + 2.1f)

                shader.setFloatUniform("uOrb1", x1, y1)
                shader.setFloatUniform("uOrb2", x2, y2)
                shader.setFloatUniform("uOrb3", x3, y3)
                shader.setFloatUniform("uCol1", r1, g1, b1)
                shader.setFloatUniform("uCol2", r2, g2, b2)
                shader.setFloatUniform("uCol3", r3, g3, b3)
                shader.setFloatUniform("uBoost", boost)

                drawRect(brush = brush)
            } catch (_: Throwable) {
                drawRect(color = Color(0xFF070A12))
            }
        } else {
            drawRect(color = Color(0xFF070A12))
        }
    }
}

/**
 * Zero-allocation API 31–32 Aurora fallback:
 * Pre-allocates unit RadialGradients and updates only Matrix transforms during draw.
 */
private fun Modifier.fallbackAuroraBackdrop(
    timeProvider: () -> Float,
    focusBoostProvider: () -> Float,
): Modifier = drawWithCache {
    val baseColor = android.graphics.Color.rgb(7, 10, 18)
    val stops = floatArrayOf(0f, 0.55f, 1f)
    val g1 = RadialGradient(
        0f, 0f, 1f,
        intArrayOf(0x662256D8, 0x261B42A8, 0x001B42A8),
        stops,
        Shader.TileMode.CLAMP,
    )
    val g2 = RadialGradient(
        0f, 0f, 1f,
        intArrayOf(0x5211728F, 0x1F105A75, 0x00105A75),
        stops,
        Shader.TileMode.CLAMP,
    )
    val g3 = RadialGradient(
        0f, 0f, 1f,
        intArrayOf(0x5952249B, 0x223E1B78, 0x003E1B78),
        stops,
        Shader.TileMode.CLAMP,
    )
    val p1 = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { shader = g1 }
    val p2 = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { shader = g2 }
    val p3 = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { shader = g3 }
    val m1 = Matrix()
    val m2 = Matrix()
    val m3 = Matrix()

    onDrawBehind {
        val w = size.width
        val h = size.height
        val t = timeProvider()
        val boost = focusBoostProvider().coerceIn(0f, 1f)
        val radius = max(w, h) * 0.56f
        val nc = drawContext.canvas.nativeCanvas
        nc.drawColor(baseColor)

        val cx1 = w * (0.50f + 0.28f * sin(t * 0.36f))
        val cy1 = h * (0.24f + 0.08f * cos(t * 0.44f))
        m1.setScale(radius, radius)
        m1.postTranslate(cx1, cy1)
        g1.setLocalMatrix(m1)
        nc.drawCircle(cx1, cy1, radius, p1)

        val cx2 = w * (0.50f + 0.30f * cos(t * 0.28f + 1.7f))
        val cy2 = h * (0.37f + 0.08f * sin(t * 0.38f + 0.9f))
        m2.setScale(radius * 0.92f, radius * 0.92f)
        m2.postTranslate(cx2, cy2)
        g2.setLocalMatrix(m2)
        nc.drawCircle(cx2, cy2, radius * 0.92f, p2)

        val cx3 = w * (0.50f + 0.26f * sin(t * 0.31f + 3.5f))
        val cy3 = h * (0.58f + 0.06f * cos(t * 0.40f + 2.1f))
        val r3 = radius * (0.95f + 0.08f * boost)
        m3.setScale(r3, r3)
        m3.postTranslate(cx3, cy3)
        g3.setLocalMatrix(m3)
        nc.drawCircle(cx3, cy3, r3, p3)

        nc.drawRect(0f, 0f, w, h, fallbackGrainPaint)
    }
}

/**
 * Zero-allocation atmospheric Tier-0 backdrop for Titanium, Graphite, Bronze, Glacier, Forest, Sapphire.
 * Separates the full-screen canvas cleanly from Tier-1 floating glass cards via radial zenith + dock glows.
 */
private fun Modifier.atmosphericSkinBackdrop(
    skin: SpotLightSkinPalette,
): Modifier = drawWithCache {
    val w = size.width
    val h = size.height
    val maxDim = max(w, h).coerceAtLeast(1f)
    val baseBrush = Brush.verticalGradient(listOf(skin.canvasTop, skin.canvasBottom))

    val primaryAlpha = if (skin.isLight) 0.78f else 0.44f
    val secondaryAlpha = if (skin.isLight) 0.46f else 0.32f

    val upperGlow = Brush.radialGradient(
        colors = listOf(
            skin.canvasGlowPrimary.copy(alpha = primaryAlpha),
            skin.canvasGlowPrimary.copy(alpha = primaryAlpha * 0.32f),
            Color.Transparent,
        ),
        center = Offset(w * 0.50f, h * 0.24f),
        radius = maxDim * 0.58f,
    )
    val dockGlow = Brush.radialGradient(
        colors = listOf(
            skin.canvasGlowSecondary.copy(alpha = secondaryAlpha),
            skin.canvasGlowSecondary.copy(alpha = secondaryAlpha * 0.28f),
            Color.Transparent,
        ),
        center = Offset(w * 0.50f, h * 0.60f),
        radius = maxDim * 0.54f,
    )
    val drawGrain = !skin.isLight

    onDrawBehind {
        drawRect(brush = baseBrush)
        drawRect(brush = upperGlow)
        drawRect(brush = dockGlow)
        if (drawGrain) {
            drawContext.canvas.nativeCanvas.drawRect(0f, 0f, size.width, size.height, fallbackGrainPaint)
        }
    }
}

fun Modifier.solidAuroraBackdrop(
    timeProvider: () -> Float,
    skin: SpotLightSkinPalette,
    focusBoostProvider: () -> Float = { 0f },
): Modifier {
    if (skin.hasAuroraShader) {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            this.agslAuroraBackdrop(timeProvider, focusBoostProvider)
        } else {
            this.fallbackAuroraBackdrop(timeProvider, focusBoostProvider)
        }
    }
    return this.atmosphericSkinBackdrop(skin)
}

@Composable
fun LiquidGlassContainer(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(SpotLightRadii.panel),
    borderWidth: Dp = 1.dp,
    skin: SpotLightSkinPalette = LocalSpotLightSkin.current,
    sheenStrength: Float = if (skin.isLight) 0.38f else 0.24f,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit,
) {
    val rimBrush = remember(skin.rimTopLeft, skin.rimBottomRight, skin.isLight, skin.outerShadowRim) {
        if (skin.isLight) {
            Brush.linearGradient(
                colors = listOf(
                    skin.rimTopLeft,
                    skin.outerShadowRim.copy(alpha = 0.14f),
                    skin.rimBottomRight,
                ),
                start = Offset.Zero,
                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    skin.rimTopLeft,
                    skin.rimTopLeft.copy(alpha = skin.rimTopLeft.alpha * 0.32f),
                    skin.rimBottomRight,
                ),
                start = Offset.Zero,
                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
            )
        }
    }

    val fillBrush = remember(skin.surfaceStart, skin.surfaceEnd) {
        Brush.verticalGradient(listOf(skin.surfaceStart, skin.surfaceEnd))
    }

    val sheenModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        remember(skin.shaderTint, sheenStrength) {
            Modifier.agslGlassSheen(tint = skin.shaderTint, strength = sheenStrength)
        }
    } else {
        remember(skin.innerSheen) {
            Modifier.background(
                Brush.verticalGradient(
                    0f to skin.innerSheen.copy(alpha = skin.innerSheen.alpha * 0.55f),
                    0.30f to Color.Transparent,
                )
            )
        }
    }

    val outerRimModifier = if (skin.isLight) {
        Modifier.border(width = 0.75.dp, color = skin.outerShadowRim, shape = shape)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(outerRimModifier)
            .clip(shape)
            .background(fillBrush)
            .then(sheenModifier)
            .border(width = borderWidth, brush = rimBrush, shape = shape),
        contentAlignment = contentAlignment,
        content = content,
    )
}

@Composable
fun LiquidGlassPill(
    modifier: Modifier = Modifier,
    active: Boolean = false,
    focused: Boolean = false,
    skin: SpotLightSkinPalette = LocalSpotLightSkin.current,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(SpotLightRadii.pill)
    if (active) {
        val activeBrush = remember(skin.activePillStart, skin.activePillEnd) {
            Brush.verticalGradient(listOf(skin.activePillStart, skin.activePillEnd))
        }
        val activeRim = remember(skin.isLight) {
            if (skin.isLight) {
                Brush.linearGradient(
                    colors = listOf(Color(0x52FFFFFF), Color(0x18FFFFFF)),
                    start = Offset.Zero,
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
                )
            } else {
                Brush.linearGradient(
                    colors = listOf(Color(0xD6FFFFFF), Color(0x52FFFFFF)),
                    start = Offset.Zero,
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
                )
            }
        }
        Box(
            modifier = modifier
                .clip(shape)
                .background(activeBrush)
                .border(width = 1.dp, brush = activeRim, shape = shape),
            contentAlignment = Alignment.Center,
            content = content,
        )
    } else {
        val focusRingColor by animateColorAsState(
            targetValue = if (focused) {
                skin.accent.copy(alpha = if (skin.isLight) 0.55f else 0.48f)
            } else {
                Color.Transparent
            },
            animationSpec = tween(180, easing = SpotLightMotion.AquamorphicEasing),
            label = "pillFocusRing",
        )
        val focusRingWidth by animateDpAsState(
            targetValue = if (focused) 1.35.dp else 0.dp,
            animationSpec = tween(180, easing = SpotLightMotion.AquamorphicEasing),
            label = "pillFocusWidth",
        )
        LiquidGlassContainer(
            modifier = modifier.then(
                if (focusRingWidth > 0.dp) {
                    Modifier.border(width = focusRingWidth, color = focusRingColor, shape = shape)
                } else {
                    Modifier
                }
            ),
            shape = shape,
            skin = skin,
            sheenStrength = if (skin.isLight) 0.36f else 0.22f,
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}
