package com.somnia.orbit.audio

import kotlin.math.PI
import kotlin.math.sin

private const val TWO_PI_WW = 2.0 * PI

/** Soft rain bed with 3 concurrent upward-chirping water droplets. */
internal class SoftRainGenerator(seed: Long) : ChannelGenerator {
    private val random = FastRandom(seed)
    private val pinkL = PinkNoiseFilter()
    private val pinkR = PinkNoiseFilter()
    private val lpL = BiquadFilter()
    private val lpR = BiquadFilter()
    private val drops = Array(3) { WaterDropletVoice() }
    private var configuredRate = 0

    override fun renderNext(sampleRate: Int, out: StereoFrame) {
        if (configuredRate != sampleRate) {
            configuredRate = sampleRate
            lpL.configureLowPass(sampleRate, 3400f, 0.7f)
            lpR.configureLowPass(sampleRate, 3250f, 0.7f)
        }
        out.left = lpL.process(pinkL.process(random.nextBipolar())) * 0.78f
        out.right = lpR.process(pinkR.process(random.nextBipolar())) * 0.78f

        if (random.nextUnitFloat() < 0.0014f) {
            drops.firstOrNull { !it.isActive }?.trigger(
                freqHz = 780.0 + random.nextUnitFloat() * 1450.0,
                amplitude = 0.16f + random.nextUnitFloat() * 0.18f,
                decayFactor = 0.9935f,
                stereoPan = random.nextUnitFloat()
            )
        }
        drops.forEach { it.renderAdd(sampleRate, out) }
    }
}

/** Dense broad-spectrum storm rain with brisk splash sheen and low downpour rumble. */
internal class HeavyDownpourGenerator(seed: Long) : ChannelGenerator {
    private val random = FastRandom(seed)
    private val pinkL = PinkNoiseFilter()
    private val pinkR = PinkNoiseFilter()
    private val brown = BrownNoiseFilter(0.994f)
    private val lpL = BiquadFilter()
    private val lpR = BiquadFilter()
    private var configuredRate = 0

    override fun renderNext(sampleRate: Int, out: StereoFrame) {
        if (configuredRate != sampleRate) {
            configuredRate = sampleRate
            lpL.configureLowPass(sampleRate, 5600f, 0.65f)
            lpR.configureLowPass(sampleRate, 5400f, 0.65f)
        }
        val body = brown.process(random.nextBipolar()) * 0.52f
        val sheetL = lpL.process(pinkL.process(random.nextBipolar())) * 1.05f
        val sheetR = lpR.process(pinkR.process(random.nextBipolar())) * 1.05f
        out.left = sheetL + body
        out.right = sheetR + body
    }
}

/** Warm muffled rain behind car/window glass with rhythmic soft droplet taps. */
internal class RainOnWindowGenerator(seed: Long) : ChannelGenerator {
    private val random = FastRandom(seed)
    private val pinkL = PinkNoiseFilter()
    private val pinkR = PinkNoiseFilter()
    private val glassLpL = BiquadFilter()
    private val glassLpR = BiquadFilter()
    private val glassTapFilter = BiquadFilter()
    private var tapEnv = 0f
    private var tapPan = 0.5f
    private var configuredRate = 0

    override fun renderNext(sampleRate: Int, out: StereoFrame) {
        if (configuredRate != sampleRate) {
            configuredRate = sampleRate
            glassLpL.configureLowPass(sampleRate, 920f, 0.78f)
            glassLpR.configureLowPass(sampleRate, 880f, 0.78f)
            glassTapFilter.configureBandPass(sampleRate, 1350f, 3.2f)
        }
        val muffledL = glassLpL.process(pinkL.process(random.nextBipolar())) * 0.92f
        val muffledR = glassLpR.process(pinkR.process(random.nextBipolar())) * 0.92f

        if (tapEnv < 0.005f && random.nextUnitFloat() < 0.0022f) {
            tapEnv = 0.45f + random.nextUnitFloat() * 0.45f
            tapPan = random.nextUnitFloat()
        }
        val glassTap = glassTapFilter.process(random.nextBipolar()) * tapEnv * 1.6f
        tapEnv *= 0.988f

        out.left = muffledL + glassTap * (1f - tapPan * 0.6f)
        out.right = muffledR + glassTap * (0.4f + tapPan * 0.6f)
    }
}

