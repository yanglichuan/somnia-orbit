package com.somnia.orbit.domain.model

import kotlinx.serialization.Serializable

/**
 * Classification for synthesized ambient sound channels.
 */
enum class SoundCategory(val label: String) {
    ALL("全部声场"),
    NATURE("自然天籁"),
    COSMOS("星际声场"),
    TONAL("脑波禅音")
}

/**
 * All procedurally synthesized ambient sound layers supported by the DSP audio engine.
 */
enum class SoundChannelId(
    val title: String,
    val subtitle: String,
    val category: SoundCategory,
    val accentHex: Long,
    val orbitOrder: Int
) {
    SOFT_RAIN(
        title = "春夜细雨",
        subtitle = "林间微雨与檐下清澈水滴",
        category = SoundCategory.NATURE,
        accentHex = 0xFF5CE1E6,
        orbitOrder = 0
    ),
    OCEAN_WAVES(
        title = "深海潮汐",
        subtitle = "11秒慢潮往复轻抚沙滩",
        category = SoundCategory.NATURE,
        accentHex = 0xFF38BDF8,
        orbitOrder = 1
    ),
    DISTANT_THUNDER(
        title = "远山雷鸣",
        subtitle = "低频远雷柔缓滚过天际",
        category = SoundCategory.NATURE,
        accentHex = 0xFF818CF8,
        orbitOrder = 2
    ),
    PINE_WIND(
        title = "松林夜风",
        subtitle = "穿行高海拔松针的清风",
        category = SoundCategory.NATURE,
        accentHex = 0xFF34D399,
        orbitOrder = 3
    ),
    WARM_HEARTH(
        title = "壁炉篝火",
        subtitle = "暖意木柴噼啪微响",
        category = SoundCategory.NATURE,
        accentHex = 0xFFF59E0B,
        orbitOrder = 4
    ),
    NIGHT_CRICKETS(
        title = "夏夜虫鸣",
        subtitle = "稻田月色下的轻柔虫声",
        category = SoundCategory.NATURE,
        accentHex = 0xFFA3E635,
        orbitOrder = 5
    ),
    COSMIC_PINK(
        title = "星际粉噪",
        subtitle = "丝滑粉红噪音屏蔽环境杂音",
        category = SoundCategory.COSMOS,
        accentHex = 0xFFC084FC,
        orbitOrder = 6
    ),
    SINGING_BOWL(
        title = "颂钵禅音",
        subtitle = "432Hz 泛音空灵钵声余韵",
        category = SoundCategory.TONAL,
        accentHex = 0xFFFBBF24,
        orbitOrder = 7
    ),
    BINAURAL_DELTA(
        title = "深睡脑波",
        subtitle = "3Hz Delta 双耳节拍(建议耳机)",
        category = SoundCategory.TONAL,
        accentHex = 0xFFA78BFA,
        orbitOrder = 8
    ),
    STARLIGHT_CHIME(
        title = "星空八音",
        subtitle = "生成式五声音阶摇篮曲",
        category = SoundCategory.TONAL,
        accentHex = 0xFFF472B6,
        orbitOrder = 9
    )
}

/**
 * Runtime volume, spatial stereo balance, and active status for one sound channel.
 */
data class SoundChannelState(
    val id: SoundChannelId,
    val volume: Float = 0f,
    val pan: Float = 0f,
    val isActive: Boolean = false
)

/**
 * Curated or user-saved multi-layer ambient sound preset.
 */
@Serializable
data class SoundScenePreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val badge: String,
    val accentHex: Long,
    val channelVolumes: Map<SoundChannelId, Float>,
    val channelPans: Map<SoundChannelId, Float> = emptyMap(),
    val isCustom: Boolean = false
)

/**
 * Interactive one-shot synthesized acoustic cues triggered by Zen mini-toys and breathing phases.
 */
enum class InteractiveChimeType {
    WATER_DROP,
    LANTERN_RELEASE,
    SHEEP_PLUCK,
    BREATH_INHALE,
    BREATH_EXHALE
}

/**
 * Snapshot of the live audio engine state observed across the application UI.
 */
