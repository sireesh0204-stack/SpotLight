package com.portfolio.spotlight.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.portfolio.spotlight.model.GlassFinish
import com.portfolio.spotlight.ui.motion.SpotLightMotion

@Immutable
data class SpotLightSkinPalette(
    val finish: GlassFinish,
    val isLight: Boolean,
    val backdropScrim: Color,
    // Tier 0: Full-screen atmospheric canvas
    val canvasTop: Color,
    val canvasBottom: Color,
    val canvasGlowPrimary: Color,
    val canvasGlowSecondary: Color,
    // Tier 1: Elevated floating glass panels & search pill
    val glassStart: Color,
    val glassEnd: Color,
    val surfaceStart: Color = glassStart,
    val surfaceEnd: Color = glassEnd,
    // Tier 2: Nested inner cards, eyebrow pills, icon wells & switches
    val nestedSurface: Color,
    val keyFill: Color,
    val rimTopLeft: Color,
    val rimBottomRight: Color,
    val outerShadowRim: Color,
    val innerSheen: Color,
    val divider: Color,
    val activePillStart: Color,
    val activePillEnd: Color,
    val activePillInk: Color,
    // Focus & brand semantics (WCAG AA across light & dark skins)
    val accent: Color,
    val accentMuted: Color,
    val iconBrandAi: Color,
    val iconBrandSearch: Color,
    val iconBrandLens: Color,
    val iconBrandSong: Color,
    val iconBrandPositive: Color,
    val iconBrandWarning: Color,
    val monogramInk: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val swatchHighlight: Color,
    val swatchCore: Color,
    val shaderTint: Color,
    val hasAuroraShader: Boolean = false,
)

object SpotLightSkins {
    // Deep-space smoked crystal over jewel-toned indigo/cobalt/teal/violet aurora
    val Aurora = SpotLightSkinPalette(
        finish = GlassFinish.AURORA,
        isLight = false,
        backdropScrim = Color(0x47070A12),
        canvasTop = Color(0xFF060913),
        canvasBottom = Color(0xFF090D1A),
        canvasGlowPrimary = Color(0xFF2349C8),
        canvasGlowSecondary = Color(0xFF5A299E),
        glassStart = Color(0xD4111829),
        glassEnd = Color(0xE60B101E),
        surfaceStart = Color(0xD4111829),
        surfaceEnd = Color(0xE60B101E),
        nestedSurface = Color(0x1EE2ECFF),
        keyFill = Color(0x24E2ECFF),
        rimTopLeft = Color(0xA3E6F0FF),
        rimBottomRight = Color(0x24A8C0EE),
        outerShadowRim = Color(0x5202040A),
        innerSheen = Color(0x38DCE8FF),
        divider = Color(0x29D8E4F8),
        activePillStart = Color(0xFFF6F8FC),
        activePillEnd = Color(0xFFDCE4F2),
        activePillInk = Color(0xFF070A12),
        accent = Color(0xFF7BB2FF),
        accentMuted = Color(0x307BB2FF),
        iconBrandAi = Color(0xFF96AAFF),
        iconBrandSearch = Color(0xFF5EA2FF),
        iconBrandLens = Color(0xFF4FD1C5),
        iconBrandSong = Color(0xFFC084FC),
        iconBrandPositive = Color(0xFF34D399),
        iconBrandWarning = Color(0xFFFBBF24),
        monogramInk = Color(0xFFF8FAFF),
        textPrimary = Color(0xFFF8FAFF),
        textSecondary = Color(0xFFC8D4E6),
        textMuted = Color(0xFF8E9DB7),
        swatchHighlight = Color(0xFF4285F4),
        swatchCore = Color(0xFF7D49EB),
        shaderTint = Color(0xFFE2ECFF),
        hasAuroraShader = true,
    )

