package com.somnia.orbit.domain.model

/**
 * Wake-up mood classification recorded in the dream & sleep journal.
 */
enum class SleepMood(
    val label: String,
    val colorHex: Long
) {
    DEEP_PEACE("深度安眠", 0xFF5CE1E6),
    DREAMY("奇幻梦境", 0xFFA78BFA),
    RESTED("元气饱满", 0xFF34D399),
    LIGHT("浅眠多梦", 0xFFFBBF24),
    RESTLESS("辗转未稳", 0xFFF87171)
}

/**
 * Persisted dream journal and sleep quality record.
 */
data class SleepLogEntry(
    val id: Long = 0L,
    val createdAtMillis: Long,
    val durationMinutes: Int,
    val qualityStars: Int,
    val mood: SleepMood,
    val dreamTitle: String,
    val dreamNote: String,
    val tags: List<String>,
    val sceneUsed: String
)

/**
 * Daily bedtime wind-down checklist item.
 */
data class SleepRitualItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val isCompleted: Boolean = false
)

/**
 * Collectible astronomical constellation unlocked by calm sleep habits.
 */
data class ConstellationBadge(
    val id: String,
    val name: String,
    val latinName: String,
    val lore: String,
    val requirementLabel: String,
    val starPoints: List<Pair<Float, Float>>,
    val connections: List<Pair<Int, Int>>,
    val accentHex: Long,
    val isUnlocked: Boolean,
    val progressFraction: Float
)

/**
 * Aggregated user sleep sanctuary progress summary.
 */
data class SanctuaryStats(
    val totalDreamMinutes: Int,
    val breathSessionsCompleted: Int,
    val worriesDissolved: Int,
    val sheepCounted: Int,
    val totalLogsCount: Int,
    val averageQuality: Float,
    val averageDurationHours: Float
)

/**
 * Catalog of daily rituals and collectible star-map constellations.
 */
object ConstellationCatalog {

    val DEFAULT_RITUALS: List<SleepRitualItem> = listOf(
        SleepRitualItem(
            id = "ritual_amber",
            title = "开启护眼暖光",
            subtitle = "睡前 30 分钟隔绝高频蓝光刺激"
        ),
        SleepRitualItem(
            id = "ritual_water",
            title = "浅啜半杯温水",
            subtitle = "保持夜间舒缓代谢，不增加起夜负担"
        ),
        SleepRitualItem(
            id = "ritual_breathe",
            title = "完成 1 轮 4-7-8 呼吸",
            subtitle = "让心率从白昼节奏自然下沉"
        ),
        SleepRitualItem(
            id = "ritual_worry",
            title = "放飞今日一盏烦恼星灯",
            subtitle = "清空思绪缓存，明日之事明日再叙"
        )
    )

