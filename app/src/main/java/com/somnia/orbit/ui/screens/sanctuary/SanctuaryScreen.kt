package com.somnia.orbit.ui.screens.sanctuary

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.somnia.orbit.domain.model.ConstellationBadge
import com.somnia.orbit.domain.model.SleepLogEntry
import com.somnia.orbit.domain.model.SleepMood
import com.somnia.orbit.domain.model.SleepRitualItem
import com.somnia.orbit.ui.theme.LocalAppColors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("MM月dd日", Locale.CHINA)

/**
 * Sleep Sanctuary dashboard displaying calm telemetry, 7-day sleep quality trend,
 * collectible star constellations, bedtime rituals, and Room-backed dream journal.
 */
@Composable
fun SanctuaryScreen(
    viewModel: SanctuaryViewModel,
    onOpenSettings: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalAppColors.current

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.canvasBackground)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "睡眠星图档案",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.inkPrimary
                    )
                    Text(
                        text = "点亮守夜星座，记录每一晚的安眠与梦境",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.inkSecondary
                    )
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "应用设置",
                        tint = colors.inkSecondary
                    )
                }
            }
        }

        // 2x2 Calm Telemetry Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TelemetryStatCard(
                        label = "累计伴眠",
                        value = "${state.stats.totalDreamMinutes} 分钟",
                        accent = colors.accent,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryStatCard(
                        label = "呼吸冥想",
                        value = "${state.stats.breathSessionsCompleted} 轮",
                        accent = colors.accentSecondary,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TelemetryStatCard(
                        label = "释怀星灯",
                        value = "${state.stats.worriesDissolved} 盏",
                        accent = colors.accentWarm,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryStatCard(
                        label = "近7日均眠",
                        value = if (state.stats.totalLogsCount > 0) {
                            String.format(Locale.CHINA, "%.1f 小时", state.stats.averageDurationHours)
                        } else {
                            "暂无记录"
                        },
                        accent = colors.success,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 7-day Sleep Trend Canvas
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.cardSurface,
                border = BorderStroke(1.dp, colors.cardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "近 7 日睡眠节律曲线",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.inkPrimary
                        )
                        val avgScore = if (state.stats.totalLogsCount > 0) {
                            String.format(Locale.CHINA, "均分 %.1f★", state.stats.averageQuality)
                        } else {
                            "等待首条记录"
                        }
                        Text(
                            text = avgScore,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accent
                        )
                    }
                    if (state.sleepLogs.isEmpty()) {
                        Text(
                            text = "记下第一篇睡眠与梦境日记后，这里会绘制你的夜间睡眠波形曲线。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkSecondary,
                            modifier = Modifier.padding(vertical = 20.dp)
                        )
                    } else {
                        SleepQualityTrendChart(logs = state.sleepLogs)
                    }
                }
            }
        }

        // Constellation Atlas
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "守护星座图鉴",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.inkPrimary
                )
                Text(
                    text = "已点亮 ${state.unlockedConstellationCount} / ${state.constellations.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.accent
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(state.constellations, key = { it.id }) { badge ->
                    ConstellationCard(
                        badge = badge,
                        onClick = { viewModel.inspectConstellation(badge) }
                    )
                }
            }
        }

        // Daily Bedtime Rituals
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.cardSurface,
                border = BorderStroke(1.dp, colors.cardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "今晚睡前仪式",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.inkPrimary
                        )
                        Text(
                            text = "${state.completedRitualsCount} / ${state.rituals.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.success
                        )
                    }
                    state.rituals.forEach { ritual ->
                        RitualChecklistRow(
                            ritual = ritual,
                            onToggle = { viewModel.toggleRitual(ritual.id) }
                        )
                    }
                }
            }
        }

        // Dream Journal Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "梦境与睡眠日记",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.inkPrimary
                )
                Button(
                    onClick = viewModel::openAddDreamSheet,
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("记录梦境")
                }
            }
        }

        if (state.sleepLogs.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.cardSurface,
                    border = BorderStroke(1.dp, colors.cardBorder)
                ) {
                    Text(
                        text = "还没有梦境笔记。点击右上角「记录梦境」，保存昨晚的睡眠时长、晨醒状态与奇幻梦境。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.inkSecondary,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(state.sleepLogs, key = { it.id }) { entry ->
                DreamJournalCard(
                    entry = entry,
                    onDelete = { viewModel.deleteDreamLog(entry.id) }
                )
            }
        }
    }

    state.selectedConstellation?.let { badge ->
        ConstellationLoreDialog(
            badge = badge,
            onDismiss = { viewModel.inspectConstellation(null) }
        )
    }

    if (state.isAddLogSheetOpen) {
        AddDreamLogSheet(
            state = state,
            onTitleChange = viewModel::updateDraftTitle,
            onNoteChange = viewModel::updateDraftNote,
            onDurationChange = viewModel::updateDraftDuration,
            onStarsChange = viewModel::updateDraftStars,
            onMoodChange = viewModel::updateDraftMood,
            onSave = viewModel::saveDreamLog,
            onDismiss = viewModel::closeAddDreamSheet
        )
    }
}

@Composable
private fun TelemetryStatCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = colors.cardSurface,
        border = BorderStroke(1.dp, colors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
    }
}

