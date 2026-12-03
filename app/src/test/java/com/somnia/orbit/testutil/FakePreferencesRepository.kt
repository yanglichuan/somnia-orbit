package com.somnia.orbit.testutil

import com.somnia.orbit.domain.model.AppPreferences
import com.somnia.orbit.domain.model.ThemeMode
import com.somnia.orbit.domain.repository.PreferencesRepository
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/**
 * In-memory [PreferencesRepository] test double with configurable write-failure injection.
 */
class FakePreferencesRepository(
    initialPreferences: AppPreferences = AppPreferences()
) : PreferencesRepository {

    private val backingFlow = MutableStateFlow(initialPreferences)
    var shouldThrowOnWrite: Boolean = false

    override val preferencesFlow: Flow<AppPreferences> = backingFlow

    override suspend fun updateThemeMode(themeMode: ThemeMode) {
        guardWrite("themeMode")
        backingFlow.update { it.copy(themeMode = themeMode) }
    }

    override suspend fun updateHapticsEnabled(isEnabled: Boolean) {
        guardWrite("haptics")
        backingFlow.update { it.copy(isHapticsEnabled = isEnabled) }
    }

    override suspend fun updateOledBlackEnabled(isEnabled: Boolean) {
        guardWrite("oledBlack")
        backingFlow.update { it.copy(isOledBlackEnabled = isEnabled) }
    }

    override suspend fun updateNightAmberEnabled(isEnabled: Boolean) {
        guardWrite("nightAmber")
        backingFlow.update { it.copy(isNightAmberEnabled = isEnabled) }
    }

    override suspend fun updateBreathHapticsEnabled(isEnabled: Boolean) {
        guardWrite("breathHaptics")
        backingFlow.update { it.copy(isBreathHapticsEnabled = isEnabled) }
    }

    override suspend fun updateAutoDimOnTimerEnabled(isEnabled: Boolean) {
        guardWrite("autoDim")
        backingFlow.update { it.copy(isAutoDimOnTimerEnabled = isEnabled) }
    }

    override suspend fun updateDefaultFadeSeconds(seconds: Int) {
        guardWrite("defaultFade")
        backingFlow.update { it.copy(defaultFadeSeconds = seconds) }
    }

    override suspend fun toggleRitualCompleted(ritualId: String, todayKey: String) {
        guardWrite("toggleRitual")
        backingFlow.update { prefs ->
            val nextSet = prefs.completedRitualIds.toMutableSet()
            if (!nextSet.add(ritualId)) nextSet.remove(ritualId)
            prefs.copy(completedRitualIds = nextSet, lastRitualDateKey = todayKey)
        }
    }

    override suspend fun addDriftMinutes(deltaMinutes: Int) {
        guardWrite("addDriftMinutes")
        backingFlow.update { it.copy(totalDriftMinutes = it.totalDriftMinutes + deltaMinutes) }
    }

    override suspend fun incrementBreathSessions() {
        guardWrite("incrementBreath")
        backingFlow.update { it.copy(breathSessionsCompleted = it.breathSessionsCompleted + 1) }
    }

    override suspend fun incrementWorriesDissolved() {
        guardWrite("incrementWorries")
        backingFlow.update { it.copy(worriesDissolved = it.worriesDissolved + 1) }
    }

    override suspend fun addSheepCounted(delta: Int) {
        guardWrite("addSheep")
        backingFlow.update { it.copy(sheepCounted = it.sheepCounted + delta) }
    }

    override suspend fun markInitialDataSeeded() {
        backingFlow.update { it.copy(hasSeededInitialData = true) }
    }

    override suspend fun resetCalmProgress() {
        guardWrite("resetCalmProgress")
        backingFlow.update {
            it.copy(
                totalDriftMinutes = 0,
                breathSessionsCompleted = 0,
                worriesDissolved = 0,
                sheepCounted = 0,
                completedRitualIds = emptySet()
            )
        }
    }

    private fun guardWrite(op: String) {
        if (shouldThrowOnWrite) {
            throw IOException("Simulated write failure for $op")
        }
    }
}
