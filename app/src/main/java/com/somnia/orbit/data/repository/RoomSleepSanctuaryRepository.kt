package com.somnia.orbit.data.repository

import android.util.Log
import com.somnia.orbit.core.common.DispatcherProvider
import com.somnia.orbit.data.local.CustomPresetDao
import com.somnia.orbit.data.local.CustomPresetEntity
import com.somnia.orbit.data.local.SleepLogDao
import com.somnia.orbit.data.local.SleepLogEntity
import com.somnia.orbit.domain.model.ConstellationBadge
import com.somnia.orbit.domain.model.ConstellationCatalog
import com.somnia.orbit.domain.model.SanctuaryStats
import com.somnia.orbit.domain.model.SleepLogEntry
import com.somnia.orbit.domain.model.SleepMood
import com.somnia.orbit.domain.model.SleepRitualItem
import com.somnia.orbit.domain.model.SoundChannelId
import com.somnia.orbit.domain.model.SoundScenePreset
import com.somnia.orbit.domain.repository.PreferencesRepository
import com.somnia.orbit.domain.repository.SleepSanctuaryRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private const val LOG_TAG = "SanctuaryRepository"
private const val MILLIS_PER_DAY = 86_400_000L

/**
 * Room + DataStore backed implementation of [SleepSanctuaryRepository].
 */
