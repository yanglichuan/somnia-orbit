package com.somnia.orbit.domain.model

/**
 * Distinct phases inside a guided breathing cadence cycle.
 */
enum class BreathPhase(
    val title: String,
    val poeticHint: String
) {
    INHALE("吸气", "汇聚星尘能量，缓慢充盈胸腔"),
    HOLD_IN("屏息", "悬浮在静谧星轨，感受当下安宁"),
    EXHALE("呼气", "释放全身紧绷，随银河缓缓吐出"),
    HOLD_OUT("停顿", "归于深空零重力，等待下一阵微风")
}

/**
 * Scientifically grounded breathing technique specification.
 */
data class BreathingProtocol(
    val id: String,
    val name: String,
    val ratioLabel: String,
    val subtitle: String,
    val inhaleSec: Int,
    val holdInSec: Int,
    val exhaleSec: Int,
    val holdOutSec: Int,
    val targetCycles: Int,
    val accentHex: Long
) {
    val cycleDurationSec: Int
        get() = inhaleSec + holdInSec + exhaleSec + holdOutSec
}

/**
 * Instantaneous deterministic state evaluated from elapsed cycle time.
 */
data class BreathingMoment(
    val phase: BreathPhase,
    val phaseRemainingSec: Int,
    val phaseProgress: Float,
    val expansionFactor: Float,
    val completedCycles: Int
)

/**
 * Pure state machine mapping elapsed milliseconds into smooth breathing geometry and phase cues.
 */
object BreathingStateCalculator {

    val PROTOCOLS: List<BreathingProtocol> = listOf(
        BreathingProtocol(
            id = "4_7_8",
            name = "4-7-8 极速助眠",
            ratioLabel = "4s · 7s · 8s",
            subtitle = "激活副交感神经，迅速平复睡前心跳",
            inhaleSec = 4,
            holdInSec = 7,
            exhaleSec = 8,
            holdOutSec = 0,
            targetCycles = 6,
            accentHex = 0xFF5CE1E6
        ),
        BreathingProtocol(
            id = "box",
            name = "方盒稳心呼吸",
            ratioLabel = "4s · 4s · 4s · 4s",
            subtitle = "海军陆战队同款减压节律，扫除焦虑",
            inhaleSec = 4,
            holdInSec = 4,
            exhaleSec = 4,
            holdOutSec = 4,
            targetCycles = 8,
            accentHex = 0xFFA78BFA
        ),
        BreathingProtocol(
            id = "coherent",
            name = "谐振心流呼吸",
            ratioLabel = "5s · 6s",
            subtitle = "同步心率变异性，温柔滑入深度松弛",
            inhaleSec = 5,
            holdInSec = 0,
            exhaleSec = 6,
            holdOutSec = 0,
            targetCycles = 8,
            accentHex = 0xFF34D399
        ),
        BreathingProtocol(
            id = "sigh",
            name = "长叹释压呼吸",
            ratioLabel = "3s · 2s · 7s",
            subtitle = "延长呼气时间，卸载肩颈与思维压力",
            inhaleSec = 3,
            holdInSec = 2,
            exhaleSec = 7,
            holdOutSec = 0,
            targetCycles = 6,
            accentHex = 0xFFF59E0B
        )
    )

    /**
     * Evaluates the exact [BreathingMoment] for a given [protocol] and [elapsedMillis].
     */
    fun evaluate(protocol: BreathingProtocol, elapsedMillis: Long): BreathingMoment {
        val safeMillis = elapsedMillis.coerceAtLeast(0L)
        val cycleMillis = (protocol.cycleDurationSec * 1000L).coerceAtLeast(1000L)
        val completedCycles = (safeMillis / cycleMillis).toInt()
        val inCycleMillis = safeMillis % cycleMillis

        val inhaleMs = protocol.inhaleSec * 1000L
        val holdInMs = protocol.holdInSec * 1000L
        val exhaleMs = protocol.exhaleSec * 1000L
        val holdOutMs = protocol.holdOutSec * 1000L

        return when {
            inCycleMillis < inhaleMs -> buildMoment(
                phase = BreathPhase.INHALE,
                elapsedInPhase = inCycleMillis,
                phaseDuration = inhaleMs,
                expansion = smoothStep(inCycleMillis.toFloat() / inhaleMs.toFloat()),
                completedCycles = completedCycles
            )
            inCycleMillis < inhaleMs + holdInMs -> {
                val offset = inCycleMillis - inhaleMs
                buildMoment(
                    phase = BreathPhase.HOLD_IN,
                    elapsedInPhase = offset,
                    phaseDuration = holdInMs,
                    expansion = 1f,
                    completedCycles = completedCycles
                )
            }
            inCycleMillis < inhaleMs + holdInMs + exhaleMs -> {
                val offset = inCycleMillis - inhaleMs - holdInMs
                val rawProgress = offset.toFloat() / exhaleMs.toFloat()
                buildMoment(
                    phase = BreathPhase.EXHALE,
                    elapsedInPhase = offset,
                    phaseDuration = exhaleMs,
                    expansion = 1f - smoothStep(rawProgress),
                    completedCycles = completedCycles
                )
            }
            else -> {
                val offset = inCycleMillis - inhaleMs - holdInMs - exhaleMs
                buildMoment(
                    phase = BreathPhase.HOLD_OUT,
                    elapsedInPhase = offset,
                    phaseDuration = holdOutMs.coerceAtLeast(1L),
                    expansion = 0f,
                    completedCycles = completedCycles
                )
            }
        }
    }

    private fun buildMoment(
        phase: BreathPhase,
        elapsedInPhase: Long,
        phaseDuration: Long,
        expansion: Float,
        completedCycles: Int
    ): BreathingMoment {
        val safeDuration = phaseDuration.coerceAtLeast(1L)
        val progress = (elapsedInPhase.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
        val remainingMillis = (safeDuration - elapsedInPhase).coerceAtLeast(0L)
        val remainingSec = ((remainingMillis + 999L) / 1000L).toInt().coerceAtLeast(1)
        return BreathingMoment(
            phase = phase,
            phaseRemainingSec = remainingSec,
            phaseProgress = progress,
            expansionFactor = expansion.coerceIn(0f, 1f),
            completedCycles = completedCycles
        )
    }

    private fun smoothStep(value: Float): Float {
        val clamped = value.coerceIn(0f, 1f)
        return clamped * clamped * (3f - 2f * clamped)
    }
}
