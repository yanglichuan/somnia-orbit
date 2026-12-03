package com.somnia.orbit.ui.screens.soundscape

import com.somnia.orbit.domain.model.AudioPlaybackSnapshot
import com.somnia.orbit.domain.model.CuratedSoundScenes
import com.somnia.orbit.domain.model.SoundCategory
import com.somnia.orbit.domain.model.SoundChannelId
import com.somnia.orbit.domain.model.SoundScenePreset

/**
 * Immutable UI state driving the cosmic orbit mixer and soundscape studio.
 */
data class SoundscapeUiState(
    val playback: AudioPlaybackSnapshot = AudioPlaybackSnapshot(),
    val presets: List<SoundScenePreset> = CuratedSoundScenes.ALL,
    val selectedCategory: SoundCategory = SoundCategory.ALL,
    val isNightAmberEnabled: Boolean = false,
    val totalDriftMinutes: Int = 0,
    val expandedPanChannelId: SoundChannelId? = null,
    val isSaveDialogOpen: Boolean = false,
    val savePresetDraftName: String = "",
    val savePresetError: String? = null
) {
    /** Filters sound channels according to the active [selectedCategory]. */
    val visibleChannels = playback.channels.filter { state ->
        selectedCategory == SoundCategory.ALL || state.id.category == selectedCategory
    }
}
