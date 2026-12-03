package com.somnia.orbit.ui.screens.settings

import com.somnia.orbit.domain.model.ThemeMode

/**
 * Immutable UI state for appearance, sleep shield, and local storage settings.
 */
data class SettingsUiState(
    val selectedThemeMode: ThemeMode = ThemeMode.DARK,
    val isOledBlackEnabled: Boolean = false,
    val isNightAmberEnabled: Boolean = false,
    val isHapticsEnabled: Boolean = true,
    val isBreathHapticsEnabled: Boolean = true,
    val isAutoDimOnTimerEnabled: Boolean = true,
    val defaultFadeSeconds: Int = 60,
    val isConfirmClearDialogOpen: Boolean = false,
    val statusBannerMessage: String? = null
)
