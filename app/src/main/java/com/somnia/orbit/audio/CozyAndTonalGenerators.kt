package com.somnia.orbit.audio

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

private const val TWO_PI_CT = 2.0 * PI

/** Warm hearth fire combining low ember roar and organic crackling sparks. */
internal class WarmHearthGenerator(seed: Long) : ChannelGenerator {
    private val random = FastRandom(seed)
    private val brown = BrownNoiseFilter(0.992f)
    private val bedFilter = BiquadFilter()
    private val popFilter = BiquadFilter()
    private var crackleEnv = 0f
    private var cracklePan = 0.5f
    private var popEnv = 0f
    private var configuredRate = 0

    override fun renderNext(sampleRate: Int, out: StereoFrame) {
        if (configuredRate != sampleRate) {
            configuredRate = sampleRate
            bedFilter.configureLowPass(sampleRate, 280f, 0.8f)
            popFilter.configureBandPass(sampleRate, 2400f, 1.4f)
        }
        val flameBed = bedFilter.process(brown.process(random.nextBipolar())) * 1.0f
        if (crackleEnv < 0.01f && random.nextUnitFloat() < 0.0014f) {
            crackleEnv = 0.45f + random.nextUnitFloat() * 0.6f
            cracklePan = random.nextUnitFloat()
        }
        if (popEnv < 0.01f && random.nextUnitFloat() < 0.0004f) {
            popEnv = 0.7f + random.nextUnitFloat() * 0.5f
        }
        val spark = random.nextBipolar() * crackleEnv * 0.55f +
            popFilter.process(random.nextBipolar()) * popEnv * 1.25f
        crackleEnv *= 0.985f
        popEnv *= 0.991f
        out.left = flameBed + spark * (1f - cracklePan * 0.6f)
        out.right = flameBed + spark * (0.4f + cracklePan * 0.6f)
    }
}

/** Realistic multi-pulse stridulating night crickets in stereo. */
internal class NightCricketsGenerator(seed: Long) : ChannelGenerator {
    private val random = FastRandom(seed)
    private var carrierA = 0.0
    private var carrierB = 0.0
    private var pulsePhase = 0.0
    private var timerSec = 0f
    private var isChirping = true

    override fun renderNext(sampleRate: Int, out: StereoFrame) {
        timerSec += 1f / sampleRate
        if (isChirping && timerSec > 0.36f) {
            isChirping = false
            timerSec = 0f
        } else if (!isChirping && timerSec > (0.55f + random.nextUnitFloat() * 0.15f)) {
            isChirping = true
            timerSec = 0f
        }
        val env = if (isChirping) {
            val pulse = (0.5 + 0.5 * sin(pulsePhase)).toFloat()
            pulse * pulse * 0.16f
        } else 0f

        carrierA += TWO_PI_CT * 3980.0 / sampleRate
        carrierB += TWO_PI_CT * 4320.0 / sampleRate
        pulsePhase += TWO_PI_CT * 28.0 / sampleRate
        if (carrierA > TWO_PI_CT) carrierA -= TWO_PI_CT
        if (carrierB > TWO_PI_CT) carrierB -= TWO_PI_CT
        if (pulsePhase > TWO_PI_CT) pulsePhase -= TWO_PI_CT

        val toneA = sin(carrierA).toFloat() * env
        val toneB = sin(carrierB).toFloat() * env * 0.78f
        out.left = toneA * 0.85f + toneB * 0.25f
        out.right = toneA * 0.3f + toneB * 0.85f
    }
}

/** Summer rice-paddy frog chorus with formant-filtered wooden croaks. */
internal class PondFrogsGenerator(seed: Long) : ChannelGenerator {
    private val random = FastRandom(seed)
    private val formantA = BiquadFilter()
    private val formantB = BiquadFilter()
    private var phaseA = 0.0
    private var phaseB = 0.0
    private var envA = 0f
    private var envB = 0f
    private var cooldownA = 0.4f
    private var cooldownB = 1.1f
    private var configuredRate = 0

