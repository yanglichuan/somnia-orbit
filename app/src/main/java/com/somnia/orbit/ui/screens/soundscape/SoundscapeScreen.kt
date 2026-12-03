package com.somnia.orbit.ui.screens.soundscape

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Nightlight
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.somnia.orbit.domain.model.SoundCategory
import com.somnia.orbit.domain.model.SoundChannelState
import com.somnia.orbit.domain.model.SoundScenePreset
import com.somnia.orbit.ui.theme.LocalAppColors
import java.time.LocalTime

/**
 * Primary Soundscape mixer studio combining orbital audio visualizer, curated scenes,
 * and 10-channel procedural spatial synthesis controls.
 */
@Composable
fun SoundscapeScreen(
    viewModel: SoundscapeViewModel,
    onBeforePlayAudio: () -> Unit,
    onOpenTimerSheet: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalAppColors.current
    val haptics = LocalHapticFeedback.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBackground)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SoundscapeHeader(
                totalDriftMinutes = state.totalDriftMinutes,
                isNightAmberEnabled = state.isNightAmberEnabled,
                onToggleAmber = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.toggleNightAmber()
                },
                onOpenSaveDialog = viewModel::openSaveDialog,
                onOpenSettings = onOpenSettings
            )
        }

        item {
            CosmicOrbitVisualizer(
                playback = state.playback,
                onTogglePlayPause = {
                    if (!state.playback.isPlaying) {
                        onBeforePlayAudio()
                    }
                    viewModel.togglePlayPause()
                },
                onMasterVolumeChange = viewModel::updateMasterVolume,
                onOpenTimerSheet = onOpenTimerSheet
            )
        }

        item {
            SectionTitleWithAction(
                title = "星穹精选声景",
                actionLabel = "灵感随机",
                actionIcon = Icons.Outlined.Casino,
                onActionClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onBeforePlayAudio()
                    viewModel.inspireRandomMix()
                }
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.presets, key = { it.id }) { preset ->
                    ScenePresetCard(
                        preset = preset,
                        isSelected = state.playback.activeSceneId == preset.id,
                        onSelect = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onBeforePlayAudio()
                            viewModel.applyPreset(preset)
                        },
                        onDelete = if (preset.isCustom) {
                            { viewModel.deleteCustomPreset(preset.id) }
                        } else {
                            null
                        }
                    )
                }
            }
        }

        item {
            SectionTitleWithAction(
                title = "24 轨实时声场混音台",
                actionLabel = "存为专属",
                actionIcon = Icons.Outlined.BookmarkAdd,
                onActionClick = viewModel::openSaveDialog
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(SoundCategory.entries) { category ->
                    FilterChip(
                        selected = state.selectedCategory == category,
                        onClick = { viewModel.selectCategory(category) },
                        label = { Text(category.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.accentSoft,
                            selectedLabelColor = colors.accent
                        )
                    )
                }
            }
        }

        items(state.visibleChannels, key = { it.id.name }) { channelState ->
            SoundChannelMixerCard(
                channelState = channelState,
                isPanExpanded = state.expandedPanChannelId == channelState.id,
                onToggleChannel = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.toggleChannel(channelState.id)
                },
                onVolumeChange = { viewModel.updateChannelVolume(channelState.id, it) },
                onPanChange = { viewModel.updateChannelPan(channelState.id, it) },
                onTogglePanExpand = { viewModel.toggleExpandPan(channelState.id) }
            )
        }
    }

    if (state.isSaveDialogOpen) {
        SaveCustomMixDialog(
            draftName = state.savePresetDraftName,
            errorText = state.savePresetError,
            onNameChange = viewModel::updateSaveDraftName,
            onDismiss = viewModel::closeSaveDialog,
            onConfirm = viewModel::confirmSaveCustomPreset
        )
    }
}

@Composable
private fun SoundscapeHeader(
    totalDriftMinutes: Int,
    isNightAmberEnabled: Boolean,
    onToggleAmber: () -> Unit,
    onOpenSaveDialog: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = LocalAppColors.current
    val hour = LocalTime.now().hour
    val greeting = when (hour) {
        in 5..11 -> "晨间微光 · 舒缓专注"
        in 12..17 -> "午后小憩 · 静心时刻"
        in 18..21 -> "暮色将至 · 准备放松"
        else -> "晚安 · 星穹已为你亮起"
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Somnia 星穹助眠",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(onClick = onToggleAmber) {
                    Icon(
                        imageVector = if (isNightAmberEnabled) Icons.Outlined.Nightlight else Icons.Outlined.LightMode,
                        contentDescription = "护眼琥珀滤镜",
                        tint = if (isNightAmberEnabled) colors.accentWarm else colors.inkSecondary
                    )
                }
                IconButton(onClick = onOpenSaveDialog) {
                    Icon(
                        imageVector = Icons.Outlined.BookmarkAdd,
                        contentDescription = "保存当前混音",
                        tint = colors.inkSecondary
                    )
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "偏好设置",
                        tint = colors.inkSecondary
                    )
                }
            }
        }
        Text(
            text = "$greeting · 累计伴眠 $totalDriftMinutes 分钟",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.inkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SectionTitleWithAction(
    title: String,
    actionLabel: String,
    actionIcon: androidx.compose.ui.graphics.vector.ImageVector,
    onActionClick: () -> Unit
) {
    val colors = LocalAppColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = colors.inkPrimary
        )
        Surface(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .clickable(onClick = onActionClick),
            shape = RoundedCornerShape(999.dp),
            color = colors.accentSoft,
            border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = actionIcon,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.accent
                )
            }
        }
    }
}

