package com.portfolio.spotlight.model

import org.junit.Assert.assertEquals
import org.junit.Test

class SpotLightSettingsTest {

    @Test
    fun auroraIsDefaultAndEspressoFallsBackCleanly() {
        assertEquals(GlassFinish.AURORA, GlassFinish.fromId(null))
        assertEquals(GlassFinish.AURORA, GlassFinish.fromId("espresso"))
        assertEquals(GlassFinish.AURORA, GlassFinish.fromId("unknown_finish"))
        assertEquals(GlassFinish.AURORA, SpotLightSettings().finish)
        assertEquals(true, SpotLightSettings().showRecentApps)
    }

    @Test
    fun allSevenFinishesRemainSelectable() {
        assertEquals(7, GlassFinish.entries.size)
        assertEquals(GlassFinish.AURORA, GlassFinish.fromId("aurora"))
        assertEquals(GlassFinish.TITANIUM, GlassFinish.fromId("titanium"))
        assertEquals(GlassFinish.GRAPHITE, GlassFinish.fromId("graphite"))
        assertEquals(GlassFinish.BRONZE, GlassFinish.fromId("bronze"))
        assertEquals(GlassFinish.GLACIER, GlassFinish.fromId("glacier"))
        assertEquals(GlassFinish.FOREST, GlassFinish.fromId("forest"))
        assertEquals(GlassFinish.SAPPHIRE, GlassFinish.fromId("sapphire"))
    }
}
