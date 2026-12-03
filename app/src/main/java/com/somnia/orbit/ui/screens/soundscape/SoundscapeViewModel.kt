package com.somnia.orbit.ui.screens.soundscape

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.somnia.orbit.domain.model.CuratedSoundScenes
import com.somnia.orbit.domain.model.SoundCategory
import com.somnia.orbit.domain.model.SoundChannelId
import com.somnia.orbit.domain.model.SoundScenePreset
import com.somnia.orbit.domain.repository.PreferencesRepository
import com.somnia.orbit.domain.repository.SleepSanctuaryRepository
import com.somnia.orbit.domain.repository.SleepSoundController
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val LOG_TAG = "SoundscapeViewModel"

/**
 * ViewModel coordinating the 10-channel procedural mixer, curated scenes, and custom preset saving.
 */
class SoundscapeViewModel(
    private val soundController: SleepSoundController,
    private val sanctuaryRepository: SleepSanctuaryRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private data class LocalEditorState(
        val selectedCategory: SoundCategory = SoundCategory.ALL,
        val expandedPanChannelId: SoundChannelId? = null,
        val isSaveDialogOpen: Boolean = false,
        val savePresetDraftName: String = "",
        val savePresetError: String? = null
    )

    private val localEditorState = MutableStateFlow(LocalEditorState())

    val uiState: StateFlow<SoundscapeUiState> = combine(
        soundController.playbackState,
        sanctuaryRepository.customPresetsFlow,
        preferencesRepository.preferencesFlow,
        localEditorState
    ) { playback, customPresets, prefs, local ->
        SoundscapeUiState(
            playback = playback,
            presets = customPresets + CuratedSoundScenes.ALL,
            selectedCategory = local.selectedCategory,
            isNightAmberEnabled = prefs.isNightAmberEnabled,
            totalDriftMinutes = prefs.totalDriftMinutes,
            expandedPanChannelId = local.expandedPanChannelId,
            isSaveDialogOpen = local.isSaveDialogOpen,
            savePresetDraftName = local.savePresetDraftName,
            savePresetError = local.savePresetError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SoundscapeUiState()
    )

    fun togglePlayPause() {
        soundController.togglePlayPause()
    }

    fun selectCategory(category: SoundCategory) {
        localEditorState.update { it.copy(selectedCategory = category) }
    }

    fun applyPreset(preset: SoundScenePreset) {
        soundController.applyPreset(preset, shouldAutoPlay = true)
    }

    fun inspireRandomMix() {
        soundController.applyInspireRandomMix()
    }

    fun toggleChannel(channelId: SoundChannelId) {
        soundController.toggleChannel(channelId)
    }

    fun updateChannelVolume(channelId: SoundChannelId, volume: Float) {
        soundController.setChannelVolume(channelId, volume)
    }

    fun updateChannelPan(channelId: SoundChannelId, pan: Float) {
        soundController.setChannelPan(channelId, pan)
    }

    fun updateMasterVolume(volume: Float) {
        soundController.setMasterVolume(volume)
    }

    fun toggleExpandPan(channelId: SoundChannelId) {
        localEditorState.update { state ->
            val next = if (state.expandedPanChannelId == channelId) null else channelId
            state.copy(expandedPanChannelId = next)
        }
    }

    fun toggleNightAmber() {
        val nextValue = !uiState.value.isNightAmberEnabled
        viewModelScope.launch {
            try {
                preferencesRepository.updateNightAmberEnabled(nextValue)
            } catch (exception: Exception) {
                Log.e(LOG_TAG, "Failed updating amber shield toggle.", exception)
            }
        }
    }

    fun openSaveDialog() {
        localEditorState.update {
            it.copy(isSaveDialogOpen = true, savePresetDraftName = "", savePresetError = null)
        }
    }

    fun closeSaveDialog() {
        localEditorState.update {
            it.copy(isSaveDialogOpen = false, savePresetError = null)
        }
    }

    fun updateSaveDraftName(rawName: String) {
        localEditorState.update {
            it.copy(savePresetDraftName = rawName.take(20), savePresetError = null)
        }
    }

    fun confirmSaveCustomPreset() {
        val trimmedName = localEditorState.value.savePresetDraftName.trim()
        if (trimmedName.isEmpty()) {
            localEditorState.update { it.copy(savePresetError = "请先为这套星轨混音取个名字") }
            return
        }
        val activeChannels = uiState.value.playback.channels.filter { it.isActive && it.volume > 0.01f }
        if (activeChannels.isEmpty()) {
            localEditorState.update { it.copy(savePresetError = "请至少开启 1 个音轨再保存") }
            return
        }
        val subtitle = activeChannels.take(3).joinToString(" · ") { it.id.title }
        val preset = SoundScenePreset(
            id = "custom_${UUID.randomUUID()}",
            name = trimmedName,
            subtitle = subtitle,
            badge = "专属混音",
            accentHex = activeChannels.first().id.accentHex,
            channelVolumes = activeChannels.associate { it.id to it.volume },
            channelPans = activeChannels.associate { it.id to it.pan },
            isCustom = true
        )
        viewModelScope.launch {
            try {
                sanctuaryRepository.saveCustomPreset(preset)
                soundController.applyPreset(preset, shouldAutoPlay = uiState.value.playback.isPlaying)
                localEditorState.update {
                    it.copy(isSaveDialogOpen = false, savePresetDraftName = "", savePresetError = null)
                }
            } catch (exception: Exception) {
                Log.e(LOG_TAG, "Failed saving custom sound preset.", exception)
                localEditorState.update { it.copy(savePresetError = "保存失败，请重试") }
            }
        }
    }

    fun deleteCustomPreset(presetId: String) {
        viewModelScope.launch {
            try {
                sanctuaryRepository.deleteCustomPreset(presetId)
            } catch (exception: Exception) {
                Log.e(LOG_TAG, "Failed deleting custom sound preset: $presetId", exception)
            }
        }
    }
}
