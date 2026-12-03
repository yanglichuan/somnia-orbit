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
    fun `all ten channels at full volume remain bounded and non-zero`() {
        val renderer = AmbientMixRenderer(sampleRate = 44_100)
        val allMaxChannels = SoundChannelId.entries.map { id ->
            SoundChannelState(id = id, volume = 1f, pan = 0f, isActive = true)
        }
        renderer.updateChannels(allMaxChannels)
        renderer.updatePlaybackEnvelope(isAmbientPlaying = true, masterVolume = 1f, timerFadeMultiplier = 1f)

        val buffer = ShortArray(2048 * 2)
        // Render two buffers so gain slew reaches full active signal.
        renderer.renderBuffer(buffer, 2048)
        val metrics = renderer.renderBuffer(buffer, 2048)

        assertTrue("Expected audible RMS energy, got ${metrics.rmsEnergy}", metrics.rmsEnergy > 0.01f)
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
        // Allow slew filter to settle at lower fade gain
        repeat(3) { renderer.renderBuffer(buffer, 4096) }
        val fadedMetrics = renderer.renderBuffer(buffer, 4096)

        assertTrue(
            "Faded RMS (${fadedMetrics.rmsEnergy}) must be significantly below loud RMS (${loudMetrics.rmsEnergy})",
            fadedMetrics.rmsEnergy < loudMetrics.rmsEnergy * 0.25f
        )
    }

    @Test
    fun `one-shot chime renders audio even when ambient layers are paused`() {
        val renderer = AmbientMixRenderer(sampleRate = 44_100)
        renderer.updatePlaybackEnvelope(isAmbientPlaying = false, masterVolume = 0.9f, timerFadeMultiplier = 1f)
        renderer.triggerChime(InteractiveChimeType.LANTERN_RELEASE, 0.5f)

        val buffer = ShortArray(1024 * 2)
        val metrics = renderer.renderBuffer(buffer, 1024)

        assertTrue(metrics.hadChimeAudio)
        assertTrue(metrics.rmsEnergy > 0.005f)
        assertTrue(renderer.hasPendingChimes())
    }
}
