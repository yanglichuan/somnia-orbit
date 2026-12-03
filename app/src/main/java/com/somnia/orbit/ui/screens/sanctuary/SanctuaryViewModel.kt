package com.somnia.orbit.ui.screens.sanctuary

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.somnia.orbit.domain.model.ConstellationBadge
import com.somnia.orbit.domain.model.SanctuaryStats
import com.somnia.orbit.domain.model.SleepLogEntry
import com.somnia.orbit.domain.model.SleepMood
import com.somnia.orbit.domain.model.SleepRitualItem
import com.somnia.orbit.domain.repository.SleepSanctuaryRepository
import com.somnia.orbit.domain.repository.SleepSoundController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val LOG_TAG = "SanctuaryViewModel"

/**
 * ViewModel orchestrating dream journal CRUD, bedtime ritual tracking, and constellation progression.
 */
class SanctuaryViewModel(
    private val sanctuaryRepository: SleepSanctuaryRepository,
    private val soundController: SleepSoundController
) : ViewModel() {

    private data class DraftState(
        val selectedConstellation: ConstellationBadge? = null,
        val isAddLogSheetOpen: Boolean = false,
        val draftTitle: String = "",
        val draftNote: String = "",
        val draftDurationMinutes: Int = 450,
        val draftQualityStars: Int = 5,
        val draftMood: SleepMood = SleepMood.DEEP_PEACE,
        val draftSceneUsed: String = "赛博雨夜"
    )

    private val draftState = MutableStateFlow(DraftState())

    val uiState: StateFlow<SanctuaryUiState> = combine(
        sanctuaryRepository.sanctuaryStatsFlow,
        sanctuaryRepository.sleepLogsFlow,
        sanctuaryRepository.dailyRitualsFlow,
        sanctuaryRepository.constellationsFlow,
        draftState
    ) { stats: SanctuaryStats,
        logs: List<SleepLogEntry>,
        rituals: List<SleepRitualItem>,
        constellations: List<ConstellationBadge>,
        draft: DraftState ->
        SanctuaryUiState(
            stats = stats,
            sleepLogs = logs,
            rituals = rituals,
            constellations = constellations,
            selectedConstellation = draft.selectedConstellation,
            isAddLogSheetOpen = draft.isAddLogSheetOpen,
            draftTitle = draft.draftTitle,
            draftNote = draft.draftNote,
            draftDurationMinutes = draft.draftDurationMinutes,
            draftQualityStars = draft.draftQualityStars,
            draftMood = draft.draftMood,
            draftSceneUsed = draft.draftSceneUsed
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SanctuaryUiState()
    )

    fun toggleRitual(ritualId: String) {
        viewModelScope.launch {
            try {
                sanctuaryRepository.toggleRitual(ritualId)
            } catch (exception: Exception) {
                Log.e(LOG_TAG, "Failed toggling ritual $ritualId", exception)
            }
        }
    }

    fun inspectConstellation(badge: ConstellationBadge?) {
        draftState.update { it.copy(selectedConstellation = badge) }
    }

    fun openAddDreamSheet() {
        val currentScene = soundController.playbackState.value.activeSceneName
        draftState.update {
            it.copy(
                isAddLogSheetOpen = true,
                draftTitle = "",
                draftNote = "",
                draftDurationMinutes = 450,
                draftQualityStars = 5,
                draftMood = SleepMood.DEEP_PEACE,
                draftSceneUsed = currentScene
            )
        }
    }

    fun closeAddDreamSheet() {
        draftState.update { it.copy(isAddLogSheetOpen = false) }
    }

    fun updateDraftTitle(title: String) {
        draftState.update { it.copy(draftTitle = title.take(32)) }
    }

    fun updateDraftNote(note: String) {
        draftState.update { it.copy(draftNote = note.take(240)) }
    }

    fun updateDraftDuration(minutes: Int) {
        draftState.update { it.copy(draftDurationMinutes = minutes.coerceIn(60, 720)) }
    }

    fun updateDraftStars(stars: Int) {
        draftState.update { it.copy(draftQualityStars = stars.coerceIn(1, 5)) }
    }

    fun updateDraftMood(mood: SleepMood) {
        draftState.update { it.copy(draftMood = mood) }
    }

    fun saveDreamLog() {
        val draft = draftState.value
        val tags = listOf(draft.draftMood.label, draft.draftSceneUsed)
        val entry = SleepLogEntry(
            createdAtMillis = System.currentTimeMillis(),
            durationMinutes = draft.draftDurationMinutes,
            qualityStars = draft.draftQualityStars,
            mood = draft.draftMood,
            dreamTitle = draft.draftTitle.trim().ifEmpty { "${draft.draftMood.label}之夜" },
            dreamNote = draft.draftNote.trim().ifEmpty { "伴随「${draft.draftSceneUsed}」平稳入睡。" },
            tags = tags,
            sceneUsed = draft.draftSceneUsed
        )
        viewModelScope.launch {
            try {
                sanctuaryRepository.addSleepLog(entry)
                draftState.update { it.copy(isAddLogSheetOpen = false) }
            } catch (exception: Exception) {
                Log.e(LOG_TAG, "Failed saving dream log entry.", exception)
            }
        }
    }

    fun deleteDreamLog(entryId: Long) {
        viewModelScope.launch {
            try {
                sanctuaryRepository.deleteSleepLog(entryId)
            } catch (exception: Exception) {
                Log.e(LOG_TAG, "Failed deleting dream log $entryId", exception)
            }
        }
    }
}
