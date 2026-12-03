package com.somnia.orbit.domain.model

import kotlinx.serialization.Serializable

/**
 * Classification for synthesized ambient sound channels.
 */
enum class SoundCategory(val label: String) {
    ALL("全部 24 音"),
    WEATHER("气象风雨"),
    WATER("流水汐声"),
    COZY("烟火生活"),
    TONAL("旋律脑波")
}

/**
 * All 24 procedurally synthesized ambient sound layers supported by the DSP audio engine.
 */
enum class SoundChannelId(
    val title: String,
    val subtitle: String,
    val category: SoundCategory,
    val accentHex: Long,
    val orbitOrder: Int
) {
    // --- Weather (气象风雨) ---
    SOFT_RAIN(
        title = "春夜细雨",
        subtitle = "屋檐雨帘与三声部清澈水滴",
        category = SoundCategory.WEATHER,
        accentHex = 0xFF5CE1E6,
        orbitOrder = 0
    ),
    HEAVY_DOWNPOUR(
        title = "倾盆暴雨",
        subtitle = "密实宽频夜雨冲刷瓦檐水花",
        category = SoundCategory.WEATHER,
        accentHex = 0xFF0EA5E9,
        orbitOrder = 1
    ),
    RAIN_ON_WINDOW(
        title = "雨打车窗",
        subtitle = "隔窗闷润雨幕与玻璃水珠叩击",
        category = SoundCategory.WEATHER,
        accentHex = 0xFF7DD3FC,
        orbitOrder = 2
    ),
    DISTANT_THUNDER(
        title = "远山雷鸣",
        subtitle = "低频远雷与柔和天际回响",
        category = SoundCategory.WEATHER,
        accentHex = 0xFF818CF8,
        orbitOrder = 3
    ),
    PINE_WIND(
        title = "松林夜风",
        subtitle = "穿行高海拔松针的起伏林涛",
        category = SoundCategory.WEATHER,
        accentHex = 0xFF34D399,
        orbitOrder = 4
    ),
    SNOW_BLIZZARD(
        title = "极地雪风",
        subtitle = "雪夜窗棂外凛冽而孤寂的风啸",
        category = SoundCategory.WEATHER,
        accentHex = 0xFFBAE6FD,
        orbitOrder = 5
    ),

    // --- Water (流水汐声) ---
    OCEAN_WAVES(
        title = "深海潮汐",
        subtitle = "11秒慢潮往复拍岸与沙沫退潮",
        category = SoundCategory.WATER,
        accentHex = 0xFF38BDF8,
        orbitOrder = 6
    ),
    MOUNTAIN_BROOK(
        title = "山涧溪流",
        subtitle = "石间清泉气泡翻涌与叮咚水声",
        category = SoundCategory.WATER,
        accentHex = 0xFF2DD4BF,
        orbitOrder = 7
    ),
    WATERFALL_MIST(
        title = "幽谷瀑布",
        subtitle = "厚重水幕飞泻与林间清冽水雾",
        category = SoundCategory.WATER,
        accentHex = 0xFF60A5FA,
        orbitOrder = 8
    ),
    CAVE_DRIPS(
        title = "溶洞滴水",
        subtitle = "空灵石窟回响与钟乳水滴声",
        category = SoundCategory.WATER,
        accentHex = 0xFF22D3EE,
        orbitOrder = 9
    ),

    // --- Cozy & Nightlife (烟火生活) ---
    WARM_HEARTH(
        title = "壁炉篝火",
        subtitle = "炭火暖意低吟与木柴爆裂噼啪",
        category = SoundCategory.COZY,
        accentHex = 0xFFF59E0B,
        orbitOrder = 10
    ),
    NIGHT_CRICKETS(
        title = "夏夜虫鸣",
        subtitle = "稻田月色下的双声部秋虫脉冲鸣",
        category = SoundCategory.COZY,
        accentHex = 0xFFA3E635,
        orbitOrder = 11
    ),
    POND_FROGS(
        title = "稻田蛙声",
        subtitle = "盛夏夜塘深浅交替的悠然蛙鸣",
        category = SoundCategory.COZY,
        accentHex = 0xFF4ADE80,
        orbitOrder = 12
    ),
    TRAIN_CABIN(
        title = "绿皮夜车",
        subtitle = "经典钢轨接缝哐当节律与车厢风",
        category = SoundCategory.COZY,
        accentHex = 0xFFFB923C,
        orbitOrder = 13
    ),
    SPACESHIP_HUM(
        title = "星舰引擎",
        subtitle = "曲率休眠舱稳定的深空共振嗡鸣",
        category = SoundCategory.COZY,
        accentHex = 0xFF8B5CF6,
        orbitOrder = 14
    ),
    LIBRARY_CLOCK(
        title = "老钟书房",
        subtitle = "每1秒轻柔机械摆钟滴答伴读",
        category = SoundCategory.COZY,
        accentHex = 0xFFEAB308,
        orbitOrder = 15
    ),
    CAT_PURR(
        title = "猫咪呼噜",
        subtitle = "随呼吸起伏的温暖猫猫呼噜震动",
        category = SoundCategory.COZY,
        accentHex = 0xFFFDA4AF,
        orbitOrder = 16
    ),

    // --- Tonal & Brainwave (旋律脑波) ---
    COSMIC_PINK(
        title = "星际粉噪",
        subtitle = "均衡柔顺粉红噪音隔绝外界干扰",
        category = SoundCategory.TONAL,
        accentHex = 0xFFC084FC,
        orbitOrder = 17
    ),
    DEEP_BROWN(
        title = "深海棕噪",
        subtitle = "极低频包裹感宛如沉入温暖云海",
        category = SoundCategory.TONAL,
        accentHex = 0xFFA855F7,
        orbitOrder = 18
    ),
    SINGING_BOWL(
        title = "颂钵禅音",
        subtitle = "432Hz 三重泛音余韵与空间回响",
        category = SoundCategory.TONAL,
        accentHex = 0xFFFBBF24,
        orbitOrder = 19
    ),
    BINAURAL_DELTA(
        title = "深睡脑波",
        subtitle = "3Hz Delta 双耳节拍与暖音共振",
        category = SoundCategory.TONAL,
        accentHex = 0xFFA78BFA,
        orbitOrder = 20
    ),
    STARLIGHT_CHIME(
        title = "星空八音",
        subtitle = "带立体声回响的五声音阶摇篮曲",
        category = SoundCategory.TONAL,
        accentHex = 0xFFF472B6,
        orbitOrder = 21
    ),
    ETHEREAL_PAD(
        title = "天籁和弦",
        subtitle = "缓慢呼吸演化的星际大七和弦音垫",
        category = SoundCategory.TONAL,
        accentHex = 0xFF38BDF8,
        orbitOrder = 22
    ),
    FLUTE_MEDITATION(
        title = "幽谷尺八",
        subtitle = "带有气息感的五声东方禅意长笛",
        category = SoundCategory.TONAL,
        accentHex = 0xFF10B981,
        orbitOrder = 23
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
    HARP_PLUCK,
    BOWL_STRIKE,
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
        SoundChannelId.DISTANT_THUNDER to 0.35f,
        SoundChannelId.WARM_HEARTH to 0.45f,
        SoundChannelId.ETHEREAL_PAD to 0.25f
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
 * Built-in flagship ambient scene presets showcasing all 24 DSP audio layers.
 */
object CuratedSoundScenes {
    val ALL: List<SoundScenePreset> = listOf(
        SoundScenePreset(
            id = "cyber_rain_cafe",
            name = "赛博雨夜",
            subtitle = "细雨 · 远雷 · 壁炉 · 天籁和弦",
            badge = "人气首选",
            accentHex = 0xFF5CE1E6,
            channelVolumes = mapOf(
                SoundChannelId.SOFT_RAIN to 0.65f,
                SoundChannelId.DISTANT_THUNDER to 0.35f,
                SoundChannelId.WARM_HEARTH to 0.45f,
                SoundChannelId.ETHEREAL_PAD to 0.25f
            ),
            channelPans = mapOf(
                SoundChannelId.DISTANT_THUNDER to -0.25f,
                SoundChannelId.WARM_HEARTH to 0.25f
            )
        ),
        SoundScenePreset(
            id = "night_sleeper_train",
            name = "深夜绿皮卧铺",
            subtitle = "绿皮夜车 · 雨打车窗 · 星空八音",
            badge = "特色强推",
            accentHex = 0xFFFB923C,
            channelVolumes = mapOf(
                SoundChannelId.TRAIN_CABIN to 0.72f,
                SoundChannelId.RAIN_ON_WINDOW to 0.46f,
                SoundChannelId.STARLIGHT_CHIME to 0.28f
            ),
            channelPans = mapOf(
                SoundChannelId.RAIN_ON_WINDOW to -0.3f,
                SoundChannelId.STARLIGHT_CHIME to 0.2f
            )
        ),
        SoundScenePreset(
            id = "cat_study_rain",
            name = "猫咖雨夜书房",
            subtitle = "猫咪呼噜 · 老钟书房 · 雨打车窗 · 壁炉",
            badge = "超治愈",
            accentHex = 0xFFFDA4AF,
            channelVolumes = mapOf(
                SoundChannelId.CAT_PURR to 0.68f,
                SoundChannelId.LIBRARY_CLOCK to 0.44f,
                SoundChannelId.RAIN_ON_WINDOW to 0.42f,
                SoundChannelId.WARM_HEARTH to 0.32f
            ),
            channelPans = mapOf(
                SoundChannelId.CAT_PURR to -0.15f,
                SoundChannelId.LIBRARY_CLOCK to 0.35f
            )
        ),
        SoundScenePreset(
            id = "starship_sleep_pod",
            name = "极光星舰休眠舱",
            subtitle = "星舰引擎 · 天籁和弦 · 深睡脑波",
            badge = "3Hz 脑波",
            accentHex = 0xFFA78BFA,
            channelVolumes = mapOf(
                SoundChannelId.SPACESHIP_HUM to 0.56f,
                SoundChannelId.ETHEREAL_PAD to 0.52f,
                SoundChannelId.BINAURAL_DELTA to 0.36f
            )
        ),
        SoundScenePreset(
            id = "zen_bamboo_stream",
            name = "山涧古刹禅音",
            subtitle = "山涧溪流 · 颂钵禅音 · 幽谷尺八 · 松风",
            badge = "东方禅境",
            accentHex = 0xFF10B981,
            channelVolumes = mapOf(
                SoundChannelId.MOUNTAIN_BROOK to 0.54f,
                SoundChannelId.SINGING_BOWL to 0.52f,
                SoundChannelId.FLUTE_MEDITATION to 0.44f,
                SoundChannelId.PINE_WIND to 0.30f
            ),
            channelPans = mapOf(
                SoundChannelId.MOUNTAIN_BROOK to -0.3f,
                SoundChannelId.FLUTE_MEDITATION to 0.25f
            )
        ),
        SoundScenePreset(
            id = "summer_rice_paddy",
            name = "稻田蛙鸣夏夜",
            subtitle = "夏夜虫鸣 · 稻田蛙声 · 春夜细雨 · 八音",
            badge = "乡野纳凉",
            accentHex = 0xFF4ADE80,
            channelVolumes = mapOf(
                SoundChannelId.NIGHT_CRICKETS to 0.48f,
                SoundChannelId.POND_FROGS to 0.55f,
                SoundChannelId.SOFT_RAIN to 0.28f,
                SoundChannelId.STARLIGHT_CHIME to 0.30f
            ),
            channelPans = mapOf(
                SoundChannelId.NIGHT_CRICKETS to 0.35f,
                SoundChannelId.POND_FROGS to -0.3f
            )
        ),
        SoundScenePreset(
            id = "storm_shelter",
            name = "暴风雨避风港",
            subtitle = "倾盆暴雨 · 远山雷鸣 · 壁炉 · 深海棕噪",
            badge = "屏蔽杂音",
            accentHex = 0xFF0EA5E9,
            channelVolumes = mapOf(
                SoundChannelId.HEAVY_DOWNPOUR to 0.65f,
                SoundChannelId.DISTANT_THUNDER to 0.48f,
                SoundChannelId.WARM_HEARTH to 0.55f,
                SoundChannelId.DEEP_BROWN to 0.32f
            )
        ),
        SoundScenePreset(
            id = "crystal_grotto",
            name = "深海溶洞秘境",
            subtitle = "深海潮汐 · 溶洞滴水 · 天籁和弦",
            badge = "空灵回响",
            accentHex = 0xFF22D3EE,
            channelVolumes = mapOf(
                SoundChannelId.OCEAN_WAVES to 0.58f,
                SoundChannelId.CAVE_DRIPS to 0.62f,
                SoundChannelId.ETHEREAL_PAD to 0.42f
            )
        ),
        SoundScenePreset(
            id = "arctic_cabin",
            name = "极地雪屋暖炉",
            subtitle = "极地雪风 · 壁炉篝火 · 深海棕噪",
            badge = "冬日被窝",
            accentHex = 0xFFF59E0B,
            channelVolumes = mapOf(
                SoundChannelId.SNOW_BLIZZARD to 0.54f,
                SoundChannelId.WARM_HEARTH to 0.72f,
                SoundChannelId.DEEP_BROWN to 0.34f
            )
        ),
        SoundScenePreset(
            id = "aurora_fjord",
            name = "极光瀑布峡湾",
            subtitle = "深海潮汐 · 幽谷瀑布 · 松林夜风 · 星空八音",
            badge = "自然洗礼",
            accentHex = 0xFF38BDF8,
            channelVolumes = mapOf(
                SoundChannelId.OCEAN_WAVES to 0.52f,
                SoundChannelId.WATERFALL_MIST to 0.38f,
                SoundChannelId.PINE_WIND to 0.40f,
                SoundChannelId.STARLIGHT_CHIME to 0.36f
            )
        )
    )
}
