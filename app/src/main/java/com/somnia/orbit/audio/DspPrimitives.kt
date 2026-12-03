package com.somnia.orbit.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val TWO_PI_PRIM = 2.0 * PI

/**
 * Reusable mutable stereo sample holder preventing heap allocations inside audio render loops.
 */
class StereoFrame(
    var left: Float = 0f,
    var right: Float = 0f
)

/**
 * Fast lock-free XorShift64 pseudo-random generator suitable for real-time audio synthesis.
 */
class FastRandom(initialSeed: Long = 0x5EED_CAFE_BABE_1337L) {
    private var state: Long = if (initialSeed == 0L) 0x6E37_79B9_7F4A_7C15L else initialSeed

    /** Returns a uniform value in [0f, 1f). */
    fun nextUnitFloat(): Float {
        var value = state
        value = value xor (value shl 13)
        value = value xor (value ushr 7)
        value = value xor (value shl 17)
        state = value
        val positiveBits = (value ushr 40).toInt()
        return positiveBits / 16_777_216f
    }

    /** Returns a uniform bipolar sample in [-1f, 1f]. */
    fun nextBipolar(): Float = nextUnitFloat() * 2f - 1f
}

/**
 * Paul Kellet seven-stage accurate pink-noise filter turning white noise into 1/f noise.
 */
class PinkNoiseFilter {
    private var b0 = 0f
    private var b1 = 0f
    private var b2 = 0f
    private var b3 = 0f
    private var b4 = 0f
    private var b5 = 0f
    private var b6 = 0f

    /** Filters one white-noise sample into warm normalized pink noise. */
    fun process(whiteSample: Float): Float {
        b0 = 0.99886f * b0 + whiteSample * 0.0555179f
        b1 = 0.99332f * b1 + whiteSample * 0.0750759f
        b2 = 0.96900f * b2 + whiteSample * 0.1538520f
        b3 = 0.86650f * b3 + whiteSample * 0.3104856f
        b4 = 0.55000f * b4 + whiteSample * 0.5329522f
        b5 = -0.7616f * b5 - whiteSample * 0.0168980f
        val pink = b0 + b1 + b2 + b3 + b4 + b5 + b6 + whiteSample * 0.5362f
        b6 = whiteSample * 0.115926f
        return pink * 0.11f
    }
}

/**
 * Leaky-integrator Brownian noise filter producing deep rolling sub-bass textures.
 */
class BrownNoiseFilter(private val leak: Float = 0.996f) {
    private var integrator = 0f

    /** Integrates white noise with gentle leak to prevent DC runaway. */
    fun process(whiteSample: Float): Float {
        integrator = (integrator * leak + whiteSample * 0.045f).coerceIn(-1.2f, 1.2f)
        return integrator
    }
}

/**
 * Second-order IIR biquad filter supporting low-pass and band-pass ambient shaping.
 */
class BiquadFilter {
    private var b0 = 1f
    private var b1 = 0f
    private var b2 = 0f
    private var a1 = 0f
    private var a2 = 0f
    private var x1 = 0f
    private var x2 = 0f
    private var y1 = 0f
    private var y2 = 0f

    /** Configures a resonant low-pass filter at [cutoffHz] with quality factor [q]. */
    fun configureLowPass(sampleRate: Int, cutoffHz: Float, q: Float = 0.707f) {
        val clampedCutoff = cutoffHz.coerceIn(20f, sampleRate * 0.45f)
        val omega = TWO_PI_PRIM * clampedCutoff / sampleRate
        val alpha = sin(omega) / (2.0 * q.coerceAtLeast(0.1f))
        val cosW = cos(omega)
        val a0 = 1.0 + alpha
        b0 = ((1.0 - cosW) / 2.0 / a0).toFloat()
        b1 = ((1.0 - cosW) / a0).toFloat()
        b2 = b0
        a1 = (-2.0 * cosW / a0).toFloat()
        a2 = ((1.0 - alpha) / a0).toFloat()
    }

