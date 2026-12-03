package com.somnia.orbit.domain.model

/**
 * Immutable user preferences controlling appearance, sleep safety shields, and lifetime calm stats.
 */
data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val isHapticsEnabled: Boolean = true,
    val isOledBlackEnabled: Boolean = false,
    val isNightAmberEnabled: Boolean = false,
    val isBreathHapticsEnabled: Boolean = true,
    val isAutoDimOnTimerEnabled: Boolean = true,
    val defaultFadeSeconds: Int = 60,
    val totalDriftMinutes: Int = 185,
    val breathSessionsCompleted: Int = 4,
    val worriesDissolved: Int = 12,
    val sheepCounted: Int = 42,
    val completedRitualIds: Set<String> = emptySet(),
    val lastRitualDateKey: String = "",
    val hasSeededInitialData: Boolean = false
)
