package com.somnia.orbit.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Nightlight
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.somnia.orbit.domain.model.AudioPlaybackSnapshot
import com.somnia.orbit.ui.theme.LocalAppColors

/**
 * Formats seconds cleanly as MM:SS for sleep countdown readouts.
 */
fun formatCountdownSeconds(seconds: Int): String {
    val safeSeconds = seconds.coerceAtLeast(0)
    val mins = safeSeconds / 60
    val secs = safeSeconds % 60
    return "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
}

/**
 * Non-interactive bedtime blue-light amber shield and countdown auto-dimmer overlay.
 */
@Composable
fun NightAmberAndDimOverlay(
    isNightAmberEnabled: Boolean,
    isAutoDimEnabled: Boolean,
    playback: AudioPlaybackSnapshot
) {
    val dimAlpha = if (isAutoDimEnabled && playback.isInFinalDimWindow) {
        val remaining = (playback.timerRemainingSeconds ?: 120).coerceIn(0, 120)
        ((120 - remaining) / 120f) * 0.55f
    } else {
        0f
    }

    if (isNightAmberEnabled) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFFF7A00).copy(alpha = 0.14f))
        )
    }
    if (dimAlpha > 0.01f) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = dimAlpha))
        )
    }
}

/**
 * Persistent compact ambient playback & timer bar displayed above bottom navigation across tabs.
 */
@Composable
fun SleepMiniPlayerBar(
    playback: AudioPlaybackSnapshot,
    visible: Boolean,
    onTogglePlayPause: () -> Unit,
    onOpenTimerSheet: () -> Unit,
    onClickBar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            shape = RoundedCornerShape(18.dp),
            color = colors.elevatedSurface.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.35f)),
            shadowElevation = 8.dp
        ) {
            Column(modifier = Modifier.clickable(onClick = onClickBar)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MiniSpectrumBars(
                        bands = playback.spectrumBands,
                        isPlaying = playback.isPlaying,
                        accentColor = colors.accent
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = playback.activeSceneName,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val activeCount = playback.channels.count { it.isActive }
                        val statusText = buildString {
                            append(if (playback.isPlaying) "星穹伴眠中" else "已暂停")
                            append(" · $activeCount 轨混音")
                            playback.timerRemainingSeconds?.let { rem ->
                                append(" · ${formatCountdownSeconds(rem)}")
                            }
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onOpenTimerSheet,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Timer,
                            contentDescription = "睡眠定时",
                            tint = if (playback.timerRemainingSeconds != null) colors.accentWarm else colors.inkSecondary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(colors.accent, colors.accentSecondary))
                            )
                            .clickable(onClick = onTogglePlayPause),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (playback.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (playback.isPlaying) "暂停" else "播放",
                            tint = colors.canvasBackground
                        )
                    }
                }
                if (playback.timerRemainingSeconds != null) {
                    LinearProgressIndicator(
                        progress = { playback.timerProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp),
                        color = colors.accent,
                        trackColor = colors.cardBorder
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniSpectrumBars(
    bands: List<Float>,
    isPlaying: Boolean,
    accentColor: Color
) {
    Canvas(modifier = Modifier.size(width = 28.dp, height = 22.dp)) {
        val barCount = 5
        val gap = 2.dp.toPx()
        val barWidth = (size.width - gap * (barCount - 1)) / barCount
        for (i in 0 until barCount) {
            val raw = if (isPlaying && i * 2 < bands.size) bands[i * 2] else 0.15f
            val heightFrac = (0.22f + raw * 0.78f).coerceIn(0.2f, 1f)
            val barHeight = size.height * heightFrac
            val left = i * (barWidth + gap)
            val top = (size.height - barHeight) / 2f
            drawRoundRect(
                color = accentColor.copy(alpha = if (isPlaying) 0.92f else 0.45f),
                topLeft = Offset(left, top),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

/**
 * Interactive modal sheet configuring sleep countdown timer, perceptual fade curve, and night shields.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SleepTimerSheet(
    playback: AudioPlaybackSnapshot,
    isNightAmberEnabled: Boolean,
    isAutoDimEnabled: Boolean,
    onSelectDurationMinutes: (Int?) -> Unit,
    onSelectFadeSeconds: (Int) -> Unit,
    onToggleNightAmber: (Boolean) -> Unit,
    onToggleAutoDim: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalAppColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val presetMinutes = listOf(15, 30, 45, 60, 90)
    val initialSliderMinutes = ((playback.timerRemainingSeconds ?: 1800) / 60).coerceIn(5, 120).toFloat()
    var sliderMinutes by remember(playback.timerTotalSeconds) { mutableFloatStateOf(initialSliderMinutes) }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                    Icon(
                        imageVector = Icons.Outlined.Nightlight,
                        contentDescription = null,
                        tint = colors.accent
                    )
                    Text(
                        text = "睡眠定时与夜视护眼",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.inkPrimary
                    )
                }
                val badgeLabel = playback.timerRemainingSeconds?.let { formatCountdownSeconds(it) } ?: "不限时"
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.accentSoft
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.accent,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presetMinutes.forEach { mins ->
                    val isSelected = playback.timerTotalSeconds == mins * 60
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            sliderMinutes = mins.toFloat()
                            onSelectDurationMinutes(mins)
                        },
                        label = { Text("${mins}分钟") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.accentSoft,
                            selectedLabelColor = colors.accent
                        )
                    )
                }
                FilterChip(
                    selected = playback.timerRemainingSeconds == null,
                    onClick = { onSelectDurationMinutes(null) },
                    label = { Text("整夜持续") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.accentSoft,
                        selectedLabelColor = colors.accent
                    )
                )
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "自定义倒计时",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.inkSecondary
                    )
                    Text(
                        text = "${sliderMinutes.toInt()} 分钟",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.accent
                    )
                }
                Slider(
                    value = sliderMinutes,
                    onValueChange = { sliderMinutes = it },
                    onValueChangeFinished = { onSelectDurationMinutes(sliderMinutes.toInt()) },
                    valueRange = 5f..120f,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.accent,
                        activeTrackColor = colors.accent
                    )
                )
            }

            Text(
                text = "渐弱淡出曲线（避免突兀惊醒）",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(30 to "30秒渐弱", 60 to "1分钟渐弱", 180 to "3分钟渐弱").forEach { (sec, label) ->
                    FilterChip(
                        selected = playback.fadeOutDurationSeconds == sec,
                        onClick = { onSelectFadeSeconds(sec) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.accentSoft,
                            selectedLabelColor = colors.accent
                        )
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.elevatedSurface
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("琥珀防蓝光护眼滤镜", style = MaterialTheme.typography.bodyLarge, color = colors.inkPrimary)
                            Text("叠加暖琥珀柔光，减少褪黑素抑制", style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(checked = isNightAmberEnabled, onCheckedChange = onToggleNightAmber)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("倒计时最后 2 分钟屏幕渐暗", style = MaterialTheme.typography.bodyLarge, color = colors.inkPrimary)
                            Text("声音渐弱同时柔暗画面伴你入梦", style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(checked = isAutoDimEnabled, onCheckedChange = onToggleAutoDim)
                    }
                }
            }
        }
    }
}
