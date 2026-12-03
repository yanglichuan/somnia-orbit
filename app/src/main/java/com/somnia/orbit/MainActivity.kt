package com.somnia.orbit

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.somnia.orbit.domain.model.AppPreferences
import com.somnia.orbit.ui.navigation.AppNavHost
import com.somnia.orbit.ui.theme.AppTheme
import com.somnia.orbit.ui.theme.rememberIsDarkTheme

/**
 * Single-activity Compose host providing edge-to-edge system bars, theme synchronization,
 * OLED black palette switching, and global haptic feedback configuration.
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val appContainer = (application as MainApplication).container
        setContent {
            val preferences by appContainer.preferencesRepository.preferencesFlow
                .collectAsStateWithLifecycle(initialValue = AppPreferences())
            val isDarkTheme = rememberIsDarkTheme(preferences.themeMode)
            val appScope = rememberCoroutineScope()

            LaunchedEffect(isDarkTheme) {
                val barStyle = if (isDarkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }

            val systemHaptics = LocalHapticFeedback.current
            val effectiveHaptics = if (preferences.isHapticsEnabled) {
                systemHaptics
            } else {
                NoOpHapticFeedback
            }

            CompositionLocalProvider(LocalHapticFeedback provides effectiveHaptics) {
                AppTheme(
                    themeMode = preferences.themeMode,
                    isOledBlackEnabled = preferences.isOledBlackEnabled
                ) {
                    AppNavHost(
                        appContainer = appContainer,
                        appScope = appScope
                    )
                }
            }
        }
    }
}

private object NoOpHapticFeedback : HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) = Unit
}
