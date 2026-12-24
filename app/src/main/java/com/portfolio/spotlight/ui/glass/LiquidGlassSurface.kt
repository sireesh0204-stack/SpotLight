package com.portfolio.spotlight.ui.glass

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.portfolio.spotlight.R
import com.portfolio.spotlight.ui.theme.LocalSpotLightSkin
import com.portfolio.spotlight.ui.theme.SpotLightRadii
import com.portfolio.spotlight.ui.theme.SpotLightSkinPalette
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Shared single-clock time provider (seconds) read strictly during the draw phase
 * so Aurora grain animates at 120Hz with zero Compose recompositions.
 */
val LocalAuroraTimeProvider = staticCompositionLocalOf<() -> Float> { { 0f } }

/**
 * Static zero-drain AGSL 3D specular bevel shader layered over the Blender Cycles
 * espresso_panel_surface texture (API 33+).
 */
private const val ESPRESSO_3D_PANEL_AGSL = """
uniform float2 uSize;

float espGrain(float2 p) {
    float3 p3 = fract(float3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

half4 main(float2 coord) {
    float2 safeSize = max(uSize, float2(1.0));
    float2 uv = coord / safeSize;

    // Directional brushed-titanium upper-left studio spotlight sheen
    float spot = pow(clamp(1.0 - length((uv - float2(0.16, 0.08)) * float2(0.85, 1.45)), 0.0, 1.0), 2.3);
    // Crisp inner top chamfer specular lip
    float topLip = pow(clamp(1.0 - uv.y * 14.0, 0.0, 1.0), 2.2) * (0.45 + 0.55 * (1.0 - uv.x));
    // Soft bottom undercut shadow for machined depth
    float bottomShade = pow(clamp((uv.y - 0.72) / 0.28, 0.0, 1.0), 2.0) * 0.22;

    half3 warmGlow = half3(1.0, 0.961, 0.894); // #FFF5E4
    float lightAlpha = clamp(spot * 0.11 + topLip * 0.14, 0.0, 0.22);
    float fine = (espGrain(floor(coord * 0.9)) - 0.5) * 0.018;

    half3 col = warmGlow * half(lightAlpha) + half3(fine) - half3(bottomShade * 0.25);
    half outAlpha = half(clamp(lightAlpha + bottomShade * 0.55 + abs(fine), 0.0, 0.28));
    return half4(clamp(col, -0.1, 1.0), outAlpha);
}
"""

/**
 * Lightweight AGSL sheen shader creating directional liquid-glass lens highlight
 * along the top-left perimeter on Android 13+ (API 33+).
 */
private const val LIQUID_GLASS_AGSL = """
uniform float2 uSize;
layout(color) uniform half4 uTint;
uniform half uStrength;

half4 main(float2 coord) {
    float2 uv = coord / max(uSize, float2(1.0));
    float topBand = pow(clamp(1.0 - uv.y, 0.0, 1.0), 3.2);
    float cornerCatch = pow(clamp(1.0 - length((uv - float2(0.14, 0.04)) * float2(0.9, 1.8)), 0.0, 1.0), 2.4);
    float bottomBounce = pow(clamp(uv.y - 0.65, 0.0, 1.0), 2.2) * 0.28;
    float alpha = clamp((topBand * 0.42 + cornerCatch * 0.58 + bottomBounce) * uStrength, 0.0, 0.30);
    return half4(uTint.rgb * alpha, alpha);
}
"""

/**
 * Grainy fluid Google-color aurora AGSL shader ported from VoiceFlow's AuroraKeyboardRootLayout
 * with translucent smoked-glass alpha so blurred wallpaper remains visible underneath.
 */
