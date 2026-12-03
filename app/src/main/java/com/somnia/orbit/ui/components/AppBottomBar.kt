package com.somnia.orbit.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.somnia.orbit.ui.navigation.TopLevelDestination
import com.somnia.orbit.ui.theme.LocalAppColors

/**
 * Material 3 cosmic bottom navigation bar synchronized with [TopLevelDestination].
 */
@Composable
fun AppBottomBar(
    currentRoute: String?,
    onNavigate: (TopLevelDestination) -> Unit
) {
    val colors = LocalAppColors.current
    Column {
        HorizontalDivider(thickness = 1.dp, color = colors.cardBorder.copy(alpha = 0.7f))
        NavigationBar(
            containerColor = colors.cardSurface,
            tonalElevation = 0.dp
        ) {
            TopLevelDestination.entries.forEach { destination ->
                val isSelected = currentRoute == destination.route.route
                NavigationBarItem(
                    selected = isSelected,
                    onClick = { onNavigate(destination) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = colors.accent,
                        selectedTextColor = colors.accent,
                        indicatorColor = colors.accentSoft,
                        unselectedIconColor = colors.inkMuted,
                        unselectedTextColor = colors.inkMuted
                    ),
                    icon = {
                        Icon(
                            imageVector = if (isSelected) {
                                destination.selectedIcon
                            } else {
                                destination.unselectedIcon
                            },
                            contentDescription = destination.label
                        )
                    },
                    label = {
                        Text(
                            text = destination.label,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }
    }
}
