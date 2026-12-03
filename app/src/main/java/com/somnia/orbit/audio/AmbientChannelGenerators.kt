package com.somnia.orbit.audio

import com.somnia.orbit.domain.model.SoundChannelId
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

private const val TWO_PI = 2.0 * PI

/**
 * Contract for a single procedurally synthesized stereo ambient sound layer.
 */
interface ChannelGenerator {
    /** Computes the next stereo audio frame into [out] without heap allocations. */
    fun renderNext(sampleRate: Int, out: StereoFrame)
}

/**
 * Factory creating isolated stateful DSP generators for every [SoundChannelId].
 */
object ChannelGeneratorFactory {
    fun create(channelId: SoundChannelId, seedOffset: Long): ChannelGenerator {
        val seed = 0x4A1B_0000_0000L + seedOffset * 9173L
        return when (channelId) {
            SoundChannelId.SOFT_RAIN -> SoftRainGenerator(seed)
            SoundChannelId.OCEAN_WAVES -> OceanWavesGenerator(seed)
            SoundChannelId.DISTANT_THUNDER -> DistantThunderGenerator(seed)
            SoundChannelId.PINE_WIND -> PineWindGenerator(seed)
            SoundChannelId.WARM_HEARTH -> WarmHearthGenerator(seed)
            SoundChannelId.NIGHT_CRICKETS -> NightCricketsGenerator(seed)
            SoundChannelId.COSMIC_PINK -> CosmicPinkGenerator(seed)
            SoundChannelId.SINGING_BOWL -> SingingBowlGenerator(seed)
            SoundChannelId.BINAURAL_DELTA -> BinauralDeltaGenerator()
            SoundChannelId.STARLIGHT_CHIME -> StarlightChimeGenerator(seed)
        }
    }
}

private class SoftRainGenerator(seed: Long) : ChannelGenerator {
    private val random = FastRandom(seed)
    private val pinkLeft = PinkNoiseFilter()
    private val pinkRight = PinkNoiseFilter()
    private val lowPassLeft = BiquadFilter()
    private val lowPassRight = BiquadFilter()
    private var dropletPhase = 0.0
    private var dropletFreq = 1200.0
    private var dropletEnv = 0f
    private var dropletPan = 0.5f
    private var configuredRate = 0

    override fun renderNext(sampleRate: Int, out: StereoFrame) {
        if (configuredRate != sampleRate) {
            configuredRate = sampleRate
            lowPassLeft.configureLowPass(sampleRate, 3200f, 0.7f)
            lowPassRight.configureLowPass(sampleRate, 3100f, 0.7f)
        }
        val baseL = lowPassLeft.process(pinkLeft.process(random.nextBipolar()))
        val baseR = lowPassRight.process(pinkRight.process(random.nextBipolar()))

        if (dropletEnv < 0.002f && random.nextUnitFloat() < 0.00055f) {
            dropletEnv = 0.25f + random.nextUnitFloat() * 0.28f
            dropletFreq = 900.0 + random.nextUnitFloat() * 1400.0
            dropletPan = random.nextUnitFloat()
            dropletPhase = 0.0
        }

        var dropSample = 0f
        if (dropletEnv > 0.001f) {
            dropSample = (sin(dropletPhase) * dropletEnv).toFloat()
            dropletPhase += TWO_PI * dropletFreq / sampleRate
            dropletEnv *= 0.994f
        }

        out.left = baseL * 0.72f + dropSample * (1f - dropletPan) * 0.45f
        out.right = baseR * 0.72f + dropSample * dropletPan * 0.45f
    }
}

private class OceanWavesGenerator(seed: Long) : ChannelGenerator {
    private val random = FastRandom(seed)
    private val pink = PinkNoiseFilter()
    private val brown = BrownNoiseFilter(0.995f)
    private val surfFilter = BiquadFilter()
    private var wavePhase = 0.0
    private var secondaryPhase = 1.2
    private var sampleCounter = 0

