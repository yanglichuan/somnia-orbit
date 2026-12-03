package com.somnia.orbit.audio

import com.somnia.orbit.domain.model.InteractiveChimeType
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

private const val MAX_CHIME_VOICES = 12
private const val TWO_PI_CHIME = 2.0 * PI

/**
 * Polyphonic synthesizer bank producing waterdrops, starry harps, singing bowls, and breath cues.
 */
class OneShotChimeBank {

    private data class ChimeCommand(
        val freqHz: Double,
        val amplitude: Float,
        val decayRatePerSec: Double,
        val pan: Float,
        val harmonicRatio: Double,
        val harmonicWeight: Float,
        val pitchSweepRatio: Double
    )

    private class ChimeVoice {
        var isActive = false
        var phase = 0.0
        var overtonePhase = 0.0
        var baseFreqHz = 440.0
        var initialAmp = 0.3f
        var envelope = 0f
        var decayRatePerSec = 2.5
        var pan = 0.5f
        var harmonicRatio = 2.0
        var harmonicWeight = 0.24f
        var pitchSweepRatio = 0.0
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
        val noteIdx = (pitch * (pentatonicScaleHz.size - 1)).toInt()
            .coerceIn(0, pentatonicScaleHz.lastIndex)
        val baseNote = pentatonicScaleHz[noteIdx]

        when (type) {
            InteractiveChimeType.WATER_DROP -> queue.offer(
                ChimeCommand(
                    freqHz = baseNote * 1.25,
                    amplitude = 0.34f,
                    decayRatePerSec = 3.2,
                    pan = pitch,
                    harmonicRatio = 2.0,
                    harmonicWeight = 0.12f,
                    pitchSweepRatio = 0.28
                )
            )
            InteractiveChimeType.HARP_PLUCK -> queue.offer(
                ChimeCommand(
                    freqHz = baseNote,
                    amplitude = 0.30f,
                    decayRatePerSec = 1.6,
                    pan = pitch,
                    harmonicRatio = 2.0,
                    harmonicWeight = 0.35f,
                    pitchSweepRatio = 0.0
                )
            )
            InteractiveChimeType.BOWL_STRIKE -> queue.offer(
                ChimeCommand(
                    freqHz = baseNote * 0.5,
                    amplitude = 0.36f,
                    decayRatePerSec = 0.65,
                    pan = pitch,
                    harmonicRatio = 2.01,
                    harmonicWeight = 0.40f,
                    pitchSweepRatio = 0.0
                )
            )
            InteractiveChimeType.LANTERN_RELEASE -> {
                queue.offer(ChimeCommand(392.00, 0.24f, 1.3, 0.35f, 2.0, 0.24f, 0.0))
                queue.offer(ChimeCommand(493.88, 0.22f, 1.2, 0.50f, 2.0, 0.24f, 0.0))
                queue.offer(ChimeCommand(587.33, 0.20f, 1.1, 0.65f, 2.0, 0.24f, 0.0))
            }
            InteractiveChimeType.SHEEP_PLUCK -> {
                val idx = ((pitch * 4f).toInt() + 2).coerceIn(0, pentatonicScaleHz.lastIndex)
                queue.offer(
                    ChimeCommand(
                        freqHz = pentatonicScaleHz[idx],
                        amplitude = 0.25f,
                        decayRatePerSec = 3.5,
                        pan = pitch,
                        harmonicRatio = 2.0,
                        harmonicWeight = 0.18f,
                        pitchSweepRatio = 0.0
                    )
                )
            }
            InteractiveChimeType.BREATH_INHALE -> {
                queue.offer(ChimeCommand(432.0, 0.24f, 1.3, 0.5f, 2.004, 0.28f, 0.0))
            }
            InteractiveChimeType.BREATH_EXHALE -> {
                queue.offer(ChimeCommand(324.0, 0.24f, 1.1, 0.5f, 2.004, 0.28f, 0.0))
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
            val progress = (1.0 - (voice.envelope / voice.initialAmp).toDouble()).coerceIn(0.0, 1.0)
            val effectiveHz = voice.baseFreqHz * (1.0 + voice.pitchSweepRatio * progress)
            val overtone = sin(voice.overtonePhase).toFloat() * voice.harmonicWeight
            val sample = (sin(voice.phase).toFloat() * (1f - voice.harmonicWeight) + overtone) * voice.envelope
            leftSum += sample * (1f - voice.pan * 0.55f)
            rightSum += sample * (0.45f + voice.pan * 0.55f)

            voice.phase += TWO_PI_CHIME * effectiveHz / sampleRate
            voice.overtonePhase += TWO_PI_CHIME * (effectiveHz * voice.harmonicRatio) / sampleRate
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
            target.baseFreqHz = cmd.freqHz
            target.initialAmp = cmd.amplitude.coerceAtLeast(0.05f)
            target.envelope = target.initialAmp
            target.decayRatePerSec = cmd.decayRatePerSec
            target.pan = cmd.pan.coerceIn(0f, 1f)
            target.harmonicRatio = cmd.harmonicRatio
            target.harmonicWeight = cmd.harmonicWeight
            target.pitchSweepRatio = cmd.pitchSweepRatio
        }
    }
}
