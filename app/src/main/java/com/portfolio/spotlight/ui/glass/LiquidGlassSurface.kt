package com.portfolio.spotlight.ui.glass

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.portfolio.spotlight.ui.theme.LocalSpotLightSkin
import com.portfolio.spotlight.ui.theme.SpotLightRadii
import com.portfolio.spotlight.ui.theme.SpotLightSkinPalette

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
    val fillBrush = remember(skin.glassStart, skin.glassEnd) {
        Brush.verticalGradient(listOf(skin.glassStart, skin.glassEnd))
    }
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