    override fun renderNext(sampleRate: Int, out: StereoFrame) {
        wavePhase += TWO_PI * 0.085 / sampleRate
        secondaryPhase += TWO_PI * 0.031 / sampleRate
        if (wavePhase > TWO_PI) wavePhase -= TWO_PI
        if (secondaryPhase > TWO_PI) secondaryPhase -= TWO_PI

        val primarySwell = (0.5 + 0.5 * sin(wavePhase)).toFloat()
        val swellCurve = primarySwell * primarySwell * (0.72f + 0.28f * sin(secondaryPhase).toFloat())

        if (sampleCounter % 256 == 0) {
            surfFilter.configureLowPass(sampleRate, 320f + swellCurve * 1950f, 0.75f)
        }
        sampleCounter++

        val white = random.nextBipolar()
        val foam = surfFilter.process(pink.process(white))
        val undertow = brown.process(white)
        val combined = foam * (0.28f + 0.75f * swellCurve) + undertow * 0.48f
        val stereoDrift = 0.14f * sin(secondaryPhase).toFloat()

        out.left = combined * (1f - stereoDrift)
        out.right = combined * (1f + stereoDrift)
    }
}

private class DistantThunderGenerator(seed: Long) : ChannelGenerator {
    private val random = FastRandom(seed)
    private val brownLeft = BrownNoiseFilter(0.997f)
    private val brownRight = BrownNoiseFilter(0.997f)
    private val rumbleFilterL = BiquadFilter()
    private val rumbleFilterR = BiquadFilter()
    private var configuredRate = 0
    private var thunderEnv = 0f
    private var thunderDecay = 0.99993f
    private var thunderPan = 0.5f

    override fun renderNext(sampleRate: Int, out: StereoFrame) {
        if (configuredRate != sampleRate) {
            configuredRate = sampleRate
            rumbleFilterL.configureLowPass(sampleRate, 130f, 0.9f)
            rumbleFilterR.configureLowPass(sampleRate, 145f, 0.9f)
        }
        if (thunderEnv < 0.05f && random.nextUnitFloat() < 0.000018f) {
            thunderEnv = 0.7f + random.nextUnitFloat() * 0.5f
            thunderPan = 0.25f + random.nextUnitFloat() * 0.5f
            thunderDecay = 0.99992f + random.nextUnitFloat() * 0.00004f
        }
        thunderEnv *= thunderDecay

        val rawL = rumbleFilterL.process(brownLeft.process(random.nextBipolar()))
        val rawR = rumbleFilterR.process(brownRight.process(random.nextBipolar()))
        val activeGain = 0.22f + thunderEnv * 1.4f
        out.left = rawL * activeGain * (1.15f - thunderPan * 0.4f)
        out.right = rawR * activeGain * (0.75f + thunderPan * 0.4f)
    }
}

private class PineWindGenerator(seed: Long) : ChannelGenerator {
    private val random = FastRandom(seed)
    private val pinkL = PinkNoiseFilter()
    private val pinkR = PinkNoiseFilter()
    private val bandPassL = BiquadFilter()
    private val bandPassR = BiquadFilter()
    private var gustPhase = 0.0
    private var sampleCounter = 0

    override fun renderNext(sampleRate: Int, out: StereoFrame) {
        gustPhase += TWO_PI * 0.11 / sampleRate
        if (gustPhase > TWO_PI) gustPhase -= TWO_PI

        val gustMod = (0.5 + 0.5 * sin(gustPhase)).toFloat()
        if (sampleCounter % 192 == 0) {
            val center = 360f + gustMod * 560f
            bandPassL.configureBandPass(sampleRate, center, 2.2f)
            bandPassR.configureBandPass(sampleRate, center * 1.07f, 2.2f)
        }
        sampleCounter++

        val airL = bandPassL.process(pinkL.process(random.nextBipolar()))
        val airR = bandPassR.process(pinkR.process(random.nextBipolar()))
        val gain = 0.65f + gustMod * 0.75f
        out.left = airL * gain
        out.right = airR * gain
    }
}