/** Cinematic rolling distant thunder tuned for clarity on both speakers and headphones. */
internal class DistantThunderGenerator(seed: Long) : ChannelGenerator {
    private val random = FastRandom(seed)
    private val brownL = BrownNoiseFilter(0.996f)
    private val brownR = BrownNoiseFilter(0.996f)
    private val rumbleFilterL = BiquadFilter()
    private val rumbleFilterR = BiquadFilter()
    private var configuredRate = 0
    private var thunderEnv = 0.35f
    private var thunderDecay = 0.99993f
    private var thunderPan = 0.5f

    override fun renderNext(sampleRate: Int, out: StereoFrame) {
        if (configuredRate != sampleRate) {
            configuredRate = sampleRate
            rumbleFilterL.configureLowPass(sampleRate, 260f, 0.95f)
            rumbleFilterR.configureLowPass(sampleRate, 285f, 0.95f)
        }
        if (thunderEnv < 0.08f && random.nextUnitFloat() < 0.000024f) {
            thunderEnv = 0.85f + random.nextUnitFloat() * 0.45f
            thunderPan = 0.2f + random.nextUnitFloat() * 0.6f
            thunderDecay = 0.99991f + random.nextUnitFloat() * 0.00005f
        }
        thunderEnv *= thunderDecay

        val rawL = rumbleFilterL.process(brownL.process(random.nextBipolar()))
        val rawR = rumbleFilterR.process(brownR.process(random.nextBipolar()))
        val gain = 0.32f + thunderEnv * 1.55f
        out.left = rawL * gain * (1.2f - thunderPan * 0.45f)
        out.right = rawR * gain * (0.75f + thunderPan * 0.45f)
    }
}

/** Sweeping high-altitude pine gusts with gentle needle rustle. */
internal class PineWindGenerator(seed: Long) : ChannelGenerator {
    private val random = FastRandom(seed)
    private val pinkL = PinkNoiseFilter()
    private val pinkR = PinkNoiseFilter()
    private val bpL = BiquadFilter()
    private val bpR = BiquadFilter()
    private var gustPhase = 0.0
    private var sampleCounter = 0

    override fun renderNext(sampleRate: Int, out: StereoFrame) {
        gustPhase += TWO_PI_WW * 0.12 / sampleRate
        if (gustPhase > TWO_PI_WW) gustPhase -= TWO_PI_WW
        val gustMod = (0.5 + 0.5 * sin(gustPhase)).toFloat()

        if (sampleCounter % 192 == 0) {
            val center = 380f + gustMod * 620f
            bpL.configureBandPass(sampleRate, center, 2.1f)
            bpR.configureBandPass(sampleRate, center * 1.09f, 2.1f)
        }
        sampleCounter++

        val gain = 0.72f + gustMod * 0.85f
        out.left = bpL.process(pinkL.process(random.nextBipolar())) * gain
        out.right = bpR.process(pinkR.process(random.nextBipolar())) * gain
    }
}

/** High-Q arctic howling wind across winter window eaves. */
internal class SnowBlizzardGenerator(seed: Long) : ChannelGenerator {
    private val random = FastRandom(seed)
    private val pink = PinkNoiseFilter()
    private val howlFilter = BiquadFilter()
    private val snowAirFilter = BiquadFilter()
    private var howlPhase = 0.0
    private var counter = 0

    override fun renderNext(sampleRate: Int, out: StereoFrame) {
        howlPhase += TWO_PI_WW * 0.16 / sampleRate
        if (howlPhase > TWO_PI_WW) howlPhase -= TWO_PI_WW
        val swell = (0.5 + 0.5 * sin(howlPhase)).toFloat()

        if (counter % 128 == 0) {
            howlFilter.configureBandPass(sampleRate, 460f + swell * 420f, 5.5f)
            snowAirFilter.configureLowPass(sampleRate, 2800f, 0.7f)
        }
        counter++

        val noise = pink.process(random.nextBipolar())
        val whistle = howlFilter.process(noise) * (1.2f + swell * 1.6f)
        val hiss = snowAirFilter.process(noise) * (0.45f + swell * 0.3f)
        val panShift = 0.18f * sin(howlPhase * 0.7).toFloat()

        out.left = (whistle + hiss) * (1f - panShift)
        out.right = (whistle + hiss) * (1f + panShift)
    }
}

/** Slow asymmetrical ocean swells crashing softly into sandy foam. */
internal class OceanWavesGenerator(seed: Long) : ChannelGenerator {
    private val random = FastRandom(seed)
    private val pink = PinkNoiseFilter()
    private val brown = BrownNoiseFilter(0.995f)
    private val surfFilter = BiquadFilter()
    private var wavePhase = 0.0
    private var secondaryPhase = 1.2
    private var sampleCounter = 0