private const val AURORA_GRAIN_AGSL = """
uniform float2 uSize;
uniform float uTime;
uniform float uAlpha;
uniform float3 uBaseColor;

float grainHash(float2 p) {
    float3 p3 = fract(float3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

half3 googlePalette(float phase) {
    float idx = mod(phase, 5.0);
    half3 cBlue = half3(0.145, 0.455, 0.945);
    half3 cGreen = half3(0.085, 0.655, 0.365);
    half3 cYellow = half3(0.955, 0.725, 0.065);
    half3 cRed = half3(0.915, 0.255, 0.220);
    half3 cViolet = half3(0.490, 0.285, 0.920);

    if (idx < 1.0) return mix(cBlue, cGreen, smoothstep(0.0, 1.0, idx));
    if (idx < 2.0) return mix(cGreen, cYellow, smoothstep(0.0, 1.0, idx - 1.0));
    if (idx < 3.0) return mix(cYellow, cRed, smoothstep(0.0, 1.0, idx - 2.0));
    if (idx < 4.0) return mix(cRed, cViolet, smoothstep(0.0, 1.0, idx - 3.0));
    return mix(cViolet, cBlue, smoothstep(0.0, 1.0, idx - 4.0));
}

half4 main(float2 fragCoord) {
    float2 safeSize = max(uSize, float2(1.0));
    float2 uv = fragCoord / safeSize;
    float aspect = safeSize.x / safeSize.y;
    float2 p = (uv * 2.0 - 1.0) * float2(aspect, 1.0);
    float2 origin = float2(safeSize.x * 0.50, safeSize.y * 0.86);
    float dist = length((fragCoord - origin) / safeSize);

    float focalLift = 0.78 + 0.32 * exp(-dist * 1.45);
    float t = uTime;
    float2 q = p;
    q.x += 0.42 * sin(p.y * 2.0 + t * 0.72) + 0.20 * cos(p.x * 1.5 - t * 0.54);
    q.y += 0.38 * cos(p.x * 1.8 - t * 0.65) + 0.18 * sin(p.y * 2.1 + t * 0.58);

    float cycle = t * 0.32 + dist * 0.55;
    half3 c1 = googlePalette(cycle);
    half3 c2 = googlePalette(cycle + 1.35);
    half3 c3 = googlePalette(cycle + 2.70);

    float wave = 0.5 + 0.5 * sin(dist * 4.5 - t * 1.6);

    float2 p1 = float2(aspect * 0.72 * sin(t * 0.44), 0.70 * cos(t * 0.59));
    float2 p2 = float2(aspect * 0.76 * cos(t * 0.37 + 2.1), 0.68 * sin(t * 0.51 + 1.2));
    float2 p3 = float2(aspect * 0.68 * sin(t * 0.31 + 4.0), 0.62 * sin(t * 0.47 + 2.6));

    float b1 = exp(-dot(q - p1, q - p1) * 0.58);
    float b2 = exp(-dot(q - p2, q - p2) * 0.62);
    float b3 = exp(-dot(q - p3, q - p3) * 0.72);

    half3 aurora = half3(uBaseColor);
    aurora = mix(aurora, c1, clamp(b1 * 0.90, 0.0, 1.0));
    aurora = mix(aurora, c2, clamp(b2 * 0.80, 0.0, 1.0));
    aurora = mix(aurora, c3, clamp(b3 * 0.62, 0.0, 1.0));
    aurora += c1 * half(wave * 0.085);

    float energy = clamp(0.46 * focalLift, 0.0, 0.74);
    half3 col = mix(half3(uBaseColor), aurora, energy);

    // Anti-banded film grain across 100% of the surface
    float fine = grainHash(floor(fragCoord * 0.85)) - 0.5;
    col += half3(fine) * half(0.048);

    // Top edge smoked-glass specular highlight
    float topSheen = pow(clamp(1.0 - uv.y, 0.0, 1.0), 4.0) * 0.14;
    col += half3(0.89, 0.91, 0.94) * half(topSheen);

    half a = half(uAlpha);
    return half4(clamp(col, 0.0, 1.0) * a, a);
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
        alpha = 20
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun Modifier.agslEspresso3DSheen(): Modifier = drawWithCache {
    val brush = try {
        val shader = RuntimeShader(ESPRESSO_3D_PANEL_AGSL)
        shader.setFloatUniform("uSize", size.width, size.height)
        ShaderBrush(shader)
    } catch (_: Throwable) {
        null
    }
    onDrawBehind {
        if (brush != null) {
            drawRect(brush = brush)
        }
    }
}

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
            drawRect(brush = brush)
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun Modifier.agslAuroraGrain(
    timeProvider: () -> Float,
    alpha: Float = 0.90f,
): Modifier = drawWithCache {
    val shader = try {
        RuntimeShader(AURORA_GRAIN_AGSL).also {
            it.setFloatUniform("uSize", size.width, size.height)
            it.setFloatUniform("uAlpha", alpha)
            it.setFloatUniform("uBaseColor", 0.035f, 0.047f, 0.078f)
        }
    } catch (_: Throwable) {
        null
    }
    val brush = shader?.let { ShaderBrush(it) }
    onDrawBehind {
        if (shader != null && brush != null) {
            shader.setFloatUniform("uTime", timeProvider())
            drawRect(brush = brush)
        }
    }
}

private fun Modifier.fallbackAuroraGrain(
    timeProvider: () -> Float,
): Modifier = drawWithCache {
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    val baseColor = android.graphics.Color.argb(232, 9, 12, 20)
    onDrawBehind {
        val w = size.width
        val h = size.height
        val t = timeProvider()
        val spreadR = max(w, h) * 0.95f
        val nc = drawContext.canvas.nativeCanvas
        nc.drawColor(baseColor)

        val blobs = listOf(
            Triple(
                android.graphics.Color.argb(115, 37, 116, 241),
                w * 0.5f + sin(t * 0.45f) * w * 0.42f,
                h * 0.46f + cos(t * 0.60f) * h * 0.36f,
            ),
            Triple(
                android.graphics.Color.argb(105, 22, 167, 93),
                w * 0.5f + cos(t * 0.38f + 1.8f) * w * 0.44f,
                h * 0.50f + sin(t * 0.52f + 1.1f) * h * 0.36f,
            ),
            Triple(
                android.graphics.Color.argb(95, 244, 185, 17),
                w * 0.5f + sin(t * 0.34f + 3.4f) * w * 0.38f,
                h * 0.52f + cos(t * 0.46f + 2.5f) * h * 0.34f,
            ),
            Triple(
                android.graphics.Color.argb(100, 125, 73, 235),
                w * 0.5f + cos(t * 0.41f + 4.7f) * w * 0.42f,
                h * 0.44f + sin(t * 0.50f + 3.9f) * h * 0.34f,
            ),
        )
        for ((color, cx, cy) in blobs) {
            paint.shader = android.graphics.RadialGradient(
                cx,
                cy,
                spreadR * 0.72f,
                intArrayOf(color, color and 0x00FFFFFF),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP,
            )
            nc.drawCircle(cx, cy, spreadR * 0.72f, paint)
        }
        nc.drawRect(0f, 0f, w, h, fallbackGrainPaint)
    }
}

@Composable
fun LiquidGlassContainer(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(SpotLightRadii.panel),
    borderWidth: Dp = 1.dp,
    skin: SpotLightSkinPalette = LocalSpotLightSkin.current,
    sheenStrength: Float = if (skin.isLight) 0.45f else 0.26f,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit,
) {
    val rimBrush = remember(skin.rimTopLeft, skin.rimBottomRight) {
        Brush.linearGradient(
            colors = listOf(
                skin.rimTopLeft,
                skin.rimTopLeft.copy(alpha = skin.rimTopLeft.alpha * 0.35f),
                skin.rimBottomRight,
            ),
            start = Offset.Zero,
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        )
    }

    if (skin.hasEspresso3D) {
        val espressoRimBrush = remember {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xE6FFFBF2),
                    Color(0xA6E0D9CD),
                    Color(0x66AEA699),
                    Color(0x337A7368),
                ),
                start = Offset.Zero,
                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
            )
        }
        val sheenOverlay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            remember { Modifier.agslEspresso3DSheen() }
        } else {
            remember {
                Modifier.background(
                    Brush.verticalGradient(
                        0f to Color(0x28FFF5E4),
                        0.26f to Color.Transparent,
                        0.76f to Color.Transparent,
                        1f to Color(0x2E000000),
                    )
                )
            }
        }
        Box(
            modifier = modifier
                .shadow(
                    elevation = 14.dp,
                    shape = shape,
                    ambientColor = Color(0xCC050403),
                    spotColor = Color(0xF2000000),
                )
                .clip(shape)
                .border(width = 1.25.dp, brush = espressoRimBrush, shape = shape),
            contentAlignment = contentAlignment,
        ) {
            Image(
                painter = painterResource(R.drawable.espresso_panel_surface),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.94f,
                modifier = Modifier.matchParentSize(),
            )
            Box(modifier = Modifier.matchParentSize().then(sheenOverlay))
            content()
        }
        return
    }

    if (skin.hasAuroraShader) {
        val timeProvider = LocalAuroraTimeProvider.current
        val auroraModifier = remember(timeProvider) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Modifier.agslAuroraGrain(timeProvider = timeProvider)
            } else {
                Modifier.fallbackAuroraGrain(timeProvider = timeProvider)
            }
        }

        Box(
            modifier = modifier
                .clip(shape)
                .then(auroraModifier)
                .border(width = borderWidth, brush = rimBrush, shape = shape),
            contentAlignment = contentAlignment,
            content = content,
        )
        return
    }

    val fillBrush = remember(skin.glassStart, skin.glassEnd) {
        Brush.verticalGradient(listOf(skin.glassStart, skin.glassEnd))
    }

    val sheenModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        remember(skin.shaderTint, sheenStrength) {
            Modifier.agslGlassSheen(tint = skin.shaderTint, strength = sheenStrength)
        }
    } else {
        remember(skin.innerSheen) {
            Modifier.background(
                Brush.verticalGradient(
                    0f to skin.innerSheen.copy(alpha = skin.innerSheen.alpha * 0.6f),
                    0.28f to Color.Transparent,
                )
            )
        }
    }

    Box(
        modifier = modifier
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
    skin: SpotLightSkinPalette = LocalSpotLightSkin.current,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(SpotLightRadii.pill)
    if (active) {
        if (skin.hasEspresso3D) {
            val tiActiveBrush = remember {
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFFFBF2),
                        Color(0xFFE0D9CD),
                        Color(0xFFAEA699),
                        Color(0xFF8A8276),
                    ),
                    start = Offset.Zero,
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
                )
            }
            val tiRimBrush = remember {
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xE6FFFFFF),
                        Color(0x407A7368),
                    ),
                    start = Offset.Zero,
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
                )
            }
            Box(
                modifier = modifier
                    .shadow(
                        elevation = 8.dp,
                        shape = shape,
                        ambientColor = Color(0xB3000000),
                        spotColor = Color(0xE0000000),
                    )
                    .clip(shape)
                    .background(tiActiveBrush)
                    .border(width = 1.dp, brush = tiRimBrush, shape = shape),
                contentAlignment = Alignment.Center,
                content = content,
            )
        } else {
            val activeBrush = remember(skin.activePillStart, skin.activePillEnd) {
                Brush.verticalGradient(listOf(skin.activePillStart, skin.activePillEnd))
            }
            Box(
                modifier = modifier
                    .clip(shape)
                    .background(activeBrush)
                    .border(
                        width = 1.dp,
                        color = if (skin.isLight) Color(0x33FFFFFF) else Color(0xB3FFFFFF),
                        shape = shape,
                    ),
                contentAlignment = Alignment.Center,
                content = content,
            )
        }
    } else {
        LiquidGlassContainer(
            modifier = modifier,
            shape = shape,
            skin = skin,
            sheenStrength = if (skin.isLight) 0.4f else 0.24f,
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}
