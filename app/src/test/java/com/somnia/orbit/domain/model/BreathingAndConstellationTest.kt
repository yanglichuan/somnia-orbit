package com.somnia.orbit.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BreathingAndConstellationTest {

    @Test
    fun `4-7-8 breathing protocol evaluates phases, expansion, and cycle rollover`() {
        val fourSevenEight = BreathingStateCalculator.PROTOCOLS.first { it.id == "4_7_8" }

        val start = BreathingStateCalculator.evaluate(fourSevenEight, 0L)
        assertEquals(BreathPhase.INHALE, start.phase)
        assertEquals(4, start.phaseRemainingSec)
        assertEquals(0, start.completedCycles)

        val holdPhase = BreathingStateCalculator.evaluate(fourSevenEight, 5_000L)
        assertEquals(BreathPhase.HOLD_IN, holdPhase.phase)
        assertEquals(1f, holdPhase.expansionFactor, 0.001f)

        val exhalePhase = BreathingStateCalculator.evaluate(fourSevenEight, 13_000L)
        assertEquals(BreathPhase.EXHALE, exhalePhase.phase)
        assertTrue(exhalePhase.expansionFactor < 1f)

        // 4+7+8 = 19s total per cycle -> 20s enters cycle 1
        val nextCycle = BreathingStateCalculator.evaluate(fourSevenEight, 20_000L)
        assertEquals(1, nextCycle.completedCycles)
        assertEquals(BreathPhase.INHALE, nextCycle.phase)
    }

    @Test
    fun `constellations evaluate lock state and clamped progress accurately`() {
        val badges = ConstellationCatalog.resolveConstellations(
            totalDriftMinutes = 45,
            breathSessions = 2,
            worriesDissolved = 15,
            sheepCounted = 35,
            journalEntriesCount = 5
        )

        val ursaMinor = badges.first { it.id == "ursa_minor" }
        val lyra = badges.first { it.id == "lyra" }
        val orion = badges.first { it.id == "orion" }

        assertTrue(ursaMinor.isUnlocked)
        assertEquals(1f, ursaMinor.progressFraction, 0.001f)

        assertFalse(lyra.isUnlocked)
        assertEquals(2f / 3f, lyra.progressFraction, 0.01f)

        assertTrue(orion.isUnlocked)
    }
}