    // Warm brushed champagne titanium floating above deep espresso-obsidian
    val Titanium = SpotLightSkinPalette(
        finish = GlassFinish.TITANIUM,
        isLight = false,
        backdropScrim = Color(0x2E141210),
        canvasTop = Color(0xFF100F0D),
        canvasBottom = Color(0xFF1A1714),
        canvasGlowPrimary = Color(0xFF4D4539),
        canvasGlowSecondary = Color(0xFF363027),
        glassStart = Color(0xDB2D2A25),
        glassEnd = Color(0xED1F1D19),
        surfaceStart = Color(0xDB2D2A25),
        surfaceEnd = Color(0xED1F1D19),
        nestedSurface = Color(0x1FFFF7EA),
        keyFill = Color(0x28FFF7EA),
        rimTopLeft = Color(0xB3FFF7E8),
        rimBottomRight = Color(0x22FFF7E8),
        outerShadowRim = Color(0x4D080706),
        innerSheen = Color(0x38FFF8EC),
        divider = Color(0x29FFF6E8),
        activePillStart = Color(0xFFF7F4EE),
        activePillEnd = Color(0xFFE0DBD0),
        activePillInk = Color(0xFF171512),
        accent = Color(0xFFE7DEC9),
        accentMuted = Color(0x2BE7DEC9),
        iconBrandAi = Color(0xFF9FB2FF),
        iconBrandSearch = Color(0xFF6EA8FF),
        iconBrandLens = Color(0xFF5EEAD4),
        iconBrandSong = Color(0xFFD4B5FF),
        iconBrandPositive = Color(0xFF4ADE80),
        iconBrandWarning = Color(0xFFFCD34D),
        monogramInk = Color(0xFF171512),
        textPrimary = Color(0xFFFAF8F4),
        textSecondary = Color(0xFFD2CABE),
        textMuted = Color(0xFF9F978B),
        swatchHighlight = Color(0xFFE7E2D8),
        swatchCore = Color(0xFF7B746A),
        shaderTint = Color(0xFFFFF4E0),
    )

    // Stealth anodized matte carbon floating over ultra-deep obsidian
    val Graphite = SpotLightSkinPalette(
        finish = GlassFinish.GRAPHITE,
        isLight = false,
        backdropScrim = Color(0x3807080A),
        canvasTop = Color(0xFF050608),
        canvasBottom = Color(0xFF0B0D11),
        canvasGlowPrimary = Color(0xFF2B3140),
        canvasGlowSecondary = Color(0xFF1D222D),
        glassStart = Color(0xE01B1E26),
        glassEnd = Color(0xF012141B),
        surfaceStart = Color(0xE01B1E26),
        surfaceEnd = Color(0xF012141B),
        nestedSurface = Color(0x1DE8EEF8),
        keyFill = Color(0x24E8EEF8),
        rimTopLeft = Color(0x8FEBF0FA),
        rimBottomRight = Color(0x1CEBF0FA),
        outerShadowRim = Color(0x59000000),
        innerSheen = Color(0x2CF0F4FA),
        divider = Color(0x26FFFFFF),
        activePillStart = Color(0xFFF4F6FA),
        activePillEnd = Color(0xFFD7DCE6),
        activePillInk = Color(0xFF0C0D10),
        accent = Color(0xFFB8C4DA),
        accentMuted = Color(0x29B8C4DA),
        iconBrandAi = Color(0xFF96AAFF),
        iconBrandSearch = Color(0xFF64A4FF),
        iconBrandLens = Color(0xFF5EEAD4),
        iconBrandSong = Color(0xFFC4B5FD),
        iconBrandPositive = Color(0xFF34D399),
        iconBrandWarning = Color(0xFFFBBF24),
        monogramInk = Color(0xFFF7F8FB),
        textPrimary = Color(0xFFF7F8FB),
        textSecondary = Color(0xFFB9C0CE),
        textMuted = Color(0xFF878E9D),
        swatchHighlight = Color(0xFF626876),
        swatchCore = Color(0xFF16181F),
        shaderTint = Color(0xFFE8EEF7),
    )

    // Burnished Swiss copper-bronze above roasted umber canvas
    val Bronze = SpotLightSkinPalette(
        finish = GlassFinish.BRONZE,
        isLight = false,
        backdropScrim = Color(0x33160D07),
        canvasTop = Color(0xFF110A06),
        canvasBottom = Color(0xFF1C100A),
        canvasGlowPrimary = Color(0xFF63371B),
        canvasGlowSecondary = Color(0xFF422311),
        glassStart = Color(0xDB392316),
        glassEnd = Color(0xED24150D),
        surfaceStart = Color(0xDB392316),
        surfaceEnd = Color(0xED24150D),
        nestedSurface = Color(0x20FFDFC2),
        keyFill = Color(0x29FFDFC2),
        rimTopLeft = Color(0xB3FFDEBA),
        rimBottomRight = Color(0x22FFDEBA),
        outerShadowRim = Color(0x4D0A0503),
        innerSheen = Color(0x33FFE0BE),
        divider = Color(0x29FFDEC0),
        activePillStart = Color(0xFFF8EEDD),
        activePillEnd = Color(0xFFE6D0B1),
        activePillInk = Color(0xFF21130B),
        accent = Color(0xFFEDBA8C),
        accentMuted = Color(0x2EEDBA8C),
        iconBrandAi = Color(0xFFA7B4FF),
        iconBrandSearch = Color(0xFF75B0FF),
        iconBrandLens = Color(0xFF5EEAD4),
        iconBrandSong = Color(0xFFE8B4FF),
        iconBrandPositive = Color(0xFF4ADE80),
        iconBrandWarning = Color(0xFFFCD34D),
        monogramInk = Color(0xFF21130B),
        textPrimary = Color(0xFFFBF5EC),
        textSecondary = Color(0xFFDEC5AC),
        textMuted = Color(0xFFB3987F),
        swatchHighlight = Color(0xFFE2B48A),
        swatchCore = Color(0xFF6B4226),
        shaderTint = Color(0xFFFFD8B0),
    )

