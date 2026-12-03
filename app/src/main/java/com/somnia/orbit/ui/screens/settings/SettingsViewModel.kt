package com.somnia.orbit.ui.screens.settings

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.somnia.orbit.domain.model.ThemeMode
import com.somnia.orbit.domain.repository.PreferencesRepository
import com.somnia.orbit.domain.repository.SleepSanctuaryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val LOG_TAG = "SettingsViewModel"

/**
 * ViewModel managing display themes, sleep safety filters, haptics, and local data lifecycle.
 */
class SettingsViewModel(
    private val preferencesRepository: PreferencesRepository,
    private val sanctuaryRepository: SleepSanctuaryRepository
) : ViewModel() {

    private data class DialogState(
        val isConfirmClearDialogOpen: Boolean = false,
        val statusBannerMessage: String? = null
    )

    private val dialogState = MutableStateFlow(DialogState())

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesRepository.preferencesFlow,
        dialogState
    ) { prefs, local ->
        SettingsUiState(
            selectedThemeMode = prefs.themeMode,
            isOledBlackEnabled = prefs.isOledBlackEnabled,
            isNightAmberEnabled = prefs.isNightAmberEnabled,
            isHapticsEnabled = prefs.isHapticsEnabled,
            isBreathHapticsEnabled = prefs.isBreathHapticsEnabled,
            isAutoDimOnTimerEnabled = prefs.isAutoDimOnTimerEnabled,
            defaultFadeSeconds = prefs.defaultFadeSeconds,
            isConfirmClearDialogOpen = local.isConfirmClearDialogOpen,
            statusBannerMessage = local.statusBannerMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    fun selectThemeMode(themeMode: ThemeMode) {
        launchPreferenceUpdate("themeMode") { preferencesRepository.updateThemeMode(themeMode) }
    }

    fun setOledBlackEnabled(enabled: Boolean) {
        launchPreferenceUpdate("oledBlack") { preferencesRepository.updateOledBlackEnabled(enabled) }
    }

    fun setNightAmberEnabled(enabled: Boolean) {
        launchPreferenceUpdate("nightAmber") { preferencesRepository.updateNightAmberEnabled(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        launchPreferenceUpdate("haptics") { preferencesRepository.updateHapticsEnabled(enabled) }
    }

    fun setBreathHapticsEnabled(enabled: Boolean) {
        launchPreferenceUpdate("breathHaptics") { preferencesRepository.updateBreathHapticsEnabled(enabled) }
    }

    fun setAutoDimOnTimerEnabled(enabled: Boolean) {
        launchPreferenceUpdate("autoDim") { preferencesRepository.updateAutoDimOnTimerEnabled(enabled) }
    }

    fun setDefaultFadeSeconds(seconds: Int) {
        launchPreferenceUpdate("defaultFade") { preferencesRepository.updateDefaultFadeSeconds(seconds) }
    }

    fun openClearDataDialog() {
        dialogState.update { it.copy(isConfirmClearDialogOpen = true, statusBannerMessage = null) }
    }

    fun closeClearDataDialog() {
        dialogState.update { it.copy(isConfirmClearDialogOpen = false) }
    }

    fun clearAllDreamData() {
        viewModelScope.launch {
            try {
                sanctuaryRepository.clearAllDreamLogs()
                preferencesRepository.resetCalmProgress()
                dialogState.update {
                    it.copy(
                        isConfirmClearDialogOpen = false,
                        statusBannerMessage = "已清空本地梦境日志与睡眠进度"
                    )
                }
            } catch (exception: Exception) {
                Log.e(LOG_TAG, "Failed clearing local dream logs.", exception)
                dialogState.update {
                    it.copy(isConfirmClearDialogOpen = false, statusBannerMessage = "清理失败，请稍后重试")
                }
            }
        }
    }

    fun restoreStarterSamples() {
        viewModelScope.launch {
            try {
                sanctuaryRepository.restoreSampleData()
                dialogState.update {
                    it.copy(statusBannerMessage = "已恢复示例梦境与混音预设")
                }
            } catch (exception: Exception) {
                Log.e(LOG_TAG, "Failed restoring sample data.", exception)
                dialogState.update { it.copy(statusBannerMessage = "恢复失败，请重试") }
            }
        }
    }

    private fun launchPreferenceUpdate(name: String, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (exception: Exception) {
                Log.e(LOG_TAG, "Failed updating setting: $name", exception)
            }
        }
    }
}
