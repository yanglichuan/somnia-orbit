package com.somnia.orbit.ui.screens.driftlab

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.somnia.orbit.ui.theme.LocalAppColors

/**
 * Interactive Drift Lab hosting three tactile bedtime decompression toys.
 */
@Composable
fun DriftLabScreen(viewModel: DriftLabViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalAppColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBackground)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "梦境解压工坊",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.inkPrimary
            )
            Text(
                text = state.activeTab.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary
            )
        }

        // Segmented interactive toy selector
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = colors.cardSurface,
            border = BorderStroke(1.dp, colors.cardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                DriftToyTab.entries.forEach { tab ->
                    val isSelected = state.activeTab == tab
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { viewModel.selectToyTab(tab) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) colors.accentSoft else colors.cardSurface
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = tab.title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) colors.accent else colors.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        when (state.activeTab) {
            DriftToyTab.WORRY_LANTERN -> WorryLanternToy(
                worryDraft = state.worryDraft,
                worriesDissolvedTotal = state.worriesDissolvedTotal,
                lastReleasedText = state.lastReleasedWorryText,
                onDraftChange = viewModel::updateWorryDraft,
                onReleaseLantern = viewModel::releaseWorryLantern
            )
            DriftToyTab.RIPPLE_POND -> RipplePondToy(
                selectedInstrument = state.pondInstrument,
                isAutoRainEnabled = state.isPondAutoRainEnabled,
                onSelectInstrument = viewModel::selectPondInstrument,
                onToggleAutoRain = viewModel::togglePondAutoRain,
                onTriggerWaterNote = viewModel::triggerWaterDropChime
            )
            DriftToyTab.STAR_SHEEP -> StarSheepToy(
                totalSheepCounted = state.sheepCountedTotal,
                sessionSheepCount = state.sessionSheepCount,
                isAutoCruise = state.isSheepAutoCruise,
                isAutoDimEnabled = state.isSheepAutoDimEnabled,
                onToggleAutoCruise = viewModel::toggleSheepAutoCruise,
                onToggleAutoDim = viewModel::toggleSheepAutoDim,
                onJumpSheep = viewModel::recordSheepJump
            )
        }
    }
}
