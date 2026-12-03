package com.somnia.orbit.domain.repository

import com.somnia.orbit.domain.model.AudioPlaybackSnapshot
import com.somnia.orbit.domain.model.InteractiveChimeType
import com.somnia.orbit.domain.model.SoundChannelId
import com.somnia.orbit.domain.model.SoundScenePreset
import kotlinx.coroutines.flow.StateFlow

/**
 * Contract controlling real-time procedural ambient sound synthesis, sleep timers, and interactive cues.
 */
interface SleepSoundController {
    val playbackState: StateFlow<AudioPlaybackSnapshot>

    /** Starts or resumes playback of the currently configured mix. */
    fun play()

    /** Pauses ambient playback smoothly. */
    fun pause()

    /** Toggles between playing and paused states. */
    fun togglePlayPause()

    /** Activates or deactivates a single sound [channelId]. */
    fun toggleChannel(channelId: SoundChannelId)

    /** Adjusts normalized volume (0f..1f) for [channelId]. */
    fun setChannelVolume(channelId: SoundChannelId, volume: Float)

    /** Adjusts stereo balance (-1f left .. +1f right) for [channelId]. */
    fun setChannelPan(channelId: SoundChannelId, pan: Float)

    /** Adjusts master output volume (0f..1f). */
    fun setMasterVolume(volume: Float)

    /** Applies a curated or custom [preset] and starts playback immediately. */
    fun applyPreset(preset: SoundScenePreset, shouldAutoPlay: Boolean = true)

    /** Generates a balanced random inspiring mix of 3-4 channels. */
    fun applyInspireRandomMix()

    /** Starts or updates the sleep timer for [durationMinutes] (null cancels timer). */
    fun setSleepTimer(durationMinutes: Int?, fadeOutSeconds: Int? = null)

    /** Updates preferred fade-out ramp duration in seconds. */
    fun setFadeOutDuration(seconds: Int)

    /** Triggers a synthesized one-shot chime for interactive toys or breath phase transitions. */
    fun playInteractiveChime(type: InteractiveChimeType, normalizedPitch: Float = 0.5f)

    /** Releases audio hardware resources cleanly when shutting down. */
    fun release()
}