    override fun renderNext(sampleRate: Int, out: StereoFrame) {
        if (configuredRate != sampleRate) {
            configuredRate = sampleRate
            formantA.configureBandPass(sampleRate, 310f, 3.8f)
            formantB.configureBandPass(sampleRate, 460f, 4.2f)
        }
        cooldownA -= 1f / sampleRate
        cooldownB -= 1f / sampleRate
        if (cooldownA <= 0f) {
            envA = 0.9f
            cooldownA = 1.4f + random.nextUnitFloat() * 1.4f
        }
        if (cooldownB <= 0f) {
            envB = 0.75f
            cooldownB = 1.8f + random.nextUnitFloat() * 1.6f
        }
        envA *= exp(-7.5 / sampleRate).toFloat()
        envB *= exp(-8.5 / sampleRate).toFloat()

        // Sawtooth-like pulse train excites resonant throat formant cleanly
        val buzzA = ((phaseA / TWO_PI_CT).toFloat() * 2f - 1f) * envA
        val buzzB = ((phaseB / TWO_PI_CT).toFloat() * 2f - 1f) * envB
        phaseA = (phaseA + TWO_PI_CT * 88.0 / sampleRate) % TWO_PI_CT
        phaseB = (phaseB + TWO_PI_CT * 124.0 / sampleRate) % TWO_PI_CT

        val croakLeft = formantA.process(buzzA) * 1.4f
        val croakRight = formantB.process(buzzB) * 1.3f
        out.left = croakLeft * 0.9f + croakRight * 0.25f
        out.right = croakLeft * 0.3f + croakRight * 0.9f
    }
}

/** Nostalgic sleeper train cabin with rhythmic double rail-joint clacks and wind rush. */
internal class TrainCabinGenerator(seed: Long) : ChannelGenerator {
    private val random = FastRandom(seed)
    private val brown = BrownNoiseFilter(0.994f)
    private val pink = PinkNoiseFilter()
    private val thudFilter = BiquadFilter()
    private val rumbleFilter = BiquadFilter()
    private var cycleSec = 0f
    private var thudEnv = 0f
    private var stage = 0
    private var configuredRate = 0

    override fun renderNext(sampleRate: Int, out: StereoFrame) {
        if (configuredRate != sampleRate) {
            configuredRate = sampleRate
            thudFilter.configureBandPass(sampleRate, 210f, 1.8f)
            rumbleFilter.configureLowPass(sampleRate, 320f, 0.75f)
        }
        cycleSec += 1f / sampleRate
        // Classic "ka-chunk ... ka-chunk ...... ka-chunk ... ka-chunk" rail cadence
        when {
            stage == 0 && cycleSec >= 0.0f -> { thudEnv = 1.0f; stage = 1 }
            stage == 1 && cycleSec >= 0.16f -> { thudEnv = 0.85f; stage = 2 }
            stage == 2 && cycleSec >= 0.42f -> { thudEnv = 0.95f; stage = 3 }
            stage == 3 && cycleSec >= 0.58f -> { thudEnv = 0.80f; stage = 4 }
            cycleSec >= 1.15f -> { cycleSec = 0f; stage = 0 }
        }
        thudEnv *= exp(-18.0 / sampleRate).toFloat()

        val white = random.nextBipolar()
        val cabinHum = rumbleFilter.process(brown.process(white)) * 0.82f +
            pink.process(white) * 0.22f
        val railThud = thudFilter.process(white) * thudEnv * 1.85f
        out.left = cabinHum + railThud * 0.95f
        out.right = cabinHum + railThud * 0.88f
    }
}

/** Deep resonant sci-fi starship sleep pod engine harmonics. */
internal class SpaceshipHumGenerator(seed: Long) : ChannelGenerator {
    private val random = FastRandom(seed)
    private val brown = BrownNoiseFilter(0.996f)
    private val subFilter = BiquadFilter()
    private var p1 = 0.0
    private var p2 = 0.0
    private var p3 = 0.0
    private var lfoPhase = 0.0
    private var configuredRate = 0

    override fun renderNext(sampleRate: Int, out: StereoFrame) {
        if (configuredRate != sampleRate) {
            configuredRate = sampleRate
            subFilter.configureLowPass(sampleRate, 290f, 0.7f)
        }
        val lfo = 0.82f + 0.18f * sin(lfoPhase).toFloat()
        val harmonic = (sin(p1) * 0.14 + sin(p2) * 0.12 + sin(p3) * 0.06).toFloat() * lfo
        val cabinAir = subFilter.process(brown.process(random.nextBipolar())) * 0.55f

        p1 = (p1 + TWO_PI_CT * 98.0 / sampleRate) % TWO_PI_CT
        p2 = (p2 + TWO_PI_CT * 146.83 / sampleRate) % TWO_PI_CT
        p3 = (p3 + TWO_PI_CT * 196.0 / sampleRate) % TWO_PI_CT
        lfoPhase = (lfoPhase + TWO_PI_CT * 0.14 / sampleRate) % TWO_PI_CT

        val stereo = 0.08f * sin(lfoPhase * 2.0).toFloat()
        out.left = (harmonic + cabinAir) * (1f - stereo)
        out.right = (harmonic + cabinAir) * (1f + stereo)
    }
}