    // VisionOS-inspired frosted porcelain cards floating above cool alpine mist
    val Glacier = SpotLightSkinPalette(
        finish = GlassFinish.GLACIER,
        isLight = true,
        backdropScrim = Color(0x38D5E2F3),
        canvasTop = Color(0xFFDCE6F4),
        canvasBottom = Color(0xFFC5D4EA),
        canvasGlowPrimary = Color(0xFFF7FAFF),
        canvasGlowSecondary = Color(0xFFA9C2E8),
        glassStart = Color(0xF5FFFFFF),
        glassEnd = Color(0xE8F3F7FD),
        surfaceStart = Color(0xF5FFFFFF),
        surfaceEnd = Color(0xE8F3F7FD),
        nestedSurface = Color(0x160F172A),
        keyFill = Color(0x1C0F172A),
        rimTopLeft = Color(0xFFFFFFFF),
        rimBottomRight = Color(0x381E293B),
        outerShadowRim = Color(0x240F172A),
        innerSheen = Color(0xCCFFFFFF),
        divider = Color(0x220F172A),
        activePillStart = Color(0xFF1D2433),
        activePillEnd = Color(0xFF0E131D),
        activePillInk = Color(0xFFFFFFFF),
        accent = Color(0xFF2563EB),
        accentMuted = Color(0x1F2563EB),
        iconBrandAi = Color(0xFF4F46E5),
        iconBrandSearch = Color(0xFF1D4ED8),
        iconBrandLens = Color(0xFF0D9488),
        iconBrandSong = Color(0xFF7C3AED),
        iconBrandPositive = Color(0xFF0F9D58),
        iconBrandWarning = Color(0xFFD97706),
        monogramInk = Color(0xFF0F172A),
        textPrimary = Color(0xFF0F172A),
        textSecondary = Color(0xFF3E4C63),
        textMuted = Color(0xFF5D6D87),
        swatchHighlight = Color(0xFFFFFFFF),
        swatchCore = Color(0xFF9EB5D6),
        shaderTint = Color(0xFFFFFFFF),
    )

    // Deep alpine emerald smoked glass above dark pine canvas
    val Forest = SpotLightSkinPalette(
        finish = GlassFinish.FOREST,
        isLight = false,
        backdropScrim = Color(0x3307140D),
        canvasTop = Color(0xFF06100B),
        canvasBottom = Color(0xFF0B1A12),
        canvasGlowPrimary = Color(0xFF1B4F38),
        canvasGlowSecondary = Color(0xFF123626),
        glassStart = Color(0xDB173124),
        glassEnd = Color(0xED0E1F17),
        surfaceStart = Color(0xDB173124),
        surfaceEnd = Color(0xED0E1F17),
        nestedSurface = Color(0x1EDCF5E6),
        keyFill = Color(0x26DCF5E6),
        rimTopLeft = Color(0x9EE0F4E8),
        rimBottomRight = Color(0x1EE0F4E8),
        outerShadowRim = Color(0x4D030A06),
        innerSheen = Color(0x2EE0F4E8),
        divider = Color(0x26D6EFE0),
        activePillStart = Color(0xFFF4F1E7),
        activePillEnd = Color(0xFFDDD8C6),
        activePillInk = Color(0xFF0E1E16),
        accent = Color(0xFF6EE7B7),
        accentMuted = Color(0x296EE7B7),
        iconBrandAi = Color(0xFF9BB0FF),
        iconBrandSearch = Color(0xFF66ACFF),
        iconBrandLens = Color(0xFF5EEAD4),
        iconBrandSong = Color(0xFFC4B5FD),
        iconBrandPositive = Color(0xFF4ADE80),
        iconBrandWarning = Color(0xFFFBBF24),
        monogramInk = Color(0xFFF4F9F6),
        textPrimary = Color(0xFFF4F9F6),
        textSecondary = Color(0xFFB7D0BE),
        textMuted = Color(0xFF84A28E),
        swatchHighlight = Color(0xFF8AB599),
        swatchCore = Color(0xFF1E3E2E),
        shaderTint = Color(0xFFD9F2E2),
    )

