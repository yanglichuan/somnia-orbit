package com.somnia.orbit.ui.screens.driftlab

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.somnia.orbit.domain.model.InteractiveChimeType
import com.somnia.orbit.domain.repository.PreferencesRepository
import com.somnia.orbit.domain.repository.SleepSoundController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val LOG_TAG = "DriftLabViewModel"

/**
 * ViewModel coordinating the three interactive bedtime decompression mini-toys.
 */
class DriftLabViewModel(
    private val soundController: SleepSoundController,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DriftLabUiState())
    val uiState: StateFlow<DriftLabUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            preferencesRepository.preferencesFlow.collect { prefs ->
                _uiState.update { state ->
                    state.copy(
                        worriesDissolvedTotal = prefs.worriesDissolved,
                        sheepCountedTotal = prefs.sheepCounted
                    )
                }
            }
        }
    }

    fun selectToyTab(tab: DriftToyTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun updateWorryDraft(text: String) {
        _uiState.update { it.copy(worryDraft = text.take(40)) }
    }

    fun releaseWorryLantern(customText: String? = null) {
        val textToRelease = (customText ?: _uiState.value.worryDraft).trim()
            .ifEmpty { "今日思绪与疲惫" }
        _uiState.update { state ->
            state.copy(
                worryDraft = if (customText == null) "" else state.worryDraft,
                lastReleasedWorryText = textToRelease
            )
        }
        soundController.playInteractiveChime(InteractiveChimeType.LANTERN_RELEASE, 0.6f)
        viewModelScope.launch {
            try {
                preferencesRepository.incrementWorriesDissolved()
            } catch (exception: Exception) {
                Log.e(LOG_TAG, "Failed recording dissolved worry lantern.", exception)
            }
        }
    }

    fun selectPondInstrument(instrument: PondInstrument) {
        _uiState.update { it.copy(pondInstrument = instrument) }
        soundController.playInteractiveChime(instrument.chimeType, 0.5f)
    }

    fun togglePondAutoRain(enabled: Boolean) {
        _uiState.update { it.copy(isPondAutoRainEnabled = enabled) }
    }

    fun triggerWaterDropChime(normalizedX: Float) {
        val instrument = _uiState.value.pondInstrument
        soundController.playInteractiveChime(instrument.chimeType, normalizedX.coerceIn(0f, 1f))
    }

    fun toggleSheepAutoCruise(enabled: Boolean) {
        _uiState.update { it.copy(isSheepAutoCruise = enabled) }
    }

    fun toggleSheepAutoDim(enabled: Boolean) {
        _uiState.update { it.copy(isSheepAutoDimEnabled = enabled) }
    }

    fun recordSheepJump(normalizedPan: Float) {
        _uiState.update { it.copy(sessionSheepCount = it.sessionSheepCount + 1) }
        soundController.playInteractiveChime(InteractiveChimeType.SHEEP_PLUCK, normalizedPan.coerceIn(0f, 1f))
        viewModelScope.launch {
            try {
                preferencesRepository.addSheepCounted(1)
            } catch (exception: Exception) {
                Log.e(LOG_TAG, "Failed recording star sheep count.", exception)
            }
        }
    }
}