/** Gentle 1Hz antique library pendulum clock tick-tock with cozy room air. */
internal class LibraryClockGenerator(seed: Long) : ChannelGenerator {
    private val random = FastRandom(seed)
    private val pink = PinkNoiseFilter()
    private val roomLp = BiquadFilter()
    private var secAccum = 0f
    private var isTick = true
    private var pulsePhase = 0.0
    private var pulseEnv = 0f
    private var pulseHz = 1650.0
    private var configuredRate = 0

    override fun renderNext(sampleRate: Int, out: StereoFrame) {
        if (configuredRate != sampleRate) {
            configuredRate = sampleRate
            roomLp.configureLowPass(sampleRate, 700f, 0.7f)
        }
        secAccum += 1f / sampleRate
        if (secAccum >= 1.0f) {
            secAccum -= 1.0f
            isTick = !isTick
            pulseHz = if (isTick) 1680.0 else 1240.0
            pulseEnv = 0.42f
            pulsePhase = 0.0
        }
        val roomAir = roomLp.process(pink.process(random.nextBipolar())) * 0.25f
        var click = 0f
        if (pulseEnv > 0.002f) {
            click = sin(pulsePhase).toFloat() * pulseEnv
            pulsePhase += TWO_PI_CT * pulseHz / sampleRate
            pulseEnv *= exp(-65.0 / sampleRate).toFloat()
        }
        out.left = roomAir + click * 0.85f
        out.right = roomAir + click * 0.92f
    }
}

/** Soothing breathing-modulated cat purr vibration with warm harmonics. */
internal class CatPurrGenerator(seed: Long) : ChannelGenerator {
    private val random = FastRandom(seed)
    private val pink = PinkNoiseFilter()
    private val purrLp = BiquadFilter()
    private var breathPhase = 0.0
    private var rattlePhase = 0.0
    private var harmonicPhase = 0.0
    private var configuredRate = 0

    override fun renderNext(sampleRate: Int, out: StereoFrame) {
        if (configuredRate != sampleRate) {
            configuredRate = sampleRate
            purrLp.configureLowPass(sampleRate, 460f, 0.9f)
        }
        // ~2.6s inhale/exhale purr breathing rhythm
        val breathEnv = (0.35 + 0.65 * (0.5 + 0.5 * sin(breathPhase))).toFloat()
        val fundamental = (sin(rattlePhase) * 0.42 + sin(harmonicPhase) * 0.36 +
            sin(harmonicPhase * 2.0) * 0.22).toFloat()
        val throatTexture = purrLp.process(pink.process(random.nextBipolar())) * 0.45f
        val purr = (fundamental * 0.26f + throatTexture * (0.45f + 0.55f * fundamental)) * breathEnv

        breathPhase = (breathPhase + TWO_PI_CT * 0.38 / sampleRate) % TWO_PI_CT
        rattlePhase = (rattlePhase + TWO_PI_CT * 26.5 / sampleRate) % TWO_PI_CT
        harmonicPhase = (harmonicPhase + TWO_PI_CT * 53.0 / sampleRate) % TWO_PI_CT

        out.left = purr * 0.98f
        out.right = purr * 0.95f
    }
}

/** Calibrated silky pink noise masking external distractions. */
internal class CosmicPinkGenerator(seed: Long) : ChannelGenerator {
    private val random = FastRandom(seed)
    private val pinkL = PinkNoiseFilter()
    private val pinkR = PinkNoiseFilter()
    private val warmL = BiquadFilter()
    private val warmR = BiquadFilter()
    private var configuredRate = 0

    override fun renderNext(sampleRate: Int, out: StereoFrame) {
        if (configuredRate != sampleRate) {
            configuredRate = sampleRate
            warmL.configureLowPass(sampleRate, 1900f, 0.65f)
            warmR.configureLowPass(sampleRate, 1900f, 0.65f)
        }
        out.left = warmL.process(pinkL.process(random.nextBipolar())) * 0.95f
        out.right = warmR.process(pinkR.process(random.nextBipolar())) * 0.95f
    }
}

