package com.somnia.orbit.audio

import com.somnia.orbit.domain.model.InteractiveChimeType
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

private const val MAX_CHIME_VOICES = 10
private const val TWO_PI_CHIME = 2.0 * PI

/**
 * Polyphonic synthesizer bank producing tactile acoustic feedback for Zen mini-toys and breathing cues.
 */
class OneShotChimeBank {

    private data class ChimeCommand(
        val freqHz: Double,
        val amplitude: Float,
        val decayRatePerSec: Double,
        val pan: Float,
        val hasShimmerOvertone: Boolean
    )

    private class ChimeVoice {
        var isActive = false
        var phase = 0.0
        var overtonePhase = 0.0
        var freqHz = 440.0
        var envelope = 0f
        var decayRatePerSec = 2.5
        var pan = 0.5f
        var hasShimmerOvertone = true
    }

    private val pentatonicScaleHz = doubleArrayOf(
        293.66, 329.63, 392.00, 440.00, 493.88,
        587.33, 659.25, 783.99, 880.00, 987.77
    )

    private val queue = ConcurrentLinkedQueue<ChimeCommand>()
    private val voices = Array(MAX_CHIME_VOICES) { ChimeVoice() }
    private var nextReplaceIndex = 0

    /** Enqueues a chime event from any UI thread safely without locking the audio thread. */
    fun enqueue(type: InteractiveChimeType, normalizedPitch: Float) {
        val pitch = normalizedPitch.coerceIn(0f, 1f)
        when (type) {
            InteractiveChimeType.WATER_DROP -> {
                val noteIdx = (pitch * (pentatonicScaleHz.size - 1)).toInt()
                    .coerceIn(0, pentatonicScaleHz.lastIndex)
                queue.offer(
                    ChimeCommand(
                        freqHz = pentatonicScaleHz[noteIdx],
                        amplitude = 0.34f,
                        decayRatePerSec = 2.4,
                        pan = pitch,
                        hasShimmerOvertone = true
                    )
                )
            }
            InteractiveChimeType.LANTERN_RELEASE -> {
                // Warm ascending triad dissolving into the night sky.
                queue.offer(ChimeCommand(392.00, 0.25f, 1.3, 0.35f, true))
                queue.offer(ChimeCommand(493.88, 0.22f, 1.2, 0.50f, true))
                queue.offer(ChimeCommand(587.33, 0.20f, 1.1, 0.65f, true))
            }
            InteractiveChimeType.SHEEP_PLUCK -> {
                val idx = ((pitch * 4f).toInt() + 2).coerceIn(0, pentatonicScaleHz.lastIndex)
                queue.offer(
                    ChimeCommand(
                        freqHz = pentatonicScaleHz[idx],
                        amplitude = 0.24f,
                        decayRatePerSec = 3.6,
                        pan = pitch,
                        hasShimmerOvertone = false
                    )
                )
            }
            InteractiveChimeType.BREATH_INHALE -> {
                queue.offer(ChimeCommand(432.0, 0.22f, 1.4, 0.5f, true))
            }
            InteractiveChimeType.BREATH_EXHALE -> {
                queue.offer(ChimeCommand(324.0, 0.22f, 1.2, 0.5f, true))
            }
        }
    }

    /** Drains pending triggers and sums active voices into [out]. Returns true if any voice sounded. */
    fun renderNext(sampleRate: Int, out: StereoFrame): Boolean {
        drainQueue()
        var leftSum = 0f
        var rightSum = 0f
        var anyActive = false

        for (voice in voices) {
            if (!voice.isActive) continue
            anyActive = true
            val overtone = if (voice.hasShimmerOvertone) {
                sin(voice.overtonePhase).toFloat() * 0.24f
            } else {
                0f
            }
            val sample = (sin(voice.phase).toFloat() * 0.76f + overtone) * voice.envelope
            leftSum += sample * (1f - voice.pan * 0.5f)
            rightSum += sample * (0.5f + voice.pan * 0.5f)

            voice.phase += TWO_PI_CHIME * voice.freqHz / sampleRate
            voice.overtonePhase += TWO_PI_CHIME * (voice.freqHz * 2.005) / sampleRate
            voice.envelope *= exp(-voice.decayRatePerSec / sampleRate).toFloat()
            if (voice.envelope < 0.0008f) {
                voice.isActive = false
            }
        }
        out.left = leftSum
        out.right = rightSum
        return anyActive
    }

    /** Reports whether queued or sounding voices remain. */
    fun hasPendingOrActiveAudio(): Boolean {
        return !queue.isEmpty() || voices.any { it.isActive }
    }

    private fun drainQueue() {
        while (true) {
            val cmd = queue.poll() ?: break
            val target = voices.firstOrNull { !it.isActive } ?: voices[nextReplaceIndex].also {
                nextReplaceIndex = (nextReplaceIndex + 1) % voices.size
            }
            target.isActive = true
            target.phase = 0.0
            target.overtonePhase = 0.0
            target.freqHz = cmd.freqHz
            target.envelope = cmd.amplitude
            target.decayRatePerSec = cmd.decayRatePerSec
            target.pan = cmd.pan.coerceIn(0f, 1f)
            target.hasShimmerOvertone = cmd.hasShimmerOvertone
        }
    }
}
