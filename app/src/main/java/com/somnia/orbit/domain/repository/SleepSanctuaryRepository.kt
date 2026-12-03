package com.somnia.orbit.domain.repository

import com.somnia.orbit.domain.model.ConstellationBadge
import com.somnia.orbit.domain.model.SanctuaryStats
import com.somnia.orbit.domain.model.SleepLogEntry
import com.somnia.orbit.domain.model.SleepRitualItem
import com.somnia.orbit.domain.model.SoundScenePreset
import kotlinx.coroutines.flow.Flow

/**
 * Contract for dream journal entries, custom mix presets, daily rituals, and star constellations.
 */
interface SleepSanctuaryRepository {
    val sleepLogsFlow: Flow<List<SleepLogEntry>>
    val customPresetsFlow: Flow<List<SoundScenePreset>>
    val dailyRitualsFlow: Flow<List<SleepRitualItem>>
    val constellationsFlow: Flow<List<ConstellationBadge>>
    val sanctuaryStatsFlow: Flow<SanctuaryStats>

    /** Ensures realistic starter dream entries and a custom preset exist on first launch. */
    suspend fun ensureSeedData()

    /** Saves a new [entry] to the dream journal. */
    suspend fun addSleepLog(entry: SleepLogEntry): Long

    /** Deletes a dream journal entry by [entryId]. */
    suspend fun deleteSleepLog(entryId: Long)

    /** Saves or updates a user-created sound mix [preset]. */
    suspend fun saveCustomPreset(preset: SoundScenePreset)

    /** Deletes a custom mix preset by [presetId]. */
    suspend fun deleteCustomPreset(presetId: String)

    /** Toggles today's completion state of [ritualId]. */
    suspend fun toggleRitual(ritualId: String)

    /** Clears all dream logs and resets sample seed flag if requested. */
    suspend fun clearAllDreamLogs()

    /** Restores starter sample dream logs and custom preset. */
    suspend fun restoreSampleData()
}
