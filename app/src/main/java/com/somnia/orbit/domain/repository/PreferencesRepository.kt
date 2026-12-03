package com.somnia.orbit.domain.repository

import com.somnia.orbit.domain.model.AppPreferences
import com.somnia.orbit.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

/**
 * Contract for observing and persisting user preferences, display shields, and calm progression stats.
 */
interface PreferencesRepository {
    val preferencesFlow: Flow<AppPreferences>

    /** Persists the selected [themeMode]. */
    suspend fun updateThemeMode(themeMode: ThemeMode)

    /** Persists whether global tactile haptic feedback is active. */
    suspend fun updateHapticsEnabled(isEnabled: Boolean)

    /** Persists whether OLED pure-black canvas mode is active in dark theme. */
    suspend fun updateOledBlackEnabled(isEnabled: Boolean)

    /** Persists whether the warm amber blue-light shield overlay is active. */
    suspend fun updateNightAmberEnabled(isEnabled: Boolean)

    /** Persists whether rhythmic breathing haptics are active. */
    suspend fun updateBreathHapticsEnabled(isEnabled: Boolean)

    /** Persists whether screen dimming occurs during the final countdown window. */
    suspend fun updateAutoDimOnTimerEnabled(isEnabled: Boolean)

    /** Persists the preferred audio fade-out duration in seconds. */
    suspend fun updateDefaultFadeSeconds(seconds: Int)

    /** Toggles completion status of a daily wind-down [ritualId] for [todayKey]. */
    suspend fun toggleRitualCompleted(ritualId: String, todayKey: String)

    /** Increments lifetime ambient drift minutes by [deltaMinutes]. */
    suspend fun addDriftMinutes(deltaMinutes: Int)

    /** Increments completed breathing session count by 1. */
    suspend fun incrementBreathSessions()

    /** Increments dissolved worry lantern count by 1. */
    suspend fun incrementWorriesDissolved()

    /** Increments counted star sheep by [delta]. */
    suspend fun addSheepCounted(delta: Int = 1)

    /** Marks initial sample seed data as inserted so it is never duplicated. */
    suspend fun markInitialDataSeeded()

    /** Resets calm progression counters while preserving core display preferences. */
    suspend fun resetCalmProgress()
}