@Composable
private fun ScenePresetCard(
    preset: SoundScenePreset,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val colors = LocalAppColors.current
    val accent = Color(preset.accentHex)
    Surface(
        modifier = Modifier
            .width(176.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onSelect),
        shape = RoundedCornerShape(20.dp),
        color = if (isSelected) colors.elevatedSurface else colors.cardSurface,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) accent else colors.cardBorder
        )
    ) {
        Box(
            modifier = Modifier.background(
                Brush.verticalGradient(
                    listOf(
                        accent.copy(alpha = if (isSelected) 0.16f else 0.06f),
                        Color.Transparent
                    )
                )
            )
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accent.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = preset.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (onDelete != null) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "删除专属混音",
                            tint = colors.inkMuted,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable(onClick = onDelete)
                        )
                    } else if (isSelected) {
                        Icon(
                            imageVector = Icons.Outlined.GraphicEq,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = preset.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = preset.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SoundChannelMixerCard(
    channelState: SoundChannelState,
    isPanExpanded: Boolean,
    onToggleChannel: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onPanChange: (Float) -> Unit,
    onTogglePanExpand: () -> Unit
) {
    val colors = LocalAppColors.current
    val accent = Color(channelState.id.accentHex)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = if (channelState.isActive) colors.elevatedSurface.copy(alpha = 0.85f) else colors.cardSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (channelState.isActive) accent.copy(alpha = 0.5f) else colors.cardBorder
        )
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (channelState.isActive) accent.copy(alpha = 0.22f) else colors.elevatedSurface
                        )
                        .clickable(onClick = onToggleChannel),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(if (channelState.isActive) accent else colors.inkMuted.copy(alpha = 0.45f))
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onToggleChannel)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = channelState.id.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (channelState.isActive) colors.inkPrimary else colors.inkSecondary
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colors.elevatedSurface
                        ) {
                            Text(
                                text = channelState.id.category.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkMuted,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        if (channelState.isActive) {
                            Text(
                                text = "${(channelState.volume * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = accent
                            )
                        }
                    }
                    Text(
                        text = channelState.id.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(onClick = onTogglePanExpand) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = "空间声像调节",
                        tint = if (isPanExpanded) accent else colors.inkMuted
                    )
                }
            }

            Slider(
                value = if (channelState.isActive) channelState.volume else 0f,
                onValueChange = onVolumeChange,
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = if (channelState.isActive) accent else colors.inkMuted,
                    activeTrackColor = accent,
                    inactiveTrackColor = colors.cardBorder
                )
            )

            AnimatedVisibility(visible = isPanExpanded) {
                Column(modifier = Modifier.padding(top = 4.dp)) {
                    val panLabel = when {
                        channelState.pan < -0.15f -> "偏左声场 (${(channelState.pan * 100).toInt()}%)"
                        channelState.pan > 0.15f -> "偏右声场 (+${(channelState.pan * 100).toInt()}%)"
                        else -> "居中环绕 (0%)"
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("3D 空间声像位置", style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                        Text(panLabel, style = MaterialTheme.typography.labelMedium, color = accent)
                    }
                    Slider(
                        value = channelState.pan,
                        onValueChange = onPanChange,
                        valueRange = -1f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = accent,
                            activeTrackColor = accent.copy(alpha = 0.7f)
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun SaveCustomMixDialog(
    draftName: String,
    errorText: String?,
    onNameChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val colors = LocalAppColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardSurface,
        title = { Text("保存为专属星轨混音", color = colors.inkPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "将当前开启的音轨比例与空间方位收藏到本地，下次一键直达。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkSecondary
                )
                OutlinedTextField(
                    value = draftName,
                    onValueChange = onNameChange,
                    label = { Text("混音名称（例如：凌晨雨巷）") },
                    singleLine = true,
                    isError = errorText != null,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorText != null) {
                    Text(
                        text = errorText,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.danger
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text("保存混音")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}
