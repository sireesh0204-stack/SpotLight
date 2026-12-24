package com.portfolio.spotlight.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.portfolio.spotlight.model.GlassFinish

@Immutable
data class SpotLightSkinPalette(
    val finish: GlassFinish,
    val isLight: Boolean,
    val backdropScrim: Color,
    val glassStart: Color,
    val glassEnd: Color,
    val keyFill: Color,
    val rimTopLeft: Color,
    val rimBottomRight: Color,
    val innerSheen: Color,
    val divider: Color,
    val activePillStart: Color,
    val activePillEnd: Color,
    val activePillInk: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val swatchHighlight: Color,
    val swatchCore: Color,
    val shaderTint: Color,
    val hasAuroraShader: Boolean = false,
    val hasEspresso3D: Boolean = false,
)

object SpotLightSkins {
    // Canonical Warm Espresso Dot-Grid + Blender 5.3 Cycles 3D hardware skin (matches launcher icon 45fab27)
    val Espresso = SpotLightSkinPalette(
        finish = GlassFinish.ESPRESSO,
        isLight = false,
        backdropScrim = Color(0x6612100E),
        glassStart = Color(0xEB2C2824),
        glassEnd = Color(0xF512110F),
        keyFill = Color(0x2EF2E8D8),
        rimTopLeft = Color(0xE6FFFBF2),
        rimBottomRight = Color(0x407A7368),
        innerSheen = Color(0x47FFF5E4),
        divider = Color(0x30F2E8D8),
        activePillStart = Color(0xFFFFFBF2),
        activePillEnd = Color(0xFFAEA699),
        activePillInk = Color(0xFF141210),
        textPrimary = Color(0xFFFFFBF4),
        textSecondary = Color(0xFFD6CEC2),
        textMuted = Color(0xFF9C9386),
        swatchHighlight = Color(0xFFE0D9CD),
        swatchCore = Color(0xFF2B2723),
        shaderTint = Color(0xFFFFF5E4),
        hasEspresso3D = true,
    )

    // Inspired by VoiceFlow's Prismatic Smoked Graphite + animated grainy Google-color aurora
    val Aurora = SpotLightSkinPalette(
        finish = GlassFinish.AURORA,
        isLight = false,
        backdropScrim = Color(0x47090C14),
        glassStart = Color(0xD9101521),
        glassEnd = Color(0xEB090C14),
        keyFill = Color(0x28FFFFFF),
        rimTopLeft = Color(0xA6E2E8F0),
        rimBottomRight = Color(0x22E2E8F0),
        innerSheen = Color(0x33E2E8F0),
        divider = Color(0x29E2E8F0),
        activePillStart = Color(0xFFF4F6FA),
        activePillEnd = Color(0xFFD7DEE9),
        activePillInk = Color(0xFF090C14),
        textPrimary = Color(0xFFF7F9FC),
        textSecondary = Color(0xFFCBD5E1),
        textMuted = Color(0xFF94A3B8),
        swatchHighlight = Color(0xFF4285F4),
        swatchCore = Color(0xFF7D49EB),
        shaderTint = Color(0xFFE2E8F0),
        hasAuroraShader = true,
    )

    val Titanium = SpotLightSkinPalette(
        finish = GlassFinish.TITANIUM,
        isLight = false,
        backdropScrim = Color(0x2E1A1815),
        glassStart = Color(0x9438342F),
        glassEnd = Color(0xB31F1D1A),
        keyFill = Color(0x36FFFFFF),
        rimTopLeft = Color(0xB8FFF8EC),
        rimBottomRight = Color(0x1FFFF8EC),
        innerSheen = Color(0x38FFF8EC),
        divider = Color(0x29FFF6E8),
        activePillStart = Color(0xFFF6F3EC),
        activePillEnd = Color(0xFFDFDBD1),
        activePillInk = Color(0xFF1B1A18),
        textPrimary = Color(0xFFFAF8F4),
        textSecondary = Color(0xFFCFC8BD),
        textMuted = Color(0xFF9F988E),
        swatchHighlight = Color(0xFFE7E2D8),
        swatchCore = Color(0xFF7B746A),
        shaderTint = Color(0xFFFFF4E0),
    )

    val Graphite = SpotLightSkinPalette(
        finish = GlassFinish.GRAPHITE,
        isLight = false,
        backdropScrim = Color(0x380A0A0C),
        glassStart = Color(0xBA18181B),
        glassEnd = Color(0xD60B0B0D),
        keyFill = Color(0x26FFFFFF),
        rimTopLeft = Color(0x8CF0F4FA),
        rimBottomRight = Color(0x17F0F4FA),
        innerSheen = Color(0x2CF0F4FA),
        divider = Color(0x24FFFFFF),
        activePillStart = Color(0xFFF4F5F7),
        activePillEnd = Color(0xFFD8DCE2),
        activePillInk = Color(0xFF0E0F12),
        textPrimary = Color(0xFFF7F8FA),
        textSecondary = Color(0xFFB3B8C2),
        textMuted = Color(0xFF818691),
        swatchHighlight = Color(0xFF5D626E),
        swatchCore = Color(0xFF14161A),
        shaderTint = Color(0xFFE8EEF7),
    )

