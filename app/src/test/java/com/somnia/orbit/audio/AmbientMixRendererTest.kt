package com.somnia.orbit.audio

import com.somnia.orbit.domain.model.InteractiveChimeType
import com.somnia.orbit.domain.model.SoundChannelId
import com.somnia.orbit.domain.model.SoundChannelState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AmbientMixRendererTest {

    @Test
    fun `inactive playback without chimes renders pure silence`() {
        val renderer = AmbientMixRenderer(sampleRate = 44_100)
        renderer.updatePlaybackEnvelope(isAmbientPlaying = false, masterVolume = 1f, timerFadeMultiplier = 1f)
        val buffer = ShortArray(1024 * 2)

        val metrics = renderer.renderBuffer(buffer, 1024)

        assertEquals(0f, metrics.rmsEnergy, 0.0001f)
        assertFalse(metrics.hadChimeAudio)
        assertTrue(buffer.all { it == 0.toShort() })
    }

    @Test
    fun `every single one of all 24 channels renders finite audible stereo signal`() {
        val buffer = ShortArray(4096 * 2)
        SoundChannelId.entries.forEach { channelId ->
            val renderer = AmbientMixRenderer(sampleRate = 44_100)
            renderer.updateChannels(
                listOf(SoundChannelState(id = channelId, volume = 0.85f, pan = 0f, isActive = true))
            )
            renderer.updatePlaybackEnvelope(isAmbientPlaying = true, masterVolume = 1f, timerFadeMultiplier = 1f)
            // Render multiple buffers so sparse periodic sounds (clock/drips/thunder) fire cleanly
            var maxRms = 0f
            repeat(12) {
                val metrics = renderer.renderBuffer(buffer, 4096)
                assertTrue("Channel $channelId RMS out of bounds: ${metrics.rmsEnergy}", metrics.rmsEnergy in 0f..1f)
                if (metrics.rmsEnergy > maxRms) maxRms = metrics.rmsEnergy
            }
            assertTrue("Expected audible output for $channelId, got maxRms=$maxRms", maxRms > 0.003f)
        }
    }

    @Test
    fun `all 24 channels at full volume remain safely soft-clipped and finite`() {
        val renderer = AmbientMixRenderer(sampleRate = 44_100)
        val allMaxChannels = SoundChannelId.entries.map { id ->
            SoundChannelState(id = id, volume = 1f, pan = 0f, isActive = true)
        }
        renderer.updateChannels(allMaxChannels)
        renderer.updatePlaybackEnvelope(isAmbientPlaying = true, masterVolume = 1f, timerFadeMultiplier = 1f)

        val buffer = ShortArray(2048 * 2)
        renderer.renderBuffer(buffer, 2048)
        val metrics = renderer.renderBuffer(buffer, 2048)

        assertTrue("Expected audible RMS energy, got ${metrics.rmsEnergy}", metrics.rmsEnergy > 0.02f)
        assertTrue("Expected finite RMS <= 1.0f", metrics.rmsEnergy in 0.0f..1.0f)
        assertEquals(16, metrics.spectrumBands.size)
        assertTrue(metrics.spectrumBands.all { it in 0f..1f })
        assertTrue(buffer.any { it != 0.toShort() })
    }

    @Test
    fun `timer fade multiplier reduces output energy toward zero`() {
        val renderer = AmbientMixRenderer(sampleRate = 44_100)
        renderer.updateChannels(
            listOf(SoundChannelState(id = SoundChannelId.COSMIC_PINK, volume = 0.9f, isActive = true))
        )
        renderer.updatePlaybackEnvelope(isAmbientPlaying = true, masterVolume = 1f, timerFadeMultiplier = 1f)
        val buffer = ShortArray(4096 * 2)
        renderer.renderBuffer(buffer, 4096)
        val loudMetrics = renderer.renderBuffer(buffer, 4096)

        renderer.updatePlaybackEnvelope(isAmbientPlaying = true, masterVolume = 1f, timerFadeMultiplier = 0.05f)
        repeat(3) { renderer.renderBuffer(buffer, 4096) }
        val fadedMetrics = renderer.renderBuffer(buffer, 4096)

        assertTrue(
            "Faded RMS (${fadedMetrics.rmsEnergy}) must be significantly below loud RMS (${loudMetrics.rmsEnergy})",
            fadedMetrics.rmsEnergy < loudMetrics.rmsEnergy * 0.25f
        )
    }

    @Test
    fun `one-shot chimes and harp plucks render audio with stereo echo tail`() {
        val renderer = AmbientMixRenderer(sampleRate = 44_100)
        renderer.updatePlaybackEnvelope(isAmbientPlaying = false, masterVolume = 0.9f, timerFadeMultiplier = 1f)
        renderer.triggerChime(InteractiveChimeType.HARP_PLUCK, 0.5f)

        val buffer = ShortArray(1024 * 2)
        val metrics = renderer.renderBuffer(buffer, 1024)

        assertTrue(metrics.hadChimeAudio)
        assertTrue(metrics.rmsEnergy > 0.005f)
        assertTrue(renderer.hasPendingChimes())
    }
}
