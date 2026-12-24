package com.portfolio.spotlight.model

import org.junit.Assert.assertEquals
import org.junit.Test

class SpotLightSettingsTest {

    @Test
    fun espresso3DIsDefaultFinish() {
        assertEquals(GlassFinish.ESPRESSO, GlassFinish.fromId(null))
        assertEquals(GlassFinish.ESPRESSO, GlassFinish.fromId("unknown_finish"))
        assertEquals(GlassFinish.ESPRESSO, SpotLightSettings().finish)
    }

    @Test
    fun existingFinishesRemainSelectable() {
        assertEquals(8, GlassFinish.entries.size)
        assertEquals(GlassFinish.AURORA, GlassFinish.fromId("aurora"))
        assertEquals(GlassFinish.TITANIUM, GlassFinish.fromId("titanium"))
        assertEquals(GlassFinish.GRAPHITE, GlassFinish.fromId("graphite"))
        assertEquals(GlassFinish.BRONZE, GlassFinish.fromId("bronze"))
        assertEquals(GlassFinish.GLACIER, GlassFinish.fromId("glacier"))
        assertEquals(GlassFinish.FOREST, GlassFinish.fromId("forest"))
        assertEquals(GlassFinish.SAPPHIRE, GlassFinish.fromId("sapphire"))
    }
}
