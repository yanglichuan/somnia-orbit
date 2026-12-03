package com.somnia.orbit.ui.screens.breathe

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.somnia.orbit.domain.model.BreathPhase
import com.somnia.orbit.domain.model.BreathingMoment
import com.somnia.orbit.domain.model.BreathingProtocol
import com.somnia.orbit.domain.model.BreathingStateCalculator
import com.somnia.orbit.domain.model.InteractiveChimeType
import com.somnia.orbit.domain.repository.PreferencesRepository
import com.somnia.orbit.domain.repository.SleepSoundController
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val LOG_TAG = "BreatheViewModel"
private const val TICK_INTERVAL_MS = 33L

/**
 * ViewModel running a drift-free breathing cadence timer with audio and haptic transition cues.
 */
class BreatheViewModel(
    private val soundController: SleepSoundController,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(BreatheUiState())
    val uiState: StateFlow<BreatheUiState> = _uiState.asStateFlow()

    private val _hapticPulseEvent = MutableSharedFlow<BreathPhase>(extraBufferCapacity = 4)
    val hapticPulseEvent: SharedFlow<BreathPhase> = _hapticPulseEvent.asSharedFlow()

    private var elapsedMillis: Long = 0L
    private var lastFrameWallTimeMs: Long = 0L
    private var tickerJob: Job? = null
    private var lastAnnouncedPhase: BreathPhase? = null
    private var hasRecordedSessionForCurrentRun = false

    init {
        viewModelScope.launch {
            preferencesRepository.preferencesFlow.collect { prefs ->
                _uiState.update { state ->
                    state.copy(
                        isBreathHapticsEnabled = prefs.isBreathHapticsEnabled,
                        totalSessionsCompleted = prefs.breathSessionsCompleted
                    )
                }
            }
        }
    }

    fun selectProtocol(protocol: BreathingProtocol) {
        if (_uiState.value.selectedProtocol.id == protocol.id) return
        stopTicker()
        elapsedMillis = 0L
        lastAnnouncedPhase = null
        hasRecordedSessionForCurrentRun = false
        _uiState.update { state ->
            state.copy(
                selectedProtocol = protocol,
                isRunning = false,
                hasFinishedTargetCycles = false,
                moment = BreathingMoment(
                    phase = BreathPhase.INHALE,
                    phaseRemainingSec = protocol.inhaleSec,
                    phaseProgress = 0f,
                    expansionFactor = 0.15f,
                    completedCycles = 0
                )
            )
        }
    }

    fun toggleStartPause() {
        if (_uiState.value.isRunning) {
            pauseSession()
        } else {
            startSession()
        }
    }

    fun resetSession() {
        stopTicker()
        elapsedMillis = 0L
        lastAnnouncedPhase = null
        hasRecordedSessionForCurrentRun = false
        val protocol = _uiState.value.selectedProtocol
        _uiState.update { state ->
            state.copy(
                isRunning = false,
                hasFinishedTargetCycles = false,
                moment = BreathingMoment(
                    phase = BreathPhase.INHALE,
                    phaseRemainingSec = protocol.inhaleSec,
                    phaseProgress = 0f,
                    expansionFactor = 0.15f,
                    completedCycles = 0
                )
            )
        }
    }

    fun toggleAudioCue(enabled: Boolean) {
        _uiState.update { it.copy(isAudioCueEnabled = enabled) }
    }

    fun toggleBreathHaptics(enabled: Boolean) {
        viewModelScope.launch {
            try {
                preferencesRepository.updateBreathHapticsEnabled(enabled)
            } catch (exception: Exception) {
                Log.e(LOG_TAG, "Failed updating breath haptics toggle.", exception)
            }
        }
    }

    private fun startSession() {
        lastFrameWallTimeMs = System.currentTimeMillis()
        _uiState.update { it.copy(isRunning = true) }
        if (lastAnnouncedPhase == null) {
            emitPhaseTransitionCue(BreathPhase.INHALE)
            lastAnnouncedPhase = BreathPhase.INHALE
        }
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            while (isActive) {
                delay(TICK_INTERVAL_MS)
                val now = System.currentTimeMillis()
                val delta = (now - lastFrameWallTimeMs).coerceIn(0L, 250L)
                lastFrameWallTimeMs = now
                elapsedMillis += delta

                val protocol = _uiState.value.selectedProtocol
                val moment = BreathingStateCalculator.evaluate(protocol, elapsedMillis)

                if (moment.phase != lastAnnouncedPhase) {
                    lastAnnouncedPhase = moment.phase
                    emitPhaseTransitionCue(moment.phase)
                }

                val targetReached = moment.completedCycles >= protocol.targetCycles
                if (targetReached && !hasRecordedSessionForCurrentRun) {
                    hasRecordedSessionForCurrentRun = true
                    recordCompletedSession()
                }

                _uiState.update { state ->
                    state.copy(
                        moment = moment,
                        hasFinishedTargetCycles = targetReached
                    )
                }
            }
        }
    }

    private fun pauseSession() {
        stopTicker()
        _uiState.update { it.copy(isRunning = false) }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    private fun emitPhaseTransitionCue(phase: BreathPhase) {
        val snapshot = _uiState.value
        if (snapshot.isAudioCueEnabled) {
            when (phase) {
                BreathPhase.INHALE -> soundController.playInteractiveChime(InteractiveChimeType.BREATH_INHALE, 0.5f)
                BreathPhase.EXHALE -> soundController.playInteractiveChime(InteractiveChimeType.BREATH_EXHALE, 0.5f)
                else -> Unit
            }
        }
        if (snapshot.isBreathHapticsEnabled) {
            _hapticPulseEvent.tryEmit(phase)
        }
    }

    private fun recordCompletedSession() {
        viewModelScope.launch {
            try {
                preferencesRepository.incrementBreathSessions()
            } catch (exception: Exception) {
                Log.e(LOG_TAG, "Failed recording completed breathing session.", exception)
            }
        }
    }

    override fun onCleared() {
        stopTicker()
        super.onCleared()
    }
}