    override fun renderNext(sampleRate: Int, out: StereoFrame) {
        wavePhase += TWO_PI_WW * 0.088 / sampleRate
        secondaryPhase += TWO_PI_WW * 0.032 / sampleRate
        if (wavePhase > TWO_PI_WW) wavePhase -= TWO_PI_WW
        if (secondaryPhase > TWO_PI_WW) secondaryPhase -= TWO_PI_WW

        val swell = (0.5 + 0.5 * sin(wavePhase)).toFloat()
        val surfCurve = swell * swell * (0.72f + 0.28f * sin(secondaryPhase).toFloat())
        if (sampleCounter % 256 == 0) {
            surfFilter.configureLowPass(sampleRate, 340f + surfCurve * 2100f, 0.72f)
        }
        sampleCounter++

        val white = random.nextBipolar()
        val foam = surfFilter.process(pink.process(white))
        val undertow = brown.process(white)
        val combined = foam * (0.34f + 0.85f * surfCurve) + undertow * 0.45f
        val drift = 0.16f * sin(secondaryPhase).toFloat()
        out.left = combined * (1f - drift)
        out.right = combined * (1f + drift)
    }
}

/** Lively mountain brook bubbling rapidly over river stones. */
internal class MountainBrookGenerator(seed: Long) : ChannelGenerator {
    private val random = FastRandom(seed)
    private val pink = PinkNoiseFilter()
    private val streamFilter = BiquadFilter()
    private val bubbles = Array(4) { WaterDropletVoice() }
    private var configuredRate = 0

    override fun renderNext(sampleRate: Int, out: StereoFrame) {
        if (configuredRate != sampleRate) {
            configuredRate = sampleRate
            streamFilter.configureBandPass(sampleRate, 1100f, 0.85f)
        }
        val flow = streamFilter.process(pink.process(random.nextBipolar())) * 0.95f
        out.left = flow * 0.9f
        out.right = flow * 0.9f

        if (random.nextUnitFloat() < 0.0055f) {
            bubbles.firstOrNull { !it.isActive }?.trigger(
                freqHz = 420.0 + random.nextUnitFloat() * 1150.0,
                amplitude = 0.14f + random.nextUnitFloat() * 0.16f,
                decayFactor = 0.9905f,
                stereoPan = random.nextUnitFloat()
            )
        }
        bubbles.forEach { it.renderAdd(sampleRate, out) }
    }
}

/** Heavy cascading waterfall with airy upper spray. */
internal class WaterfallMistGenerator(seed: Long) : ChannelGenerator {
    private val random = FastRandom(seed)
    private val pinkL = PinkNoiseFilter()
    private val pinkR = PinkNoiseFilter()
    private val brown = BrownNoiseFilter(0.993f)
    private val mistLp = BiquadFilter()
    private var configuredRate = 0

    override fun renderNext(sampleRate: Int, out: StereoFrame) {
        if (configuredRate != sampleRate) {
            configuredRate = sampleRate
            mistLp.configureLowPass(sampleRate, 4200f, 0.6f)
        }
        val rush = brown.process(random.nextBipolar()) * 0.72f
        val sprayL = mistLp.process(pinkL.process(random.nextBipolar())) * 0.88f
        val sprayR = pinkR.process(random.nextBipolar()) * 0.65f
        out.left = rush + sprayL
        out.right = rush + sprayR
    }
}

/** Quiet cavern ambiance punctuated by echoing resonant stalactite drips. */
internal class CaveDripsGenerator(seed: Long) : ChannelGenerator {
    private val random = FastRandom(seed)
    private val brown = BrownNoiseFilter(0.997f)
    private val cavernAir = BiquadFilter()
    private val drips = Array(3) { WaterDropletVoice() }
    private var cooldownSec = 0.8f
    private var configuredRate = 0

    override fun renderNext(sampleRate: Int, out: StereoFrame) {
        if (configuredRate != sampleRate) {
            configuredRate = sampleRate
            cavernAir.configureLowPass(sampleRate, 320f, 0.7f)
        }
        val air = cavernAir.process(brown.process(random.nextBipolar())) * 0.28f
        out.left = air
        out.right = air

        cooldownSec -= 1f / sampleRate
        if (cooldownSec <= 0f) {
            cooldownSec = 0.65f + random.nextUnitFloat() * 1.8f
            drips.firstOrNull { !it.isActive }?.trigger(
                freqHz = 620.0 + random.nextUnitFloat() * 980.0,
                amplitude = 0.34f + random.nextUnitFloat() * 0.22f,
                decayFactor = 0.9955f,
                stereoPan = 0.2f + random.nextUnitFloat() * 0.6f
            )
        }
        drips.forEach { it.renderAdd(sampleRate, out) }
    }
}