    /**
     * Evaluates unlock state and progress for all 8 star constellations from user metrics.
     */
    fun resolveConstellations(
        totalDriftMinutes: Int,
        breathSessions: Int,
        worriesDissolved: Int,
        sheepCounted: Int,
        journalEntriesCount: Int
    ): List<ConstellationBadge> {
        return listOf(
            buildBadge(
                id = "ursa_minor",
                name = "小熊座 · 北极微光",
                latinName = "Ursa Minor",
                lore = "无论夜航多晚，北极星永远锚定安稳归途。",
                requirementLabel = "累计助眠 30 分钟",
                current = totalDriftMinutes,
                target = 30,
                accentHex = 0xFF5CE1E6,
                starPoints = listOf(0.50f to 0.16f, 0.46f to 0.34f, 0.42f to 0.50f, 0.34f to 0.64f, 0.56f to 0.66f, 0.62f to 0.82f, 0.36f to 0.82f),
                connections = listOf(0 to 1, 1 to 2, 2 to 3, 2 to 4, 4 to 5, 5 to 6, 6 to 3)
            ),
            buildBadge(
                id = "lyra",
                name = "天琴座 · 织女竖琴",
                latinName = "Lyra",
                lore = "传闻拨动织女星弦，宇宙白噪音便化作催眠诗行。",
                requirementLabel = "完成 3 轮呼吸冥想",
                current = breathSessions,
                target = 3,
                accentHex = 0xFFA78BFA,
                starPoints = listOf(0.28f to 0.22f, 0.46f to 0.36f, 0.64f to 0.42f, 0.68f to 0.68f, 0.48f to 0.78f, 0.42f to 0.52f),
                connections = listOf(0 to 1, 1 to 2, 2 to 3, 3 to 4, 4 to 5, 5 to 1)
            ),
            buildBadge(
                id = "cassiopeia",
                name = "仙后座 · 银河王冠",
                latinName = "Cassiopeia",
                lore = "五颗星连成优雅的 W 翼，守护深睡中的每一段美梦。",
                requirementLabel = "放飞 10 盏烦恼星灯",
                current = worriesDissolved,
                target = 10,
                accentHex = 0xFFF472B6,
                starPoints = listOf(0.16f to 0.34f, 0.34f to 0.66f, 0.50f to 0.40f, 0.68f to 0.68f, 0.84f to 0.30f),
                connections = listOf(0 to 1, 1 to 2, 2 to 3, 3 to 4)
            ),
            buildBadge(
                id = "orion",
                name = "猎户座 · 冬夜腰带",
                latinName = "Orion",
                lore = "参宿三星并排闪耀，替你守望整夜深沉无梦的睡眠。",
                requirementLabel = "记录 5 篇梦境日志",
                current = journalEntriesCount,
                target = 5,
                accentHex = 0xFF38BDF8,
                starPoints = listOf(0.28f to 0.18f, 0.72f to 0.22f, 0.40f to 0.48f, 0.50f to 0.50f, 0.60f to 0.52f, 0.30f to 0.82f, 0.70f to 0.78f),
                connections = listOf(0 to 2, 1 to 4, 2 to 3, 3 to 4, 2 to 5, 4 to 6, 5 to 6)
            ),
            buildBadge(
                id = "cygnus",
                name = "天鹅座 · 北十字星",
                latinName = "Cygnus",
                lore = "展开光翼飞过夏季银河，把白日余噪远远留在身后。",
                requirementLabel = "数过 30 只跃迁星羊",
                current = sheepCounted,
                target = 30,
                accentHex = 0xFF34D399,
                starPoints = listOf(0.50f to 0.14f, 0.50f to 0.42f, 0.50f to 0.84f, 0.18f to 0.46f, 0.82f to 0.40f),
                connections = listOf(0 to 1, 1 to 2, 3 to 1, 1 to 4)
            ),
            buildBadge(
                id = "pleiades",
                name = "昴星团 · 七姊妹星",
                latinName = "Pleiades",
                lore = "七颗蓝色幼星簇拥如萤火，点亮最澄澈安静的梦域。",
                requirementLabel = "累计助眠 180 分钟",
                current = totalDriftMinutes,
                target = 180,
                accentHex = 0xFF7DD3FC,
                starPoints = listOf(0.32f to 0.38f, 0.44f to 0.30f, 0.52f to 0.44f, 0.64f to 0.36f, 0.72f to 0.50f, 0.54f to 0.64f, 0.36f to 0.58f),
                connections = listOf(0 to 1, 1 to 2, 2 to 3, 3 to 4, 2 to 5, 5 to 6, 6 to 0)
            ),
            buildBadge(
                id = "gemini",
                name = "双子座 · 星海同行",
                latinName = "Gemini",
                lore = "北河二与北河三并肩相映，温柔陪伴每一个独处的深夜。",
                requirementLabel = "完成 12 轮呼吸冥想",
                current = breathSessions,
                target = 12,
                accentHex = 0xFFFBBF24,
                starPoints = listOf(0.34f to 0.18f, 0.64f to 0.22f, 0.36f to 0.44f, 0.62f to 0.48f, 0.28f to 0.78f, 0.68f to 0.80f),
                connections = listOf(0 to 1, 0 to 2, 2 to 4, 1 to 3, 3 to 5, 2 to 3)
            ),
            buildBadge(
                id = "scorpius",
                name = "天蝎座 · 心宿赤星",
                latinName = "Scorpius",
                lore = "心宿二如壁炉余烬般温暖，驱散夜半寒意。",
                requirementLabel = "放飞 30 盏烦恼星灯",
                current = worriesDissolved,
                target = 30,
                accentHex = 0xFFF59E0B,
                starPoints = listOf(0.24f to 0.24f, 0.36f to 0.34f, 0.50f to 0.44f, 0.56f to 0.62f, 0.68f to 0.76f, 0.80f to 0.68f, 0.76f to 0.54f),
                connections = listOf(0 to 1, 1 to 2, 2 to 3, 3 to 4, 4 to 5, 5 to 6)
            )
        )
    }

    private fun buildBadge(
        id: String,
        name: String,
        latinName: String,
        lore: String,
        requirementLabel: String,
        current: Int,
        target: Int,
        accentHex: Long,
        starPoints: List<Pair<Float, Float>>,
        connections: List<Pair<Int, Int>>
    ): ConstellationBadge {
        val safeTarget = target.coerceAtLeast(1)
        val progress = (current.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
        return ConstellationBadge(
            id = id,
            name = name,
            latinName = latinName,
            lore = lore,
            requirementLabel = "$requirementLabel ($current/$target)",
            starPoints = starPoints,
            connections = connections,
            accentHex = accentHex,
            isUnlocked = current >= safeTarget,
            progressFraction = progress
        )
    }
}
