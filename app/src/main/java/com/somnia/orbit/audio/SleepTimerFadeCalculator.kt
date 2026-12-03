package com.somnia.orbit.audio

import kotlin.math.pow

/**
 * Pure perceptual sleep-timer fade-out attenuation calculator.
 */
object SleepTimerFadeCalculator {

    /**
     * Computes output volume multiplier in [0f, 1f] for the remaining countdown window.
     */
    fun computeFadeMultiplier(
        remainingSeconds: Int?,
        fadeOutDurationSeconds: Int
    ): Float {
        if (remainingSeconds == null) return 1f
        if (remainingSeconds <= 0) return 0f
        if (fadeOutDurationSeconds <= 0) return 1f
        if (remainingSeconds >= fadeOutDurationSeconds) return 1f
        val linearRatio = (remainingSeconds.toFloat() / fadeOutDurationSeconds.toFloat()).coerceIn(0f, 1f)
        return linearRatio.pow(1.35f)
    }
}