    val Bronze = SpotLightSkinPalette(
        finish = GlassFinish.BRONZE,
        isLight = false,
        backdropScrim = Color(0x331E120A),
        glassStart = Color(0xA3422A1B),
        glassEnd = Color(0xC224160E),
        keyFill = Color(0x30FFDDC2),
        rimTopLeft = Color(0xB3FFDEBA),
        rimBottomRight = Color(0x1FFFDEBA),
        innerSheen = Color(0x33FFE0BE),
        divider = Color(0x29FFDEC0),
        activePillStart = Color(0xFFF7ECDB),
        activePillEnd = Color(0xFFE5CFAF),
        activePillInk = Color(0xFF24160E),
        textPrimary = Color(0xFFFBF4EA),
        textSecondary = Color(0xFFDCC3AA),
        textMuted = Color(0xFFAD937B),
        swatchHighlight = Color(0xFFE2B48A),
        swatchCore = Color(0xFF6B4226),
        shaderTint = Color(0xFFFFD8B0),
    )

    val Glacier = SpotLightSkinPalette(
        finish = GlassFinish.GLACIER,
        isLight = true,
        backdropScrim = Color(0x38EEF4FC),
        glassStart = Color(0xB8F8FAFF),
        glassEnd = Color(0xCCE6EDF8),
        keyFill = Color(0x66FFFFFF),
        rimTopLeft = Color(0xEEFFFFFF),
        rimBottomRight = Color(0x66FFFFFF),
        innerSheen = Color(0xB3FFFFFF),
        divider = Color(0x2416181D),
        activePillStart = Color(0xFF22262E),
        activePillEnd = Color(0xFF121419),
        activePillInk = Color(0xFFFFFFFF),
        textPrimary = Color(0xFF121418),
        textSecondary = Color(0xFF474E5C),
        textMuted = Color(0xFF697180),
        swatchHighlight = Color(0xFFFFFFFF),
        swatchCore = Color(0xFF9EB5D6),
        shaderTint = Color(0xFFFFFFFF),
    )

    val Forest = SpotLightSkinPalette(
        finish = GlassFinish.FOREST,
        isLight = false,
        backdropScrim = Color(0x330B1A12),
        glassStart = Color(0xAB183024),
        glassEnd = Color(0xCC0D1B14),
        keyFill = Color(0x2CDFF5E8),
        rimTopLeft = Color(0x9CE0F4E8),
        rimBottomRight = Color(0x1AE0F4E8),
        innerSheen = Color(0x2CE0F4E8),
        divider = Color(0x26D6EFE0),
        activePillStart = Color(0xFFF3F0E5),
        activePillEnd = Color(0xFFDDD8C5),
        activePillInk = Color(0xFF12231A),
        textPrimary = Color(0xFFF4F8F5),
        textSecondary = Color(0xFFB4CCB9),
        textMuted = Color(0xFF819C89),
        swatchHighlight = Color(0xFF8AB599),
        swatchCore = Color(0xFF1E3E2E),
        shaderTint = Color(0xFFD9F2E2),
    )

    val Sapphire = SpotLightSkinPalette(
        finish = GlassFinish.SAPPHIRE,
        isLight = false,
        backdropScrim = Color(0x38090E1E),
        glassStart = Color(0xB0141C35),
        glassEnd = Color(0xD10B1020),
        keyFill = Color(0x2CE2ECFF),
        rimTopLeft = Color(0xA6E2ECFF),
        rimBottomRight = Color(0x1AE2ECFF),
        innerSheen = Color(0x30E2ECFF),
        divider = Color(0x26DCE6FF),
        activePillStart = Color(0xFFF6F8FE),
        activePillEnd = Color(0xFFDDE4F4),
        activePillInk = Color(0xFF0E1324),
        textPrimary = Color(0xFFF5F8FF),
        textSecondary = Color(0xFFB4C0DC),
        textMuted = Color(0xFF8290B0),
        swatchHighlight = Color(0xFF9EB4EA),
        swatchCore = Color(0xFF19244A),
        shaderTint = Color(0xFFDDE8FF),
    )

    fun forFinish(finish: GlassFinish): SpotLightSkinPalette = when (finish) {
        GlassFinish.ESPRESSO -> Espresso
        GlassFinish.AURORA -> Aurora
        GlassFinish.TITANIUM -> Titanium
        GlassFinish.GRAPHITE -> Graphite
        GlassFinish.BRONZE -> Bronze
        GlassFinish.GLACIER -> Glacier
        GlassFinish.FOREST -> Forest
        GlassFinish.SAPPHIRE -> Sapphire
    }
}

object SpotLightRadii {
    val pill = 999.dp
    val panel = 24.dp
    val card = 16.dp
    val icon = 15.dp
    val chip = 12.dp
}

object SpotLightSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val gutter = 16.dp
    val xl = 24.dp
    val panelGap = 10.dp
    val minTouchTarget = 48.dp
}

object SpotLightTypography {
    val answerHero = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum",
    )

    val compactAnswerHero = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.2).sp,
        fontFeatureSettings = "tnum",
    )

    val searchInput = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp,
    )

    val sheetTitle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp,
    )

    val panelTitle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.1.sp,
    )

    val buttonLabel = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.1.sp,
    )

    val bodyTitle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 18.sp,
    )

    val iconLabel = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.1.sp,
    )

    val metaMono = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.5.sp,
        lineHeight = 14.sp,
        fontFeatureSettings = "tnum",
    )
}

val LocalSpotLightSkin = staticCompositionLocalOf { SpotLightSkins.Espresso }
