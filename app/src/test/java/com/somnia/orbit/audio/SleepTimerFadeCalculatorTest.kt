package com.somnia.orbit.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SleepTimerFadeCalculatorTest {

    @Test
    fun `null timer or time above fade window maintains full gain`() {
        assertEquals(1f, SleepTimerFadeCalculator.computeFadeMultiplier(null, 60), 0.0001f)
        assertEquals(1f, SleepTimerFadeCalculator.computeFadeMultiplier(300, 60), 0.0001f)
        assertEquals(1f, SleepTimerFadeCalculator.computeFadeMultiplier(60, 60), 0.0001f)
    }

    @Test
    fun `final window smoothly decays to zero`() {
        val midFade = SleepTimerFadeCalculator.computeFadeMultiplier(30, 60)
        val lateFade = SleepTimerFadeCalculator.computeFadeMultiplier(10, 60)
        val endFade = SleepTimerFadeCalculator.computeFadeMultiplier(0, 60)

        assertTrue(midFade in 0.2f..0.6f)
        assertTrue(lateFade in 0.05f..midFade)
        assertEquals(0f, endFade, 0.0001f)
    }
}
