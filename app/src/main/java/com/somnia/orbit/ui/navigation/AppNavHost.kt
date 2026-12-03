package com.somnia.orbit.ui.navigation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.somnia.orbit.core.common.appViewModelFactory
import com.somnia.orbit.core.di.AppContainer
import com.somnia.orbit.domain.model.AppPreferences
import com.somnia.orbit.ui.components.AppBottomBar
import com.somnia.orbit.ui.components.NightAmberAndDimOverlay
import com.somnia.orbit.ui.components.SleepMiniPlayerBar
import com.somnia.orbit.ui.components.SleepTimerSheet
import com.somnia.orbit.ui.screens.breathe.BreatheScreen
import com.somnia.orbit.ui.screens.breathe.BreatheViewModel
import com.somnia.orbit.ui.screens.driftlab.DriftLabScreen
import com.somnia.orbit.ui.screens.driftlab.DriftLabViewModel
import com.somnia.orbit.ui.screens.sanctuary.SanctuaryScreen
import com.somnia.orbit.ui.screens.sanctuary.SanctuaryViewModel
import com.somnia.orbit.ui.screens.settings.SettingsScreen
import com.somnia.orbit.ui.screens.settings.SettingsViewModel
import com.somnia.orbit.ui.screens.soundscape.SoundscapeScreen
import com.somnia.orbit.ui.screens.soundscape.SoundscapeViewModel
import com.somnia.orbit.ui.theme.LocalAppColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Root navigation host wiring cosmic bottom tabs, persistent mini-player bar,
 * sleep timer bottom sheet, and bedtime amber light shield overlay.
 */
@Composable
fun AppNavHost(
    appContainer: AppContainer,
    appScope: CoroutineScope,
    navController: NavHostController = rememberNavController()
) {
    val context = LocalContext.current
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val isTopLevelRoute = TopLevelDestination.entries.any { destination ->
        destination.route.route == currentRoute
    }

    val playback by appContainer.soundController.playbackState.collectAsStateWithLifecycle()
    val preferences by appContainer.preferencesRepository.preferencesFlow
        .collectAsStateWithLifecycle(initialValue = AppPreferences())

    var isTimerSheetOpen by remember { mutableStateOf(false) }
    var hasAskedNotificationPermission by remember { mutableStateOf(false) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Playback continues seamlessly regardless of notification opt-in.
    }

    fun requestNotificationIfNeeded() {
        if (hasAskedNotificationPermission || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            hasAskedNotificationPermission = true
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = LocalAppColors.current.canvasBackground,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (isTopLevelRoute) {
                    Column {
                        val showMiniPlayer = (playback.isPlaying || playback.timerRemainingSeconds != null) &&
                            currentRoute != AppRoute.Soundscape.route
                        SleepMiniPlayerBar(
                            playback = playback,
                            visible = showMiniPlayer,
                            onTogglePlayPause = {
                                requestNotificationIfNeeded()
                                appContainer.soundController.togglePlayPause()
                            },
                            onOpenTimerSheet = { isTimerSheetOpen = true },
                            onClickBar = { navigateToTopLevel(navController, AppRoute.Soundscape.route) }
                        )
                        AppBottomBar(
                            currentRoute = currentRoute,
                            onNavigate = { destination ->
                                navigateToTopLevel(navController, destination.route.route)
                            }
                        )
                    }
                }
            }
        ) { innerPadding ->
            AppNavGraph(
                appContainer = appContainer,
                navController = navController,
                onOpenTimerSheet = { isTimerSheetOpen = true },
                onBeforePlayAudio = ::requestNotificationIfNeeded,
                modifier = Modifier.padding(innerPadding)
            )
        }

        NightAmberAndDimOverlay(
            isNightAmberEnabled = preferences.isNightAmberEnabled,
            isAutoDimEnabled = preferences.isAutoDimOnTimerEnabled,
            playback = playback
        )
    }

    if (isTimerSheetOpen) {
        SleepTimerSheet(
            playback = playback,
            isNightAmberEnabled = preferences.isNightAmberEnabled,
            isAutoDimEnabled = preferences.isAutoDimOnTimerEnabled,
            onSelectDurationMinutes = { mins ->
                if (!playback.isPlaying && mins != null) {
                    requestNotificationIfNeeded()
                    appContainer.soundController.play()
                }
                appContainer.soundController.setSleepTimer(mins)
            },
            onSelectFadeSeconds = { secs ->
                appContainer.soundController.setFadeOutDuration(secs)
                appScope.launch {
                    appContainer.preferencesRepository.updateDefaultFadeSeconds(secs)
                }
            },
            onToggleNightAmber = { enabled ->
                appScope.launch {
                    appContainer.preferencesRepository.updateNightAmberEnabled(enabled)
                }
            },
            onToggleAutoDim = { enabled ->
                appScope.launch {
                    appContainer.preferencesRepository.updateAutoDimOnTimerEnabled(enabled)
                }
            },
            onDismiss = { isTimerSheetOpen = false }
        )
    }
}

@Composable
private fun AppNavGraph(
    appContainer: AppContainer,
    navController: NavHostController,
    onOpenTimerSheet: () -> Unit,
    onBeforePlayAudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = AppRoute.Soundscape.route,
        modifier = modifier
    ) {
        composable(AppRoute.Soundscape.route) {
            val viewModel: SoundscapeViewModel = viewModel(
                factory = appViewModelFactory {
                    SoundscapeViewModel(
                        soundController = appContainer.soundController,
                        sanctuaryRepository = appContainer.sanctuaryRepository,
                        preferencesRepository = appContainer.preferencesRepository
                    )
                }
            )
            SoundscapeScreen(
                viewModel = viewModel,
                onBeforePlayAudio = onBeforePlayAudio,
                onOpenTimerSheet = onOpenTimerSheet,
                onOpenSettings = { navController.navigate(AppRoute.Settings.route) }
            )
        }

        composable(AppRoute.Breathe.route) {
            val viewModel: BreatheViewModel = viewModel(
                factory = appViewModelFactory {
                    BreatheViewModel(
                        soundController = appContainer.soundController,
                        preferencesRepository = appContainer.preferencesRepository
                    )
                }
            )
            BreatheScreen(viewModel = viewModel)
        }

        composable(AppRoute.DriftLab.route) {
            val viewModel: DriftLabViewModel = viewModel(
                factory = appViewModelFactory {
                    DriftLabViewModel(
                        soundController = appContainer.soundController,
                        preferencesRepository = appContainer.preferencesRepository
                    )
                }
            )
            DriftLabScreen(viewModel = viewModel)
        }

        composable(AppRoute.Sanctuary.route) {
            val viewModel: SanctuaryViewModel = viewModel(
                factory = appViewModelFactory {
                    SanctuaryViewModel(
                        sanctuaryRepository = appContainer.sanctuaryRepository,
                        soundController = appContainer.soundController
                    )
                }
            )
            SanctuaryScreen(
                viewModel = viewModel,
                onOpenSettings = { navController.navigate(AppRoute.Settings.route) }
            )
        }

        composable(AppRoute.Settings.route) {
            val viewModel: SettingsViewModel = viewModel(
                factory = appViewModelFactory {
                    SettingsViewModel(
                        preferencesRepository = appContainer.preferencesRepository,
                        sanctuaryRepository = appContainer.sanctuaryRepository
                    )
                }
            )
            SettingsScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}

private fun navigateToTopLevel(
    navController: NavHostController,
    targetRoute: String
) {
    navController.navigate(targetRoute) {
        popUpTo(navController.graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}