/** Deep cocoon Brownian noise with warm 200Hz shelving. */
internal class DeepBrownGenerator(seed: Long) : ChannelGenerator {
    private val random = FastRandom(seed)
    private val brownL = BrownNoiseFilter(0.9965f)
    private val brownR = BrownNoiseFilter(0.9965f)
    private val lpL = BiquadFilter()
    private val lpR = BiquadFilter()
    private var configuredRate = 0

    override fun renderNext(sampleRate: Int, out: StereoFrame) {
        if (configuredRate != sampleRate) {
            configuredRate = sampleRate
            lpL.configureLowPass(sampleRate, 360f, 0.72f)
            lpR.configureLowPass(sampleRate, 360f, 0.72f)
        }
        out.left = lpL.process(brownL.process(random.nextBipolar())) * 1.15f
        out.right = lpR.process(brownR.process(random.nextBipolar())) * 1.15f
    }
}

/** Shimmering 432Hz Tibetan singing bowl with triple overtones. */
internal class SingingBowlGenerator(seed: Long) : ChannelGenerator {
    private val random = FastRandom(seed)
    private var fPhase = 0.0
    private var o1Phase = 0.0
    private var o2Phase = 0.0
    private var shimmerPhase = 0.0
    private var envelope = 0.58f
    private var cooldownSec = 2.6f

    override fun renderNext(sampleRate: Int, out: StereoFrame) {
        cooldownSec -= 1f / sampleRate
        if (cooldownSec <= 0f) {
            envelope = 0.65f
            cooldownSec = 4.6f + random.nextUnitFloat() * 2.2f
        }
        envelope *= exp(-0.45 / sampleRate).toFloat()
        val shimmer = 0.80f + 0.20f * sin(shimmerPhase).toFloat()
        val sample = (sin(fPhase).toFloat() * 0.56f +
            sin(o1Phase).toFloat() * 0.26f * envelope +
            sin(o2Phase).toFloat() * 0.14f * envelope) * envelope * shimmer

        fPhase = (fPhase + TWO_PI_CT * 216.0 / sampleRate) % TWO_PI_CT
        o1Phase = (o1Phase + TWO_PI_CT * 432.8 / sampleRate) % TWO_PI_CT
        o2Phase = (o2Phase + TWO_PI_CT * 865.2 / sampleRate) % TWO_PI_CT
        shimmerPhase = (shimmerPhase + TWO_PI_CT * 1.6 / sampleRate) % TWO_PI_CT

        out.left = sample * 0.95f
        out.right = sample * (0.84f + 0.16f * sin(shimmerPhase * 0.5).toFloat())
    }
}

/** 3Hz Delta binaural beat centered around phone-friendly 200Hz carrier + warm pad. */
internal class BinauralDeltaGenerator : ChannelGenerator {
    private var leftPhase = 0.0
    private var rightPhase = 0.0
    private var subPhase = 0.0

    override fun renderNext(sampleRate: Int, out: StereoFrame) {
        val leftTone = sin(leftPhase).toFloat() * 0.26f
        val rightTone = sin(rightPhase).toFloat() * 0.26f
        val warmBed = sin(subPhase).toFloat() * 0.08f
        leftPhase = (leftPhase + TWO_PI_CT * 200.0 / sampleRate) % TWO_PI_CT
        rightPhase = (rightPhase + TWO_PI_CT * 203.0 / sampleRate) % TWO_PI_CT
        subPhase = (subPhase + TWO_PI_CT * 100.0 / sampleRate) % TWO_PI_CT
        out.left = leftTone + warmBed
        out.right = rightTone + warmBed
    }
}

/** Generative pentatonic celesta lullaby chimes. */
internal class StarlightChimeGenerator(seed: Long) : ChannelGenerator {
    private val random = FastRandom(seed)
    private val notesHz = doubleArrayOf(293.66, 329.63, 392.00, 440.00, 523.25, 587.33, 659.25, 783.99)
    private var notePhase = 0.0
    private var harmonicPhase = 0.0
    private var currentHz = 440.0
    private var env = 0.35f
    private var pan = 0.5f
    private var waitSec = 1.1f

