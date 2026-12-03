package com.somnia.orbit.ui.screens.soundscape

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.somnia.orbit.domain.model.AudioPlaybackSnapshot
import com.somnia.orbit.domain.model.SoundChannelState
import com.somnia.orbit.ui.components.formatCountdownSeconds
import com.somnia.orbit.ui.theme.LocalAppColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class StarSeed(val xFrac: Float, val yFrac: Float, val radius: Float, val phase: Float)

/**
 * Interactive cosmic orbital visualizer plotting active sound layers as glowing planets
 * circling a live audio-reactive central moon core.
 */
@Composable
fun CosmicOrbitVisualizer(
    playback: AudioPlaybackSnapshot,
    onTogglePlayPause: () -> Unit,
    onMasterVolumeChange: (Float) -> Unit,
    onOpenTimerSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val haptics = LocalHapticFeedback.current
    val infiniteTransition = rememberInfiniteTransition(label = "orbitTransition")

    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 36_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbitAngle"
    )
    val twinklePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5_200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "twinklePhase"
    )

    val starSeeds = remember {
        List(36) { index ->
            val fx = ((index * 73 + 19) % 100) / 100f
            val fy = ((index * 41 + 37) % 100) / 100f
            val r = 1.1f + (index % 3) * 0.7f
            StarSeed(fx, fy, r, index * 0.65f)
        }
    }

    val activeChannels = remember(playback.channels) {
        playback.channels.filter { it.isActive && it.volume > 0.01f }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = colors.cardSurface,
        border = BorderStroke(1.dp, colors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(235.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onTogglePlayPause()
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxRadius = (size.minDimension / 2f) * 0.9f

                    drawStarfield(starSeeds, twinklePhase, colors.inkPrimary)
                    drawNebulaHalo(center, maxRadius, playback.rmsEnergy, playback.isPlaying, colors.accent, colors.accentSecondary)
                    drawOrbitRings(center, maxRadius, colors.cardBorder)
                    drawRadialSpectrum(center, maxRadius * 0.36f, playback.spectrumBands, playback.isPlaying, colors.accent, colors.accentSecondary)
                    drawOrbitingChannelPlanets(center, maxRadius, activeChannels, orbitAngle, playback.isPlaying)
                }

                // Central glowing play/pause moon orb
                Surface(
                    modifier = Modifier.size(72.dp),
                    shape = CircleShape,
                    color = colors.elevatedSurface.copy(alpha = 0.92f),
                    border = BorderStroke(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(listOf(colors.accent, colors.accentSecondary))
                    ),
                    shadowElevation = 10.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (playback.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (playback.isPlaying) "暂停助眠声场" else "开始助眠声场",
                            tint = colors.accent,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                // Top-left active scene pill & Top-right timer pill inside visualizer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.elevatedSurface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, colors.cardBorder)
                    ) {
                        Text(
                            text = "${playback.activeSceneName} · ${activeChannels.size}轨",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.inkPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }

                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onOpenTimerSheet),
                        shape = RoundedCornerShape(999.dp),
                        color = if (playback.timerRemainingSeconds != null) colors.accentSoft else colors.elevatedSurface.copy(alpha = 0.85f),
                        border = BorderStroke(
                            1.dp,
                            if (playback.timerRemainingSeconds != null) colors.accent else colors.cardBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Timer,
                                contentDescription = "定时关机",
                                tint = if (playback.timerRemainingSeconds != null) colors.accent else colors.inkSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = playback.timerRemainingSeconds?.let(::formatCountdownSeconds) ?: "定时",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (playback.timerRemainingSeconds != null) colors.accent else colors.inkSecondary
                            )
                        }
                    }
                }
            }

            // Master volume row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "主音量",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.inkSecondary
                )
                Slider(
                    value = playback.masterVolume,
                    onValueChange = onMasterVolumeChange,
                    valueRange = 0f..1f,
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(
                        thumbColor = colors.accent,
                        activeTrackColor = colors.accent,
                        inactiveTrackColor = colors.elevatedSurface
                    )
                )
                Text(
                    text = "${(playback.masterVolume * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.accent
                )
            }
        }
    }
}

