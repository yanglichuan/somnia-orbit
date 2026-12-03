package com.somnia.orbit.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Sealed navigation destinations registered in [AppNavHost].
 */
sealed class AppRoute(val route: String) {
    data object Soundscape : AppRoute("soundscape")
    data object Breathe : AppRoute("breathe")
    data object DriftLab : AppRoute("drift_lab")
    data object Sanctuary : AppRoute("sanctuary")
    data object Settings : AppRoute("settings")
}

/**
 * Top-level tabs shown in the cosmic bottom navigation bar.
 */
enum class TopLevelDestination(
    val route: AppRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    SOUNDSCAPE(
        route = AppRoute.Soundscape,
        label = "星穹混音",
        selectedIcon = Icons.Filled.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome
    ),
    BREATHE(
        route = AppRoute.Breathe,
        label = "呼吸冥想",
        selectedIcon = Icons.Filled.Air,
        unselectedIcon = Icons.Outlined.Air
    ),
    DRIFT_LAB(
        route = AppRoute.DriftLab,
        label = "梦境工坊",
        selectedIcon = Icons.Filled.NightsStay,
        unselectedIcon = Icons.Outlined.NightsStay
    ),
    SANCTUARY(
        route = AppRoute.Sanctuary,
        label = "睡眠档案",
        selectedIcon = Icons.Filled.Bedtime,
        unselectedIcon = Icons.Outlined.Bedtime
    )
}