@Composable
private fun ConstellationCard(
    badge: ConstellationBadge,
    onClick: () -> Unit
) {
    val colors = LocalAppColors.current
    val accent = Color(badge.accentHex)
    Surface(
        modifier = Modifier
            .width(150.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = if (badge.isUnlocked) colors.elevatedSurface else colors.cardSurface,
        border = BorderStroke(1.dp, if (badge.isUnlocked) accent.copy(alpha = 0.6f) else colors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF040713))
            ) {
                ConstellationStarMap(badge = badge)
                if (!badge.isUnlocked) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = colors.inkMuted,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(14.dp)
                    )
                }
            }
            Text(
                text = badge.name,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (badge.isUnlocked) colors.inkPrimary else colors.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            LinearProgressIndicator(
                progress = { badge.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = if (badge.isUnlocked) accent else colors.inkMuted,
                trackColor = colors.cardBorder
            )
        }
    }
}

@Composable
private fun RitualChecklistRow(
    ritual: SleepRitualItem,
    onToggle: () -> Unit
) {
    val colors = LocalAppColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (ritual.isCompleted) colors.success.copy(alpha = 0.10f) else colors.elevatedSurface)
            .clickable(onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = if (ritual.isCompleted) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (ritual.isCompleted) colors.success else colors.inkMuted
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = ritual.title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.inkPrimary
            )
            Text(
                text = ritual.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary
            )
        }
    }
}

@Composable
private fun DreamJournalCard(
    entry: SleepLogEntry,
    onDelete: () -> Unit
) {
    val colors = LocalAppColors.current
    val moodColor = Color(entry.mood.colorHex)
    val dateLabel = Instant.ofEpochMilli(entry.createdAtMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .format(DATE_FORMATTER)
    val durationHours = String.format(Locale.CHINA, "%.1fh", entry.durationMinutes / 60f)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.cardSurface,
        border = BorderStroke(1.dp, colors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(moodColor)
                    )
                    Text(
                        text = "$dateLabel · $durationHours · ${entry.mood.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = moodColor
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    repeat(entry.qualityStars) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = colors.accentWarm,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "删除记录",
                            tint = colors.inkMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Text(
                text = entry.dreamTitle,
                style = MaterialTheme.typography.titleMedium,
                color = colors.inkPrimary
            )
            Text(
                text = entry.dreamNote,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary
            )

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                entry.tags.forEach { tag ->
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.elevatedSurface
                    ) {
                        Text(
                            text = "#$tag",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConstellationLoreDialog(
    badge: ConstellationBadge,
    onDismiss: () -> Unit
) {
    val colors = LocalAppColors.current
    val accent = Color(badge.accentHex)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardSurface,
        title = {
            Column {
                Text(text = badge.name, color = colors.inkPrimary)
                Text(
                    text = badge.latinName,
                    style = MaterialTheme.typography.labelMedium,
                    color = accent
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF040713))
                ) {
                    ConstellationStarMap(badge = badge)
                }
                Text(text = badge.lore, style = MaterialTheme.typography.bodyMedium, color = colors.inkPrimary)
                Text(
                    text = if (badge.isUnlocked) "已点亮 · ${badge.requirementLabel}" else "解锁条件：${badge.requirementLabel}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (badge.isUnlocked) colors.success else colors.inkSecondary
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("收起星图")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddDreamLogSheet(
    state: SanctuaryUiState,
    onTitleChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onDurationChange: (Int) -> Unit,
    onStarsChange: (Int) -> Unit,
    onMoodChange: (SleepMood) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalAppColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.cardSurface,
        contentColor = colors.inkPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "记下昨晚的梦境与睡眠",
                style = MaterialTheme.typography.titleLarge,
                color = colors.inkPrimary
            )

            OutlinedTextField(
                value = state.draftTitle,
                onValueChange = onTitleChange,
                label = { Text("梦境标题（如：海底荧光森林）") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = state.draftNote,
                onValueChange = onNoteChange,
                label = { Text("睡前仪式感受 / 梦境片段") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            Column {
                val hoursLabel = String.format(Locale.CHINA, "%.1f 小时", state.draftDurationMinutes / 60f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("昨晚睡眠时长", style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                    Text(hoursLabel, style = MaterialTheme.typography.labelMedium, color = colors.accent)
                }
                Slider(
                    value = state.draftDurationMinutes.toFloat(),
                    onValueChange = { onDurationChange(it.toInt()) },
                    valueRange = 180f..660f
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("睡眠质量星级", style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                Row {
                    (1..5).forEach { star ->
                        IconButton(onClick = { onStarsChange(star) }, modifier = Modifier.size(34.dp)) {
                            Icon(
                                imageVector = if (star <= state.draftQualityStars) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                contentDescription = "$star 星",
                                tint = colors.accentWarm
                            )
                        }
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SleepMood.entries) { mood ->
                    val moodColor = Color(mood.colorHex)
                    FilterChip(
                        selected = state.draftMood == mood,
                        onClick = { onMoodChange(mood) },
                        label = { Text(mood.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = moodColor.copy(alpha = 0.2f),
                            selectedLabelColor = moodColor
                        )
                    )
                }
            }

            Button(
                onClick = onSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("存入睡眠档案", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
