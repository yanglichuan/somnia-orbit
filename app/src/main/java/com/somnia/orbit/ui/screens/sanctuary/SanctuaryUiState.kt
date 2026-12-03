package com.somnia.orbit.ui.screens.sanctuary

import com.somnia.orbit.domain.model.ConstellationBadge
import com.somnia.orbit.domain.model.SanctuaryStats
import com.somnia.orbit.domain.model.SleepLogEntry
import com.somnia.orbit.domain.model.SleepMood
import com.somnia.orbit.domain.model.SleepRitualItem

/**
 * Immutable UI state for the Sleep Sanctuary dashboard, constellation atlas, and dream journal.
 */
data class SanctuaryUiState(
    val stats: SanctuaryStats = SanctuaryStats(0, 0, 0, 0, 0, 0f, 0f),
    val sleepLogs: List<SleepLogEntry> = emptyList(),
    val rituals: List<SleepRitualItem> = emptyList(),
    val constellations: List<ConstellationBadge> = emptyList(),
    val selectedConstellation: ConstellationBadge? = null,
    val isAddLogSheetOpen: Boolean = false,
    val draftTitle: String = "",
    val draftNote: String = "",
    val draftDurationMinutes: Int = 450,
    val draftQualityStars: Int = 5,
    val draftMood: SleepMood = SleepMood.DEEP_PEACE,
    val draftSceneUsed: String = "赛博雨夜"
) {
    val unlockedConstellationCount: Int
        get() = constellations.count { it.isUnlocked }

    val completedRitualsCount: Int
        get() = rituals.count { it.isCompleted }
}