class RoomSleepSanctuaryRepository(
    private val sleepLogDao: SleepLogDao,
    private val customPresetDao: CustomPresetDao,
    private val preferencesRepository: PreferencesRepository,
    private val dispatchers: DispatcherProvider
) : SleepSanctuaryRepository {

    private val json = Json { ignoreUnknownKeys = true }
    private val seedMutex = Mutex()

    override val sleepLogsFlow: Flow<List<SleepLogEntry>> = sleepLogDao.observeAll()
        .map { entities -> entities.map(::toDomainLog) }

    override val customPresetsFlow: Flow<List<SoundScenePreset>> = customPresetDao.observeAll()
        .map { entities -> entities.map(::toDomainPreset) }

    override val dailyRitualsFlow: Flow<List<SleepRitualItem>> = preferencesRepository.preferencesFlow
        .map { prefs ->
            val todayKey = LocalDate.now().toString()
            val completedToday = if (prefs.lastRitualDateKey == todayKey) {
                prefs.completedRitualIds
            } else {
                emptySet()
            }
            ConstellationCatalog.DEFAULT_RITUALS.map { item ->
                item.copy(isCompleted = completedToday.contains(item.id))
            }
        }

    override val constellationsFlow: Flow<List<ConstellationBadge>> = combine(
        preferencesRepository.preferencesFlow,
        sleepLogsFlow
    ) { prefs, logs ->
        ConstellationCatalog.resolveConstellations(
            totalDriftMinutes = prefs.totalDriftMinutes,
            breathSessions = prefs.breathSessionsCompleted,
            worriesDissolved = prefs.worriesDissolved,
            sheepCounted = prefs.sheepCounted,
            journalEntriesCount = logs.size
        )
    }

    override val sanctuaryStatsFlow: Flow<SanctuaryStats> = combine(
        preferencesRepository.preferencesFlow,
        sleepLogsFlow
    ) { prefs, logs ->
        val avgQuality = if (logs.isEmpty()) 0f else logs.map { it.qualityStars }.average().toFloat()
        val avgHours = if (logs.isEmpty()) 0f else (logs.map { it.durationMinutes }.average() / 60.0).toFloat()
        SanctuaryStats(
            totalDreamMinutes = prefs.totalDriftMinutes,
            breathSessionsCompleted = prefs.breathSessionsCompleted,
            worriesDissolved = prefs.worriesDissolved,
            sheepCounted = prefs.sheepCounted,
            totalLogsCount = logs.size,
            averageQuality = avgQuality,
            averageDurationHours = avgHours
        )
    }

    override suspend fun ensureSeedData() {
        withContext(dispatchers.io) {
            seedMutex.withLock {
                val prefs = preferencesRepository.preferencesFlow.first()
                if (prefs.hasSeededInitialData) return@withLock
                if (sleepLogDao.count() == 0) {
                    insertStarterEntries()
                }
                preferencesRepository.markInitialDataSeeded()
            }
        }
    }

    override suspend fun addSleepLog(entry: SleepLogEntry): Long {
        return withContext(dispatchers.io) {
            val sanitizedTitle = entry.dreamTitle.trim().ifEmpty { "静谧夜梦" }
            val sanitizedNote = entry.dreamNote.trim()
            val entity = SleepLogEntity(
                id = entry.id,
                createdAtMillis = entry.createdAtMillis,
                durationMinutes = entry.durationMinutes.coerceIn(30, 900),
                qualityStars = entry.qualityStars.coerceIn(1, 5),
                moodKey = entry.mood.name,
                dreamTitle = sanitizedTitle,
                dreamNote = sanitizedNote,
                tagsJson = json.encodeToString(entry.tags.take(5)),
                sceneUsed = entry.sceneUsed.ifBlank { "星穹混音" }
            )
            sleepLogDao.insert(entity)
        }
    }

    override suspend fun deleteSleepLog(entryId: Long) {
        withContext(dispatchers.io) {
            sleepLogDao.deleteById(entryId)
        }
    }

    override suspend fun saveCustomPreset(preset: SoundScenePreset) {
        withContext(dispatchers.io) {
            val volumesByName = preset.channelVolumes.mapKeys { it.key.name }
            val pansByName = preset.channelPans.mapKeys { it.key.name }
            customPresetDao.upsert(
                CustomPresetEntity(
                    id = preset.id,
                    name = preset.name.trim().take(20),
                    subtitle = preset.subtitle.trim().take(48),
                    accentHex = preset.accentHex,
                    volumesJson = json.encodeToString(volumesByName),
                    pansJson = json.encodeToString(pansByName),
                    createdAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    override suspend fun deleteCustomPreset(presetId: String) {
        withContext(dispatchers.io) {
            customPresetDao.deleteById(presetId)
        }
    }

    override suspend fun toggleRitual(ritualId: String) {
        val todayKey = LocalDate.now().toString()
        preferencesRepository.toggleRitualCompleted(ritualId, todayKey)
    }

    override suspend fun clearAllDreamLogs() {
        withContext(dispatchers.io) {
            sleepLogDao.deleteAll()
        }
    }

    override suspend fun restoreSampleData() {
        withContext(dispatchers.io) {
            seedMutex.withLock {
                sleepLogDao.deleteAll()
                insertStarterEntries()
            }
        }
    }

    private suspend fun insertStarterEntries() {
        val now = System.currentTimeMillis()
        val sampleLogs = listOf(
            SleepLogEntry(
                createdAtMillis = now - 6 * MILLIS_PER_DAY,
                durationMinutes = 415,
                qualityStars = 4,
                mood = SleepMood.RESTED,
                dreamTitle = "雨后松林漫步",
                dreamNote = "伴着松林夜风很快入眠，醒来时窗外刚好放晴，精神很饱满。",
                tags = listOf("松风", "一觉天亮"),
                sceneUsed = "古刹松风"
            ),
            SleepLogEntry(
                createdAtMillis = now - 5 * MILLIS_PER_DAY,
                durationMinutes = 370,
                qualityStars = 3,
                mood = SleepMood.LIGHT,
                dreamTitle = "悬浮星港列车",
                dreamNote = "睡前做了两组 4-7-8 呼吸，虽然做了个奇幻长梦但没有惊醒。",
                tags = listOf("4-7-8呼吸", "科幻梦"),
                sceneUsed = "深空漂流"
            ),
            SleepLogEntry(
                createdAtMillis = now - 4 * MILLIS_PER_DAY,
                durationMinutes = 460,
                qualityStars = 5,
                mood = SleepMood.DEEP_PEACE,
                dreamTitle = "壁炉暖夜零梦境",
                dreamNote = "赛博雨夜混音设了 45 分钟渐弱定时，还没听到倒计时结束就睡着了。",
                tags = listOf("无梦深睡", "渐弱定时"),
                sceneUsed = "赛博雨夜"
            ),
            SleepLogEntry(
                createdAtMillis = now - 3 * MILLIS_PER_DAY,
                durationMinutes = 435,
                qualityStars = 4,
                mood = SleepMood.DREAMY,
                dreamTitle = "荧光海浪与极光",
                dreamNote = "潮汐声波频率和呼吸同步后非常解压，梦见在冰岛海湾看绿色极光。",
                tags = listOf("海洋潮汐", "极光"),
                sceneUsed = "极光峡湾"
            ),
            SleepLogEntry(
                createdAtMillis = now - 2 * MILLIS_PER_DAY,
                durationMinutes = 480,
                qualityStars = 5,
                mood = SleepMood.DEEP_PEACE,
                dreamTitle = "稻田萤火与童年夏夜",
                dreamNote = "放飞了两盏烦恼星灯后大脑彻底安静下来，整整睡足八小时。",
                tags = listOf("放飞烦恼", "深度恢复"),
                sceneUsed = "萤火夏夜"
            ),
            SleepLogEntry(
                createdAtMillis = now - 1 * MILLIS_PER_DAY,
                durationMinutes = 450,
                qualityStars = 5,
                mood = SleepMood.RESTED,
                dreamTitle = "静谧木屋炭火香",
                dreamNote = "开启了护眼琥珀模式读了会儿书，配壁炉篝火声秒睡。",
                tags = listOf("护眼琥珀", "秒睡"),
                sceneUsed = "雪夜暖炉"
            )
        )
        sleepLogDao.insertAll(sampleLogs.map { entry ->
            SleepLogEntity(
                createdAtMillis = entry.createdAtMillis,
                durationMinutes = entry.durationMinutes,
                qualityStars = entry.qualityStars,
                moodKey = entry.mood.name,
                dreamTitle = entry.dreamTitle,
                dreamNote = entry.dreamNote,
                tagsJson = json.encodeToString(entry.tags),
                sceneUsed = entry.sceneUsed
            )
        })

        customPresetDao.upsert(
            CustomPresetEntity(
                id = "custom_study_rain",
                name = "深夜雨后书房",
                subtitle = "细雨 · 壁炉 · 星际粉噪",
                accentHex = 0xFF7DD3FC,
                volumesJson = json.encodeToString(
                    mapOf(
                        SoundChannelId.SOFT_RAIN.name to 0.58f,
                        SoundChannelId.WARM_HEARTH.name to 0.44f,
                        SoundChannelId.COSMIC_PINK.name to 0.24f
                    )
                ),
                pansJson = json.encodeToString(mapOf(SoundChannelId.WARM_HEARTH.name to 0.2f)),
                createdAtMillis = now
            )
        )
    }

    private fun toDomainLog(entity: SleepLogEntity): SleepLogEntry {
        val mood = SleepMood.entries.firstOrNull { it.name == entity.moodKey } ?: SleepMood.DEEP_PEACE
        val tags = decodeStringList(entity.tagsJson)
        return SleepLogEntry(
            id = entity.id,
            createdAtMillis = entity.createdAtMillis,
            durationMinutes = entity.durationMinutes,
            qualityStars = entity.qualityStars,
            mood = mood,
            dreamTitle = entity.dreamTitle,
            dreamNote = entity.dreamNote,
            tags = tags,
            sceneUsed = entity.sceneUsed
        )
    }

    private fun toDomainPreset(entity: CustomPresetEntity): SoundScenePreset {
        val rawVolumes = decodeFloatMap(entity.volumesJson)
        val rawPans = decodeFloatMap(entity.pansJson)
        val channelVolumes = rawVolumes.mapNotNull { (key, value) ->
            val channel = SoundChannelId.entries.firstOrNull { it.name == key } ?: return@mapNotNull null
            channel to value.coerceIn(0f, 1f)
        }.toMap()
        val channelPans = rawPans.mapNotNull { (key, value) ->
            val channel = SoundChannelId.entries.firstOrNull { it.name == key } ?: return@mapNotNull null
            channel to value.coerceIn(-1f, 1f)
        }.toMap()
        return SoundScenePreset(
            id = entity.id,
            name = entity.name,
            subtitle = entity.subtitle,
            badge = "专属混音",
            accentHex = entity.accentHex,
            channelVolumes = channelVolumes,
            channelPans = channelPans,
            isCustom = true
        )
    }

    private fun decodeStringList(rawJson: String): List<String> {
        return try {
            json.decodeFromString<List<String>>(rawJson)
        } catch (exception: SerializationException) {
            Log.w(LOG_TAG, "Corrupted tags json encountered; ignoring.", exception)
            emptyList()
        }
    }

    private fun decodeFloatMap(rawJson: String): Map<String, Float> {
        return try {
            json.decodeFromString<Map<String, Float>>(rawJson)
        } catch (exception: SerializationException) {
            Log.w(LOG_TAG, "Corrupted preset json encountered; ignoring.", exception)
            emptyMap()
        }
    }
}
