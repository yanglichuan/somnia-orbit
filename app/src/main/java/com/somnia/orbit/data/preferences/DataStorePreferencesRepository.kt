package com.somnia.orbit.data.preferences

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.somnia.orbit.domain.model.AppPreferences
import com.somnia.orbit.domain.model.ThemeMode
import com.somnia.orbit.domain.repository.PreferencesRepository
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private const val PREFERENCES_STORE_NAME = "somnia_preferences"
private const val LOG_TAG = "SomniaPreferencesRepo"

private val Context.somniaPreferencesStore: DataStore<Preferences> by preferencesDataStore(
    name = PREFERENCES_STORE_NAME
)

/**
 * Jetpack DataStore implementation of [PreferencesRepository].
 */
class DataStorePreferencesRepository(
    private val context: Context
) : PreferencesRepository {

    override val preferencesFlow: Flow<AppPreferences> = context.somniaPreferencesStore.data
        .catch { exception ->
            if (exception is IOException) {
                Log.w(LOG_TAG, "Failed reading preferences; falling back to defaults.", exception)
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { stored ->
            AppPreferences(
                themeMode = ThemeMode.fromStorageKey(stored[KEY_THEME_MODE] ?: ThemeMode.DARK.storageKey),
                isHapticsEnabled = stored[KEY_IS_HAPTICS_ENABLED] ?: true,
                isOledBlackEnabled = stored[KEY_IS_OLED_BLACK_ENABLED] ?: false,
                isNightAmberEnabled = stored[KEY_IS_NIGHT_AMBER_ENABLED] ?: false,
                isBreathHapticsEnabled = stored[KEY_IS_BREATH_HAPTICS_ENABLED] ?: true,
                isAutoDimOnTimerEnabled = stored[KEY_IS_AUTO_DIM_ENABLED] ?: true,
                defaultFadeSeconds = stored[KEY_DEFAULT_FADE_SECONDS] ?: 60,
                totalDriftMinutes = stored[KEY_TOTAL_DRIFT_MINUTES] ?: 185,
                breathSessionsCompleted = stored[KEY_BREATH_SESSIONS] ?: 4,
                worriesDissolved = stored[KEY_WORRIES_DISSOLVED] ?: 12,
                sheepCounted = stored[KEY_SHEEP_COUNTED] ?: 42,
                completedRitualIds = stored[KEY_COMPLETED_RITUAL_IDS] ?: emptySet(),
                lastRitualDateKey = stored[KEY_LAST_RITUAL_DATE] ?: "",
                hasSeededInitialData = stored[KEY_HAS_SEEDED_DATA] ?: false
            )
        }

    override suspend fun updateThemeMode(themeMode: ThemeMode) {
        editSafely("themeMode") { it[KEY_THEME_MODE] = themeMode.storageKey }
    }

    override suspend fun updateHapticsEnabled(isEnabled: Boolean) {
        editSafely("haptics") { it[KEY_IS_HAPTICS_ENABLED] = isEnabled }
    }

    override suspend fun updateOledBlackEnabled(isEnabled: Boolean) {
        editSafely("oledBlack") { it[KEY_IS_OLED_BLACK_ENABLED] = isEnabled }
    }

    override suspend fun updateNightAmberEnabled(isEnabled: Boolean) {
        editSafely("nightAmber") { it[KEY_IS_NIGHT_AMBER_ENABLED] = isEnabled }
    }

    override suspend fun updateBreathHapticsEnabled(isEnabled: Boolean) {
        editSafely("breathHaptics") { it[KEY_IS_BREATH_HAPTICS_ENABLED] = isEnabled }
    }

    override suspend fun updateAutoDimOnTimerEnabled(isEnabled: Boolean) {
        editSafely("autoDim") { it[KEY_IS_AUTO_DIM_ENABLED] = isEnabled }
    }

    override suspend fun updateDefaultFadeSeconds(seconds: Int) {
        val clamped = seconds.coerceIn(10, 300)
        editSafely("defaultFade") { it[KEY_DEFAULT_FADE_SECONDS] = clamped }
    }

    override suspend fun toggleRitualCompleted(ritualId: String, todayKey: String) {
        editSafely("toggleRitual") { prefs ->
            val currentDate = prefs[KEY_LAST_RITUAL_DATE] ?: ""
            val currentSet = if (currentDate == todayKey) {
                prefs[KEY_COMPLETED_RITUAL_IDS]?.toMutableSet() ?: mutableSetOf()
            } else {
                mutableSetOf()
            }
            if (!currentSet.add(ritualId)) {
                currentSet.remove(ritualId)
            }
            prefs[KEY_LAST_RITUAL_DATE] = todayKey
            prefs[KEY_COMPLETED_RITUAL_IDS] = currentSet
        }
    }

    override suspend fun addDriftMinutes(deltaMinutes: Int) {
        if (deltaMinutes <= 0) return
        editSafely("addDriftMinutes") { prefs ->
            val current = prefs[KEY_TOTAL_DRIFT_MINUTES] ?: 185
            prefs[KEY_TOTAL_DRIFT_MINUTES] = current + deltaMinutes
        }
    }

    override suspend fun incrementBreathSessions() {
        editSafely("incrementBreathSessions") { prefs ->
            val current = prefs[KEY_BREATH_SESSIONS] ?: 4
            prefs[KEY_BREATH_SESSIONS] = current + 1
        }
    }

    override suspend fun incrementWorriesDissolved() {
        editSafely("incrementWorriesDissolved") { prefs ->
            val current = prefs[KEY_WORRIES_DISSOLVED] ?: 12
            prefs[KEY_WORRIES_DISSOLVED] = current + 1
        }
    }

    override suspend fun addSheepCounted(delta: Int) {
        if (delta <= 0) return
        editSafely("addSheepCounted") { prefs ->
            val current = prefs[KEY_SHEEP_COUNTED] ?: 42
            prefs[KEY_SHEEP_COUNTED] = current + delta
        }
    }

    override suspend fun markInitialDataSeeded() {
        editSafely("markSeeded") { prefs ->
            prefs[KEY_HAS_SEEDED_DATA] = true
        }
    }

    override suspend fun resetCalmProgress() {
        editSafely("resetCalmProgress") { prefs ->
            prefs[KEY_TOTAL_DRIFT_MINUTES] = 0
            prefs[KEY_BREATH_SESSIONS] = 0
            prefs[KEY_WORRIES_DISSOLVED] = 0
            prefs[KEY_SHEEP_COUNTED] = 0
            prefs[KEY_COMPLETED_RITUAL_IDS] = emptySet()
        }
    }

    private suspend fun editSafely(
        operationName: String,
        block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit
    ) {
        try {
            context.somniaPreferencesStore.edit(block)
        } catch (exception: IOException) {
            Log.e(LOG_TAG, "Failed persisting preference operation: $operationName", exception)
            throw exception
        }
    }

    private companion object {
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_IS_HAPTICS_ENABLED = booleanPreferencesKey("is_haptics_enabled")
        val KEY_IS_OLED_BLACK_ENABLED = booleanPreferencesKey("is_oled_black_enabled")
        val KEY_IS_NIGHT_AMBER_ENABLED = booleanPreferencesKey("is_night_amber_enabled")
        val KEY_IS_BREATH_HAPTICS_ENABLED = booleanPreferencesKey("is_breath_haptics_enabled")
        val KEY_IS_AUTO_DIM_ENABLED = booleanPreferencesKey("is_auto_dim_enabled")
        val KEY_DEFAULT_FADE_SECONDS = intPreferencesKey("default_fade_seconds")
        val KEY_TOTAL_DRIFT_MINUTES = intPreferencesKey("total_drift_minutes")
        val KEY_BREATH_SESSIONS = intPreferencesKey("breath_sessions")
        val KEY_WORRIES_DISSOLVED = intPreferencesKey("worries_dissolved")
        val KEY_SHEEP_COUNTED = intPreferencesKey("sheep_counted")
        val KEY_COMPLETED_RITUAL_IDS = stringSetPreferencesKey("completed_ritual_ids")
        val KEY_LAST_RITUAL_DATE = stringPreferencesKey("last_ritual_date")
        val KEY_HAS_SEEDED_DATA = booleanPreferencesKey("has_seeded_data")
    }
}