data class AudioPlaybackSnapshot(
    val isPlaying: Boolean = false,
    val activeSceneId: String? = "cyber_rain_cafe",
    val activeSceneName: String = "赛博雨夜",
    val channels: List<SoundChannelState> = defaultChannelStates(),
    val masterVolume: Float = 0.85f,
    val timerRemainingSeconds: Int? = null,
    val timerTotalSeconds: Int? = null,
    val fadeOutDurationSeconds: Int = 60,
    val spectrumBands: List<Float> = List(16) { 0f },
    val rmsEnergy: Float = 0f
) {
    /** Returns the normalized sleep-timer progress from 0f (done) to 1f (just started). */
    val timerProgress: Float
        get() {
            val remaining = timerRemainingSeconds ?: return 0f
            val total = timerTotalSeconds ?: return 0f
            if (total <= 0) return 0f
            return (remaining.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        }

    /** Returns effective fade attenuation multiplier during the final countdown window. */
    val isInFinalDimWindow: Boolean
        get() = isPlaying && timerRemainingSeconds != null && timerRemainingSeconds <= 120
}

/**
 * Builds the default initial channel states matching the featured preset.
 */
fun defaultChannelStates(): List<SoundChannelState> {
    val initialVolumes = mapOf(
        SoundChannelId.SOFT_RAIN to 0.65f,
        SoundChannelId.DISTANT_THUNDER to 0.28f,
        SoundChannelId.WARM_HEARTH to 0.42f,
        SoundChannelId.COSMIC_PINK to 0.18f
    )
    return SoundChannelId.entries.map { channel ->
        val volume = initialVolumes[channel] ?: 0f
        SoundChannelState(
            id = channel,
            volume = volume,
            pan = 0f,
            isActive = volume > 0f
        )
    }
}

/**
 * Built-in flagship ambient scene presets.
 */
object CuratedSoundScenes {
    val ALL: List<SoundScenePreset> = listOf(
        SoundScenePreset(
            id = "cyber_rain_cafe",
            name = "赛博雨夜",
            subtitle = "细雨 · 远雷 · 壁炉 · 星际粉噪",
            badge = "人气首选",
            accentHex = 0xFF5CE1E6,
            channelVolumes = mapOf(
                SoundChannelId.SOFT_RAIN to 0.65f,
                SoundChannelId.DISTANT_THUNDER to 0.28f,
                SoundChannelId.WARM_HEARTH to 0.42f,
                SoundChannelId.COSMIC_PINK to 0.18f
            ),
            channelPans = mapOf(
                SoundChannelId.DISTANT_THUNDER to -0.25f,
                SoundChannelId.WARM_HEARTH to 0.2f
            )
        ),
        SoundScenePreset(
            id = "aurora_fjord",
            name = "极光峡湾",
            subtitle = "深海潮汐 · 松林夜风 · 星空八音",
            badge = "深度沉浸",
            accentHex = 0xFF38BDF8,
            channelVolumes = mapOf(
                SoundChannelId.OCEAN_WAVES to 0.68f,
                SoundChannelId.PINE_WIND to 0.45f,
                SoundChannelId.STARLIGHT_CHIME to 0.35f
            ),
            channelPans = mapOf(
                SoundChannelId.PINE_WIND to -0.2f,
                SoundChannelId.STARLIGHT_CHIME to 0.15f
            )
        ),
        SoundScenePreset(
            id = "deep_orbit",
            name = "深空漂流",
            subtitle = "星际粉噪 · 深睡脑波 · 颂钵禅音",
            badge = "3Hz 脑波",
            accentHex = 0xFFA78BFA,
            channelVolumes = mapOf(
                SoundChannelId.COSMIC_PINK to 0.48f,
                SoundChannelId.BINAURAL_DELTA to 0.42f,
                SoundChannelId.SINGING_BOWL to 0.38f
            )
        ),
        SoundScenePreset(
            id = "zen_temple",
            name = "古刹松风",
            subtitle = "松林夜风 · 颂钵禅音 · 春夜细雨",
            badge = "放空冥想",
            accentHex = 0xFFFBBF24,
            channelVolumes = mapOf(
                SoundChannelId.PINE_WIND to 0.55f,
                SoundChannelId.SINGING_BOWL to 0.62f,
                SoundChannelId.SOFT_RAIN to 0.36f
            )
        ),
        SoundScenePreset(
            id = "summer_firefly",
            name = "萤火夏夜",
            subtitle = "夏夜虫鸣 · 春夜细雨 · 星空八音",
            badge = "治愈乡野",
            accentHex = 0xFFA3E635,
            channelVolumes = mapOf(
                SoundChannelId.NIGHT_CRICKETS to 0.48f,
                SoundChannelId.SOFT_RAIN to 0.35f,
                SoundChannelId.STARLIGHT_CHIME to 0.44f
            ),
            channelPans = mapOf(
                SoundChannelId.NIGHT_CRICKETS to 0.3f,
                SoundChannelId.STARLIGHT_CHIME to -0.2f
            )
        ),
        SoundScenePreset(
            id = "hearth_cabin",
            name = "雪夜暖炉",
            subtitle = "壁炉篝火 · 松林夜风 · 远山雷鸣",
            badge = "温暖安全感",
            accentHex = 0xFFF59E0B,
            channelVolumes = mapOf(
                SoundChannelId.WARM_HEARTH to 0.72f,
                SoundChannelId.PINE_WIND to 0.52f,
                SoundChannelId.DISTANT_THUNDER to 0.25f
            )
        )
    )
}
