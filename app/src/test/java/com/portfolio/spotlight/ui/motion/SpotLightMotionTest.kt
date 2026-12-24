package com.portfolio.spotlight.ui.motion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpotLightMotionTest {

    @Test
    fun rubberBandOffsetIsZeroSymmetricMonotonicAndBounded() {
        val maxVisual = 100f
        assertEquals(0f, SpotLightMotion.rubberBandOffset(0f, maxVisual), 0.0001f)
        assertEquals(0f, SpotLightMotion.rubberBandOffset(150f, 0f), 0.0001f)

        val posSmall = SpotLightMotion.rubberBandOffset(50f, maxVisual)
        val posMid = SpotLightMotion.rubberBandOffset(200f, maxVisual)
        val posHuge = SpotLightMotion.rubberBandOffset(10_000f, maxVisual)

        assertTrue(posSmall > 0f)
        assertTrue(posMid > posSmall)
        assertTrue(posHuge > posMid)
        assertTrue(posHuge < maxVisual)

        assertEquals(-posMid, SpotLightMotion.rubberBandOffset(-200f, maxVisual), 0.0001f)
    }
}