    // Royal midnight sapphire glass above deep indigo canvas
    val Sapphire = SpotLightSkinPalette(
        finish = GlassFinish.SAPPHIRE,
        isLight = false,
        backdropScrim = Color(0x38060A18),
        canvasTop = Color(0xFF050814),
        canvasBottom = Color(0xFF0A1126),
        canvasGlowPrimary = Color(0xFF1F3B87),
        canvasGlowSecondary = Color(0xFF17265E),
        glassStart = Color(0xDB162244),
        glassEnd = Color(0xED0D152C),
        surfaceStart = Color(0xDB162244),
        surfaceEnd = Color(0xED0D152C),
        nestedSurface = Color(0x1EE0ECFF),
        keyFill = Color(0x26E0ECFF),
        rimTopLeft = Color(0xA6E2ECFF),
        rimBottomRight = Color(0x1EE2ECFF),
        outerShadowRim = Color(0x52020510),
        innerSheen = Color(0x30E2ECFF),
        divider = Color(0x26DCE6FF),
        activePillStart = Color(0xFFF6F8FE),
        activePillEnd = Color(0xFFDCE4F6),
        activePillInk = Color(0xFF0B1124),
        accent = Color(0xFF7CA7FF),
        accentMuted = Color(0x2E7CA7FF),
        iconBrandAi = Color(0xFFA0B2FF),
        iconBrandSearch = Color(0xFF66A8FF),
        iconBrandLens = Color(0xFF4FD1C5),
        iconBrandSong = Color(0xFFC084FC),
        iconBrandPositive = Color(0xFF34D399),
        iconBrandWarning = Color(0xFFFBBF24),
        monogramInk = Color(0xFFF5F8FF),
        textPrimary = Color(0xFFF5F8FF),
        textSecondary = Color(0xFFB8C6E2),
        textMuted = Color(0xFF8696B7),
        swatchHighlight = Color(0xFF9EB4EA),
        swatchCore = Color(0xFF19244A),
        shaderTint = Color(0xFFDDE8FF),
    )

    fun forFinish(finish: GlassFinish): SpotLightSkinPalette = when (finish) {
        GlassFinish.AURORA -> Aurora
        GlassFinish.TITANIUM -> Titanium
        GlassFinish.GRAPHITE -> Graphite
        GlassFinish.BRONZE -> Bronze
        GlassFinish.GLACIER -> Glacier
        GlassFinish.FOREST -> Forest
        GlassFinish.SAPPHIRE -> Sapphire
    }
}

/**
 * Smoothly crossfades all palette tokens over 320ms when the user switches skins.
 */
