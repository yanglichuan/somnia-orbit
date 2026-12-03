package com.somnia.orbit.ui.screens.breathe

import com.somnia.orbit.domain.model.BreathPhase
import com.somnia.orbit.domain.model.BreathingMoment
import com.somnia.orbit.domain.model.BreathingProtocol
import com.somnia.orbit.domain.model.BreathingStateCalculator

/**
 * Immutable UI state for the sacred-geometry breathing meditation guide.
 */
data class BreatheUiState(
    val protocols: List<BreathingProtocol> = BreathingStateCalculator.PROTOCOLS,
    val selectedProtocol: BreathingProtocol = BreathingStateCalculator.PROTOCOLS.first(),
    val isRunning: Boolean = false,
    val moment: BreathingMoment = BreathingMoment(
        phase = BreathPhase.INHALE,
        phaseRemainingSec = BreathingStateCalculator.PROTOCOLS.first().inhaleSec,
        phaseProgress = 0f,
        expansionFactor = 0.15f,
        completedCycles = 0
    ),
    val isAudioCueEnabled: Boolean = true,
    val isBreathHapticsEnabled: Boolean = true,
    val totalSessionsCompleted: Int = 0,
    val hasFinishedTargetCycles: Boolean = false
)