private fun DrawScope.drawStarfield(
    stars: List<StarSeed>,
    twinklePhase: Float,
    starTint: Color
) {
    stars.forEach { star ->
        val twinkle = 0.25f + 0.55f * (0.5f + 0.5f * sin(twinklePhase + star.phase))
        drawCircle(
            color = starTint.copy(alpha = twinkle * 0.55f),
            radius = star.radius.dp.toPx(),
            center = Offset(size.width * star.xFrac, size.height * star.yFrac)
        )
    }
}

private fun DrawScope.drawNebulaHalo(
    center: Offset,
    maxRadius: Float,
    rmsEnergy: Float,
    isPlaying: Boolean,
    primaryColor: Color,
    secondaryColor: Color
) {
    val pulseScale = if (isPlaying) 0.78f + rmsEnergy * 0.36f else 0.72f
    val haloRadius = maxRadius * pulseScale
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                primaryColor.copy(alpha = if (isPlaying) 0.22f else 0.10f),
                secondaryColor.copy(alpha = if (isPlaying) 0.10f else 0.04f),
                Color.Transparent
            ),
            center = center,
            radius = haloRadius
        ),
        radius = haloRadius,
        center = center
    )
}

private fun DrawScope.drawOrbitRings(
    center: Offset,
    maxRadius: Float,
    borderColor: Color
) {
    listOf(0.48f, 0.72f, 0.96f).forEach { factor ->
        drawCircle(
            color = borderColor.copy(alpha = 0.55f),
            radius = maxRadius * factor,
            center = center,
            style = Stroke(width = 1.dp.toPx())
        )
    }
}

private fun DrawScope.drawRadialSpectrum(
    center: Offset,
    baseRadius: Float,
    bands: List<Float>,
    isPlaying: Boolean,
    primaryColor: Color,
    secondaryColor: Color
) {
    val rayCount = 32
    val angleStep = (2.0 * PI / rayCount).toFloat()
    for (i in 0 until rayCount) {
        val bandEnergy = if (isPlaying && bands.isNotEmpty()) bands[i % bands.size] else 0.08f
        val angle = i * angleStep - (PI / 2.0).toFloat()
        val length = 6.dp.toPx() + bandEnergy * 26.dp.toPx()
        val start = Offset(
            center.x + cos(angle) * baseRadius,
            center.y + sin(angle) * baseRadius
        )
        val end = Offset(
            center.x + cos(angle) * (baseRadius + length),
            center.y + sin(angle) * (baseRadius + length)
        )
        val rayColor = if (i % 2 == 0) primaryColor else secondaryColor
        drawLine(
            color = rayColor.copy(alpha = if (isPlaying) 0.85f else 0.32f),
            start = start,
            end = end,
            strokeWidth = 2.2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawOrbitingChannelPlanets(
    center: Offset,
    maxRadius: Float,
    activeChannels: List<SoundChannelState>,
    orbitAngle: Float,
    isPlaying: Boolean
) {
    if (activeChannels.isEmpty()) return
    val speedMultiplier = if (isPlaying) 1f else 0.2f
    activeChannels.forEachIndexed { index, channel ->
        val angleOffset = (2.0 * PI * index / activeChannels.size).toFloat()
        val radiusFraction = 0.52f + (1f - channel.volume) * 0.42f
        val orbitRadius = maxRadius * radiusFraction
        val direction = if (index % 2 == 0) 1f else -0.8f
        val angle = orbitAngle * speedMultiplier * direction + angleOffset
        val planetCenter = Offset(
            center.x + cos(angle) * orbitRadius,
            center.y + sin(angle) * orbitRadius
        )
        val planetColor = Color(channel.id.accentHex)
        val planetSize = (5f + channel.volume * 5f).dp.toPx()

        drawCircle(
            color = planetColor.copy(alpha = 0.25f),
            radius = planetSize * 1.9f,
            center = planetCenter
        )
        drawCircle(
            color = planetColor,
            radius = planetSize,
            center = planetCenter
        )
    }
}