@Composable
fun animateSpotLightSkin(target: SpotLightSkinPalette): SpotLightSkinPalette {
    val spec = tween<Color>(
        durationMillis = 320,
        easing = SpotLightMotion.AquamorphicEasing,
    )
    val backdropScrim by animateColorAsState(target.backdropScrim, spec, label = "skinBackdropScrim")
    val canvasTop by animateColorAsState(target.canvasTop, spec, label = "skinCanvasTop")
    val canvasBottom by animateColorAsState(target.canvasBottom, spec, label = "skinCanvasBottom")
    val canvasGlowPrimary by animateColorAsState(target.canvasGlowPrimary, spec, label = "skinGlow1")
    val canvasGlowSecondary by animateColorAsState(target.canvasGlowSecondary, spec, label = "skinGlow2")
    val glassStart by animateColorAsState(target.glassStart, spec, label = "skinGlassStart")
    val glassEnd by animateColorAsState(target.glassEnd, spec, label = "skinGlassEnd")
    val nestedSurface by animateColorAsState(target.nestedSurface, spec, label = "skinNested")
    val keyFill by animateColorAsState(target.keyFill, spec, label = "skinKeyFill")
    val rimTopLeft by animateColorAsState(target.rimTopLeft, spec, label = "skinRimTL")
    val rimBottomRight by animateColorAsState(target.rimBottomRight, spec, label = "skinRimBR")
    val outerShadowRim by animateColorAsState(target.outerShadowRim, spec, label = "skinOuterRim")
    val innerSheen by animateColorAsState(target.innerSheen, spec, label = "skinSheen")
    val divider by animateColorAsState(target.divider, spec, label = "skinDivider")
    val activePillStart by animateColorAsState(target.activePillStart, spec, label = "skinActiveStart")
    val activePillEnd by animateColorAsState(target.activePillEnd, spec, label = "skinActiveEnd")
    val activePillInk by animateColorAsState(target.activePillInk, spec, label = "skinActiveInk")
    val accent by animateColorAsState(target.accent, spec, label = "skinAccent")
    val accentMuted by animateColorAsState(target.accentMuted, spec, label = "skinAccentMuted")
    val iconBrandAi by animateColorAsState(target.iconBrandAi, spec, label = "skinBrandAi")
    val iconBrandSearch by animateColorAsState(target.iconBrandSearch, spec, label = "skinBrandSearch")
    val iconBrandLens by animateColorAsState(target.iconBrandLens, spec, label = "skinBrandLens")
    val iconBrandSong by animateColorAsState(target.iconBrandSong, spec, label = "skinBrandSong")
    val iconBrandPositive by animateColorAsState(target.iconBrandPositive, spec, label = "skinBrandPos")
    val iconBrandWarning by animateColorAsState(target.iconBrandWarning, spec, label = "skinBrandWarn")
    val monogramInk by animateColorAsState(target.monogramInk, spec, label = "skinMonogramInk")
    val textPrimary by animateColorAsState(target.textPrimary, spec, label = "skinTextPrimary")
    val textSecondary by animateColorAsState(target.textSecondary, spec, label = "skinTextSecondary")
    val textMuted by animateColorAsState(target.textMuted, spec, label = "skinTextMuted")
    val shaderTint by animateColorAsState(target.shaderTint, spec, label = "skinShaderTint")

    return SpotLightSkinPalette(
        finish = target.finish,
        isLight = target.isLight,
        backdropScrim = backdropScrim,
        canvasTop = canvasTop,
        canvasBottom = canvasBottom,
        canvasGlowPrimary = canvasGlowPrimary,
        canvasGlowSecondary = canvasGlowSecondary,
        glassStart = glassStart,
        glassEnd = glassEnd,
        surfaceStart = glassStart,
        surfaceEnd = glassEnd,
        nestedSurface = nestedSurface,
        keyFill = keyFill,
        rimTopLeft = rimTopLeft,
        rimBottomRight = rimBottomRight,
        outerShadowRim = outerShadowRim,
        innerSheen = innerSheen,
        divider = divider,
        activePillStart = activePillStart,
        activePillEnd = activePillEnd,
        activePillInk = activePillInk,
        accent = accent,
        accentMuted = accentMuted,
        iconBrandAi = iconBrandAi,
        iconBrandSearch = iconBrandSearch,
        iconBrandLens = iconBrandLens,
        iconBrandSong = iconBrandSong,
        iconBrandPositive = iconBrandPositive,
        iconBrandWarning = iconBrandWarning,
        monogramInk = monogramInk,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        textMuted = textMuted,
        swatchHighlight = target.swatchHighlight,
        swatchCore = target.swatchCore,
        shaderTint = shaderTint,
        hasAuroraShader = target.hasAuroraShader,
    )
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
    val ambientClock = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Light,
        fontSize = 52.sp,
        lineHeight = 56.sp,
        letterSpacing = (-1.8).sp,
        fontFeatureSettings = "tnum",
    )

    val ambientDate = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 1.6.sp,
        fontFeatureSettings = "tnum",
    )

    val answerHero = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum",
    )

    val answerHeroMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 25.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.3).sp,
        fontFeatureSettings = "tnum",
    )

    val answerHeroCompact = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.2).sp,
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
        fontSize = 17.sp,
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

    /**
     * Prevents awkward hero truncation on narrow devices by smoothly stepping down
     * typography size for long numbers, currencies, or tool outputs.
     */
    fun responsiveHeroStyle(value: String): TextStyle = when {
        value.length <= 12 -> answerHero
        value.length <= 18 -> answerHeroMedium
        else -> answerHeroCompact
    }
}

val LocalSpotLightSkin = staticCompositionLocalOf { SpotLightSkins.Aurora }