    override fun renderNext(sampleRate: Int, out: StereoFrame) {
        waitSec -= 1f / sampleRate
        if (waitSec <= 0f) {
            val idx = (random.nextUnitFloat() * notesHz.size).toInt().coerceIn(0, notesHz.lastIndex)
            currentHz = notesHz[idx]
            env = 0.42f
            pan = 0.18f + random.nextUnitFloat() * 0.64f
            waitSec = 1.4f + random.nextUnitFloat() * 1.8f
            notePhase = 0.0
            harmonicPhase = 0.0
        }
        env *= exp(-1.35 / sampleRate).toFloat()
        val tone = (sin(notePhase).toFloat() * 0.78f + sin(harmonicPhase).toFloat() * 0.22f) * env
        notePhase = (notePhase + TWO_PI_CT * currentHz / sampleRate) % TWO_PI_CT
        harmonicPhase = (harmonicPhase + TWO_PI_CT * (currentHz * 2.0) / sampleRate) % TWO_PI_CT
        out.left = tone * (1f - pan * 0.45f)
        out.right = tone * (0.55f + pan * 0.45f)
    }
}

/** Lush breathing 4-voice Major 7th ambient synth pad. */
internal class EtherealPadGenerator : ChannelGenerator {
    private val chordHz = doubleArrayOf(130.81, 196.00, 246.94, 329.63) // Cmaj7 warm open voicing
    private val phases = DoubleArray(4)
    private val lfoPhases = doubleArrayOf(0.0, 1.3, 2.7, 4.1)

    override fun renderNext(sampleRate: Int, out: StereoFrame) {
        var leftSum = 0f
        var rightSum = 0f
        for (i in chordHz.indices) {
            val swell = (0.45 + 0.55 * (0.5 + 0.5 * sin(lfoPhases[i]))).toFloat()
            val sample = (sin(phases[i]) * 0.72 + sin(phases[i] * 2.0) * 0.18).toFloat() * swell * 0.14f
            val pan = 0.2f + (i / 3f) * 0.6f
            leftSum += sample * (1f - pan * 0.4f)
            rightSum += sample * (0.6f + pan * 0.4f)
            phases[i] = (phases[i] + TWO_PI_CT * chordHz[i] / sampleRate) % TWO_PI_CT
            lfoPhases[i] = (lfoPhases[i] + TWO_PI_CT * (0.065 + i * 0.017) / sampleRate) % TWO_PI_CT
        }
        out.left = leftSum
        out.right = rightSum
    }
}

/** Breathy oriental pentatonic bamboo flute meditation phrases. */
internal class FluteMeditationGenerator(seed: Long) : ChannelGenerator {
    private val random = FastRandom(seed)
    private val pink = PinkNoiseFilter()
    private val breathFilter = BiquadFilter()
    private val scaleHz = doubleArrayOf(293.66, 329.63, 392.00, 440.00, 523.25) // D pentatonic
    private var phase = 0.0
    private var vibPhase = 0.0
    private var currentHz = 392.0
    private var noteTimeSec = 0f
    private var noteDurationSec = 3.2f
    private var silenceSec = 0.4f
    private var configuredRate = 0

    override fun renderNext(sampleRate: Int, out: StereoFrame) {
        if (configuredRate != sampleRate) {
            configuredRate = sampleRate
            breathFilter.configureBandPass(sampleRate, 950f, 1.8f)
        }
        if (silenceSec > 0f) {
            silenceSec -= 1f / sampleRate
            out.left = 0f
            out.right = 0f
            return
        }
        noteTimeSec += 1f / sampleRate
        if (noteTimeSec >= noteDurationSec) {
            noteTimeSec = 0f
            silenceSec = 0.9f + random.nextUnitFloat() * 1.6f
            noteDurationSec = 2.6f + random.nextUnitFloat() * 1.8f
            val idx = (random.nextUnitFloat() * scaleHz.size).toInt().coerceIn(0, scaleHz.lastIndex)
            currentHz = scaleHz[idx]
        }

        val norm = (noteTimeSec / noteDurationSec).coerceIn(0f, 1f)
        val breathShape = sin(norm * PI).toFloat()
        val vibHz = currentHz * (1.0 + 0.007 * sin(vibPhase))
        val fluteBody = (sin(phase) * 0.78 + sin(phase * 2.0) * 0.16).toFloat()
        val airBreath = breathFilter.process(pink.process(random.nextBipolar())) * 0.25f
        val sample = (fluteBody * 0.30f + airBreath) * breathShape

        phase = (phase + TWO_PI_CT * vibHz / sampleRate) % TWO_PI_CT
        vibPhase = (vibPhase + TWO_PI_CT * 4.8 / sampleRate) % TWO_PI_CT
        out.left = sample * 0.92f
        out.right = sample * 0.88f
    }
}