    /** Configures a constant-skirt-gain band-pass filter centered at [centerHz]. */
    fun configureBandPass(sampleRate: Int, centerHz: Float, q: Float = 2.5f) {
        val clampedCenter = centerHz.coerceIn(40f, sampleRate * 0.45f)
        val omega = TWO_PI_PRIM * clampedCenter / sampleRate
        val alpha = sin(omega) / (2.0 * q.coerceAtLeast(0.2f))
        val cosW = cos(omega)
        val a0 = 1.0 + alpha
        b0 = (alpha / a0).toFloat()
        b1 = 0f
        b2 = (-alpha / a0).toFloat()
        a1 = (-2.0 * cosW / a0).toFloat()
        a2 = ((1.0 - alpha) / a0).toFloat()
    }

    /** Processes one input sample through the Direct Form I biquad difference equation. */
    fun process(input: Float): Float {
        val output = b0 * input + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
        x2 = x1
        x1 = input
        y2 = y1
        y1 = if (output.isFinite()) output else 0f
        return y1
    }
}

/**
 * Reusable pitched bubble/droplet oscillator with natural upward pitch chirp realism.
 */
class WaterDropletVoice {
    var isActive = false
    private var phase = 0.0
    private var baseHz = 800.0
    private var env = 0f
    private var initialAmp = 0.3f
    private var decayRate = 0.993f
    private var pan = 0.5f

    /** Triggers a new water droplet sound at [freqHz] with stereo [stereoPan]. */
    fun trigger(freqHz: Double, amplitude: Float, decayFactor: Float, stereoPan: Float) {
        isActive = true
        phase = 0.0
        baseHz = freqHz
        initialAmp = amplitude.coerceAtLeast(0.05f)
        env = initialAmp
        decayRate = decayFactor
        pan = stereoPan.coerceIn(0f, 1f)
    }

    /** Adds this droplet's current sample into [out]. */
    fun renderAdd(sampleRate: Int, out: StereoFrame) {
        if (!isActive) return
        val progress = (1f - (env / initialAmp)).coerceIn(0f, 1f)
        val instantHz = baseHz * (1.0 + 0.32 * progress)
        val sample = sin(phase).toFloat() * env
        out.left += sample * (1f - pan * 0.6f)
        out.right += sample * (0.4f + pan * 0.6f)
        phase += TWO_PI_PRIM * instantHz / sampleRate
        env *= decayRate
        if (env < 0.001f) {
            isActive = false
        }
    }
}

/**
 * Fixed-buffer stereo ping-pong delay tank adding warm spatial depth to melodic & water cues.
 */
class StereoEchoTank(sampleRate: Int) {
    private val leftDelaySamples = (sampleRate * 0.26f).toInt().coerceAtLeast(1)
    private val rightDelaySamples = (sampleRate * 0.37f).toInt().coerceAtLeast(1)
    private val leftBuffer = FloatArray(leftDelaySamples)
    private val rightBuffer = FloatArray(rightDelaySamples)
    private var leftIndex = 0
    private var rightIndex = 0
    private var dampLeft = 0f
    private var dampRight = 0f

    /** Processes wet send stereo frame [wetIn] and writes ambient echo tail into [echoOut]. */
    fun process(wetInLeft: Float, wetInRight: Float, echoOut: StereoFrame) {
        val tapLeft = leftBuffer[leftIndex]
        val tapRight = rightBuffer[rightIndex]

        // Soft one-pole low-pass damping inside feedback loop for warm analog decay
        dampLeft = dampLeft * 0.42f + tapLeft * 0.58f
        dampRight = dampRight * 0.42f + tapRight * 0.58f

        leftBuffer[leftIndex] = fastSoftClip(wetInLeft + dampRight * 0.44f)
        rightBuffer[rightIndex] = fastSoftClip(wetInRight + dampLeft * 0.44f)

        leftIndex = (leftIndex + 1) % leftDelaySamples
        rightIndex = (rightIndex + 1) % rightDelaySamples

        echoOut.left = tapLeft * 0.42f
        echoOut.right = tapRight * 0.42f
    }
}

/**
 * Fast smooth rational tanh approximation providing warm analog soft-clipping without harsh spikes.
 */
fun fastSoftClip(sample: Float): Float {
    if (!sample.isFinite()) return 0f
    val clamped = sample.coerceIn(-3f, 3f)
    val sq = clamped * clamped
    return clamped * (27f + sq) / (27f + 9f * sq)
}