private class WarmHearthGenerator(seed: Long) : ChannelGenerator {
    private val random = FastRandom(seed)
    private val brown = BrownNoiseFilter(0.992f)
    private val bedFilter = BiquadFilter()
    private var crackleEnv = 0f
    private var cracklePan = 0.5f
    private var configuredRate = 0

    override fun renderNext(sampleRate: Int, out: StereoFrame) {
        if (configuredRate != sampleRate) {
            configuredRate = sampleRate
            bedFilter.configureLowPass(sampleRate, 240f, 0.8f)
        }
        val flameBed = bedFilter.process(brown.process(random.nextBipolar())) * 0.9f

        if (crackleEnv < 0.01f && random.nextUnitFloat() < 0.00085f) {
            crackleEnv = 0.35f + random.nextUnitFloat() * 0.55f
            cracklePan = random.nextUnitFloat()
        }
        val spark = random.nextBipolar() * crackleEnv * 0.55f
        crackleEnv *= 0.986f

        out.left = flameBed + spark * (1f - cracklePan)
        out.right = flameBed + spark * cracklePan
    }
}

private class NightCricketsGenerator(seed: Long) : ChannelGenerator {
    private val random = FastRandom(seed)
    private var carrierPhaseA = 0.0
    private var carrierPhaseB = 0.0
    private var pulsePhase = 0.0
    private var burstTimer = 0f
    private var isChirping = true

    override fun renderNext(sampleRate: Int, out: StereoFrame) {
        burstTimer += 1f / sampleRate
        if (isChirping && burstTimer > 0.42f) {
            isChirping = false
            burstTimer = 0f
        } else if (!isChirping && burstTimer > (0.65f + random.nextUnitFloat() * 0.1f)) {
            isChirping = true
            burstTimer = 0f
        }

        val chirpEnv = if (isChirping) {
            val pulse = (0.5 + 0.5 * sin(pulsePhase)).toFloat()
            pulse * pulse * 0.14f
        } else {
            0f
        }

        carrierPhaseA += TWO_PI * 4180.0 / sampleRate
        carrierPhaseB += TWO_PI * 4420.0 / sampleRate
        pulsePhase += TWO_PI * 26.0 / sampleRate
        if (carrierPhaseA > TWO_PI) carrierPhaseA -= TWO_PI
        if (carrierPhaseB > TWO_PI) carrierPhaseB -= TWO_PI
        if (pulsePhase > TWO_PI) pulsePhase -= TWO_PI

        val toneA = sin(carrierPhaseA).toFloat() * chirpEnv
        val toneB = sin(carrierPhaseB).toFloat() * chirpEnv * 0.7f
        out.left = toneA * 0.85f + toneB * 0.3f
        out.right = toneA * 0.35f + toneB * 0.85f
    }
}

private class CosmicPinkGenerator(seed: Long) : ChannelGenerator {
    private val random = FastRandom(seed)
    private val pinkLeft = PinkNoiseFilter()
    private val pinkRight = PinkNoiseFilter()
    private val warmFilterL = BiquadFilter()
    private val warmFilterR = BiquadFilter()
    private var configuredRate = 0

    override fun renderNext(sampleRate: Int, out: StereoFrame) {
        if (configuredRate != sampleRate) {
            configuredRate = sampleRate
            warmFilterL.configureLowPass(sampleRate, 1750f, 0.65f)
            warmFilterR.configureLowPass(sampleRate, 1750f, 0.65f)
        }
        out.left = warmFilterL.process(pinkLeft.process(random.nextBipolar())) * 0.85f
        out.right = warmFilterR.process(pinkRight.process(random.nextBipolar())) * 0.85f
    }
}

private class SingingBowlGenerator(seed: Long) : ChannelGenerator {
    private val random = FastRandom(seed)
    private var fundamentalPhase = 0.0
    private var overtonePhase = 0.0
    private var shimmerPhase = 0.0
    private var envelope = 0.55f
    private var cooldownSec = 3.2f

