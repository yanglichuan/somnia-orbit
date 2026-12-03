package com.somnia.orbit.testutil

import com.somnia.orbit.domain.model.AudioPlaybackSnapshot
import com.somnia.orbit.domain.model.ConstellationBadge
import com.somnia.orbit.domain.model.ConstellationCatalog
import com.somnia.orbit.domain.model.InteractiveChimeType
import com.somnia.orbit.domain.model.SanctuaryStats
import com.somnia.orbit.domain.model.SleepLogEntry
import com.somnia.orbit.domain.model.SleepRitualItem
import com.somnia.orbit.domain.model.SoundChannelId
import com.somnia.orbit.domain.model.SoundChannelState
import com.somnia.orbit.domain.model.SoundScenePreset
import com.somnia.orbit.domain.repository.SleepSanctuaryRepository
import com.somnia.orbit.domain.repository.SleepSoundController
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * In-memory [SleepSoundController] test double tracking chimes, presets, and channel mutations.
 */
class FakeSleepSoundController : SleepSoundController {
    private val _playbackState = MutableStateFlow(AudioPlaybackSnapshot())
    override val playbackState: StateFlow<AudioPlaybackSnapshot> = _playbackState.asStateFlow()

    val triggeredChimes = mutableListOf<Pair<InteractiveChimeType, Float>>()

    override fun play() {
        _playbackState.update { it.copy(isPlaying = true) }
    }

    override fun pause() {
        _playbackState.update { it.copy(isPlaying = false) }
    }

    override fun togglePlayPause() {
        _playbackState.update { it.copy(isPlaying = !it.isPlaying) }
    }

    override fun toggleChannel(channelId: SoundChannelId) {
        _playbackState.update { state ->
            val updated = state.channels.map { ch ->
                if (ch.id == channelId) {
                    val active = !ch.isActive
                    ch.copy(isActive = active, volume = if (active && ch.volume <= 0f) 0.5f else ch.volume)
                } else {
                    ch
                }
            }
            state.copy(channels = updated, activeSceneId = null)
        }
    }

    override fun setChannelVolume(channelId: SoundChannelId, volume: Float) {
        _playbackState.update { state ->
            val clamped = volume.coerceIn(0f, 1f)
            val updated = state.channels.map { ch ->
                if (ch.id == channelId) ch.copy(volume = clamped, isActive = clamped > 0.01f) else ch
            }
            state.copy(channels = updated, activeSceneId = null)
        }
    }

    override fun setChannelPan(channelId: SoundChannelId, pan: Float) {
        _playbackState.update { state ->
            val updated = state.channels.map { ch ->
                if (ch.id == channelId) ch.copy(pan = pan.coerceIn(-1f, 1f)) else ch
            }
            state.copy(channels = updated)
        }
    }

    override fun setMasterVolume(volume: Float) {
        _playbackState.update { it.copy(masterVolume = volume.coerceIn(0f, 1f)) }
    }

    override fun applyPreset(preset: SoundScenePreset, shouldAutoPlay: Boolean) {
        val nextChannels = SoundChannelId.entries.map { id ->
            val vol = preset.channelVolumes[id] ?: 0f
            val pan = preset.channelPans[id] ?: 0f
            SoundChannelState(id = id, volume = vol, pan = pan, isActive = vol > 0.01f)
        }
        _playbackState.update {
            it.copy(
                isPlaying = shouldAutoPlay,
                activeSceneId = preset.id,
                activeSceneName = preset.name,
                channels = nextChannels
            )
        }
    }

    override fun applyInspireRandomMix() {
        _playbackState.update { it.copy(isPlaying = true, activeSceneId = "random_inspire") }
    }

    override fun setSleepTimer(durationMinutes: Int?, fadeOutSeconds: Int?) {
        val total = durationMinutes?.times(60)
        _playbackState.update {
            it.copy(
                timerRemainingSeconds = total,
                timerTotalSeconds = total,
                fadeOutDurationSeconds = fadeOutSeconds ?: it.fadeOutDurationSeconds
            )
        }
    }

    override fun setFadeOutDuration(seconds: Int) {
        _playbackState.update { it.copy(fadeOutDurationSeconds = seconds) }
    }

    override fun playInteractiveChime(type: InteractiveChimeType, normalizedPitch: Float) {
        triggeredChimes.add(type to normalizedPitch)
    }

    override fun release() = Unit
}

/**
 * In-memory [SleepSanctuaryRepository] test double for ViewModel verification.
 */
class FakeSleepSanctuaryRepository : SleepSanctuaryRepository {
    private val logsFlow = MutableStateFlow<List<SleepLogEntry>>(emptyList())
    private val presetsFlow = MutableStateFlow<List<SoundScenePreset>>(emptyList())
    private val ritualsFlow = MutableStateFlow(ConstellationCatalog.DEFAULT_RITUALS)
    private var nextId = 1L

    var restoreSamplesCallCount = 0
    var clearLogsCallCount = 0

    override val sleepLogsFlow: Flow<List<SleepLogEntry>> = logsFlow
    override val customPresetsFlow: Flow<List<SoundScenePreset>> = presetsFlow
    override val dailyRitualsFlow: Flow<List<SleepRitualItem>> = ritualsFlow

    override val constellationsFlow: Flow<List<ConstellationBadge>> = logsFlow.map { logs ->
        ConstellationCatalog.resolveConstellations(
            totalDriftMinutes = 120,
            breathSessions = 5,
            worriesDissolved = 12,
            sheepCounted = 35,
            journalEntriesCount = logs.size
        )
    }

    override val sanctuaryStatsFlow: Flow<SanctuaryStats> = logsFlow.map { logs ->
        SanctuaryStats(
            totalDreamMinutes = 120,
            breathSessionsCompleted = 5,
            worriesDissolved = 12,
            sheepCounted = 35,
            totalLogsCount = logs.size,
            averageQuality = if (logs.isEmpty()) 0f else logs.map { it.qualityStars }.average().toFloat(),
            averageDurationHours = if (logs.isEmpty()) 0f else (logs.map { it.durationMinutes }.average() / 60.0).toFloat()
        )
    }

    override suspend fun ensureSeedData() = Unit

    override suspend fun addSleepLog(entry: SleepLogEntry): Long {
        val assignedId = if (entry.id == 0L) nextId++ else entry.id
        logsFlow.update { listOf(entry.copy(id = assignedId)) + it }
        return assignedId
    }

    override suspend fun deleteSleepLog(entryId: Long) {
        logsFlow.update { list -> list.filterNot { it.id == entryId } }
    }

    override suspend fun saveCustomPreset(preset: SoundScenePreset) {
        presetsFlow.update { list -> listOf(preset) + list.filterNot { it.id == preset.id } }
    }

    override suspend fun deleteCustomPreset(presetId: String) {
        presetsFlow.update { list -> list.filterNot { it.id == presetId } }
    }

    override suspend fun toggleRitual(ritualId: String) {
        ritualsFlow.update { list ->
            list.map { item -> if (item.id == ritualId) item.copy(isCompleted = !item.isCompleted) else item }
        }
    }

    override suspend fun clearAllDreamLogs() {
        clearLogsCallCount++
        logsFlow.value = emptyList()
    }

    override suspend fun restoreSampleData() {
        restoreSamplesCallCount++
    }
}
