package com.somnia.orbit.audio

import com.somnia.orbit.domain.model.InteractiveChimeType
import com.somnia.orbit.domain.model.SoundChannelId
import com.somnia.orbit.domain.model.SoundChannelState
import kotlin.math.abs
import kotlin.math.sqrt

private const val GAIN_SLEW_ALPHA = 0.0045f
private const val SPECTRUM_BAND_COUNT = 16

/**
 * Result produced after rendering one stereo audio buffer frame block.
 */
data class RenderMetrics(
    val rmsEnergy: Float,
    val spectrumBands: List<Float>,
    val hadChimeAudio: Boolean
)

/**
 * Pure Kotlin real-time DSP ambient mixer combining 24 procedural generators,
 * stereo ping-pong echo tank, and polyphonic interactive chimes.
 */
class AmbientMixRenderer(
    private val sampleRate: Int = 44_100
) {
    private val channels = SoundChannelId.entries
    private val generators = Array(channels.size) { index ->
        ChannelGeneratorFactory.create(channels[index], seedOffset = index.toLong() + 1L)
    }
    private val echoRoutedFlags = BooleanArray(channels.size) { index ->
        ChannelGeneratorFactory.usesEchoTank(channels[index])
    }
    private val echoTank = StereoEchoTank(sampleRate)
    private val chimeBank = OneShotChimeBank()

    @Volatile
    private var targetVolumes = FloatArray(channels.size)

    @Volatile
    private var targetPans = FloatArray(channels.size)

    @Volatile
    private var targetMasterVolume = 0.85f

    @Volatile
    private var targetAmbientActive = false

    @Volatile
    private var targetTimerFadeMultiplier = 1f

    private val currentVolumes = FloatArray(channels.size)
    private val currentPans = FloatArray(channels.size)
    private var currentMaster = 0.85f
    private var currentAmbientGate = 0f
    private var currentFadeMultiplier = 1f

    private val channelFrame = StereoFrame()
    private val chimeFrame = StereoFrame()
    private val echoFrame = StereoFrame()
    private val smoothedSpectrum = FloatArray(SPECTRUM_BAND_COUNT)

    /** Updates channel volumes and spatial pans atomically for the next render pass. */
    fun updateChannels(channelStates: List<SoundChannelState>) {
        val nextVolumes = FloatArray(channels.size)
        val nextPans = FloatArray(channels.size)
        for (state in channelStates) {
            val idx = state.id.ordinal
            nextVolumes[idx] = if (state.isActive) state.volume.coerceIn(0f, 1f) else 0f
            nextPans[idx] = state.pan.coerceIn(-1f, 1f)
        }
        targetVolumes = nextVolumes
        targetPans = nextPans
    }

    /** Updates master playback gate, overall volume, and sleep-timer fade-out attenuation. */
    fun updatePlaybackEnvelope(
        isAmbientPlaying: Boolean,
        masterVolume: Float,
        timerFadeMultiplier: Float
    ) {
        targetAmbientActive = isAmbientPlaying
        targetMasterVolume = masterVolume.coerceIn(0f, 1f)
        targetTimerFadeMultiplier = timerFadeMultiplier.coerceIn(0f, 1f)
    }

    /** Triggers a synthesized one-shot chime sound. */
    fun triggerChime(type: InteractiveChimeType, normalizedPitch: Float) {
        chimeBank.enqueue(type, normalizedPitch)
    }

    /** Indicates whether chime playback alone still needs the audio buffer running. */
    fun hasPendingChimes(): Boolean = chimeBank.hasPendingOrActiveAudio()

    /**
     * Renders [frameCount] stereo 16-bit PCM frames into [interleavedPcmOut] (length >= frameCount * 2).
     */
    fun renderBuffer(interleavedPcmOut: ShortArray, frameCount: Int): RenderMetrics {
        val volTargets = targetVolumes
        val panTargets = targetPans
        val masterTarget = targetMasterVolume
        val ambientGateTarget = if (targetAmbientActive) 1f else 0f
        val fadeTarget = targetTimerFadeMultiplier

        var sumSquares = 0.0
        var lowBandAcc = 0f
        var midBandAcc = 0f
        var highBandAcc = 0f
        var prevMixSample = 0f
        var hadChimeAudio = false

        for (frameIndex in 0 until frameCount) {
            currentMaster += (masterTarget - currentMaster) * GAIN_SLEW_ALPHA
            currentAmbientGate += (ambientGateTarget - currentAmbientGate) * GAIN_SLEW_ALPHA
            currentFadeMultiplier += (fadeTarget - currentFadeMultiplier) * GAIN_SLEW_ALPHA

            var leftMix = 0f
            var rightMix = 0f
            var echoSendLeft = 0f
            var echoSendRight = 0f
            val ambientEnvelope = currentMaster * currentAmbientGate * currentFadeMultiplier

            for (i in generators.indices) {
                currentVolumes[i] += (volTargets[i] - currentVolumes[i]) * GAIN_SLEW_ALPHA
                currentPans[i] += (panTargets[i] - currentPans[i]) * GAIN_SLEW_ALPHA

                val effectiveGain = currentVolumes[i] * ambientEnvelope
                if (effectiveGain > 0.0004f) {
                    generators[i].renderNext(sampleRate, channelFrame)
                    val pan = currentPans[i]
                    val leftSample = channelFrame.left * (1f - pan.coerceAtLeast(0f)) * effectiveGain
                    val rightSample = channelFrame.right * (1f + pan.coerceAtMost(0f)) * effectiveGain
                    leftMix += leftSample
                    rightMix += rightSample
                    if (echoRoutedFlags[i]) {
                        echoSendLeft += leftSample * 0.55f
                        echoSendRight += rightSample * 0.55f
                    }
                }
            }

            if (chimeBank.renderNext(sampleRate, chimeFrame)) {
                hadChimeAudio = true
                val chimeLeft = chimeFrame.left * currentMaster
                val chimeRight = chimeFrame.right * currentMaster
                leftMix += chimeLeft
                rightMix += chimeRight
                echoSendLeft += chimeLeft * 0.65f
                echoSendRight += chimeRight * 0.65f
            }

            echoTank.process(echoSendLeft, echoSendRight, echoFrame)
            val softLeft = fastSoftClip((leftMix + echoFrame.left) * 0.85f)
            val softRight = fastSoftClip((rightMix + echoFrame.right) * 0.85f)

            val outOffset = frameIndex * 2
            interleavedPcmOut[outOffset] = (softLeft * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            interleavedPcmOut[outOffset + 1] = (softRight * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()

            val mono = (softLeft + softRight) * 0.5f
            sumSquares += (mono * mono).toDouble()
            val delta = abs(mono - prevMixSample)
            prevMixSample = mono
            lowBandAcc += abs(mono) * 0.7f
            midBandAcc += abs(mono - delta * 0.5f)
            highBandAcc += delta * 1.4f
        }

        val rms = sqrt((sumSquares / frameCount.coerceAtLeast(1)).coerceAtLeast(0.0)).toFloat().coerceIn(0f, 1f)
        val bands = buildSpectrumBands(frameCount, lowBandAcc, midBandAcc, highBandAcc, volTargets, currentMaster * currentAmbientGate * currentFadeMultiplier)
        return RenderMetrics(
            rmsEnergy = rms,
            spectrumBands = bands,
            hadChimeAudio = hadChimeAudio
        )
    }

    private fun buildSpectrumBands(
        frameCount: Int,
        lowAcc: Float,
        midAcc: Float,
        highAcc: Float,
        volTargets: FloatArray,
        ambientEnvelope: Float
    ): List<Float> {
        val invFrames = 1f / frameCount.coerceAtLeast(1).toFloat()
        val lowEnergy = (lowAcc * invFrames * 3.5f).coerceIn(0f, 1f)
        val midEnergy = (midAcc * invFrames * 3.8f).coerceIn(0f, 1f)
        val highEnergy = (highAcc * invFrames * 5.2f).coerceIn(0f, 1f)

        return List(SPECTRUM_BAND_COUNT) { bandIndex ->
            val bandRatio = bandIndex / (SPECTRUM_BAND_COUNT - 1).toFloat()
            val spectralRaw = when {
                bandRatio < 0.35f -> lowEnergy * (1f - bandRatio * 0.5f)
                bandRatio < 0.70f -> midEnergy * (0.85f + 0.15f * (1f - bandRatio))
                else -> highEnergy * (0.7f + 0.3f * bandRatio)
            }
            val channelWeight = volTargets[bandIndex % volTargets.size] * ambientEnvelope * 0.35f
            val target = (spectralRaw * 0.75f + channelWeight).coerceIn(0f, 1f)
            smoothedSpectrum[bandIndex] = smoothedSpectrum[bandIndex] * 0.55f + target * 0.45f
            smoothedSpectrum[bandIndex]
        }
    }
}