    override fun renderNext(sampleRate: Int, out: StereoFrame) {
        cooldownSec -= 1f / sampleRate
        if (cooldownSec <= 0f) {
            envelope = 0.62f
            cooldownSec = 5.4f + random.nextUnitFloat() * 2.5f
        }
        val decayPerSample = exp(-0.42 / sampleRate).toFloat()
        envelope *= decayPerSample

        val shimmer = 0.82f + 0.18f * sin(shimmerPhase).toFloat()
        val fundamental = sin(fundamentalPhase).toFloat() * 0.55f
        val harmonic = sin(overtonePhase).toFloat() * 0.25f * envelope
        val sample = (fundamental + harmonic) * envelope * shimmer

        fundamentalPhase += TWO_PI * 216.0 / sampleRate
        overtonePhase += TWO_PI * 432.6 / sampleRate
        shimmerPhase += TWO_PI * 1.4 / sampleRate
        if (fundamentalPhase > TWO_PI) fundamentalPhase -= TWO_PI
        if (overtonePhase > TWO_PI) overtonePhase -= TWO_PI
        if (shimmerPhase > TWO_PI) shimmerPhase -= TWO_PI

        out.left = sample * 0.95f
        out.right = sample * (0.85f + 0.15f * sin(shimmerPhase * 0.5).toFloat())
    }
}

private class BinauralDeltaGenerator : ChannelGenerator {
    private var leftPhase = 0.0
    private var rightPhase = 0.0
    private var warmthPhase = 0.0

    override fun renderNext(sampleRate: Int, out: StereoFrame) {
        // 136.1Hz Earth Om carrier with 3.0Hz Delta deep-sleep beat across stereo channels.
        val leftTone = sin(leftPhase).toFloat() * 0.24f
        val rightTone = sin(rightPhase).toFloat() * 0.24f
        val warmBed = sin(warmthPhase).toFloat() * 0.06f

        leftPhase += TWO_PI * 136.1 / sampleRate
        rightPhase += TWO_PI * 139.1 / sampleRate
        warmthPhase += TWO_PI * 68.05 / sampleRate
        if (leftPhase > TWO_PI) leftPhase -= TWO_PI
        if (rightPhase > TWO_PI) rightPhase -= TWO_PI
        if (warmthPhase > TWO_PI) warmthPhase -= TWO_PI

        out.left = leftTone + warmBed
        out.right = rightTone + warmBed
    }
}

private class StarlightChimeGenerator(seed: Long) : ChannelGenerator {
    private val random = FastRandom(seed)
    private val pentatonicHz = doubleArrayOf(261.63, 293.66, 329.63, 392.00, 440.00, 523.25, 587.33, 659.25)
    private var notePhase = 0.0
    private var harmonicPhase = 0.0
    private var currentHz = 392.0
    private var noteEnvelope = 0.3f
    private var notePan = 0.5f
    private var waitSec = 1.6f

    override fun renderNext(sampleRate: Int, out: StereoFrame) {
        waitSec -= 1f / sampleRate
        if (waitSec <= 0f) {
            val idx = (random.nextUnitFloat() * pentatonicHz.size).toInt().coerceIn(0, pentatonicHz.lastIndex)
            currentHz = pentatonicHz[idx]
            noteEnvelope = 0.36f
            notePan = 0.2f + random.nextUnitFloat() * 0.6f
            waitSec = 1.8f + random.nextUnitFloat() * 2.1f
            notePhase = 0.0
            harmonicPhase = 0.0
        }

        noteEnvelope *= exp(-1.15 / sampleRate).toFloat()
        val tone = (sin(notePhase).toFloat() * 0.78f + sin(harmonicPhase).toFloat() * 0.22f) * noteEnvelope
        notePhase += TWO_PI * currentHz / sampleRate
        harmonicPhase += TWO_PI * (currentHz * 2.0) / sampleRate
        if (notePhase > TWO_PI) notePhase -= TWO_PI
        if (harmonicPhase > TWO_PI) harmonicPhase -= TWO_PI

        out.left = tone * (1f - notePan * 0.45f)
        out.right = tone * (0.55f + notePan * 0.45f)
    }
}
